import { useEffect, useMemo, useState } from "react";
import { Calendar, CreditCard, IndianRupee, Search } from "lucide-react";
import { getAllLoans } from "../services/api";
import { extractApiData, extractList } from "../utils/apiHelpers";
import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";
import AdminLayout from "../components/AdminLayout";
import AdminListPagination from "../components/AdminListPagination";
import "../styles/viewRequests.css";
import "../styles/adminPagination.css";

const formatDate = (value) => (value ? new Date(value).toLocaleDateString("en-IN") : "-");
const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const getLoanTimestamp = (loan) =>
  formatDateTime(pickTimestamp(loan, ["updatedAt", "createdAt", "disbursementDate", "startDate"]));

const ViewRequests = () => {
  const [loans, setLoans] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      setError("");
      try {
        const response = await getAllLoans();
        setLoans(extractList(extractApiData(response)));
      } catch {
        setError("Unable to load loans overview.");
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return loans.filter((loan) => {
      const normalizedStatus = String(loan.status || "").toUpperCase();
      const byStatus =
        statusFilter === "ALL" ||
        (statusFilter === "PENDING" && ["PENDING", "SANCTIONED"].includes(normalizedStatus)) ||
        normalizedStatus === statusFilter;
      if (!byStatus) return false;
      if (!needle) return true;
      return (
        String(loan.loanId || "").toLowerCase().includes(needle) ||
        String(loan.customerId || "").toLowerCase().includes(needle) ||
        String(loan.customerName || "").toLowerCase().includes(needle) ||
        String(loan.applicationId || "").toLowerCase().includes(needle)
      );
    });
  }, [loans, query, statusFilter]);

  useEffect(() => {
    setPage(1);
  }, [query, statusFilter]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / pageSize));
  useEffect(() => {
    if (page > totalPages) setPage(totalPages);
  }, [page, totalPages]);

  const paginatedLoans = useMemo(() => {
    const start = (page - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, page, pageSize]);

  const stats = useMemo(() => {
    return {
      total: loans.length,
      active: loans.filter((item) => item.status === "ACTIVE").length,
      sanctioned: loans.filter((item) => item.status === "SANCTIONED").length,
      closed: loans.filter((item) => item.status === "CLOSED").length,
      disbursedAmount: loans.reduce((sum, item) => sum + Number(item.approvedAmount || 0), 0),
    };
  }, [loans]);

  return (
    <AdminLayout
      title="Operations Control Center"
      subtitle="Portfolio monitoring and loan lifecycle visibility"
    >
    <section className="loanov-page">
      <div className="loanov-shell">
        <header className="loanov-header">
          <div>
            <h1>Loans Overview</h1>
            <p>Portfolio-level monitoring with searchable lifecycle and status tracking.</p>
          </div>
        </header>

        <div className="loanov-stats">
          <article className="loanov-stat">
            <span>Total Loans</span>
            <strong>{stats.total}</strong>
          </article>
          <article className="loanov-stat">
            <span>Active</span>
            <strong>{stats.active}</strong>
          </article>
          <article className="loanov-stat">
            <span>Sanctioned</span>
            <strong>{stats.sanctioned}</strong>
          </article>
          <article className="loanov-stat">
            <span>Closed</span>
            <strong>{stats.closed}</strong>
          </article>
          <article className="loanov-stat">
            <span>Total Amount</span>
            <strong>Rs {formatInr(stats.disbursedAmount)}</strong>
          </article>
        </div>

        <div className="loanov-toolbar">
          <div className="loanov-search">
            <Search size={15} />
            <input
              type="text"
              placeholder="Search by Loan ID / Customer Name / Customer ID / Application ID"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </div>
          <div className="loanov-filters">
            {["ALL", "PENDING", "SANCTIONED", "ACTIVE", "CLOSED"].map((status) => (
              <button
                key={status}
                className={statusFilter === status ? "active" : ""}
                onClick={() => setStatusFilter(status)}
              >
                {status}
              </button>
            ))}
          </div>
        </div>

        {loading ? <p className="loanov-state">Loading loans...</p> : null}
        {error ? <p className="loanov-error">{error}</p> : null}
        {!loading && !error && filtered.length === 0 ? (
          <p className="loanov-state">No loans found for the selected filter.</p>
        ) : null}

        {!loading && !error && filtered.length > 0 ? (
          <>
            <div className="loanov-table-wrap">
              <table className="loanov-table">
                <thead>
                  <tr>
                    <th>Loan</th>
                    <th>Customer</th>
                    <th>Customer Name</th>
                    <th>Application</th>
                    <th>Amount</th>
                    <th>Rate / Tenure</th>
                    <th>Start</th>
                    <th>End</th>
                    <th>Timestamp</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedLoans.map((loan) => (
                    <tr key={loan.loanId}>
                      <td className="mono">{loan.loanId}</td>
                      <td>{loan.customerId}</td>
                      <td>{loan.customerName || "-"}</td>
                      <td className="mono">{loan.applicationId}</td>
                      <td>
                        <span className="money"><IndianRupee size={12} />{formatInr(loan.approvedAmount)}</span>
                      </td>
                      <td>{loan.interestRate}% / {loan.tenureMonths}m</td>
                      <td>{formatDate(loan.startDate)}</td>
                      <td>{formatDate(loan.endDate)}</td>
                      <td>{getLoanTimestamp(loan)}</td>
                      <td><span className={`loanov-badge ${String(loan.status).toLowerCase()}`}>{loan.status}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="loanov-cards">
              {paginatedLoans.map((loan) => (
                <article key={loan.loanId} className="loanov-card">
                  <div className="loanov-card-head">
                    <div>
                      <p className="mono">Loan #{loan.loanId}</p>
                      <span>{loan.customerName || "-"}</span>
                    </div>
                    <span className={`loanov-badge ${String(loan.status).toLowerCase()}`}>{loan.status}</span>
                  </div>
                  <div className="loanov-card-amount">
                    <span><IndianRupee size={14} /> Approved Amount</span>
                    <strong>Rs {formatInr(loan.approvedAmount)}</strong>
                  </div>
                  <div className="loanov-card-row">
                    <span>Customer ID</span>
                    <strong>{loan.customerId}</strong>
                  </div>
                  <div className="loanov-card-row">
                    <span><CreditCard size={13} /> Application</span>
                    <strong className="mono">{loan.applicationId}</strong>
                  </div>
                  <div className="loanov-card-row">
                    <span>Interest / Tenure</span>
                    <strong>{loan.interestRate}% / {loan.tenureMonths}m</strong>
                  </div>
                  <div className="loanov-card-row">
                    <span><Calendar size={13} /> Window</span>
                    <strong>{formatDate(loan.startDate)} - {formatDate(loan.endDate)}</strong>
                  </div>
                  <div className="loanov-card-row">
                    <span>Timestamp</span>
                    <strong>{getLoanTimestamp(loan)}</strong>
                  </div>
                </article>
              ))}
            </div>
            <AdminListPagination
              totalItems={filtered.length}
              page={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={(next) => {
                setPageSize(next);
                setPage(1);
              }}
            />
          </>
        ) : null}
      </div>
    </section>
    </AdminLayout>
  );
};

export default ViewRequests;
