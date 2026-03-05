import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AlertCircle,
  Banknote,
  Calendar,
  CheckCircle,
  ChevronDown,
  ChevronUp,
  CreditCard,
  DollarSign,
  Eye,
  Percent,
  Clock,
  TrendingUp,
  XCircle,
} from "lucide-react";
import { getDisbursementByLoanId } from "../services/disbursementApi";
import { createCheckoutSession } from "../services/paymentApi";
import { getScheduleByLoanId } from "../services/repaymentApi";
import { extractApiData, extractErrorMessage } from "../utils/apiHelpers";
import PaymentModal from "../components/PaymentModal";
import DisbursementModal from "../components/DisbursementModal";
import TransactionHistory from "../components/TransactionHistory";
import "../styles/userLoanSection.css";

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const FORECLOSURE_CHARGE_RATE = Number(import.meta.env.VITE_LOAN_FORECLOSURE_CHARGE_RATE ?? 0.03);

const StatusBadge = ({ status }) => {
  const map = {
    ACTIVE: { cls: "uls-badge-green", label: "Active" },
    APPROVED: { cls: "uls-badge-green", label: "Approved" },
    SANCTIONED: { cls: "uls-badge-blue", label: "Sanctioned" },
    UNDER_REVIEW: { cls: "uls-badge-yellow", label: "Pending" },
    PENDING: { cls: "uls-badge-yellow", label: "Pending" },
    CANCELLED: { cls: "uls-badge-grey", label: "Cancelled" },
    REJECTED: { cls: "uls-badge-red", label: "Rejected" },
    CLOSED: { cls: "uls-badge-grey", label: "Closed" },
    DISBURSED: { cls: "uls-badge-blue", label: "Disbursed" },
  };
  const info = map[status] || { cls: "uls-badge-grey", label: status };
  return <span className={`uls-status-badge ${info.cls}`}>{info.label}</span>;
};

