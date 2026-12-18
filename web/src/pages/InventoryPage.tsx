import { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api } from "../api/client";
import type { Page, Stone, StoneFilters, StoneStatus } from "../api/types";
import { useCatalog } from "../catalog/CatalogContext";
import { Flag } from "../components/Flag";
import { StatusBadge } from "../components/StatusBadge";
import { StonePhoto } from "../components/StonePhoto";
import { carats, clarityLabel, money } from "../lib/format";

const PAGE_SIZE = 24;
const STATUS_TABS: { value: StoneStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "AVAILABLE", label: "Available" },
  { value: "PENDING", label: "Pending" },
  { value: "SOLD", label: "Sold" },
];

/** Reads the filters from the address bar, so Back and shared links keep them. */
function filtersFrom(params: URLSearchParams): StoneFilters {
  const certified = params.get("certified");
  return {
    q: params.get("q") ?? undefined,
    gemType: params.getAll("gemType"),
    status: params.getAll("status") as StoneStatus[],
    origin: params.getAll("origin"),
    certified: certified === null ? undefined : certified === "true",
    minWeight: params.get("minWeight") ?? undefined,
    maxWeight: params.get("maxWeight") ?? undefined,
    minPrice: params.get("minPrice") ?? undefined,
    maxPrice: params.get("maxPrice") ?? undefined,
    sort: params.get("sort") ?? undefined,
  };
}

