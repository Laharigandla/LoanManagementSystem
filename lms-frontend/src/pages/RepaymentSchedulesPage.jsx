import { useEffect, useMemo, useState } from "react";
import { CalendarClock, Search } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { getLoansByCustomerId } from "../services/api";
import { getScheduleByLoanId } from "../services/repaymentApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import "../styles/repaymentSchedules.css";

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");

const RepaymentSchedulesPage = () => {
  const { user } = useAuth();
  const [loans, setLoans] = useState([]);
  const [loanId, setLoanId] = useState("");
  const [schedules, setSchedules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [query, setQuery] = useState("");

  useEffect(() => {
    const fetchLoans = async () => {
      if (!user?.customerId) return;
      setLoading(true);
      setError("");
      try {
        const response = await getLoansByCustomerId(user.customerId);
        const list = extractList(extractApiData(response));
        setLoans(list);
        const preferred = list.find((loan) => loan.status === "ACTIVE") || list[0];
        setLoanId(preferred?.loanId || "");
      } catch (err) {
        setError(extractErrorMessage(err, "Unable to load your loans."));
      } finally {
        setLoading(false);
      }
    };

    fetchLoans();
  }, [user?.customerId]);

  useEffect(() => {
    const fetchSchedules = async () => {
      if (!loanId) {
        setSchedules([]);
        return;
      }

      setLoading(true);
      setError("");
      try {
        const response = await getScheduleByLoanId(loanId);
        setSchedules(extractList(extractApiData(response)));
      } catch (err) {
        setError(extractErrorMessage(err, "Failed to load repayment schedules."));
      } finally {
        setLoading(false);
      }
    };

    fetchSchedules();
  }, [loanId]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return schedules.filter((item) => {
      const statusMatch = filter === "ALL" || item.status === filter;
      if (!statusMatch) return false;
      if (!needle) return true;
      return (
        String(item.scheduleId || "").toLowerCase().includes(needle) ||
        String(item.emiNumber || item.installmentNumber || "").toLowerCase().includes(needle)
      );
    });
  }, [filter, query, schedules]);

  const stats = useMemo(() => {
    return {
      total: schedules.length,
      paid: schedules.filter((item) => item.status === "PAID").length,
      pending: schedules.filter((item) => item.status === "PENDING").length,
      overdue: schedules.filter((item) => item.status === "OVERDUE").length,
    };
  }, [schedules]);

  return (
    <section className="rpsv2-page">
      <div className="rpsv2-shell">
        <header className="rpsv2-header">
          <div>
            <h1>Repayment Schedule</h1>
            <p>Track due dates, installment status, and principal-interest breakdown.</p>
          </div>
          <div className="rpsv2-select-wrap">
            <button type="button" onClick={() => window.history.back()}>Back</button>
            <label>Loan</label>
            <select value={loanId} onChange={(event) => setLoanId(event.target.value)}>
              {loans.map((loan) => (
                <option key={loan.loanId} value={loan.loanId}>
                  {loan.loanId} ({loan.status})
                </option>
              ))}
            </select>
          </div>
        </header>

        <div className="rpsv2-stats">
          <article><span>Total EMIs</span><strong>{stats.total}</strong></article>
          <article><span>Paid</span><strong>{stats.paid}</strong></article>
          <article><span>Pending</span><strong>{stats.pending}</strong></article>
          <article><span>Overdue</span><strong>{stats.overdue}</strong></article>
        </div>

        <div className="rpsv2-toolbar">
          <label className="rpsv2-search">
            <Search size={15} />
            <input
              type="text"
              placeholder="Search by schedule id or EMI number"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </label>
          <div className="rpsv2-filters">
            {["ALL", "PENDING", "PAID", "OVERDUE"].map((item) => (
              <button key={item} className={filter === item ? "active" : ""} onClick={() => setFilter(item)}>
                {item}
              </button>
            ))}
          </div>
        </div>

        {loading ? <p className="rpsv2-state">Loading schedules...</p> : null}
        {error ? <p className="rpsv2-error">{error}</p> : null}
        {!loading && !error && filtered.length === 0 ? <p className="rpsv2-state">No repayment schedules found.</p> : null}

        {!loading && !error && filtered.length > 0 ? (
          <div className="rpsv2-grid">
            {filtered.map((item) => (
              <article className="rpsv2-card" key={item.scheduleId || item.id}>
                <div className="rpsv2-card-head">
                  <span className={`rpsv2-status ${String(item.status).toLowerCase()}`}>{item.status}</span>
                  <strong>Rs {formatInr(item.emiAmount || item.totalDue)}</strong>
                </div>
                <div className="rpsv2-row"><span><CalendarClock size={13} /> Due Date</span><strong>{item.dueDate || "-"}</strong></div>
                <div className="rpsv2-row"><span>EMI #</span><strong>{item.emiNumber || item.installmentNumber || "-"}</strong></div>
                <div className="rpsv2-row"><span>Principal</span><strong>Rs {formatInr(item.principalComponent || item.principalAmount)}</strong></div>
                <div className="rpsv2-row"><span>Interest</span><strong>Rs {formatInr(item.interestComponent || item.interestAmount)}</strong></div>
              </article>
            ))}
          </div>
        ) : null}
      </div>
    </section>
  );
};

export default RepaymentSchedulesPage;
