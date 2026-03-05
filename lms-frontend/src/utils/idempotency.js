export const createIdempotencyKey = (prefix = "req") => {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return `${prefix}-${crypto.randomUUID()}`;
  }

  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
};

export const withIdempotencyHeader = (prefix = "req") => ({
  "Idempotency-Key": createIdempotencyKey(prefix),
});
