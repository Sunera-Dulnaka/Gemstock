import { useCallback, useEffect, useRef, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { ApiError, api } from "../api/client";
import type { Stone, Suggestion } from "../api/types";
import { StatusBadge } from "../components/StatusBadge";
import { StoneCard } from "../components/StoneCard";
import { carats } from "../lib/format";

const RECENT_KEY = "gemstock.recent";

function loadRecent(): string[] {
  try {
    return JSON.parse(localStorage.getItem(RECENT_KEY) ?? "[]");
  } catch {
    return [];
  }
}

/**
 * The first screen: one big box. Type a code, press Enter, and the stone is on
 * screen with its price. Also opened by scanning a stone tag (/s/CODE).
 */
export function LookupPage() {
  const params = useParams();
  const [search] = useSearchParams();
  const navigate = useNavigate();
  const inputRef = useRef<HTMLInputElement>(null);
  const resultRef = useRef<HTMLDivElement>(null);

  const [code, setCode] = useState("");
  const [stone, setStone] = useState<Stone | null>(null);
  const [missing, setMissing] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);
  const [activeSuggestion, setActiveSuggestion] = useState(-1);
  const [recent, setRecent] = useState<string[]>(loadRecent);

  const find = useCallback(async (raw: string) => {
    const typed = raw.trim();
    if (!typed) return;
    setLoading(true);
    setError("");
    setMissing(null);
    setSuggestions([]);
    try {
      const found = await api.lookup(typed);
      setStone(found);
      // On a phone, close the keyboard and bring the card (and its price) onto the screen.
      if (window.matchMedia?.("(max-width: 640px)").matches) {
        inputRef.current?.blur();
        requestAnimationFrame(() => resultRef.current?.scrollIntoView?.({ behavior: "smooth", block: "start" }));
      }
      setCode(found.code);
      setRecent((list) => {
        const next = [found.code, ...list.filter((c) => c !== found.code)].slice(0, 8);
        localStorage.setItem(RECENT_KEY, JSON.stringify(next));
        return next;
      });
    } catch (e) {
      setStone(null);
      if (e instanceof ApiError && e.status === 404) setMissing(typed.toUpperCase());
      else setError(e instanceof Error ? e.message : "Search failed");
    } finally {
      setLoading(false);
    }
  }, []);

  // Opened from a scanned tag or a link: look the code up straight away.
  useEffect(() => {
    const fromLink = params.code ?? search.get("code");
    if (fromLink) {
      setCode(fromLink);
      void find(fromLink);
    }
  }, [params.code, search, find]);

  // Type-ahead: show matching codes while typing.
  useEffect(() => {
    const prefix = code.trim();
    if (!prefix || prefix === stone?.code) {
      setSuggestions([]);
      return;
    }
    const timer = setTimeout(() => {
      api.suggest(prefix).then(setSuggestions).catch(() => setSuggestions([]));
    }, 120);
    return () => clearTimeout(timer);
  }, [code, stone?.code]);

  // Press "/" anywhere to jump back to the search box, like on most search sites.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement;
      if (e.key === "/" && !["INPUT", "TEXTAREA", "SELECT"].includes(target.tagName)) {
        e.preventDefault();
        inputRef.current?.focus();
        inputRef.current?.select();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  function submit(e: FormEvent) {
    e.preventDefault();
    const picked = suggestions[activeSuggestion];
    void find(picked ? picked.code : code);
  }

  return (
    <div className="lookup">
      <form className="lookup-form" onSubmit={submit} role="search">
        <label htmlFor="code" className="lookup-label">Stone code</label>
        <div className="lookup-box">
          <input
            id="code"
            ref={inputRef}
            className="lookup-input"
            value={code}
            onChange={(e) => {
              setCode(e.target.value);
              setActiveSuggestion(-1);
            }}
            onKeyDown={(e) => {
              if (e.key === "ArrowDown" && suggestions.length) {
                e.preventDefault();
                setActiveSuggestion((i) => Math.min(i + 1, suggestions.length - 1));
              } else if (e.key === "ArrowUp" && suggestions.length) {
                e.preventDefault();
                setActiveSuggestion((i) => Math.max(i - 1, -1));
              } else if (e.key === "Escape") {
                setSuggestions([]);
              }
            }}
            placeholder="e.g. BS-0001"
            autoFocus
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            enterKeyHint="search"
            aria-describedby="code-hint"
            aria-autocomplete="list"
            aria-controls="code-suggestions"
            aria-expanded={suggestions.length > 0}
            role="combobox"
          />
          <button className="btn btn-primary lookup-button" disabled={loading || !code.trim()}>
            {loading ? "Finding…" : "Find"}
          </button>
          {suggestions.length > 0 && (
            <ul className="suggestions" id="code-suggestions" role="listbox">
              {suggestions.map((s, i) => (
                <li
                  key={s.id}
                  role="option"
                  aria-selected={i === activeSuggestion}
                  className={i === activeSuggestion ? "active" : ""}
                  onMouseDown={(e) => e.preventDefault()}
                  onClick={() => void find(s.code)}
                >
                  <strong>{s.code}</strong>
                  <span>{s.gemName}{s.color ? `, ${s.color}` : ""}</span>
                  <span>{carats(s.weightCt)}</span>
                  <StatusBadge status={s.status} />
                </li>
              ))}
            </ul>
          )}
        </div>
        <p id="code-hint" className="hint">
          Capitals, spaces and dashes don't matter: <kbd>bs0001</kbd> finds <kbd>BS-0001</kbd>.
        </p>
      </form>

      {error && <p className="error-text" role="alert">{error}</p>}

      {missing && (
        <div className="empty" role="status">
          <p className="empty-title">No stone with code {missing}</p>
          <p>Check the code on the stone's paper, or add it now.</p>
          <button className="btn btn-primary" onClick={() => navigate(`/stones/new?code=${encodeURIComponent(missing)}`)}>
            Add {missing}
          </button>
        </div>
      )}

      {stone && (
        <div ref={resultRef} className="lookup-result">
          <StoneCard stone={stone} onChange={setStone} />
        </div>
      )}

      {!stone && !missing && !error && (
        <div className="lookup-idle">
          {recent.length > 0 ? (
            <>
              <h2 className="section-title">Recently looked up</h2>
              <div className="chips">
                {recent.map((c) => (
                  <button key={c} type="button" className="chip" onClick={() => void find(c)}>{c}</button>
                ))}
              </div>
            </>
          ) : (
            <p className="idle-text">
              Type the code written on a stone's paper and press Enter. New here?{" "}
              <Link to="/stones/new">Add your first stone</Link>.
            </p>
          )}
        </div>
      )}
      {stone && (
        <p className="hint lookup-footer">
          <Link to="/stones">See the whole inventory</Link> or <Link to="/stones/new">add another stone</Link>.
        </p>
      )}
    </div>
  );
}
