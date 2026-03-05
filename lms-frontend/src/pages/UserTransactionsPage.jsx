import { useEffect, useMemo, useState } from "react";
import { Calendar, Receipt, Search } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { getAllTransactions, retryTransaction } from "../services/transactionApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import { formatDateTime } from "../utils/dateTimeHelpers";
import "../styles/userTransactionsPage.css";

const STATUS_FILTERS = ["ALL", "SUCCESS", "FAILED", "PENDING", "INITIATED", "RETRY_PENDING", "REVERSED"];
const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");

const UserTransactionsPage = () => {
  const { user } = useAuth();
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retrying, setRetrying] = useState("");
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [totalItems, setTotalItems] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const isAdmin = user?.role === "ADMIN";

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return transactions.filter((txn) => {
      const normalized = String(txn.status || "").toUpperCase();
      const statusMatch = statusFilter === "ALL" || normalized === statusFilter;
      if (!statusMatch) return false;
      if (!needle) return true;
      return (
        String(txn.transactionId || "").toLowerCase().includes(needle) ||
        String(txn.loanId || "").toLowerCase().includes(needle) ||
        String(txn.mode || "").toLowerCase().includes(needle) ||
        String(txn.customerName || "").toLowerCase().includes(needle)
      );
    });
  }, [query, transactions, statusFilter]);

  const stats = useMemo(() => {
    return {
      total: totalItems,
      success: transactions.filter((item) => item.status === "SUCCESS").length,
      failed: transactions.filter((item) => item.status === "FAILED").length,
      volume: transactions.reduce((sum, item) => sum + Number(item.amount || 0), 0),
    };
  }, [transactions, totalItems]);

  useEffect(() => {
    const loadTransactions = async () => {
      setLoading(true);
      setError("");
      try {
        const response = await getAllTransactions(page - 1, pageSize, "transactionDate,desc");
        const payload = extractApiData(response);
        const pageRows = extractList(payload);
        setTransactions(pageRows);
        setTotalItems(Number(payload?.totalElements || payload?.pagination?.totalElements || pageRows.length || 0));
        setTotalPages(Math.max(1, Number(payload?.totalPages || payload?.pagination?.totalPages || 1)));
      } catch (err) {
        setError(extractErrorMessage(err, "Failed to load transactions."));
        setTransactions([]);
        setTotalItems(0);
        setTotalPages(1);
      } finally {
        setLoading(false);
      }
    };

    if (user?.customerId || isAdmin) loadTransactions();
  }, [isAdmin, page, pageSize, user?.customerId]);

  const handleRetry = async (transactionId) => {
    try {
      setRetrying(transactionId);
      await retryTransaction(transactionId);
      setTransactions((prev) =>
        prev.map((item) =>
          item.transactionId === transactionId ? { ...item, status: "RETRY_PENDING", remarks: "Retry initiated" } : item
        )
      );
    } finally {
      setRetrying("");
    }
  };

  const getStatusClass = (status) => String(status || "").toLowerCase();

  return (
    <section className="txv2-page">
      <div className="txv2-shell">
        <header className="txv2-header">
          <div>
            <h1>{isAdmin ? "All Transactions" : "My Transactions"}</h1>
            <p>Track payment history, retries, and transaction outcomes.</p>
          </div>
        </header>

        <div className="txv2-stats">
          <article className="txv2-stat"><span>Total</span><strong>{stats.total}</strong></article>
          <article className="txv2-stat"><span>Success</span><strong>{stats.success}</strong></article>
          <article className="txv2-stat"><span>Failed</span><strong>{stats.failed}</strong></article>
          <article className="txv2-stat"><span>Volume</span><strong>Rs {formatInr(stats.volume)}</strong></article>
        </div>

        <div className="txv2-toolbar">
          <label className="txv2-search">
            <Search size={16} />
            <input
              type="text"
              placeholder="Search by transaction, loan or mode"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </label>
          <div className="txv2-filters">
            {STATUS_FILTERS.map((status) => (
              <button
                key={status}
                className={statusFilter === status ? "active" : ""}
                onClick={() => setStatusFilter(status)}
              >
                {status}
              </button>
            ))}
          </div>
          <div className="txv2-page-size">
            <label htmlFor="tx-page-size">Rows</label>
            <select
              id="tx-page-size"
              value={pageSize}
              onChange={(event) => {
                setPage(1);
                setPageSize(Number(event.target.value));
              }}
            >
              <option value={10}>10</option>
              <option value={20}>20</option>
              <option value={50}>50</option>
            </select>
          </div>
        </div>

        {loading ? <p className="txv2-banner">Loading transactions...</p> : null}
        {!loading && error ? <p className="txv2-banner error">{error}</p> : null}
        {!loading && !error && filtered.length === 0 ? <p className="txv2-banner">No transactions found.</p> : null}

        {!loading && !error && filtered.length > 0 ? (
          <>
            <div className="txv2-table-wrap">
              <table className="txv2-table">
                <thead>
                  <tr>
                    <th>Transaction</th>
                    <th>Loan</th>
                    <th>Customer Name</th>
                    <th>Date</th>
                    <th>Mode</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((txn) => (
                    <tr key={txn.transactionId}>
                      <td className="mono">{txn.transactionId}</td>
                      <td className="mono">{txn.loanId || "-"}</td>
                      <td>{txn.customerName || "-"}</td>
                      <td>{formatDateTime(txn.transactionDate)}</td>
                      <td>{txn.mode || "-"}</td>
                      <td>Rs {formatInr(txn.amount)}</td>
                      <td><span className={`txv2-status ${getStatusClass(txn.status)}`}>{txn.status}</span></td>
                      <td>
                        {txn.status === "FAILED" ? (
                          <button
                            className="txv2-retry"
                            disabled={retrying === txn.transactionId}
                            onClick={() => handleRetry(txn.transactionId)}
                          >
                            {retrying === txn.transactionId ? "Retrying..." : "Retry"}
                          </button>
                        ) : (
                          <span className="txv2-muted">-</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="txv2-cards">
              {filtered.map((txn) => (
                <article key={txn.transactionId} className="txv2-card">
                  <div className="txv2-card-head">
                    <p className="mono">{txn.transactionId}</p>
                    <span className={`txv2-status ${getStatusClass(txn.status)}`}>{txn.status}</span>
                  </div>
                  <div className="txv2-row"><span><Receipt size={14} /> Loan</span><strong className="mono">{txn.loanId || "-"}</strong></div>
                  <div className="txv2-row"><span>Customer</span><strong>{txn.customerName || "-"}</strong></div>
                  <div className="txv2-row"><span><Calendar size={14} /> Date</span><strong>{formatDateTime(txn.transactionDate)}</strong></div>
                  <div className="txv2-row"><span>Mode</span><strong>{txn.mode || "-"}</strong></div>
                  <div className="txv2-row"><span>Amount</span><strong>Rs {formatInr(txn.amount)}</strong></div>
                  {txn.failureReason ? <p className="txv2-reason">Reason: {txn.failureReason}</p> : null}
                  {txn.status === "FAILED" ? (
                    <button
                      className="txv2-retry"
                      disabled={retrying === txn.transactionId}
                      onClick={() => handleRetry(txn.transactionId)}
                    >
                      {retrying === txn.transactionId ? "Retrying..." : "Retry Payment"}
                    </button>
                  ) : null}
                </article>
              ))}
            </div>
          </>
        ) : null}

        <footer className="txv2-pagination">
          <button type="button" onClick={() => setPage(1)} disabled={page <= 1 || loading}>First</button>
          <button type="button" onClick={() => setPage((prev) => Math.max(prev - 1, 1))} disabled={page <= 1 || loading}>Prev</button>
          <span>Page {page} / {totalPages}</span>
          <button type="button" onClick={() => setPage((prev) => Math.min(prev + 1, totalPages))} disabled={page >= totalPages || loading}>Next</button>
          <button type="button" onClick={() => setPage(totalPages)} disabled={page >= totalPages || loading}>Last</button>
        </footer>
      </div>
    </section>
  );
};

export default UserTransactionsPage;
