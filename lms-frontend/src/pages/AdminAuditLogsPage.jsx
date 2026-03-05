import { useCallback, useEffect, useMemo, useState } from "react";
import { RefreshCw, Search, X } from "lucide-react";
import AdminLayout from "../components/AdminLayout";
import { getAuditLogs } from "../services/auditApi";
import { formatDateTime } from "../utils/dateTimeHelpers";
import { extractErrorMessage } from "../utils/apiHelpers";
import "../styles/adminAuditLogs.css";

const ROLE_OPTIONS = ["", "ADMIN", "CUSTOMER", "SYSTEM"];
const ENTITY_OPTIONS = ["", "CUSTOMER", "KYC", "APPLICATION", "LOAN", "DISBURSEMENT", "TRANSACTION", "DOCUMENT"];
const ACTION_OPTIONS = [
  "",
  "LOGIN",
  "LOGOUT",
  "LOGOUT_ALL_DEVICES",
  "TOKEN_REFRESH",
  "CREATED",
  "UPDATED",
  "DELETED",
  "DB_CREATED",
  "DB_UPDATED",
  "DB_DELETED",
  "SCHEDULE_GENERATED",
  "REPAYMENT_RECEIVED",
  "FILE_UPLOADED",
  "FILE_DELETED",
  "FILE_DOWNLOADED",
  "KYC_VERIFIED",
  "KYC_REJECTED",
  "KYC_PENDING",
  "LOAN_CREATED",
  "LOAN_APPROVED",
  "LOAN_REJECTED",
  "LOAN_DISBURSED",
  "LOAN_CLOSED",
  "DISBURSEMENT_CREATED",
  "DISBURSEMENT_APPROVED",
  "DISBURSEMENT_REJECTED",
  "PAYMENT_INITIATED",
  "PAYMENT_SUCCESS",
  "PAYMENT_FAILED",
];
const PAGE_SIZE_OPTIONS = [10, 20, 50, 100];

const initialFilters = {
  from: "",
  to: "",
  performedBy: "",
  performedByRole: "",
  customerName: "",
  entityType: "",
  action: "",
};

const toIsoUtc = (value, endOfDay = false) => {
  if (!value) return "";
  const normalized = value.includes("T") ? value : `${value}${endOfDay ? "T23:59" : "T00:00"}`;
  const dt = new Date(normalized);
  if (Number.isNaN(dt.getTime())) return "";
  return dt.toISOString();
};

const safeParse = (value) => {
  if (value == null || value === "") return null;
  if (typeof value === "object") return value;
  try {
    return JSON.parse(value);
  } catch {
    return value;
  }
};

const mapToList = (mapObj = {}, limit = 4) =>
  Object.entries(mapObj)
    .sort((a, b) => Number(b[1] || 0) - Number(a[1] || 0))
    .slice(0, limit);

const StatCard = ({ title, entries }) => (
  <article className="aal-card">
    <h3>{title}</h3>
    {entries.length ? (
      <ul>
        {entries.map(([key, count]) => (
          <li key={key}>
            <span>{key}</span>
            <strong>{count}</strong>
          </li>
        ))}
      </ul>
    ) : (
      <p>No data</p>
    )}
  </article>
);

const JsonBlock = ({ label, value }) => (
  <div className="aal-json-block">
    <h4>{label}</h4>
    <pre>{value == null ? "-" : typeof value === "string" ? value : JSON.stringify(value, null, 2)}</pre>
  </div>
);

