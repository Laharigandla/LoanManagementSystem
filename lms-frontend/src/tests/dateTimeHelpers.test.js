import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";

describe("dateTimeHelpers", () => {
  describe("pickTimestamp", () => {
    test("returns the first available timestamp from default keys", () => {
      const record = {
        updatedAt: "2026-02-22T10:20:30.000Z",
        createdAt: "2026-02-21T10:20:30.000Z",
      };
      expect(pickTimestamp(record)).toBe("2026-02-21T10:20:30.000Z");
    });

    test("supports custom key order", () => {
      const record = {
        approvedAt: "2026-02-22T10:20:30.000Z",
        submittedAt: "2026-02-20T10:20:30.000Z",
      };
      expect(pickTimestamp(record, ["approvedAt", "submittedAt"])).toBe("2026-02-22T10:20:30.000Z");
    });

    test("returns null when no timestamp key exists", () => {
      expect(pickTimestamp({ foo: "bar" })).toBeNull();
      expect(pickTimestamp(null)).toBeNull();
    });
  });

  describe("formatDateTime", () => {
    test("returns fallback for empty values", () => {
      expect(formatDateTime("")).toBe("-");
      expect(formatDateTime(null)).toBe("-");
      expect(formatDateTime(undefined)).toBe("-");
    });

    test("returns original value for invalid date input", () => {
      expect(formatDateTime("not-a-date")).toBe("not-a-date");
    });

    test("formats valid date values", () => {
      const result = formatDateTime("2026-02-22T10:20:30.000Z");
      expect(typeof result).toBe("string");
      expect(result).not.toBe("-");
      expect(result.length).toBeGreaterThan(0);
    });
  });
});

