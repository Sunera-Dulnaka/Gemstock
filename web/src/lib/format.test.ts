import { carats, cleanDecimal, money, monthLabel } from "./format";

describe("money", () => {
  it("shows dollars with a symbol and drops whole cents", () => {
    expect(money(18500, "USD")).toBe("$18,500");
    expect(money(1384.62, "USD")).toBe("$1,384.62");
  });
  it("shows other currencies by code so there is no confusion", () => {
    expect(money(1250000, "LKR")).toMatch(/^LKR\s1,250,000$/);
  });
  it("is empty for missing values", () => {
    expect(money(undefined, "USD")).toBe("");
  });
});

describe("carats", () => {
  it("keeps up to three decimals", () => {
    expect(carats(3.125)).toBe("3.125 ct");
    expect(carats(2)).toBe("2 ct");
  });
});

describe("cleanDecimal", () => {
  it("reads a comma as a decimal point for weights", () => {
    expect(cleanDecimal("3,25", true)).toBe("3.25");
  });
  it("reads a comma as a thousands separator for prices", () => {
    expect(cleanDecimal("12,500")).toBe("12500");
    expect(cleanDecimal(" 4 500 ")).toBe("4500");
  });
  it("rejects text", () => {
    expect(cleanDecimal("abc")).toBe("");
    expect(cleanDecimal("1.2.3")).toBe("");
    expect(cleanDecimal("")).toBe("");
  });
  it("accepts a trailing dot", () => {
    expect(cleanDecimal("5.")).toBe("5");
  });
});

describe("monthLabel", () => {
  it("names the month", () => {
    expect(monthLabel("2026-03")).toBe("Mar");
  });
});
