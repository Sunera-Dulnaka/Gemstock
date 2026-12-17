import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, tokenStore } from "../api/client";
import type { AuthResponse, Seller } from "../api/types";

interface AuthState {
  seller: Seller | null;
  loading: boolean;
  signIn: (response: AuthResponse) => void;
  signOut: () => void;
  setSeller: (seller: Seller) => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [seller, setSeller] = useState<Seller | null>(null);
  const [loading, setLoading] = useState(() => tokenStore.get() !== null);

  const signOut = useCallback(() => {
    tokenStore.clear();
    setSeller(null);
  }, []);

  useEffect(() => {
    tokenStore.onExpired(() => setSeller(null));
    if (!tokenStore.get()) return;
    api.me()
      .then(setSeller)
      .catch(() => tokenStore.clear())
      .finally(() => setLoading(false));
  }, []);

  const signIn = useCallback((response: AuthResponse) => {
    tokenStore.set(response.token);
    setSeller(response.seller);
  }, []);

  const value = useMemo(
    () => ({ seller, loading, signIn, signOut, setSeller }),
    [seller, loading, signIn, signOut],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside AuthProvider");
  return ctx;
}
