import { useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { Stone } from "../api/types";
import { useCatalog } from "../catalog/CatalogContext";
import { carats, clarityLabel, money, shortDate } from "../lib/format";
import { readAloud } from "../lib/speech";
import { Flag } from "./Flag";
import { Lightbox } from "./Lightbox";
import { StatusBadge } from "./StatusBadge";
import { StatusSwitch } from "./StatusSwitch";
import { StonePhoto } from "./StonePhoto";

/**
 * Everything about one stone on a single card, laid out like the gem paper a
 * stone is wrapped in: the price is the first thing a seller's eye lands on.
 */
export function StoneCard({ stone, onChange }: { stone: Stone; onChange: (s: Stone) => void }) {
  const { voice } = useCatalog();
  const [photoUrl, setPhotoUrl] = useState<string | null>(null);
  const [notice, setNotice] = useState("");

  async function openCertificate() {
    setNotice("");
    const tab = window.open("", "_blank");
    try {
      const blob = await api.certificate(stone.id);
      const url = URL.createObjectURL(blob);
      if (tab) tab.location.href = url;
      else window.location.href = url;
    } catch (e) {
      tab?.close();
      setNotice(e instanceof Error ? e.message : "Could not open the certificate");
    }
  }

  async function speak() {
    setNotice("");
    try {
      await readAloud(stone, voice);
    } catch (e) {
      setNotice(e instanceof Error ? e.message : "Could not read the stone aloud");
    }
  }

  const specs: [string, React.ReactNode][] = [
    ["Weight", <strong key="w">{carats(stone.weightCt)}{stone.pieces > 1 ? ` (${stone.pieces} pcs)` : ""}</strong>],
    ["Shape", stone.shape],
    ["Clarity", stone.clarity ? clarityLabel[stone.clarity] : undefined],
    ["Origin", stone.origin ? <span key="o" className="with-flag"><Flag code={stone.origin} />{stone.originName}</span> : undefined],
    ["Treatment", stone.treatment],
    ["Size", stone.dimensions ? `${stone.dimensions} mm` : undefined],
    ["Kept in", stone.location],
  ];

  return (
    <article className={`stone-card status-${stone.status.toLowerCase()}`} aria-label={`Stone ${stone.code}`}>
      <div className="stone-card-photo">
        <StonePhoto stone={stone} size="lg" onOpen={setPhotoUrl} />
      </div>

      <div className="stone-card-body">
        <header className="stone-card-head">
          <div>
            <p className="stone-code">{stone.code}</p>
            <h2 className="stone-title">
              <span className="gem-dot" style={{ background: stone.gemHex }} aria-hidden="true" />
              {stone.gemName}
              {stone.color && <span className="stone-color">{stone.color}</span>}
            </h2>
          </div>
          <StatusBadge status={stone.status} />
        </header>

        <div className="price-band">
          <span className="price-label">Price</span>
          <span className="price-value">{money(stone.price, stone.currency)}</span>
          {stone.pricePerCarat !== undefined && (
            <span className="price-per-ct">{money(stone.pricePerCarat, stone.currency)} per ct</span>
          )}
          {stone.status === "SOLD" && stone.soldPrice !== undefined && (
            <span className="price-sold">
              Sold for {money(stone.soldPrice, stone.currency)} on {shortDate(stone.soldAt)}
            </span>
          )}
        </div>

        <dl className="spec-grid">
          {specs
            .filter(([, value]) => value)
            .map(([label, value]) => (
              <div key={label} className="spec">
                <dt>{label}</dt>
                <dd>{value}</dd>
              </div>
            ))}
        </dl>

        <div className={`cert-row ${stone.certified ? "cert-yes" : "cert-no"}`}>
          {stone.certified ? (
            <>
              <span className="cert-mark" aria-hidden="true">✓</span>
              <span>
                Certified{stone.certLab ? ` by ${stone.certLab}` : ""}
                {stone.certNumber && <span className="cert-number">No. {stone.certNumber}</span>}
              </span>
              {stone.hasCertificate && (
                <button type="button" className="btn btn-small" onClick={openCertificate}>
                  View certificate
                </button>
              )}
            </>
          ) : (
            <>
              <span className="cert-mark" aria-hidden="true">–</span>
              <span>No certificate</span>
            </>
          )}
        </div>

        {stone.notes && <p className="stone-notes">{stone.notes}</p>}

        <StatusSwitch stone={stone} onChange={onChange} />

        <div className="card-actions">
          <button type="button" className="btn" onClick={speak}>Read aloud</button>
          <Link className="btn" to={`/stones/${stone.id}/edit`}>Edit</Link>
        </div>
        {notice && <p className="error-text" role="alert">{notice}</p>}
      </div>

      {photoUrl && <Lightbox url={photoUrl} alt={`${stone.code} ${stone.gemName}`} onClose={() => setPhotoUrl(null)} />}
    </article>
  );
}