const AdminAuditLogsPage = () => {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [filters, setFilters] = useState(initialFilters);
  const [page, setPage] = useState(0);
  const [pageInput, setPageInput] = useState("1");
  const [size, setSize] = useState(20);
  const [sort, setSort] = useState("timestamp,desc");
  const [pagination, setPagination] = useState({ totalElements: 0, totalPages: 0, pageNumber: 0, pageSize: 20 });
  const [summary, setSummary] = useState({ countByRole: {}, countByActor: {}, countByApi: {}, countByAction: {} });
  const [selectedLog, setSelectedLog] = useState(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setPage(0);
      setSearch(searchInput.trim());
    }, 350);
    return () => clearTimeout(timer);
  }, [searchInput]);

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = { page, size, sort };
      if (search) params.search = search;

      Object.entries(filters).forEach(([key, value]) => {
        if (!value) return;
        if (key === "from") {
          const iso = toIsoUtc(value, false);
          if (iso) params.from = iso;
          return;
        }
        if (key === "to") {
          const iso = toIsoUtc(value, true);
          if (iso) params.to = iso;
          return;
        }
        params[key] = value;
      });

      const data = await getAuditLogs(params);
      const logsPage = data?.logs || {};
      setRows(Array.isArray(logsPage.content) ? logsPage.content : []);
      setPagination({
        totalElements: Number(logsPage.totalElements || 0),
        totalPages: Number(logsPage.totalPages || 0),
        pageNumber: Number(logsPage.pageNumber || 0),
        pageSize: Number(logsPage.pageSize || size),
      });
      setSummary({
        countByRole: data?.countByRole || {},
        countByActor: data?.countByActor || {},
        countByApi: data?.countByApi || {},
        countByAction: data?.countByAction || {},
      });
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to load audit logs."));
      setRows([]);
      setPagination((prev) => ({ ...prev, totalElements: 0, totalPages: 0 }));
    } finally {
      setLoading(false);
    }
  }, [page, size, sort, search, filters]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  useEffect(() => {
    setPageInput(String(page + 1));
  }, [page]);

  const topRole = useMemo(() => {
    const filtered = Object.fromEntries(
      Object.entries(summary.countByRole || {}).filter(([role]) => String(role).toUpperCase() !== "MANAGER")
    );
    return mapToList(filtered);
  }, [summary.countByRole]);
  const topActor = useMemo(() => mapToList(summary.countByActor), [summary.countByActor]);
  const topAction = useMemo(() => mapToList(summary.countByAction), [summary.countByAction]);
  const actionOptions = useMemo(() => {
    const dynamicActions = Object.keys(summary.countByAction || {});
    return [...new Set([...ACTION_OPTIONS, ...dynamicActions])]
      .filter((action) => !String(action).toUpperCase().includes("API"))
      .sort((a, b) => {
      if (!a) return -1;
      if (!b) return 1;
      return a.localeCompare(b);
    });
  }, [summary.countByAction]);

  const clearFilters = () => {
    setSearchInput("");
    setSearch("");
    setPage(0);
    setFilters(initialFilters);
  };

  const toggleTimeSort = () => {
    setPage(0);
    setSort((prev) => (prev === "timestamp,desc" ? "timestamp,asc" : "timestamp,desc"));
  };

  const setFilter = (key, value) => {
    setPage(0);
    setFilters((prev) => ({ ...prev, [key]: value }));
  };

  const totalPages = Math.max(pagination.totalPages || 0, 1);

  const handlePageSubmit = (event) => {
    event.preventDefault();
    const raw = String(pageInput || "").trim();
    const beforeSlash = raw.includes("/") ? raw.split("/")[0] : raw;
    const numeric = beforeSlash.replace(/[^\d]/g, "");
    if (!numeric) {
      setPageInput(String(page + 1));
      return;
    }
    const requested = Number(numeric);
    const clamped = Math.min(Math.max(requested, 1), totalPages);
    setPage(clamped - 1);
    setPageInput(String(clamped));
  };

  return (
    <AdminLayout title="Operations Control Center" subtitle="Audit logs for user activity, API access, and entity changes">
      <section className="aal-page">
        <header className="aal-header">
          <div>
            <h1>Audit Logs</h1>
            <p>Track actions by ADMIN, CUSTOMER, and SYSTEM with server-side filters and timeline sorting.</p>
          </div>
          <button type="button" onClick={loadLogs} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </header>

        <section className="aal-search-top">
          <div className="aal-search">
            <Search size={16} />
            <input type="text" placeholder="Search actor, action, entity ID" value={searchInput} onChange={(event) => setSearchInput(event.target.value)} />
          </div>
        </section>

        <details className="aal-panel aal-panel-dropdown" open>
          <summary>Filters</summary>
          <section className="aal-filters">
            <div className="aal-filter-grid">
              <label>
                User role
                <select value={filters.performedByRole} onChange={(e) => setFilter("performedByRole", e.target.value)}>
                  {ROLE_OPTIONS.map((opt) => (
                    <option key={opt || "all"} value={opt}>{opt || "All"}</option>
                  ))}
                </select>
              </label>
              <label>
                Entity type
                <select value={filters.entityType} onChange={(e) => setFilter("entityType", e.target.value)}>
                  {ENTITY_OPTIONS.map((opt) => (
                    <option key={opt || "all"} value={opt}>{opt || "All"}</option>
                  ))}
                </select>
              </label>
              <label>
                Action
                <select value={filters.action} onChange={(e) => setFilter("action", e.target.value)}>
                  {actionOptions.map((opt) => (
                    <option key={opt || "all"} value={opt}>{opt || "All"}</option>
                  ))}
                </select>
              </label>
              <label>
                Customer name
                <input value={filters.customerName} onChange={(e) => setFilter("customerName", e.target.value)} placeholder="search customer name" />
              </label>
              <label>
                Performed by
                <input value={filters.performedBy} onChange={(e) => setFilter("performedBy", e.target.value)} placeholder="username / actor id" />
              </label>
              <label>
                From (UTC)
                <input type="date" value={filters.from} onChange={(e) => setFilter("from", e.target.value)} />
              </label>
              <label>
                To (UTC)
                <input type="date" value={filters.to} onChange={(e) => setFilter("to", e.target.value)} />
              </label>
            </div>

            <div className="aal-filter-actions">
              <button type="button" className="secondary" onClick={clearFilters}>
                <X size={14} /> Clear
              </button>
            </div>
          </section>
        </details>

        {error ? <p className="aal-banner error">{error}</p> : null}
        {loading ? <p className="aal-banner">Loading audit logs...</p> : null}
        {!loading && !rows.length ? <div className="aal-empty">No audit logs found for selected filters.</div> : null}

        {!loading && rows.length ? (
          <>
            <div className="aal-table-wrap">
              <table className="aal-table">
                <thead>
                  <tr>
                    <th>
                      <button type="button" className="aal-sort" onClick={toggleTimeSort}>
                        timestamp {sort === "timestamp,desc" ? "v" : "^"}
                      </button>
                    </th>
                    <th>performedBy</th>
                    <th>performedByRole</th>
                    <th>entityType</th>
                    <th>entityId</th>
                    <th>action</th>
                    <th>actionDescription</th>
                    <th>ipAddress</th>
                    <th>requestId</th>
                    <th>sessionId</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map((row, index) => (
                    <tr key={row.id || row.auditId || `${row.requestId || "log"}-${index}`} onClick={() => setSelectedLog(row)}>
                      <td>{formatDateTime(row.timestamp)}</td>
                      <td>{row.performedBy || "-"}</td>
                      <td>{row.performedByRole || "-"}</td>
                      <td>{row.entityType || "-"}</td>
                      <td className="mono">{row.entityId || "-"}</td>
                      <td>{row.action || "-"}</td>
                      <td title={row.actionDescription || "-"}>{row.actionDescription || "-"}</td>
                      <td className="mono">{row.ipAddress || "-"}</td>
                      <td className="mono">{row.requestId || "-"}</td>
                      <td className="mono">{row.sessionId || "-"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <footer className="aal-pagination">
              <div>
                <span>Total: {pagination.totalElements}</span>
              </div>
              <div className="aal-pagination-controls">
                <label>
                  Size
                  <select
                    value={size}
                    onChange={(e) => {
                      setPage(0);
                      setSize(Number(e.target.value));
                    }}
                  >
                    {PAGE_SIZE_OPTIONS.map((opt) => (
                      <option key={opt} value={opt}>{opt}</option>
                    ))}
                  </select>
                </label>
                <button type="button" onClick={() => setPage(0)} disabled={page <= 0}>
                  First
                </button>
                <button type="button" onClick={() => setPage((prev) => Math.max(prev - 1, 0))} disabled={page <= 0}>
                  Prev
                </button>
                <form className="aal-page-jump" onSubmit={handlePageSubmit}>
                  <input
                    type="text"
                    inputMode="numeric"
                    aria-label="Go to page"
                    value={pageInput}
                    onChange={(e) => setPageInput(e.target.value)}
                    onBlur={handlePageSubmit}
                  />
                  <span>/ {totalPages}</span>
                </form>
                <button type="button" onClick={() => setPage((prev) => Math.min(prev + 1, totalPages - 1))} disabled={page >= totalPages - 1}>
                  Next
                </button>
                <button type="button" onClick={() => setPage(totalPages - 1)} disabled={page >= totalPages - 1}>
                  Last
                </button>
              </div>
            </footer>
          </>
        ) : null}

        <details className="aal-panel aal-panel-dropdown">
          <summary>Insights</summary>
          <div className="aal-stats">
            <StatCard title="By Role" entries={topRole} />
            <StatCard title="By Actor" entries={topActor} />
            <StatCard title="By Action" entries={topAction} />
          </div>
        </details>

      </section>

      {selectedLog ? (
        <div className="aal-modal-backdrop" onClick={() => setSelectedLog(null)}>
          <div className="aal-modal" onClick={(event) => event.stopPropagation()}>
            <div className="aal-modal-head">
              <h2>Audit Log Details</h2>
              <button type="button" onClick={() => setSelectedLog(null)}>Close</button>
            </div>
            <div className="aal-modal-grid">
              <div><span>timestamp</span><strong>{formatDateTime(selectedLog.timestamp)}</strong></div>
              <div><span>performedBy</span><strong>{selectedLog.performedBy || "-"}</strong></div>
              <div><span>performedByRole</span><strong>{selectedLog.performedByRole || "-"}</strong></div>
              <div><span>action</span><strong>{selectedLog.action || "-"}</strong></div>
              <div><span>entityType</span><strong>{selectedLog.entityType || "-"}</strong></div>
              <div><span>entityId</span><strong>{selectedLog.entityId || "-"}</strong></div>
              <div><span>apiPath</span><strong>{selectedLog.apiPath || "-"}</strong></div>
              <div><span>remarks</span><strong>{selectedLog.remarks || "-"}</strong></div>
            </div>
            <JsonBlock label="fieldChanges" value={safeParse(selectedLog.fieldChanges)} />
            <JsonBlock label="previousState" value={safeParse(selectedLog.previousState)} />
            <JsonBlock label="newState" value={safeParse(selectedLog.newState)} />
          </div>
        </div>
      ) : null}
    </AdminLayout>
  );
};

export default AdminAuditLogsPage;
