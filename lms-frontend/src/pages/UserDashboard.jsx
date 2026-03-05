import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import {
  AlertCircle,
  Bell,
  CheckCircle,
  Clock,
  CreditCard,
  FileText,
  Home,
  LogOut,
  RefreshCw,
  Shield,
  User,
} from "lucide-react";
import { getCustomerById } from "../services/customerApi";
import { getKycByCustomerId } from "../services/kycApi";
import { getApplicationsByCustomerId } from "../services/applicationApi";
import { getLoansByCustomerId } from "../services/api";
import { getCheckoutSessionStatus } from "../services/paymentApi";
import { processPayment } from "../services/transactionApi";
import { useAuth } from "../context/AuthContext";
import UserProfileSection from "./UserProfileSection";
import UserLoanSection from "./UserLoanSection";
import UserSecuritySection from "./UserSecuritySection";
import UserNotificationsSection from "./UserNotificationsSection";
import UserSupportSection from "./UserSupportSection";
import NotificationPopups from "../components/NotificationPopups";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import { formatStatusLabel } from "../utils/statusFormat.js";
import { pickTimestamp } from "../utils/dateTimeHelpers";
import "../styles/userDashboard.css";

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const UserDashboard = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const [activeTab, setActiveTab] = useState("overview");
  const [customer, setCustomer] = useState(null);
  const [kyc, setKyc] = useState(null);
  const [loans, setLoans] = useState([]);
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [stripeNotice, setStripeNotice] = useState(null);
  const handledStripeKeyRef = useRef("");

  const customerId = user?.customerId;

  const activeLoan = useMemo(
    () => loans.find((item) => item.status === "ACTIVE") || loans.find((item) => item.status === "SANCTIONED") || null,
    [loans]
  );

  const getTimestamp = useCallback((record, keys) => {
    const value = pickTimestamp(record, keys);
    const time = value ? new Date(value).getTime() : 0;
    return Number.isFinite(time) ? time : 0;
  }, []);

  const latestApplication = useMemo(() => {
    if (applications.length === 0) return null;
    const keys = ["updatedAt", "createdAt", "submittedAt", "reviewedDate", "approvedDate", "appliedDate"];
    const statusPriority = {
      APPROVED: 3,
      UNDER_REVIEW: 2,
      PENDING: 2,
      REJECTED: 1,
    };
    return applications.reduce((latest, item) => {
      if (!latest) return item;
      const itemTs = getTimestamp(item, keys);
      const latestTs = getTimestamp(latest, keys);
      if (itemTs !== latestTs) return itemTs > latestTs ? item : latest;
      const itemScore = statusPriority[String(item?.status || "").toUpperCase()] || 0;
      const latestScore = statusPriority[String(latest?.status || "").toUpperCase()] || 0;
      return itemScore >= latestScore ? item : latest;
    }, null);
  }, [applications, getTimestamp]);

  const latestLoan = useMemo(() => {
    if (loans.length === 0) return null;
    const keys = ["updatedAt", "createdAt", "disbursementDate", "startDate"];
    const statusPriority = {
      ACTIVE: 5,
      SANCTIONED: 4,
      DISBURSED: 3,
      APPROVED: 2,
      CLOSED: 1,
    };
    return loans.reduce((latest, item) => {
      if (!latest) return item;
      const itemTs = getTimestamp(item, keys);
      const latestTs = getTimestamp(latest, keys);
      if (itemTs !== latestTs) return itemTs > latestTs ? item : latest;
      const itemScore = statusPriority[String(item?.status || "").toUpperCase()] || 0;
      const latestScore = statusPriority[String(latest?.status || "").toUpperCase()] || 0;
      return itemScore >= latestScore ? item : latest;
    }, null);
  }, [loans, getTimestamp]);

  const kycBadge = useMemo(() => {
    if (!kyc) return { label: "KYC Not Submitted", cls: "badge-warning" };
    const status = String(kyc.status || "").toUpperCase();
    if (status === "APPROVED" || status === "VERIFIED") return { label: "KYC Approved", cls: "badge-success" };
    if (status === "REJECTED") return { label: "KYC Rejected", cls: "badge-danger" };
    return { label: "KYC In Review", cls: "badge-warning" };
  }, [kyc]);

  const journeySteps = useMemo(() => {
    const kycDone = ["APPROVED", "VERIFIED"].includes(String(kyc?.status || "").toUpperCase());
    const appKeys = ["reviewedDate", "approvedDate", "appliedDate", "updatedAt", "createdAt", "submittedAt"];
    const loanKeys = ["disbursementDate", "updatedAt", "createdAt", "startDate"];
    const latestAppTs = latestApplication ? getTimestamp(latestApplication, appKeys) : 0;
    const latestLoanTs = latestLoan ? getTimestamp(latestLoan, loanKeys) : 0;
    const hasNewApplication = latestApplication && (!latestLoan || latestAppTs > latestLoanTs);

    const journeyLoan = hasNewApplication ? null : latestLoan;
    const loanStatus = String(journeyLoan?.status || "").toUpperCase();
    const appStatus = String(latestApplication?.status || "").toUpperCase();

    const appDone = Boolean(latestApplication || journeyLoan);
    const hasOpenJourney = hasNewApplication
      ? ["PENDING", "UNDER_REVIEW", "APPROVED"].includes(appStatus)
      : ["SANCTIONED", "ACTIVE"].includes(loanStatus);
    const sanctioned = ["SANCTIONED", "ACTIVE", "CLOSED", "APPROVED"].includes(loanStatus);
    const disbursed = ["ACTIVE", "CLOSED", "DISBURSED"].includes(loanStatus);
    const closed = !hasOpenJourney && loanStatus === "CLOSED";

    return [
      { id: "register", label: "Register & Login", done: true },
      { id: "kyc", label: "KYC Verification", done: kycDone, warning: kyc?.status === "REJECTED" },
      { id: "apply", label: "Loan Application", done: appDone },
      { id: "sanction", label: "Loan Sanction", done: sanctioned },
      { id: "disburse", label: "Disbursement & EMI", done: disbursed },
      { id: "closure", label: "Loan Closure", done: closed },
    ];
  }, [getTimestamp, kyc?.status, latestApplication, latestLoan]);

  const latestApplicationStatus = useMemo(() => {
    const status = String(latestApplication?.status || "");
    return status.toUpperCase() === "UNDER_REVIEW" ? "PENDING" : status || "-";
  }, [latestApplication]);

  const loadDashboardData = useCallback(async () => {
    if (!customerId) return;
    setLoading(true);
    setError("");

    try {
      const [customerRes, kycRes, loanRes, applicationRes] = await Promise.allSettled([
        getCustomerById(customerId),
        getKycByCustomerId(customerId),
        getLoansByCustomerId(customerId),
        getApplicationsByCustomerId(customerId),
      ]);

      if (customerRes.status === "fulfilled") setCustomer(extractApiData(customerRes.value));
      if (kycRes.status === "fulfilled") setKyc(extractApiData(kycRes.value));
      if (loanRes.status === "fulfilled") setLoans(extractList(extractApiData(loanRes.value)));
      if (applicationRes.status === "fulfilled") setApplications(extractList(extractApiData(applicationRes.value)));
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to load dashboard."));
    } finally {
      setLoading(false);
    }
  }, [customerId]);

  useEffect(() => {
    loadDashboardData();
  }, [loadDashboardData]);

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    if (params.get("tab") === "loans") {
      setActiveTab("loans");
    }
  }, [location.search]);

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    if (params.get("paymentUpdated") !== "1") return;

    setStripeNotice({ type: "success", message: "Payment successful. EMI progress is now updated." });
    loadDashboardData();
    navigate("/user-dashboard?tab=loans", { replace: true });
  }, [location.search, loadDashboardData, navigate]);

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    const stripeResult = params.get("stripeResult");
    const sessionId = params.get("session_id");
    const scheduleId = params.get("scheduleId");
    const amount = params.get("amount");
    const purpose = params.get("purpose");

    if (!stripeResult) return;

    const cleanupUrl = "/user-dashboard?tab=loans";

    if (stripeResult === "cancelled") {
      setStripeNotice({ type: "error", message: "Stripe payment was cancelled." });
      navigate(cleanupUrl, { replace: true });
      return;
    }

    if (stripeResult !== "success" || !sessionId || !amount) {
      setStripeNotice({ type: "error", message: "Stripe returned incomplete payment details." });
      navigate(cleanupUrl, { replace: true });
      return;
    }

    if (!scheduleId && purpose === "FORECLOSURE") {
      setStripeNotice({ type: "success", message: "Foreclosure payment successful. Loan closure is being updated." });
      loadDashboardData();
      navigate(cleanupUrl, { replace: true });
      return;
    }

    const key = `${sessionId}:${scheduleId}:${amount}`;
    if (handledStripeKeyRef.current === key) {
      return;
    }
    handledStripeKeyRef.current = key;

    const finalizeStripePayment = async () => {
      try {
        const statusRes = await getCheckoutSessionStatus(sessionId);
        const session = extractApiData(statusRes);

        if (session?.paymentStatus !== "paid") {
          setStripeNotice({
            type: "error",
            message: `Stripe payment is not completed (status: ${session?.paymentStatus || "unknown"}).`,
          });
          navigate(cleanupUrl, { replace: true });
          return;
        }

        const txnRes = await processPayment(
          {
            scheduleId,
            amount: Number(amount),
            mode: "UPI",
            paymentGatewayReference: session?.paymentIntentId || sessionId,
            bankReference: sessionId,
            remarks: "Stripe Checkout EMI payment",
          },
          `stripe-session-${sessionId}`
        );
        const txn = extractApiData(txnRes);

        if (txn?.status === "SUCCESS") {
          setStripeNotice({ type: "success", message: "Payment successful. EMI has been updated." });
        } else {
          setStripeNotice({
            type: "error",
            message: txn?.failureReason || "Payment captured but EMI update failed.",
          });
        }

        await loadDashboardData();
      } catch (err) {
        setStripeNotice({
          type: "error",
          message: extractErrorMessage(err, "Unable to verify Stripe payment with backend."),
        });
      } finally {
        navigate(cleanupUrl, { replace: true });
      }
    };

    finalizeStripePayment();
  }, [location.search, navigate, loadDashboardData]);

  const handleLogout = async () => {
    await logout();
    navigate("/login");
  };

  const navItems = [
    { id: "overview", label: "Overview", icon: <Home size={18} /> },
    { id: "profile", label: "Profile", icon: <User size={18} /> },
    { id: "loans", label: "My Loans", icon: <CreditCard size={18} /> },
    { id: "security", label: "Security", icon: <Shield size={18} /> },
    { id: "notifications", label: "Notifications", icon: <Bell size={18} /> },
    { id: "support", label: "Support", icon: <FileText size={18} /> },
  ];

  const quickActions = [
    { label: "KYC", desc: "Submit or resubmit documents", to: "/create-kyc" },
    { label: "View KYC Status", desc: "Track current verification state", to: "/kyc-status" },
    { label: "Apply Loan", desc: "Open loan products and apply", to: "/loans-menu", disabled: !["APPROVED", "VERIFIED"].includes(String(kyc?.status || "").toUpperCase()) },
    { label: "Loan Products", desc: "Explore product options", to: "/loans-menu" },
    { label: "Repayment", desc: "View EMI schedule", to: "/repayment-schedule" },
    { label: "Transactions", desc: "Track payment history", to: "/transactions" },
  ];

  if (loading) return <div className="ud-loading-screen"><p>Loading dashboard...</p></div>;

  if (error) {
    return (
      <div className="ud-error-screen">
        <AlertCircle size={36} />
        <h2>Unable to load dashboard</h2>
        <p>{error}</p>
        <button onClick={loadDashboardData} className="ud-retry-btn">
          <RefreshCw size={16} /> Retry
        </button>
      </div>
    );
  }

  return (
    <div className="ud-root">
      <NotificationPopups customerId={customerId} />
      <aside className="ud-sidebar">
        <div className="ud-sidebar-profile">
          <div className="ud-avatar">
            <span>{(customer?.name || user?.name || "U").slice(0, 1).toUpperCase()}</span>
          </div>
          <div className="ud-sidebar-user-info">
            <p className="ud-sidebar-name">{customer?.name || user?.name}</p>
            <span className={`ud-badge ${kycBadge.cls}`}>{kycBadge.label}</span>
          </div>
        </div>

        <nav className="ud-nav">
          {navItems.map((item) => (
            <button
              key={item.id}
              className={`ud-nav-item ${activeTab === item.id ? "ud-nav-active" : ""}`}
              onClick={() => setActiveTab(item.id)}
            >
              <span className="ud-nav-icon">{item.icon}</span>
              <span className="ud-nav-label">{item.label}</span>
            </button>
          ))}
        </nav>

        <div className="ud-sidebar-footer">
          <button className="ud-logout-btn" onClick={handleLogout}>
            <LogOut size={16} />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <main className="ud-main">
        <header className="ud-topbar">
          <div className="ud-topbar-left">
            <h2 className="ud-page-title">{activeTab === "overview" ? "Welcome back" : navItems.find((i) => i.id === activeTab)?.label}</h2>
            <p className="ud-page-subtitle">{customer?.name || user?.name}, here is your latest loan journey snapshot.</p>
          </div>
          <button onClick={loadDashboardData} className="ud-refresh-btn" title="Refresh data">
            <RefreshCw size={16} />
            <span>Refresh</span>
          </button>
        </header>

        <div className="ud-content">
          {stripeNotice ? (
            <div className={`ud-stripe-notice ${stripeNotice.type === "success" ? "success" : "error"}`}>
              {stripeNotice.message}
            </div>
          ) : null}

          {activeTab === "overview" ? (
            <div className="ud-overview">
              <section className="ud-hero">
                <div>
                  <p className="ud-hero-chip">Customer Dashboard</p>
                  <h3>Track everything from KYC to EMI closure</h3>
                  <p>Complete KYC, apply for loans, monitor disbursement, and pay EMIs in one place.</p>
                </div>
                <div className="ud-hero-metrics">
                  <div>
                    <span>Outstanding</span>
                    <strong>Rs {formatInr(activeLoan?.outstandingPrincipal || 0)}</strong>
                  </div>
                  <div>
                    <span>Active Loan</span>
                    <strong>{activeLoan ? `#${String(activeLoan.loanId).slice(-6)}` : "-"}</strong>
                  </div>
                </div>
              </section>

              <div className="ud-stats-grid">
                <div className="ud-stat-card">
                  <p className="ud-stat-number">{applications.length}</p>
                  <p className="ud-stat-label">Applications</p>
                </div>
                <div className="ud-stat-card">
                  <p className="ud-stat-number">{loans.filter((item) => item.status === "ACTIVE").length}</p>
                  <p className="ud-stat-label">Active Loans</p>
                </div>
                <div className="ud-stat-card">
                  <p className="ud-stat-number">{applications.filter((item) => item.status === "PENDING" || item.status === "UNDER_REVIEW").length}</p>
                  <p className="ud-stat-label">Pending Reviews</p>
                </div>
                <div className="ud-stat-card">
                  <p className="ud-stat-number">{loans.filter((item) => item.status === "CLOSED").length}</p>
                  <p className="ud-stat-label">Closed Loans</p>
                </div>
              </div>

              <section className="ud-quick-actions">
                {quickActions.map((item) => (
                  <button
                    key={item.label}
                    className="ud-quick-btn"
                    onClick={() => navigate(item.to)}
                    disabled={item.disabled}
                  >
                    <strong>{item.label}</strong>
                    <span>{item.desc}</span>
                  </button>
                ))}
              </section>

              <div className="ud-overview-cols">
                <div className="ud-panel">
                  <div className="ud-panel-header">Journey Timeline</div>
                  <div className="ud-timeline">
                    {journeySteps.map((step) => (
                      <div key={step.id} className={`ud-timeline-item ${step.done ? "done" : ""} ${step.warning ? "warn" : ""}`}>
                        <span className="dot">{step.done ? <CheckCircle size={12} /> : <Clock size={12} />}</span>
                        <span>{step.label}</span>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="ud-panel">
                  <div className="ud-panel-header">Current Summary</div>
                  <div className="ud-summary-list">
                    <div><span>KYC Status</span><strong>{formatStatusLabel(kyc?.status || "NOT_SUBMITTED")}</strong></div>
                    <div><span>Latest Application</span><strong>{latestApplicationStatus}</strong></div>
                    <div><span>Loan Status</span><strong>{activeLoan?.status || "-"}</strong></div>
                    <div><span>Approved Amount</span><strong>Rs {formatInr(activeLoan?.approvedAmount || 0)}</strong></div>
                    <div><span>Outstanding</span><strong>Rs {formatInr(activeLoan?.outstandingPrincipal || 0)}</strong></div>
                  </div>
                  <div className="ud-summary-actions">
                    <button className="dash-btn" onClick={() => navigate("/kyc-status")}>View KYC Status</button>
                    <button className="dash-btn" onClick={() => navigate("/loans-menu")} disabled={!["APPROVED", "VERIFIED"].includes(String(kyc?.status || "").toUpperCase())}>Apply Loan</button>
                    <button className="dash-btn" onClick={() => navigate("/repayment-schedule")}>EMI Schedule</button>
                  </div>
                </div>
              </div>
            </div>
          ) : null}

          {activeTab === "profile" ? (
            <UserProfileSection customer={customer} kyc={kyc} setCustomer={setCustomer} />
          ) : null}

          {activeTab === "loans" ? (
            <UserLoanSection
              loans={loans}
              applications={applications}
              kycStatus={kyc?.status}
              customer={customer}
              user={user}
              onRefresh={loadDashboardData}
            />
          ) : null}

          {activeTab === "security" ? <UserSecuritySection customerId={customerId} /> : null}
          {activeTab === "notifications" ? <UserNotificationsSection customerId={customerId} /> : null}
          {activeTab === "support" ? <UserSupportSection customerId={customerId} /> : null}
        </div>
      </main>
    </div>
  );
};

export default UserDashboard;
