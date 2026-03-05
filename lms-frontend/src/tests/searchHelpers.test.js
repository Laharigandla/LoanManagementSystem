import { recordMatchesQuery } from "../utils/searchHelpers";

describe("recordMatchesQuery", () => {
  const record = {
    loanId: "LOAN-123",
    customerName: "Ananya Rao",
    status: "LOAN_SANCTIONED",
    amount: 750000,
    branch: "Mumbai Central",
  };

  test("matches across multiple visible fields", () => {
    expect(recordMatchesQuery(record, "ananya", ["customerName", "loanId"])).toBe(true);
    expect(recordMatchesQuery(record, "750000", ["amount", "status"])).toBe(true);
    expect(recordMatchesQuery(record, "mumbai", ["branch"])).toBe(true);
  });

  test("is case-insensitive and returns false for non-match", () => {
    expect(recordMatchesQuery(record, "loan-sanctioned", ["status"])).toBe(true);
    expect(recordMatchesQuery(record, "delhi", ["branch", "customerName"])).toBe(false);
  });

  test("handles nested objects and arrays in searchable fields", () => {
    const nestedRecord = {
      ...record,
      tags: ["high-value", "priority"],
      meta: { source: "mobile_app", mode: "NEFT" },
    };

    expect(recordMatchesQuery(nestedRecord, "priority", ["tags"])).toBe(true);
    expect(recordMatchesQuery(nestedRecord, "mobile app", ["meta"])).toBe(true);
    expect(recordMatchesQuery(nestedRecord, "rtgs", ["meta"])).toBe(false);
  });
});
