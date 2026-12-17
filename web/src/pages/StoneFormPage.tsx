import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { Link, useLocation, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { ApiError, api } from "../api/client";
import type { Clarity, Stone, StoneInput } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { useCatalog } from "../catalog/CatalogContext";
import { Field } from "../components/Field";
import { Flag } from "../components/Flag";
import { GemMark } from "../components/GemMark";
import { Picker, type PickerOption } from "../components/Picker";
import { StonePhoto } from "../components/StonePhoto";
import { cleanDecimal } from "../lib/format";

interface FormState {
  code: string;
  gemType: string;
  gemName: string;
  color: string;
  shape: string;
  clarity: Clarity | "";
  origin: string;
  treatment: string;
  weightCt: string;
  pieces: string;
  dimensions: string;
  certified: boolean;
  certLab: string;
  certNumber: string;
  price: string;
  costPrice: string;
  location: string;
  notes: string;
}

const EMPTY: FormState = {
  code: "", gemType: "", gemName: "", color: "", shape: "", clarity: "", origin: "", treatment: "",
  weightCt: "", pieces: "1", dimensions: "", certified: false, certLab: "", certNumber: "",
  price: "", costPrice: "", location: "", notes: "",
};

const PHOTO_TYPES = "image/jpeg,image/png,image/webp,image/gif,image/heic,image/heif,.jpg,.jpeg,.png,.webp,.heic";
const CERT_TYPES = ".pdf,.doc,.docx,.jpg,.jpeg,.png,.webp,.heic,.tif,.tiff,.bmp,.img,application/pdf,image/*";
const MAX_BYTES = 15 * 1024 * 1024;

function fromStone(s: Stone): FormState {
  return {
    code: s.code, gemType: s.gemType, gemName: s.gemType === "other" ? s.gemName : "", color: s.color ?? "",
    shape: s.shape ?? "", clarity: s.clarity ?? "", origin: s.origin ?? "", treatment: s.treatment ?? "",
    weightCt: String(s.weightCt), pieces: String(s.pieces), dimensions: s.dimensions ?? "",
    certified: s.certified, certLab: s.certLab ?? "", certNumber: s.certNumber ?? "",
    price: String(s.price), costPrice: s.costPrice !== undefined ? String(s.costPrice) : "",
    location: s.location ?? "", notes: s.notes ?? "",
  };
}

export function StoneFormPage() {
  const { id } = useParams();
  const editing = id !== undefined;
  const [search] = useSearchParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { seller } = useAuth();
  const { catalog, gem } = useCatalog();

  const [form, setForm] = useState<FormState>(() => ({ ...EMPTY, code: search.get("code")?.toUpperCase() ?? "" }));
  const [existing, setExisting] = useState<Stone | null>(null);
  const [photo, setPhoto] = useState<File | null>(null);
  const [photoPreview, setPhotoPreview] = useState<string | null>(null);
  const [removePhoto, setRemovePhoto] = useState(false);
  const [certificate, setCertificate] = useState<File | null>(null);
  const [removeCertificate, setRemoveCertificate] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string>(
    () => (location.state as { error?: string } | null)?.error ?? "");
  const [saving, setSaving] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const codeTouched = useRef(Boolean(search.get("code")));

  useEffect(() => {
    if (!editing) return;
    api.stone(Number(id))
      .then((s) => {
        setExisting(s);
        setForm(fromStone(s));
        codeTouched.current = true;
      })
      .catch((e) => setFormError(e instanceof Error ? e.message : "Could not load the stone"));
  }, [editing, id]);

  useEffect(() => () => {
    if (photoPreview) URL.revokeObjectURL(photoPreview);
  }, [photoPreview]);

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => {
    setForm((f) => ({ ...f, [key]: value }));
    setErrors((e) => ({ ...e, [key]: "" }));
  };

  async function chooseGem(gemType: string) {
    const changedGem = gemType !== form.gemType;
    setForm((f) => ({ ...f, gemType, color: changedGem ? "" : f.color }));
    setErrors((e) => ({ ...e, gemType: "" }));
    if (!editing && !codeTouched.current) {
      try {
        const { code } = await api.nextCode(gemType);
        if (!codeTouched.current) setForm((f) => ({ ...f, code }));
      } catch {
        // The seller can still type a code.
      }
    }
  }

  const gemOptions = useMemo<PickerOption[]>(
    () => (catalog?.gems ?? []).map((g) => ({
      value: g.id,
      label: g.name,
      group: g.family,
      lead: <span className="gem-dot" style={{ background: g.hex }} aria-hidden="true" />,
    })),
    [catalog],
  );

  const originOptions = useMemo<PickerOption[]>(() => {
    if (!catalog) return [];
    const names = new Map(catalog.countries.map((c) => [c.code, c.name]));
    const top = catalog.topOrigins.map((code) => ({
      value: code, label: names.get(code) ?? code, group: "Main gem origins", lead: <Flag code={code} />,
    }));
    const all = catalog.countries.map((c) => ({
      value: c.code, label: c.name, group: "All countries", lead: <Flag code={c.code} />,
    }));
    return [...top, ...all];
  }, [catalog]);

  const chosenGem = gem(form.gemType);
  const colorChoices = chosenGem?.colors ?? [];
  const customColor = form.color !== "" && !colorChoices.includes(form.color);

  function pickFile(file: File | undefined, kind: "photo" | "certificate") {
    if (!file) return;
    if (file.size > MAX_BYTES) {
      setErrors((e) => ({ ...e, [kind]: "This file is larger than 15 MB. Please choose a smaller one." }));
      return;
    }
    setErrors((e) => ({ ...e, [kind]: "" }));
    if (kind === "photo") {
      setPhoto(file);
      setRemovePhoto(false);
      if (photoPreview) URL.revokeObjectURL(photoPreview);
      setPhotoPreview(URL.createObjectURL(file));
    } else {
      setCertificate(file);
      setRemoveCertificate(false);
      set("certified", true);
    }
  }

  function validate(): StoneInput | null {
    const next: Record<string, string> = {};
    const weight = cleanDecimal(form.weightCt, true);
    const price = cleanDecimal(form.price);
    const cost = form.costPrice.trim() ? cleanDecimal(form.costPrice) : "";
    if (!form.code.trim()) next.code = "Please enter a stone code";
    if (!form.gemType) next.gemType = "Please choose the gemstone";
    if (form.gemType === "other" && !form.gemName.trim()) next.gemName = "Please type the name of the gemstone";
    if (!weight || Number(weight) <= 0) next.weightCt = "Please enter the weight in carats, e.g. 3.25";
    if (!price) next.price = "Please enter the price, e.g. 4500";
    if (form.costPrice.trim() && !cost) next.costPrice = "Please enter a number, or leave it empty";
    setErrors(next);
    if (Object.keys(next).length) {
      document.getElementById(Object.keys(next)[0] ?? "")?.focus();
      return null;
    }
    return {
      code: form.code.trim(),
      gemType: form.gemType,
      gemName: form.gemType === "other" ? form.gemName.trim() : undefined,
      color: form.color || undefined,
      shape: form.shape || undefined,
      clarity: form.clarity || undefined,
      origin: form.origin || undefined,
      treatment: form.treatment || undefined,
      weightCt: weight,
      pieces: Math.max(1, Number.parseInt(form.pieces, 10) || 1),
      dimensions: form.dimensions || undefined,
      certified: form.certified,
      certLab: form.certified ? form.certLab || undefined : undefined,
      certNumber: form.certified ? form.certNumber || undefined : undefined,
      price,
      costPrice: cost || undefined,
      location: form.location || undefined,
      notes: form.notes || undefined,
    };
  }

  async function save(e: FormEvent) {
    e.preventDefault();
    setFormError("");
    const body = validate();
    if (!body) return;
    setSaving(true);
    try {
      let stone = editing ? await api.updateStone(Number(id), body) : await api.createStone(body);
      const problems: string[] = [];
      if (removePhoto && stone.hasPhoto) stone = await api.deletePhoto(stone.id);
      if (photo) {
        try {
          stone = await api.uploadPhoto(stone.id, photo);
        } catch (err) {
          problems.push(`Photo: ${err instanceof Error ? err.message : "upload failed"}`);
        }
      }
      if (removeCertificate && stone.hasCertificate) stone = await api.deleteCertificate(stone.id);
      if (certificate && form.certified) {
        try {
          stone = await api.uploadCertificate(stone.id, certificate);
        } catch (err) {
          problems.push(`Certificate: ${err instanceof Error ? err.message : "upload failed"}`);
        }
      }
      if (problems.length) {
        const message = `The stone was saved, but: ${problems.join(" ")}`;
        setFormError(message);
        setPhoto(null);
        setCertificate(null);
        if (!editing) navigate(`/stones/${stone.id}/edit`, { replace: true, state: { error: message } });
        return;
      }
      navigate(`/s/${encodeURIComponent(stone.code)}`);
    } catch (err) {
      if (err instanceof ApiError) {
        setErrors(err.fields);
        setFormError(err.message);
      } else {
        setFormError("Could not save the stone");
      }
    } finally {
      setSaving(false);
    }
  }

  async function remove() {
    if (!existing) return;
    try {
      await api.deleteStone(existing.id);
      navigate("/stones");
    } catch (e) {
      setFormError(e instanceof Error ? e.message : "Could not delete the stone");
    }
  }

  if (!catalog) return <p className="loading">Loading…</p>;

  return (
    <form className="stone-form" onSubmit={save} noValidate>
      <header className="page-head">
        <h1>{editing ? `Edit ${existing?.code ?? "stone"}` : "Add a stone"}</h1>
        <p className="page-sub">Only the gemstone, code, weight and price are required. Add the rest when you have it.</p>
      </header>

      {formError && <p className="banner banner-error" role="alert">{formError}</p>}

      <section className="form-section" aria-labelledby="sec-stone">
        <h2 id="sec-stone">Gemstone</h2>
        <div className="grid-2">
          <Field id="gemType" label="Gemstone" required error={errors.gemType}>
            <Picker id="gemType" value={form.gemType} options={gemOptions} placeholder="Type or choose, e.g. Blue Sapphire" onChange={chooseGem} />
          </Field>
          <Field id="code" label="Stone code" required error={errors.code}
                 hint={editing ? undefined : "Filled in for you when you choose the gemstone. Change it if your paper says otherwise."}>
            <input id="code" className="input-code" value={form.code} autoCapitalize="characters" spellCheck={false}
                   onChange={(e) => {
                     codeTouched.current = true;
                     set("code", e.target.value.toUpperCase());
                   }} />
          </Field>
        </div>
        {form.gemType === "other" && (
          <Field id="gemName" label="Name of the gemstone" required error={errors.gemName}>
            <input id="gemName" value={form.gemName} onChange={(e) => set("gemName", e.target.value)} placeholder="e.g. Sphene" />
          </Field>
        )}

        <fieldset className="field">
          <legend>Colour</legend>
          {colorChoices.length > 0 ? (
            <div className="chips" role="radiogroup" aria-label="Colour">
              {colorChoices.map((c) => (
                <button type="button" key={c} role="radio" aria-checked={form.color === c}
                        className="chip chip-choice" onClick={() => set("color", form.color === c ? "" : c)}>
                  {c}
                </button>
              ))}
            </div>
          ) : (
            !form.gemType && <p className="hint">Choose the gemstone first to see its colours.</p>
          )}
          <input aria-label="Other colour" className="input-inline" placeholder={colorChoices.length ? "Or type another colour" : "Type the colour"}
                 value={customColor ? form.color : ""} onChange={(e) => set("color", e.target.value)} />
        </fieldset>
      </section>

      <section className="form-section" aria-labelledby="sec-size">
        <h2 id="sec-size">Weight and cut</h2>
        <div className="grid-3">
          <Field id="weightCt" label="Weight (ct)" required error={errors.weightCt}>
            <div className="input-suffix">
              <input id="weightCt" inputMode="decimal" value={form.weightCt} placeholder="3.25"
                     onChange={(e) => set("weightCt", e.target.value)} />
              <span>ct</span>
            </div>
          </Field>
          <Field id="shape" label="Shape">
            <select id="shape" value={form.shape} onChange={(e) => set("shape", e.target.value)}>
              <option value="">Not set</option>
              {catalog.shapes.map((s) => <option key={s}>{s}</option>)}
            </select>
          </Field>
          <Field id="pieces" label="Pieces" hint="More than 1 for pairs and lots.">
            <input id="pieces" type="number" min={1} value={form.pieces} onChange={(e) => set("pieces", e.target.value)} />
          </Field>
        </div>
        <Field id="dimensions" label="Size (mm)" hint="Optional, e.g. 9.1 x 7.2 x 4.8">
          <input id="dimensions" value={form.dimensions} onChange={(e) => set("dimensions", e.target.value)} />
        </Field>

        <fieldset className="field">
          <legend>Clarity</legend>
          <div className="toggle-cards" role="radiogroup" aria-label="Clarity">
            {catalog.clarities.map((c) => (
              <button type="button" key={c.id} role="radio" aria-checked={form.clarity === c.id}
                      className="toggle-card" onClick={() => set("clarity", form.clarity === c.id ? "" : c.id)}>
                <strong>{c.name}</strong>
                <span>{c.hint}</span>
              </button>
            ))}
          </div>
        </fieldset>
      </section>

      <section className="form-section" aria-labelledby="sec-origin">
        <h2 id="sec-origin">Origin and treatment</h2>
        <div className="grid-2">
          <Field id="origin" label="Origin">
            <Picker id="origin" value={form.origin} options={originOptions} placeholder="Type or choose, e.g. Sri Lanka"
                    onChange={(v) => set("origin", v)} />
          </Field>
          <Field id="treatment" label="Treatment">
            <select id="treatment" value={form.treatment} onChange={(e) => set("treatment", e.target.value)}>
              <option value="">Not set</option>
              {catalog.treatments.map((t) => <option key={t}>{t}</option>)}
            </select>
          </Field>
        </div>
      </section>

      <section className="form-section" aria-labelledby="sec-cert">
        <h2 id="sec-cert">Certificate</h2>
        <div className="yes-no" role="radiogroup" aria-label="Has a certificate">
          <button type="button" role="radio" aria-checked={form.certified} onClick={() => set("certified", true)}>Yes, certified</button>
          <button type="button" role="radio" aria-checked={!form.certified} onClick={() => set("certified", false)}>No certificate</button>
        </div>
        {form.certified && (
          <>
            <div className="grid-2">
              <Field id="certLab" label="Laboratory">
                <select id="certLab" value={form.certLab} onChange={(e) => set("certLab", e.target.value)}>
                  <option value="">Not set</option>
                  {catalog.labs.map((l) => <option key={l}>{l}</option>)}
                </select>
              </Field>
              <Field id="certNumber" label="Report number">
                <input id="certNumber" value={form.certNumber} onChange={(e) => set("certNumber", e.target.value)} />
              </Field>
            </div>
            <Field id="certificate" label="Certificate file" error={errors.certificate}
                   hint="PDF, Word or a photo of the certificate (JPG, PNG, HEIC). Up to 15 MB.">
              <div className="file-row">
                <label className="btn file-button">
                  {certificate ? "Choose another file" : existing?.hasCertificate && !removeCertificate ? "Replace file" : "Upload certificate"}
                  <input id="certificate" type="file" accept={CERT_TYPES} className="visually-hidden"
                         onChange={(e) => pickFile(e.target.files?.[0], "certificate")} />
                </label>
                {certificate && <span className="file-name">{certificate.name}</span>}
                {!certificate && existing?.hasCertificate && !removeCertificate && (
                  <>
                    <span className="file-name">{existing.certificateName}</span>
                    <button type="button" className="btn btn-quiet" onClick={() => setRemoveCertificate(true)}>Remove</button>
                  </>
                )}
              </div>
            </Field>
          </>
        )}
        {!form.certified && existing?.hasCertificate && (
          <p className="hint">Saving with “No certificate” removes the uploaded certificate file.</p>
        )}
      </section>

      <section className="form-section" aria-labelledby="sec-photo">
        <h2 id="sec-photo">Photo</h2>
        <div className="photo-picker">
          <div className="photo photo-lg">
            {photoPreview ? (
              <img src={photoPreview} alt="New photo of the stone" />
            ) : existing?.hasPhoto && !removePhoto ? (
              <StonePhoto stone={existing} size="lg" />
            ) : (
              <GemMark hex={chosenGem?.hex} size={96} />
            )}
          </div>
          <div className="photo-actions">
            <label className="btn btn-primary file-button">
              Take or choose a photo
              <input type="file" accept={PHOTO_TYPES} capture="environment" className="visually-hidden"
                     onChange={(e) => pickFile(e.target.files?.[0], "photo")} />
            </label>
            {(photo || (existing?.hasPhoto && !removePhoto)) && (
              <button type="button" className="btn btn-quiet" onClick={() => {
                setPhoto(null);
                setPhotoPreview(null);
                setRemovePhoto(true);
              }}>Remove photo</button>
            )}
            <p className="hint">On a phone this opens the camera. A plain white background shows the colour best.</p>
            {errors.photo && <p className="error-text" role="alert">{errors.photo}</p>}
          </div>
        </div>
      </section>

      <section className="form-section form-section-price" aria-labelledby="sec-price">
        <h2 id="sec-price">Price</h2>
        <div className="grid-2">
          <Field id="price" label={`Selling price (${seller?.currency ?? "USD"})`} required error={errors.price}
                 hint="What you show the customer. Shown large on the stone's card.">
            <input id="price" className="input-price" inputMode="decimal" value={form.price} placeholder="4500"
                   onChange={(e) => set("price", e.target.value)} />
          </Field>
          <Field id="costPrice" label={`Your cost (${seller?.currency ?? "USD"})`} error={errors.costPrice}
                 hint="Optional and private. Used for your inventory cost and profit.">
            <input id="costPrice" inputMode="decimal" value={form.costPrice} onChange={(e) => set("costPrice", e.target.value)} />
          </Field>
        </div>
      </section>

      <section className="form-section" aria-labelledby="sec-more">
        <h2 id="sec-more">Notes</h2>
        <div className="grid-2">
          <Field id="location" label="Kept in" hint="Box, tray or parcel, so you can find it fast.">
            <input id="location" value={form.location} onChange={(e) => set("location", e.target.value)} placeholder="Box A / Row 1" />
          </Field>
          <Field id="notes" label="Notes">
            <textarea id="notes" rows={3} value={form.notes} onChange={(e) => set("notes", e.target.value)} />
          </Field>
        </div>
      </section>

      <div className="form-actions">
        <button className="btn btn-primary btn-large" disabled={saving}>{saving ? "Saving…" : editing ? "Save changes" : "Save stone"}</button>
        <Link className="btn btn-quiet" to={existing ? `/s/${encodeURIComponent(existing.code)}` : "/"}>Cancel</Link>
        {existing && (
          confirmDelete ? (
            <span className="confirm-delete">
              Delete {existing.code} for good?
              <button type="button" className="btn btn-danger" onClick={remove}>Delete stone</button>
              <button type="button" className="btn btn-quiet" onClick={() => setConfirmDelete(false)}>Keep it</button>
            </span>
          ) : (
            <button type="button" className="btn btn-quiet btn-danger-text" onClick={() => setConfirmDelete(true)}>Delete stone</button>
          )
        )}
      </div>
    </form>
  );
}
