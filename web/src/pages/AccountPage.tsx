import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { Stats } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { useCatalog } from "../catalog/CatalogContext";
import { Field } from "../components/Field";
import { carats, money, monthLabel, shortDate } from "../lib/format";

/** The seller's own overview: what is in hand, what it cost, what sold. */
export function AccountPage() {
  const { seller, setSeller, signOut } = useAuth();
  const { catalog } = useCatalog();
  const [stats, setStats] = useState<Stats | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    api.stats().then(setStats).catch((e) => setError(e instanceof Error ? e.message : "Could not load your figures"));
  }, [seller?.currency]);

  const c = stats?.currency ?? seller?.currency ?? "USD";
  const maxGemValue = Math.max(1, ...(stats?.byGem.map((g) => g.value) ?? [1]));
  const maxMonth = Math.max(1, ...(stats?.salesByMonth.map((m) => m.revenue) ?? [1]));

  return (
    <div className="account">
      <header className="page-head page-head-row">
        <div>
          <h1>{seller?.businessName ?? seller?.name}</h1>
          <p className="page-sub">{seller?.email}</p>
        </div>
        <button type="button" className="btn" onClick={signOut}>Sign out</button>
      </header>

      {error && <p className="banner banner-error" role="alert">{error}</p>}

      {stats && (
        <>
          <section aria-labelledby="money-title">
            <h2 id="money-title" className="section-title">Your stones in hand</h2>
            <div className="stat-tiles">
              <div className="stat stat-lead">
                <span className="stat-label">Inventory value (asking price)</span>
                <span className="stat-value">{money(stats.inventoryValue, c)}</span>
                <span className="stat-note">{stats.available + stats.pending} stones, {carats(stats.caratsInHand)}</span>
              </div>
              <div className="stat">
                <span className="stat-label">Inventory cost</span>
                <span className="stat-value">{money(stats.inventoryCost, c)}</span>
                <span className="stat-note">What you paid, where you entered a cost</span>
              </div>
              <div className="stat">
                <span className="stat-label">Sold</span>
                <span className="stat-value">{money(stats.soldRevenue, c)}</span>
                <span className="stat-note">
                  {stats.sold} {stats.sold === 1 ? "stone" : "stones"}
                  {stats.soldProfit !== 0 && `, ${money(stats.soldProfit, c)} profit`}
                </span>
              </div>
            </div>
            <ul className="count-row" aria-label="Stones by status">
              <li><Link to="/stones"><strong>{stats.totalStones}</strong> total</Link></li>
              <li><Link to="/stones?status=AVAILABLE"><strong>{stats.available}</strong> available</Link></li>
              <li><Link to="/stones?status=PENDING"><strong>{stats.pending}</strong> pending</Link></li>
              <li><Link to="/stones?status=SOLD"><strong>{stats.sold}</strong> sold</Link></li>
              <li><Link to="/stones?certified=true"><strong>{stats.certified}</strong> certified</Link></li>
            </ul>
          </section>

          <div className="charts">
            <section className="chart-card" aria-labelledby="gem-title">
              <h2 id="gem-title" className="section-title">Value in hand by gemstone</h2>
              {stats.byGem.filter((g) => g.inHand > 0).length === 0 ? (
                <p className="hint">Nothing in hand yet.</p>
              ) : (
                <ul className="hbars">
                  {stats.byGem.filter((g) => g.inHand > 0).map((g) => (
                    <li key={`${g.gemType}${g.gemName}`}>
                      <Link to={`/stones?gemType=${g.gemType}&status=AVAILABLE&status=PENDING`} className="hbar"
                            title={`${g.gemName}: ${g.inHand} in hand, ${carats(g.carats)}, ${money(g.value, c)}`}>
                        <span className="hbar-name">
                          <span className="gem-dot" style={{ background: g.hex }} aria-hidden="true" />
                          {g.gemName}
                        </span>
                        <span className="hbar-track" aria-hidden="true">
                          <span className="hbar-fill" style={{ width: `${(g.value / maxGemValue) * 100}%` }} />
                        </span>
                        <span className="hbar-value">{money(g.value, c)}</span>
                        <span className="hbar-sub">{g.inHand} {g.inHand === 1 ? "stone" : "stones"}, {carats(g.carats)}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="chart-card" aria-labelledby="sales-title">
              <h2 id="sales-title" className="section-title">Sales, last 6 months</h2>
              <div className="vbars" role="img"
                   aria-label={stats.salesByMonth.map((m) => `${monthLabel(m.month)}: ${money(m.revenue, c)}`).join("; ")}>
                {stats.salesByMonth.map((m) => (
                  <div key={m.month} className="vbar" title={`${monthLabel(m.month)}: ${m.stones} sold, ${money(m.revenue, c)}`}>
                    <span className="vbar-value">{m.revenue > 0 ? money(m.revenue, c) : ""}</span>
                    <span className="vbar-track">
                      <span className="vbar-fill" style={{ height: `${(m.revenue / maxMonth) * 100}%` }} />
                    </span>
                    <span className="vbar-label">{monthLabel(m.month)}</span>
                  </div>
                ))}
              </div>
              {stats.recentSales.length > 0 && (
                <>
                  <h3 className="subsection-title">Recent sales</h3>
                  <table className="table">
                    <thead><tr><th scope="col">Code</th><th scope="col">Stone</th><th scope="col">Sold for</th><th scope="col">Date</th></tr></thead>
                    <tbody>
                      {stats.recentSales.map((s) => (
                        <tr key={s.id}>
                          <td><Link to={`/s/${encodeURIComponent(s.code)}`}>{s.code}</Link></td>
                          <td>{s.gemName}, {carats(s.weightCt)}</td>
                          <td className="num">{money(s.soldPrice, c)}</td>
                          <td>{shortDate(s.soldAt)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </>
              )}
            </section>
          </div>
        </>
      )}

      <div className="settings">
        {seller && catalog && <ProfileForm onSaved={setSeller} />}
        <PasswordForm />
      </div>
    </div>
  );
}

function ProfileForm({ onSaved }: { onSaved: (s: NonNullable<ReturnType<typeof useAuth>["seller"]>) => void }) {
  const { seller } = useAuth();
  const { catalog } = useCatalog();
  const [name, setName] = useState(seller?.name ?? "");
  const [businessName, setBusinessName] = useState(seller?.businessName ?? "");
  const [currency, setCurrency] = useState(seller?.currency ?? "USD");
  const [message, setMessage] = useState("");

  async function save(e: FormEvent) {
    e.preventDefault();
    try {
      onSaved(await api.updateMe({ name, businessName: businessName || undefined, currency }));
      setMessage("Saved");
    } catch (err) {
      setMessage(err instanceof Error ? err.message : "Could not save");
    }
  }

  return (
    <form className="form-section" onSubmit={save}>
      <h2>Your details</h2>
      <Field id="p-name" label="Your name"><input id="p-name" value={name} onChange={(e) => setName(e.target.value)} /></Field>
      <Field id="p-business" label="Business name"><input id="p-business" value={businessName} onChange={(e) => setBusinessName(e.target.value)} /></Field>
      <Field id="p-currency" label="Currency for prices" hint="Prices are stored as typed; this only changes the label shown.">
        <select id="p-currency" value={currency} onChange={(e) => setCurrency(e.target.value)}>
          {catalog?.currencies.map((cur) => <option key={cur}>{cur}</option>)}
        </select>
      </Field>
      <div className="form-actions">
        <button className="btn btn-primary">Save details</button>
        {message && <span role="status" className="hint">{message}</span>}
      </div>
    </form>
  );
}

function PasswordForm() {
  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [message, setMessage] = useState("");

  async function save(e: FormEvent) {
    e.preventDefault();
    try {
      await api.changePassword(current, next);
      setCurrent("");
      setNext("");
      setMessage("Password changed");
    } catch (err) {
      setMessage(err instanceof Error ? err.message : "Could not change the password");
    }
  }

  return (
    <form className="form-section" onSubmit={save}>
      <h2>Password</h2>
      <Field id="pw-current" label="Current password">
        <input id="pw-current" type="password" autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} />
      </Field>
      <Field id="pw-new" label="New password" hint="At least 8 characters.">
        <input id="pw-new" type="password" autoComplete="new-password" value={next} onChange={(e) => setNext(e.target.value)} />
      </Field>
      <div className="form-actions">
        <button className="btn btn-primary" disabled={!current || next.length < 8}>Change password</button>
        {message && <span role="status" className="hint">{message}</span>}
      </div>
    </form>
  );
}
