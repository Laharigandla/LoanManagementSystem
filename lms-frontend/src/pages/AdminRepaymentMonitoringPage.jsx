import { useCallback, useEffect, useMemo, useState } from "react";
import {
  getFailedTransactions,
  getOverdues,
  getRepaymentOverview,
  markManualSettlement,
  retryFailedTransaction,
} from "../services/adminMonitoringApi";
import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";
import AdminLayout from "../components/AdminLayout";
import AdminListPagination from "../components/AdminListPagination";
import "../styles/adminRepaymentMonitoring.css";
import "../styles/adminPagination.css";

const TABS = [
  { key: "overview", label: "Overview" },
  { key: "overdues", label: "Overdues" },
  { key: "failed", label: "Failed Txns" },
];

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const getTableTimestamp = (record, keys) => formatDateTime(pickTimestamp(record, keys));

const AdminRepaymentMonitoringPage = () => {
  const [tab, setTab] = useState("overview");
  const [overview, setOverview] = useState([]);
  const [overdues, setOverdues] = useState([]);
  const [failedTxns, setFailedTxns] = useState([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [actionLoading, setActionLoading] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [settlementModal, setSettlementModal] = useState({ open: false, scheduleId: "", amount: "" });

  const kpis = useMemo(() => {
    const total = overview.length;
    const overdueCount = overview.reduce((sum, item) => sum + Number(item.overdueCount || 0), 0);
    const failedCount = overview.reduce((sum, item) => sum + Number(item.failedTransactionCount || 0), 0);
    const active = overview.filter((item) => item.status === "ACTIVE").length;
    return { total, overdueCount, failedCount, active };
  }, [overview]);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [overviewData, overduesData, failedData] = await Promise.all([
        getRepaymentOverview({ page: 0, size: 100, search }),
        getOverdues({ page: 0, size: 100 }),
        getFailedTransactions({ page: 0, size: 100 }),
      ]);
      setOverview(overviewData?.content || []);
      setOverdues(overduesData?.content || []);
      setFailedTxns(failedData?.content || []);
    } catch (err) {
      setError(err?.response?.data?.message || "Failed to load repayment monitoring data.");
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  useEffect(() => {
    setPage(1);
  }, [tab, search]);

  const activeRecords = useMemo(() => {
    if (tab === "overdues") return overdues;
    if (tab === "failed") return failedTxns;
    return overview;
  }, [failedTxns, overdues, overview, tab]);

  const totalPages = Math.max(1, Math.ceil(activeRecords.length / pageSize));
  useEffect(() => {
    if (page > totalPages) setPage(totalPages);
  }, [page, totalPages]);

  const paginatedRecords = useMemo(() => {
    const start = (page - 1) * pageSize;
    return activeRecords.slice(start, start + pageSize);
  }, [activeRecords, page, pageSize]);

  const doRetry = async (transactionId) => {
    setActionLoading(transactionId);
    setMessage("");
    setError("");
    try {
      await retryFailedTransaction(transactionId);
      setMessage("Retry initiated.");
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || "Retry failed.");
    } finally {
      setActionLoading("");
    }
  };

  const doManualSettlement = async () => {
    const amount = Number(settlementModal.amount);
    if (!settlementModal.scheduleId || !amount) return;

    setActionLoading(settlementModal.scheduleId);
    setMessage("");
    setError("");
    try {
      await markManualSettlement(settlementModal.scheduleId, {
        amount,
        mode: "NEFT",
        remarks: "Manual settlement from admin console",
      });
      setSettlementModal({ open: false, scheduleId: "", amount: "" });
      setMessage("Manual settlement completed.");
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || "Manual settlement failed.");
    } finally {
      setActionLoading("");
    }
  };

  return (
    <AdminLayout
      title="Operations Control Center"
      subtitle="Repayment health monitoring and exception handling"
    >
    <section className="armv2-page">
      <div className="armv2-shell">
        <header className="armv2-header">
          <div>
            <h1>Repayment Monitoring</h1>
            <p>Track overdues, failed transactions, and corrective actions.</p>
          </div>
          <button onClick={loadAll} disabled={loading}>Refresh</button>
        </header>

        <div className="armv2-kpis">
          <article className="armv2-kpi"><span>Total Loans</span><strong>{kpis.total}</strong></article>
          <article className="armv2-kpi"><span>Active Loans</span><strong>{kpis.active}</strong></article>
          <article className="armv2-kpi"><span>Overdues</span><strong>{kpis.overdueCount}</strong></article>
          <article className="armv2-kpi"><span>Failed Payments</span><strong>{kpis.failedCount}</strong></article>
        </div>

        <div className="armv2-toolbar">
          <input
            type="text"
            placeholder="Search loan or customer name"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <button onClick={loadAll}>Apply</button>
        </div>

        <div className="armv2-tabs">
          {TABS.map((item) => (
            <button key={item.key} className={tab === item.key ? "active" : ""} onClick={() => setTab(item.key)}>
              {item.label}
            </button>
          ))}
        </div>

        {message ? <p className="armv2-banner success">{message}</p> : null}
        {error ? <p className="armv2-banner error">{error}</p> : null}
        {loading ? <p className="armv2-banner">Loading monitoring data...</p> : null}

        {!loading && tab === "overview" ? (
          <div className="armv2-table-wrap">
            <table className="armv2-table">
              <thead>
                <tr>
                  <th>Loan</th>
                  <th>Customer Name</th>
                  <th>Status</th>
                  <th>Outstanding</th>
                  <th>Overdues</th>
                  <th>Failed Txns</th>
                  <th>Timestamp</th>
                </tr>
              </thead>
              <tbody>
                {paginatedRecords.map((item) => (
                  <tr key={item.loanId}>
                    <td className="mono">{item.loanId}</td>
                    <td>{item.customerName || "-"}</td>
                    <td><span className={`armv2-status ${String(item.status).toLowerCase()}`}>{item.status}</span></td>
                    <td>Rs {formatInr(item.outstandingPrincipal)}</td>
                    <td>{item.overdueCount}</td>
                    <td>{item.failedTransactionCount}</td>
                    <td>{getTableTimestamp(item, ["updatedAt", "createdAt"])}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}

        {!loading && tab === "overdues" ? (
          <div className="armv2-table-wrap">
            <table className="armv2-table">
              <thead>
                <tr>
                  <th>Schedule</th>
                  <th>Loan</th>
                  <th>EMI #</th>
                  <th>Due Date</th>
                  <th>Total Due</th>
                  <th>Timestamp</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {paginatedRecords.map((item) => (
                  <tr key={item.scheduleId}>
                    <td className="mono">{item.scheduleId}</td>
                    <td className="mono">{item.loanId}</td>
                    <td>{item.emiNumber}</td>
                    <td>{item.dueDate}</td>
                    <td>Rs {formatInr(item.totalDue || item.emiAmount)}</td>
                    <td>{getTableTimestamp(item, ["updatedAt", "createdAt", "paidDate", "dueDate"])}</td>
                    <td>
                      <button
                        className="armv2-action"
                        onClick={() => setSettlementModal({ open: true, scheduleId: item.scheduleId, amount: String(item.totalDue || item.emiAmount || "") })}
                        disabled={actionLoading === item.scheduleId}
                      >
                        Manual Settle
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}

        {!loading && tab === "failed" ? (
          <div className="armv2-table-wrap">
            <table className="armv2-table">
              <thead>
                <tr>
                  <th>Transaction</th>
                  <th>Loan</th>
                  <th>Schedule</th>
                  <th>Status</th>
                  <th>Amount</th>
                  <th>Reason</th>
                  <th>Timestamp</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {paginatedRecords.map((item) => (
                  <tr key={item.transactionId}>
                    <td className="mono">{item.transactionId}</td>
                    <td className="mono">{item.loanId}</td>
                    <td className="mono">{item.scheduleId}</td>
                    <td><span className={`armv2-status ${String(item.status).toLowerCase()}`}>{item.status}</span></td>
                    <td>Rs {formatInr(item.amount)}</td>
                    <td>{item.failureReason || "-"}</td>
                    <td>{getTableTimestamp(item, ["transactionDate", "updatedAt", "createdAt"])}</td>
                    <td>
                      <div className="armv2-actions">
                        <button
                          className="armv2-action"
                          onClick={() => doRetry(item.transactionId)}
                          disabled={actionLoading === item.transactionId}
                        >
                          Retry
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}

        {!loading && activeRecords.length > 0 ? (
          <AdminListPagination
            totalItems={activeRecords.length}
            page={page}
            pageSize={pageSize}
            onPageChange={setPage}
            onPageSizeChange={(next) => {
              setPageSize(next);
              setPage(1);
            }}
          />
        ) : null}
      </div>

      {settlementModal.open ? (
        <div
          className="armv2-modal-backdrop"
          onClick={() => setSettlementModal({ open: false, scheduleId: "", amount: "" })}
        >
          <div className="armv2-modal" onClick={(event) => event.stopPropagation()}>
            <h2>Manual Settlement</h2>
            <p>Settle schedule <span className="mono">{settlementModal.scheduleId}</span>.</p>
            <label>
              Amount
              <input
                type="number"
                value={settlementModal.amount}
                onChange={(event) => setSettlementModal((prev) => ({ ...prev, amount: event.target.value }))}
              />
            </label>
            <div className="armv2-modal-actions">
              <button onClick={() => setSettlementModal({ open: false, scheduleId: "", amount: "" })}>Cancel</button>
              <button className="confirm" onClick={doManualSettlement}>Confirm</button>
            </div>
          </div>
        </div>
      ) : null}

    </section>
    </AdminLayout>
  );
};

export default AdminRepaymentMonitoringPage;