export function InventoryPage() {
  const { catalog } = useCatalog();
  const [params, setParams] = useSearchParams();
  const filters = useMemo(() => filtersFrom(params), [params]);
  const [page, setPage] = useState<Page<Stone> | null>(null);
  const [items, setItems] = useState<Stone[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [q, setQ] = useState(filters.q ?? "");
  const [showMore, setShowMore] = useState(
    Boolean(filters.minPrice || filters.maxPrice || filters.origin?.length || filters.sort));

  useEffect(() => {
    let alive = true;
    setLoading(true);
    setError("");
    api.stones(filters, 0, PAGE_SIZE)
      .then((result) => {
        if (!alive) return;
        setPage(result);
        setItems(result.items);
      })
      .catch((e) => alive && setError(e instanceof Error ? e.message : "Could not load stones"))
      .finally(() => alive && setLoading(false));
    return () => {
      alive = false;
    };
  }, [filters]);

  // Search as you type, a moment after typing stops.
  useEffect(() => {
    if ((filters.q ?? "") === q) return;
    const timer = setTimeout(() => update("q", q || null), 250);
    return () => clearTimeout(timer);
  }, [q]);

  function update(key: string, value: string | string[] | null) {
    setParams((current) => {
      const next = new URLSearchParams(current);
      next.delete(key);
      if (Array.isArray(value)) value.forEach((v) => next.append(key, v));
      else if (value !== null && value !== "") next.set(key, value);
      return next;
    }, { replace: true });
  }

  async function loadMore() {
    if (!page) return;
    const next = await api.stones(filters, page.page + 1, PAGE_SIZE);
    setPage(next);
    setItems((list) => [...list, ...next.items]);
  }

  async function exportCsv() {
    try {
      const blob = await api.exportCsv(filters);
      const link = document.createElement("a");
      link.href = URL.createObjectURL(blob);
      link.download = `gemstock-inventory-${new Date().toISOString().slice(0, 10)}.csv`;
      link.click();
      URL.revokeObjectURL(link.href);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not export");
    }
  }

  const activeStatus = filters.status?.[0] ?? "";
  const anyFilter = [...params.keys()].length > 0;
  const currency = items[0]?.currency ?? "USD";

  return (
    <div className="inventory">
      <header className="page-head page-head-row">
        <div>
          <h1>Inventory</h1>
          {page && (
            <p className="totals" aria-live="polite">
              <strong>{page.totals.stones}</strong> {page.totals.stones === 1 ? "stone" : "stones"}
              <span className="sep" aria-hidden="true" />
              <strong>{carats(page.totals.carats)}</strong>
              <span className="sep" aria-hidden="true" />
              <strong>{money(page.totals.value, currency)}</strong> at asking price
            </p>
          )}
        </div>
        <div className="head-actions">
          <button type="button" className="btn" onClick={exportCsv}>Export to Excel (CSV)</button>
          <Link className="btn btn-primary" to="/stones/new">Add stone</Link>
        </div>
      </header>

      <div className="filters" role="search" aria-label="Filter stones">
        <div className="tabs" role="tablist" aria-label="Status">
          {STATUS_TABS.map((t) => (
            <button key={t.label} type="button" role="tab" aria-selected={activeStatus === t.value}
                    className="tab" onClick={() => update("status", t.value || null)}>
              {t.label}
            </button>
          ))}
        </div>

        <div className="filter-row">
          <input className="filter-search" type="search" placeholder="Search code, gem, colour, lab, notes…"
                 aria-label="Search" value={q} onChange={(e) => setQ(e.target.value)} />
          <select aria-label="Gemstone" value={filters.gemType?.[0] ?? ""} onChange={(e) => update("gemType", e.target.value || null)}>
            <option value="">All gemstones</option>
            {catalog?.gems.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select>
          <div className="range" role="group" aria-label="Weight in carats">
            <input inputMode="decimal" placeholder="Min ct" aria-label="Minimum weight in carats"
                   value={filters.minWeight ?? ""} onChange={(e) => update("minWeight", e.target.value.replace(",", ".").replace(/[^0-9.]/g, ""))} />
            <span aria-hidden="true">to</span>
            <input inputMode="decimal" placeholder="Max ct" aria-label="Maximum weight in carats"
                   value={filters.maxWeight ?? ""} onChange={(e) => update("maxWeight", e.target.value.replace(",", ".").replace(/[^0-9.]/g, ""))} />
          </div>
          <select aria-label="Certificate" value={filters.certified === undefined ? "" : String(filters.certified)}
                  onChange={(e) => update("certified", e.target.value || null)}>
            <option value="">Certified or not</option>
            <option value="true">Certified only</option>
            <option value="false">Not certified</option>
          </select>
          <button type="button" className="btn btn-quiet" aria-expanded={showMore} onClick={() => setShowMore((v) => !v)}>
            {showMore ? "Fewer filters" : "More filters"}
          </button>
        </div>

        {showMore && (
          <div className="filter-row">
            <select aria-label="Origin" value={filters.origin?.[0] ?? ""} onChange={(e) => update("origin", e.target.value || null)}>
              <option value="">Any origin</option>
              {catalog?.countries.map((c) => <option key={c.code} value={c.code}>{c.name}</option>)}
            </select>
            <div className="range" role="group" aria-label="Price">
              <input inputMode="decimal" placeholder="Min price" aria-label="Minimum price"
                     value={filters.minPrice ?? ""} onChange={(e) => update("minPrice", e.target.value.replace(/[^0-9.]/g, ""))} />
              <span aria-hidden="true">to</span>
              <input inputMode="decimal" placeholder="Max price" aria-label="Maximum price"
                     value={filters.maxPrice ?? ""} onChange={(e) => update("maxPrice", e.target.value.replace(/[^0-9.]/g, ""))} />
            </div>
            <select aria-label="Sort by" value={filters.sort ?? ""} onChange={(e) => update("sort", e.target.value || null)}>
              <option value="">Newest first</option>
              <option value="oldest">Oldest first</option>
              <option value="price_desc">Price, high to low</option>
              <option value="price_asc">Price, low to high</option>
              <option value="weight_desc">Weight, heavy to light</option>
              <option value="weight_asc">Weight, light to heavy</option>
              <option value="code">Code, A to Z</option>
            </select>
          </div>
        )}
        {anyFilter && (
          <button type="button" className="btn btn-quiet clear-filters" onClick={() => {
            setQ("");
            setParams({}, { replace: true });
          }}>Clear all filters</button>
        )}
      </div>

      {error && <p className="banner banner-error" role="alert">{error}</p>}

      {!loading && items.length === 0 && !error && (
        <div className="empty">
          {anyFilter ? (
            <>
              <p className="empty-title">No stones match these filters</p>
              <p>Try a wider weight range or clear the filters.</p>
            </>
          ) : (
            <>
              <p className="empty-title">Your inventory is empty</p>
              <p>Add your first stone, or import your Excel sheet with the Gemstock importer.</p>
              <Link className="btn btn-primary" to="/stones/new">Add your first stone</Link>
            </>
          )}
        </div>
      )}

      <ul className="stone-grid" aria-busy={loading}>
        {items.map((s) => (
          <li key={s.id}>
            <Link to={`/s/${encodeURIComponent(s.code)}`} className={`stone-tile status-${s.status.toLowerCase()}`}>
              <StonePhoto stone={s} size="md" />
              <div className="tile-body">
                <div className="tile-top">
                  <span className="tile-code">{s.code}</span>
                  <StatusBadge status={s.status} />
                </div>
                <p className="tile-gem">
                  <span className="gem-dot" style={{ background: s.gemHex }} aria-hidden="true" />
                  {s.gemName}
                </p>
                <p className="tile-meta">
                  {[s.color, carats(s.weightCt), s.clarity ? clarityLabel[s.clarity] : null].filter(Boolean).join(", ")}
                </p>
                <p className="tile-bottom">
                  <span className="tile-price">{money(s.price, s.currency)}</span>
                  <span className="tile-flags">
                    {s.origin && <Flag code={s.origin} />}
                    {s.certified && <span className="tile-cert" title={`Certified${s.certLab ? ` by ${s.certLab}` : ""}`}>Cert</span>}
                  </span>
                </p>
              </div>
            </Link>
          </li>
        ))}
      </ul>

      {page && page.page + 1 < page.totalPages && (
        <div className="load-more">
          <button type="button" className="btn" onClick={loadMore}>
            Show more ({page.totalItems - items.length} left)
          </button>
        </div>
      )}
    </div>
  );
}
