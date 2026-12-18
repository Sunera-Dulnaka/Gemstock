import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import type { ReactNode } from "react";
import { useAuth } from "./auth/AuthContext";
import { Layout } from "./components/Layout";
import { AccountPage } from "./pages/AccountPage";
import { LoginPage, RegisterPage } from "./pages/AuthPages";
import { InventoryPage } from "./pages/InventoryPage";
import { LookupPage } from "./pages/LookupPage";
import { StoneFormPage } from "./pages/StoneFormPage";

function RequireSeller({ children }: { children: ReactNode }) {
  const { seller, loading } = useAuth();
  const location = useLocation();
  if (loading) return <p className="loading">Loading…</p>;
  if (!seller) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  return <>{children}</>;
}

function GuestOnly({ children }: { children: ReactNode }) {
  const { seller, loading } = useAuth();
  const location = useLocation();
  if (loading) return <p className="loading">Loading…</p>;
  const from = (location.state as { from?: string } | null)?.from ?? "/";
  return seller ? <Navigate to={from} replace /> : <>{children}</>;
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<GuestOnly><LoginPage /></GuestOnly>} />
      <Route path="/register" element={<GuestOnly><RegisterPage /></GuestOnly>} />
      <Route element={<RequireSeller><Layout /></RequireSeller>}>
        <Route index element={<LookupPage />} />
        <Route path="s/:code" element={<LookupPage />} />
        <Route path="stones" element={<InventoryPage />} />
        <Route path="stones/new" element={<StoneFormPage />} />
        <Route path="stones/:id/edit" element={<StoneFormPage key="edit" />} />
        <Route path="account" element={<AccountPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