const EmiCard = ({ loan, customer, user, onRefresh }) => {
  const [schedule, setSchedule] = useState([]);
  const [showAll, setShowAll] = useState(false);
  const [loading, setLoading] = useState(true);
  const [selectedSchedule, setSelectedSchedule] = useState(null);
  const [paymentInfo, setPaymentInfo] = useState("");
  const [foreclosing, setForeclosing] = useState(false);
  const [showForeclosureModal, setShowForeclosureModal] = useState(false);

  const loadSchedule = useCallback(async () => {
    if (!loan?.loanId) return;
    setLoading(true);
    try {
      const response = await getScheduleByLoanId(loan.loanId);
      setSchedule(Array.isArray(response.data) ? response.data : response.data.data || []);
    } catch {
      setSchedule([]);
    } finally {
      setLoading(false);
    }
  }, [loan?.loanId]);

  useEffect(() => {
    loadSchedule();
  }, [loadSchedule]);

  const paidCount = schedule.filter((item) => item.status === "PAID").length;
  const remaining = schedule.filter((item) => item.status === "PENDING");
  const pendingForeclosureBase = remaining.reduce(
    (sum, item) => sum + Number(item.totalDue || item.emiAmount || 0),
    0
  );
  const foreclosureCharge = pendingForeclosureBase * FORECLOSURE_CHARGE_RATE;
  const foreclosureAmount = pendingForeclosureBase + foreclosureCharge;
  const nextEmi = remaining[0];
  const total = schedule.length;
  const progressPct = total > 0 ? Math.round((paidCount / total) * 100) : 0;

  const monthlyRate = Number(loan.interestRate || 0) / 12 / 100;
  const principal = Number(loan.approvedAmount || 0);
  const tenure = Number(loan.tenureMonths || 0);
  const emi = principal && tenure
    ? (principal * monthlyRate * Math.pow(1 + monthlyRate, tenure)) / (Math.pow(1 + monthlyRate, tenure) - 1)
    : 0;

  const customerPayload = useMemo(() => {
    const customerId = loan?.customerId || customer?.customerId || user?.customerId || "";
    const customerName = customer?.name || loan?.customerName || user?.name || "";
    const customerEmail = customer?.email || user?.email || "";
    const customerPhone = customer?.phone || customer?.phoneNumber || user?.phoneNumber || "";
    return { customerId, customerName, customerEmail, customerPhone };
  }, [loan, customer, user]);

  const redirectToForeclosureCheckout = async () => {
    if (!loan?.loanId || foreclosureAmount <= 0 || foreclosing) return;

    if (!customerPayload.customerId || !customerPayload.customerName || !customerPayload.customerEmail || !customerPayload.customerPhone) {
      setPaymentInfo("Customer profile is incomplete. Update name, email, and phone before foreclosure payment.");
      return;
    }

    if (!/^[6-9]\d{9}$/.test(customerPayload.customerPhone)) {
      setPaymentInfo("Customer phone must be a valid 10-digit number.");
      return;
    }

    setForeclosing(true);
    setPaymentInfo("");

    try {
      const response = await createCheckoutSession({
        customerId: customerPayload.customerId,
        loanId: loan.loanId,
        emiScheduleId: "",
        amount: Number(foreclosureAmount.toFixed(2)),
        purpose: "FORECLOSURE",
        description: `Foreclosure payment for loan ${loan.loanId}`,
        customerName: customerPayload.customerName,
        customerEmail: customerPayload.customerEmail,
        customerPhone: customerPayload.customerPhone,
      });
      const session = extractApiData(response);
      if (!session?.url) {
        throw new Error("Stripe checkout URL is not available.");
      }
      setShowForeclosureModal(false);
      window.location.assign(session.url);
    } catch (error) {
      setPaymentInfo(extractErrorMessage(error, "Unable to start foreclosure payment."));
    } finally {
      setForeclosing(false);
    }
  };

  return (
    <div className="uls-emi-card">
      <div className="uls-emi-header">
        <div>
          <p className="uls-emi-label">Current EMI</p>
          <p className="uls-emi-amount">Rs {emi.toFixed(0).replace(/\B(?=(\d{3})+(?!\d))/g, ",")}</p>
        </div>
        <div className="uls-emi-meta">
          <span className="uls-emi-rate"><Percent size={12} /> {loan.interestRate}% p.a.</span>
          {nextEmi ? (
            <span className="uls-emi-due">
              <Calendar size={12} />
              Due: {new Date(nextEmi.dueDate).toLocaleDateString("en-IN", { day: "numeric", month: "short" })}
            </span>
          ) : null}
        </div>
      </div>

      <div className="uls-emi-progress-section">
        <div className="uls-emi-progress-labels">
          <span>EMI Paid: {paidCount}/{total}</span>
          <span>{progressPct}%</span>
        </div>
        <div className="uls-emi-progress-track">
          <div className="uls-emi-progress-fill" style={{ width: `${progressPct}%` }} />
        </div>
      </div>

      {nextEmi ? (
        <button className="uls-view-detail-btn" onClick={() => setSelectedSchedule(nextEmi)}>
          Pay Next EMI
        </button>
      ) : null}

      {remaining.length > 0 ? (
        <div className="uls-foreclosure-box">
          <p className="uls-foreclosure-note">
            {paidCount >= 3
              ? "Use foreclosure to close the entire loan immediately by paying all remaining EMIs in one go."
              : `Foreclosure will be enabled after 3 EMIs are paid. Paid EMIs: ${paidCount}/3.`}
          </p>
          {paidCount >= 3 ? (
            <button
              className="uls-foreclosure-btn"
              onClick={() => setShowForeclosureModal(true)}
              disabled={foreclosing}
            >
              {foreclosing ? "Processing..." : "Foreclosure"}
            </button>
          ) : null}
        </div>
      ) : null}

      <button className="uls-see-all-emi" onClick={() => setShowAll((prev) => !prev)}>
        {showAll ? <ChevronUp size={15} /> : <ChevronDown size={15} />}
        {showAll ? "Hide" : "View All"} Remaining EMIs ({remaining.length})
      </button>

      {showAll && !loading && remaining.length > 0 ? (
        <div className="uls-emi-table-wrap">
          <table className="uls-emi-table">
            <thead>
              <tr>
                <th>EMI #</th>
                <th>Due Date</th>
                <th>Amount</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {remaining.map((item) => (
                <tr key={item.scheduleId}>
                  <td>#{item.emiNumber}</td>
                  <td>{new Date(item.dueDate).toLocaleDateString("en-IN")}</td>
                  <td>Rs {formatInr(item.totalDue || item.emiAmount)}</td>
                  <td>
                    <button className="uls-view-detail-btn" onClick={() => setSelectedSchedule(item)}>
                      Pay
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : null}

      {showAll && loading ? <p className="uls-emi-loading">Loading schedule...</p> : null}
      {paymentInfo ? <p className="uls-emi-loading">{paymentInfo}</p> : null}

      {selectedSchedule ? (
        <PaymentModal
          schedule={selectedSchedule}
          loan={loan}
          customer={customer}
          user={user}
          onClose={() => setSelectedSchedule(null)}
          onSuccess={(txn) => {
            setPaymentInfo(
              txn?.status === "SUCCESS"
                ? "Payment successful. Outstanding updated."
                : txn?.status === "FAILED"
                  ? "Payment failed. Retry from transaction list."
                  : "Payment submitted."
            );
            loadSchedule();
            onRefresh?.();
          }}
        />
      ) : null}

      {showForeclosureModal ? (
        <div className="uls-modal-overlay" onClick={() => setShowForeclosureModal(false)}>
          <div className="uls-modal uls-foreclosure-modal" onClick={(event) => event.stopPropagation()}>
            <div className="uls-modal-header">
              <h3>Foreclosure Payment</h3>
              <button className="uls-modal-close" onClick={() => setShowForeclosureModal(false)}>x</button>
            </div>
            <div className="uls-modal-body">
              <div className="uls-foreclosure-summary">
                <p className="uls-foreclosure-title">Close entire loan with one payment</p>
                <p className="uls-foreclosure-amount">Rs {formatInr(foreclosureAmount)}</p>
                <p className="uls-foreclosure-copy">
                  Includes foreclosure charge @ {(FORECLOSURE_CHARGE_RATE * 100).toFixed(2)}%.
                </p>
                <p className="uls-foreclosure-copy">
                  You will be redirected to Stripe secure checkout. Once payment is successful, the loan will be foreclosed and marked CLOSED.
                </p>
              </div>
              <div className="uls-payment-actions">
                <button className="secondary" onClick={() => setShowForeclosureModal(false)} disabled={foreclosing}>
                  Cancel
                </button>
                <button onClick={redirectToForeclosureCheckout} disabled={foreclosing}>
                  {foreclosing ? "Redirecting..." : "Proceed to Stripe"}
                </button>
              </div>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};

const DisbursementCard = ({ loan }) => {
  const [disbursement, setDisbursement] = useState(null);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);

  useEffect(() => {
    const loadDisbursement = async () => {
      if (!loan?.loanId || loan.status !== "ACTIVE") {
        setLoading(false);
        return;
      }

      try {
        const response = await getDisbursementByLoanId(loan.loanId);
        setDisbursement(response.data.data || response.data);
      } catch {
        setDisbursement(null);
      } finally {
        setLoading(false);
      }
    };

    loadDisbursement();
  }, [loan?.loanId, loan?.status]);

  if (loading) {
    return (
      <div className="uls-disbursement-card loading">
        <div className="uls-disbursement-loader" />
        <p>Loading disbursement details...</p>
      </div>
    );
  }

  if (!disbursement) return null;

  const statusMap = {
    PENDING: { icon: <Clock size={18} />, color: "#f59e0b", label: "Pending Approval" },
    APPROVED: { icon: <CheckCircle size={18} />, color: "#10b981", label: "Approved" },
    PROCESSING: { icon: <Clock size={18} />, color: "#3b82f6", label: "Processing" },
    DISBURSED: { icon: <CheckCircle size={18} />, color: "#059669", label: "Disbursed" },
    FAILED: { icon: <XCircle size={18} />, color: "#ef4444", label: "Failed" },
    CANCELLED: { icon: <XCircle size={18} />, color: "#6b7280", label: "Cancelled" },
  };
  const info = statusMap[disbursement.status] || statusMap.PENDING;

  return (
    <>
      <div className="uls-disbursement-card">
        <div className="uls-disbursement-header">
          <div className="uls-disbursement-title">
            <Banknote size={20} />
            <h4>Disbursement Details</h4>
          </div>
          <div className="uls-disbursement-status" style={{ backgroundColor: `${info.color}15`, color: info.color }}>
            {info.icon}
            <span>{info.label}</span>
          </div>
        </div>
        <div className="uls-disbursement-content">
          <div className="uls-disbursement-row">
            <span className="uls-disbursement-label">Amount</span>
            <span className="uls-disbursement-value highlight">Rs {formatInr(disbursement.amount)}</span>
          </div>
          <div className="uls-disbursement-row">
            <span className="uls-disbursement-label">Mode</span>
            <span className="uls-disbursement-value">{disbursement.mode}</span>
          </div>
          <div className="uls-disbursement-row">
            <span className="uls-disbursement-label">Bank Account</span>
            <span className="uls-disbursement-value mono">
              {disbursement.accountNumber ? `****${disbursement.accountNumber.slice(-4)}` : "-"}
            </span>
          </div>
          {disbursement.failureReason ? (
            <div className="uls-disbursement-alert">
              <AlertCircle size={16} />
              <span>{disbursement.failureReason}</span>
            </div>
          ) : null}
        </div>
        <button className="uls-disbursement-view-btn" onClick={() => setShowModal(true)}>
          <Eye size={14} /> View Full Details
        </button>
      </div>
      {showModal ? <DisbursementModal disbursement={disbursement} onClose={() => setShowModal(false)} /> : null}
    </>
  );
};

const LoanDetailModal = ({ loan, onClose }) => {
  const [activeTab, setActiveTab] = useState("details");
  if (!loan) return null;

  return (
    <div className="uls-modal-overlay" onClick={onClose}>
      <div className="uls-modal loan-detail-modal" onClick={(event) => event.stopPropagation()}>
        <div className="uls-modal-header">
          <div>
            <h3>Loan Details</h3>
            <p className="uls-modal-id">#{loan.loanId || loan.id}</p>
          </div>
          <button className="uls-modal-close" onClick={onClose}>x</button>
        </div>
        <div className="uls-modal-tabs">
          <button className={`uls-modal-tab ${activeTab === "details" ? "active" : ""}`} onClick={() => setActiveTab("details")}>
            Details
          </button>
          <button className={`uls-modal-tab ${activeTab === "transactions" ? "active" : ""}`} onClick={() => setActiveTab("transactions")}>
            Transactions
          </button>
        </div>
        <div className="uls-modal-body">
          {activeTab === "details" ? (
            <div className="uls-modal-grid">
              {[
                { label: "Loan ID", value: loan.loanId || loan.id },
                { label: "Status", value: <StatusBadge status={loan.status} /> },
                { label: "Approved Amount", value: `Rs ${formatInr(loan.approvedAmount)}` },
                { label: "Tenure", value: `${loan.tenureMonths} months` },
                { label: "Interest Rate", value: `${loan.interestRate}% p.a.` },
                { label: "Outstanding Principal", value: `Rs ${formatInr(loan.outstandingPrincipal)}` },
                { label: "Total Paid", value: `Rs ${formatInr(loan.totalPaid)}` },
                { label: "Start Date", value: loan.startDate ? new Date(loan.startDate).toLocaleDateString("en-IN") : "-" },
                { label: "End Date", value: loan.endDate ? new Date(loan.endDate).toLocaleDateString("en-IN") : "-" },
              ].map((item, index) => (
                <div key={index} className="uls-modal-item">
                  <p className="uls-modal-label">{item.label}</p>
                  <p className="uls-modal-value">{item.value}</p>
                </div>
              ))}
            </div>
          ) : (
            <TransactionHistory loanId={loan.loanId} />
          )}
        </div>
      </div>
    </div>
  );
};

const UserLoanSection = ({ loans, applications, kycStatus, customer, user, onRefresh }) => {
  const navigate = useNavigate();
  const [selectedLoan, setSelectedLoan] = useState(null);
  const [applicationFilter, setApplicationFilter] = useState("ALL");
  const [loanFilter, setLoanFilter] = useState("ALL");

  const applicationFilters = useMemo(() => ["ALL", "PENDING", "APPROVED", "REJECTED"], []);
  const loanFilters = useMemo(() => ["ALL", "ACTIVE", "SANCTIONED", "CLOSED", "CANCELLED", "REJECTED", "APPROVED"], []);
  const canApply = ["APPROVED", "VERIFIED"].includes(String(kycStatus || "").toUpperCase());

  const filteredApps = applications.filter((app) => {
    if (applicationFilter === "ALL") return true;
    const status = String(app.status || "").toUpperCase();
    if (applicationFilter === "PENDING") return status === "PENDING" || status === "UNDER_REVIEW";
    return status === applicationFilter;
  });
  const filteredLoans = loans.filter((loan) => loanFilter === "ALL" || String(loan.status).toUpperCase() === loanFilter);

  return (
    <div className="uls-root">
      <div className="uls-stats-row">
        <div className="uls-stat blue">
          <span className="uls-stat-icon"><CreditCard size={17} /></span>
          <div>
            <span>{applications.length}</span>
            <p>Total Applications</p>
          </div>
        </div>
        <div className="uls-stat green">
          <span className="uls-stat-icon"><CheckCircle size={17} /></span>
          <div>
            <span>{loans.filter((loan) => String(loan.status).toUpperCase() === "ACTIVE").length}</span>
            <p>Running Loans</p>
          </div>
        </div>
        <div className="uls-stat yellow">
          <span className="uls-stat-icon"><Clock size={17} /></span>
          <div>
            <span>{applications.filter((a) => a.status === "PENDING" || a.status === "UNDER_REVIEW").length}</span>
            <p>In Review</p>
          </div>
        </div>
        <div className="uls-stat red">
          <span className="uls-stat-icon"><XCircle size={17} /></span>
          <div>
            <span>{applications.filter((a) => a.status === "REJECTED").length}</span>
            <p>Rejected</p>
          </div>
        </div>
      </div>

      {filteredLoans.length > 0 ? (
        <div className="uls-section">
          <div className="uls-section-title">
            <TrendingUp size={16} /> Loans and Disbursements
          </div>
          <div className="uls-filter-row">
            {loanFilters.map((filter) => (
              <button
                key={filter}
                className={`uls-filter-btn ${loanFilter === filter ? "uls-filter-active" : ""}`}
                onClick={() => setLoanFilter(filter)}
              >
                {filter}
              </button>
            ))}
          </div>
          <div className="uls-active-grid">
            {filteredLoans.map((loan) => (
              <div key={loan.loanId} className="uls-active-loan-card">
                <div className="uls-active-loan-header">
                  <div className="uls-active-loan-title">
                    <div>
                      <p className="uls-loan-name">Loan #{loan.loanId?.slice(-6)}</p>
                      <p className="uls-loan-subtitle">Customer: {loan.customerName || loan.customerId || "-"}</p>
                      <StatusBadge status={loan.status} />
                    </div>
                  </div>
                  <div className="uls-active-loan-amount">
                    <p className="uls-amount-label">Approved</p>
                    <p className="uls-amount-value">Rs {formatInr(loan.approvedAmount)}</p>
                  </div>
                  <button className="uls-view-detail-btn" onClick={() => setSelectedLoan(loan)}>
                    <Eye size={14} /> Details
                  </button>
                </div>
                <div className="uls-loan-meta-grid">
                  <div>
                    <span>Interest</span>
                    <strong>{loan.interestRate || 0}%</strong>
                  </div>
                  <div>
                    <span>Tenure</span>
                    <strong>{loan.tenureMonths || 0} months</strong>
                  </div>
                  <div>
                    <span>Outstanding</span>
                    <strong>Rs {formatInr(loan.outstandingPrincipal || 0)}</strong>
                  </div>
                  <div>
                    <span>Total Paid</span>
                    <strong>Rs {formatInr(loan.totalPaid || 0)}</strong>
                  </div>
                </div>
                <div className="uls-loan-flow">
                  <div className="uls-loan-panel">
                    <DisbursementCard loan={loan} />
                  </div>
                  <div className="uls-loan-panel">
                    {loan.status === "ACTIVE" ? (
                      <EmiCard loan={loan} customer={customer} user={user} onRefresh={onRefresh} />
                    ) : loan.status === "CLOSED" ? (
                      <div className="uls-emi-card">
                        <p className="uls-emi-label">Loan is fully paid and closed.</p>
                      </div>
                    ) : (
                      <div className="uls-emi-card">
                        <p className="uls-emi-label">EMI actions become available when loan is ACTIVE.</p>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      ) : null}

      {loans.length > 0 && filteredLoans.length === 0 ? (
        <div className="uls-section">
          <div className="uls-section-title">
            <TrendingUp size={16} /> Loans and Disbursements
          </div>
          <div className="uls-filter-row">
            {loanFilters.map((filter) => (
              <button
                key={filter}
                className={`uls-filter-btn ${loanFilter === filter ? "uls-filter-active" : ""}`}
                onClick={() => setLoanFilter(filter)}
              >
                {filter}
              </button>
            ))}
          </div>
          <div className="uls-empty">
            <p>No loans found for selected filter.</p>
          </div>
        </div>
      ) : null}

      <div className="uls-section">
        <div className="uls-section-title">
          <CreditCard size={16} /> Loan Applications
          <button className="uls-apply-btn" onClick={() => navigate("/loan-application")} disabled={!canApply}>
            + Apply New
          </button>
        </div>

        <div className="uls-filter-row">
          {applicationFilters.map((filter) => (
            <button
              key={filter}
              className={`uls-filter-btn ${applicationFilter === filter ? "uls-filter-active" : ""}`}
              onClick={() => setApplicationFilter(filter)}
            >
              {filter}
            </button>
          ))}
        </div>

        {filteredApps.length === 0 ? (
          <div className="uls-empty">
            <CreditCard size={40} />
            <p>No applications found</p>
            <button onClick={() => navigate("/loan-application")} disabled={!canApply}>
              {canApply ? "Apply for a Loan" : "Complete KYC to apply"}
            </button>
          </div>
        ) : (
          <div className="uls-app-list">
            {filteredApps.map((app) => (
              <div key={app.id} className="uls-app-card">
                <div className="uls-app-head">
                  <div>
                    <p className="uls-app-purpose">{app.purpose?.replace("_", " ")}</p>
                    <p className="uls-app-id">Application #{app.id?.slice(-8)}</p>
                  </div>
                  <StatusBadge status={app.status} />
                </div>
                <div className="uls-app-grid">
                  <div className="uls-app-detail"><DollarSign size={12} /><span>Rs {formatInr(app.requestedAmount)}</span></div>
                  <div className="uls-app-detail"><Calendar size={12} /><span>{app.requestedTenure} months</span></div>
                  {app.appliedDate ? (
                    <div className="uls-app-detail"><Clock size={12} /><span>{new Date(app.appliedDate).toLocaleDateString("en-IN")}</span></div>
                  ) : null}
                  <div className="uls-app-detail"><CreditCard size={12} /><span>{app.customerName || app.customerId || "-"}</span></div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {selectedLoan ? <LoanDetailModal loan={selectedLoan} onClose={() => setSelectedLoan(null)} /> : null}
    </div>
  );
};

export default UserLoanSection;
