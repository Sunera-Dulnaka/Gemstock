import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api } from "../api/client";
import type { Catalog, Gem } from "../api/types";

interface CatalogState {
  catalog: Catalog | null;
  voice: boolean;
  gem: (id: string | undefined) => Gem | undefined;
  countryName: (code: string | undefined) => string | undefined;
}

const CatalogContext = createContext<CatalogState | null>(null);

export function CatalogProvider({ children }: { children: ReactNode }) {
  const [catalog, setCatalog] = useState<Catalog | null>(null);
  const [voice, setVoice] = useState(false);

  useEffect(() => {
    api.catalog().then(setCatalog).catch(() => setCatalog(null));
    api.features().then((f) => setVoice(f.voice)).catch(() => setVoice(false));
  }, []);

  const value = useMemo<CatalogState>(() => {
    const gems = new Map(catalog?.gems.map((g) => [g.id, g]));
    const countries = new Map(catalog?.countries.map((c) => [c.code, c.name]));
    return {
      catalog,
      voice,
      gem: (id) => (id ? gems.get(id) : undefined),
      countryName: (code) => (code ? countries.get(code) : undefined),
    };
  }, [catalog, voice]);

  return <CatalogContext.Provider value={value}>{children}</CatalogContext.Provider>;
}

export function useCatalog(): CatalogState {
  const ctx = useContext(CatalogContext);
  if (!ctx) throw new Error("useCatalog must be used inside CatalogProvider");
  return ctx;
}
