const DEFAULT_TIMESTAMP_KEYS = [
  "createdAt",
  "updatedAt",
  "createdDate",
  "updatedDate",
  "processedAt",
  "processedDate",
  "approvedAt",
  "approvedDate",
  "reviewedAt",
  "reviewedDate",
  "submittedAt",
  "submittedDate",
  "disbursedAt",
  "disbursementDate",
  "appliedDate",
  "paidDate",
  "requestedDate",
  "transactionTime",
  "transactionDate",
  "verifiedAt",
  "timestamp",
  "dateTime",
  "date",
];

export const pickTimestamp = (record, keys = DEFAULT_TIMESTAMP_KEYS) => {
  for (const key of keys) {
    const value = record?.[key];
    if (value) return value;
  }
  return null;
};

export const formatDateTime = (value) => {
  if (!value) return "-";
  if (typeof value === "string" && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [year, month, day] = value.split("-").map(Number);
    const localDate = new Date(year, month - 1, day);
    return new Intl.DateTimeFormat(undefined, {
      dateStyle: "medium",
    }).format(localDate);
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
};
