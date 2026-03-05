const asSearchableText = (value) => {
  if (value == null) return "";
  if (Array.isArray(value)) return value.map(asSearchableText).join(" ");
  if (typeof value === "object") return Object.values(value).map(asSearchableText).join(" ");
  return String(value);
};

const normalize = (value) => String(value || "").toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();

export const recordMatchesQuery = (record, query, fields) => {
  const needle = normalize(query);
  if (!needle) return true;
  const haystack = fields.map((field) => normalize(asSearchableText(record?.[field]))).join(" ");
  return haystack.includes(needle);
};
