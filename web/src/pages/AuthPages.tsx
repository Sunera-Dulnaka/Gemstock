import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, api } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Field } from "../components/Field";

const CURRENCIES = ["USD", "LKR", "EUR", "GBP", "AUD", "INR", "THB", "AED", "HKD", "CNY", "JPY", "SGD", "CHF", "CAD"];

function AuthShell({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="auth">
      <div className="auth-side" aria-hidden="true">
        <img src="/gem.svg" alt="" width={56} height={56} />
        <p className="auth-pitch">Type the code.<br />See the stone and its price.</p>
        <p className="auth-pitch-sub">Weight, colour, origin, certificate and price for every stone in your collection, in a second.</p>
      </div>
      <main className="auth-main">
        <div className="auth-card">
          <p className="auth-brand"><img src="/gem.svg" alt="" width={24} height={24} /> Gemstock</p>
          <h1>{title}</h1>
          {children}
        </div>
      </main>
    </div>
  );
}

export function LoginPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      signIn(await api.login(email, password));
      navigate("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not sign in");
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell title="Sign in">
      <form onSubmit={submit}>
        {error && <p className="banner banner-error" role="alert">{error}</p>}
        <Field id="email" label="Email">
          <input id="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </Field>
        <Field id="password" label="Password">
          <input id="password" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </Field>
        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
      </form>
      <p className="auth-switch">New to Gemstock? <Link to="/register">Create an account</Link></p>
      <p className="auth-demo hint">Trying it out? Sign in with <kbd>demo@gemstock.app</kbd> and password <kbd>gemstock123</kbd> when the demo is on.</p>
    </AuthShell>
  );
}

export function RegisterPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: "", businessName: "", email: "", password: "", currency: "USD" });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError("");
    setErrors({});
    try {
      signIn(await api.register({ ...form, businessName: form.businessName || undefined }));
      navigate("/stones/new");
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fields);
      setError(err instanceof Error ? err.message : "Could not create the account");
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell title="Create your account">
      <form onSubmit={submit}>
        {error && <p className="banner banner-error" role="alert">{error}</p>}
        <Field id="name" label="Your name" error={errors.name}>
          <input id="name" autoComplete="name" value={form.name} onChange={(e) => set("name", e.target.value)} required />
        </Field>
        <Field id="businessName" label="Business name" hint="Optional">
          <input id="businessName" autoComplete="organization" value={form.businessName} onChange={(e) => set("businessName", e.target.value)} />
        </Field>
        <Field id="email" label="Email" error={errors.email}>
          <input id="email" type="email" autoComplete="email" value={form.email} onChange={(e) => set("email", e.target.value)} required />
        </Field>
        <Field id="password" label="Password" hint="At least 8 characters" error={errors.password}>
          <input id="password" type="password" autoComplete="new-password" value={form.password} onChange={(e) => set("password", e.target.value)} required minLength={8} />
        </Field>
        <Field id="currency" label="Currency for your prices">
          <select id="currency" value={form.currency} onChange={(e) => set("currency", e.target.value)}>
            {CURRENCIES.map((c) => <option key={c}>{c}</option>)}
          </select>
        </Field>
        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? "Creating…" : "Create account"}</button>
      </form>
      <p className="auth-switch">Already have an account? <Link to="/login">Sign in</Link></p>
    </AuthShell>
  );
}
