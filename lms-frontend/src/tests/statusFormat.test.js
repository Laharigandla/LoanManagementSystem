import { formatStatusLabel } from "../utils/statusFormat";

describe("formatStatusLabel", () => {
  test("formats underscore and hyphen statuses", () => {
    expect(formatStatusLabel("loan_created")).toBe("Loan Created");
    expect(formatStatusLabel("UNDER-REVIEW")).toBe("Under Review");
  });

  test("handles mixed spacing/case robustly", () => {
    expect(formatStatusLabel("  loaN__Sanctioned ")).toBe("Loan Sanctioned");
    expect(formatStatusLabel("KYC_APPROVED")).toBe("Kyc Approved");
  });

  test("returns fallback for empty values", () => {
    expect(formatStatusLabel("")).toBe("-");
    expect(formatStatusLabel(null)).toBe("-");
  });
});
