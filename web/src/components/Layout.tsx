import { NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

const LINKS = [
  { to: "/", label: "Find", icon: "M10.5 3a7.5 7.5 0 0 1 5.9 12.1l4.3 4.3-1.4 1.4-4.3-4.3A7.5 7.5 0 1 1 10.5 3Zm0 2a5.5 5.5 0 1 0 0 11 5.5 5.5 0 0 0 0-11Z", end: true },
  { to: "/stones", label: "Inventory", icon: "M4 5h16v2H4zm0 6h16v2H4zm0 6h16v2H4z", end: false },
  { to: "/stones/new", label: "Add stone", icon: "M11 4h2v7h7v2h-7v7h-2v-7H4v-2h7z", end: true },
  { to: "/account", label: "Account", icon: "M12 3a5 5 0 1 1 0 10 5 5 0 0 1 0-10Zm0 12c4.4 0 8 2.2 8 5v1H4v-1c0-2.8 3.6-5 8-5Z", end: false },
];

export function Layout() {
  const { seller } = useAuth();
  return (
    <div className="shell">
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="topbar">
        <NavLink to="/" className="brand" aria-label="Gemstock home">
          <img src="/gem.svg" alt="" width={26} height={26} />
          <span>Gemstock</span>
        </NavLink>
        <nav className="nav" aria-label="Main">
          {LINKS.map((l) => (
            <NavLink key={l.to} to={l.to} end={l.end} className="nav-link">
              <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><path fill="currentColor" d={l.icon} /></svg>
              <span>{l.label}</span>
            </NavLink>
          ))}
        </nav>
        <span className="topbar-seller">{seller?.businessName ?? seller?.name}</span>
      </header>
      <main id="main" className="main">
        <Outlet />
      </main>
    </div>
  );
}
