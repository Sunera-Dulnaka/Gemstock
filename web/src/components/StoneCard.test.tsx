import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import type { Stone } from "../api/types";
import { StoneCard } from "./StoneCard";

vi.mock("../catalog/CatalogContext", () => ({
  useCatalog: () => ({ voice: false, catalog: null, gem: () => undefined, countryName: () => undefined }),
}));

const stone: Stone = {
  id: 1, code: "BS-0001", gemType: "blue-sapphire", gemName: "Blue Sapphire", gemHex: "#1f4fbf",
  color: "Royal Blue", shape: "Oval", clarity: "EYE_CLEAN", origin: "LK", originName: "Sri Lanka",
  treatment: "Unheated", weightCt: 3.12, pieces: 1, certified: true, certLab: "GRS", certNumber: "GRS2025-1",
  hasCertificate: false, hasPhoto: false, price: 18500, pricePerCarat: 5929.49, currency: "USD",
  status: "AVAILABLE", createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-01T00:00:00Z",
};

describe("StoneCard", () => {
  it("shows every detail a customer asks about, with the price up front", () => {
    render(<MemoryRouter><StoneCard stone={stone} onChange={() => {}} /></MemoryRouter>);
    expect(screen.getByText("BS-0001")).toBeInTheDocument();
    expect(screen.getByText("$18,500")).toBeInTheDocument();
    expect(screen.getByText("$5,929.49 per ct")).toBeInTheDocument();
    expect(screen.getByText("3.12 ct")).toBeInTheDocument();
    expect(screen.getByText("Eye clean")).toBeInTheDocument();
    expect(screen.getByText("Sri Lanka")).toBeInTheDocument();
    expect(screen.getByText(/Certified by GRS/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Available" })).toHaveAttribute("aria-pressed", "true");
  });

  it("says plainly when there is no certificate", () => {
    render(<MemoryRouter><StoneCard stone={{ ...stone, certified: false }} onChange={() => {}} /></MemoryRouter>);
    expect(screen.getByText("No certificate")).toBeInTheDocument();
  });
});
