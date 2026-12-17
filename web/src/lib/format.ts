import type { Clarity, StoneStatus } from "../api/types";

/** "$18,500" or "LKR 1,250,000". Whole amounts drop the cents. */
export function money(amount: number | null | undefined, currency: string): string {
  if (amount === null || amount === undefined || Number.isNaN(amount)) return "";
  const whole = Number.isInteger(amount);
  try {
    return new Intl.NumberFormat("en-US", {
      style: "currency",
      currency,
      currencyDisplay: currency === "USD" ? "symbol" : "code",
      minimumFractionDigits: whole ? 0 : 2,
      maximumFractionDigits: 2,
    }).format(amount);
  } catch {
    return `${currency} ${amount.toLocaleString("en-US")}`;
  }
}

/** "3.12 ct". Keeps up to three decimals, as gem scales report. */
export function carats(weight: number | null | undefined): string {
  if (weight === null || weight === undefined) return "";
  return `${Number(weight).toLocaleString("en-US", { maximumFractionDigits: 3 })} ct`;
}

export const clarityLabel: Record<Clarity, string> = {
  LOUPE_CLEAN: "Loupe clean",
  EYE_CLEAN: "Eye clean",
  INCLUDED: "Not clean",
};

export const statusLabel: Record<StoneStatus, string> = {
  AVAILABLE: "Available",
  PENDING: "Pending",
  SOLD: "Sold",
};

export function shortDate(iso: string | undefined): string {
  if (!iso) return "";
  return new Date(iso).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
}

export function monthLabel(yearMonth: string): string {
  const [y, m] = yearMonth.split("-").map(Number);
  return new Date(y ?? 2000, (m ?? 1) - 1, 1).toLocaleDateString("en-GB", { month: "short" });
}

/**
 * Cleans a typed number. For weights a comma is a decimal point ("3,25" -> "3.25");
 * for prices it is a thousands separator ("1,250" -> "1250"). Returns "" if not a number.
 */
export function cleanDecimal(input: string, commaIsDecimal = false): string {
  let text = input.trim().replace(/\s/g, "");
  text = commaIsDecimal ? text.replace(/,/g, ".") : text.replace(/,/g, "");
  text = text.replace(/\.$/, "");
  return /^(\d+(\.\d+)?|\.\d+)$/.test(text) ? text : "";
}
