import { useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Stone, StoneStatus } from "../api/types";
import { cleanDecimal, money, statusLabel } from "../lib/format";

const ORDER: StoneStatus[] = ["AVAILABLE", "PENDING", "SOLD"];

/** Three big buttons to mark a stone available, pending or sold. Sold asks for the final price. */
export function StatusSwitch({ stone, onChange }: { stone: Stone; onChange: (s: Stone) => void }) {
  const [askingSold, setAskingSold] = useState(false);
  const [soldPrice, setSoldPrice] = useState(String(stone.price));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function change(status: StoneStatus, price?: string) {
    setBusy(true);
    setError("");
    try {
      onChange(await api.setStatus(stone.id, status, price));
      setAskingSold(false);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not change the status");
    } finally {
      setBusy(false);
    }
  }

  function confirmSold(e: FormEvent) {
    e.preventDefault();
    const price = cleanDecimal(soldPrice);
    if (!price) {
      setError("Please enter the price it sold for");
      return;
    }
    void change("SOLD", price);
  }

  return (
    <div className="status-switch">
      <div className="segmented" role="group" aria-label="Stone status">
        {ORDER.map((s) => (
          <button
            key={s}
            type="button"
            className={`seg seg-${s.toLowerCase()}`}
            aria-pressed={stone.status === s}
            disabled={busy}
            onClick={() => {
              if (s === stone.status) return;
              if (s === "SOLD") {
                setSoldPrice(String(stone.price));
                setAskingSold(true);
              } else {
                void change(s);
              }
            }}
          >
            {statusLabel[s]}
          </button>
        ))}
      </div>
      {askingSold && (
        <form className="sold-form" onSubmit={confirmSold}>
          <label htmlFor={`sold-${stone.id}`}>Sold for ({stone.currency})</label>
          <div className="row">
            <input
              id={`sold-${stone.id}`}
              inputMode="decimal"
              value={soldPrice}
              onChange={(e) => setSoldPrice(e.target.value)}
              autoFocus
            />
            <button className="btn btn-primary" disabled={busy}>Mark as sold</button>
            <button type="button" className="btn btn-quiet" onClick={() => setAskingSold(false)}>Cancel</button>
          </div>
          <p className="hint">Asking price was {money(stone.price, stone.currency)}.</p>
        </form>
      )}
      {error && <p className="error-text" role="alert">{error}</p>}
    </div>
  );
}
