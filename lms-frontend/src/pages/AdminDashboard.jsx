import { useEffect, useMemo, useState } from "react";
import { FileStack, FileText, Shield, TrendingUp, UserCheck, Users, XCircle } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { getAllApplicationsList } from "../services/applicationApi";
import { getAllKycs } from "../services/kycApi";
import { getAllLoans } from "../services/api";
import { getAllDisbursements } from "../services/disbursementApi";
import { getAllTransactions } from "../services/transactionApi";
import { getAuditLogs } from "../services/auditApi";
import { extractApiData, extractList } from "../utils/apiHelpers";
import AdminLayout from "../components/AdminLayout";
import "../styles/adminDashboard.css";

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");

const AdminDashboard = () => {
  const navigate = useNavigate();
  const [applications, setApplications] = useState([]);
  const [kycs, setKycs] = useState([]);
  const [loans, setLoans] = useState([]);
  const [disbursements, setDisbursements] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [auditTotal, setAuditTotal] = useState(0);

  useEffect(() => {
    const loadAllTransactions = async () => {
      const size = 200;
      let page = 0;
      let all = [];
      while (page < 50) {
        const response = await getAllTransactions(page, size);
        const payload = extractApiData(response);
        const chunk = extractList(payload);
        if (!chunk.length) break;
        all = all.concat(chunk);
        const totalPages = Number(payload?.totalPages || payload?.pagination?.totalPages || 0);
        page += 1;
        if (totalPages && page >= totalPages) break;
        if (chunk.length < size) break;
      }
      return all;
    };

    const load = async () => {
      try {
        const [applicationRes, kycRes, loansRes, disbursementRes, allTransactions, auditRes] = await Promise.all([
          getAllApplicationsList(),
          getAllKycs(),
          getAllLoans(),
          getAllDisbursements(),
          loadAllTransactions(),
          getAuditLogs({ page: 0, size: 1, sort: "timestamp,desc" }),
        ]);
        setApplications(extractList(extractApiData(applicationRes)));
        setKycs(extractList(extractApiData(kycRes)));
        setLoans(extractList(extractApiData(loansRes)));
        setDisbursements(extractList(extractApiData(disbursementRes)));
        setTransactions(allTransactions);
        setAuditTotal(Number(auditRes?.logs?.totalElements || 0));
      } catch {
        setApplications([]);
        setKycs([]);
        setLoans([]);
        setDisbursements([]);
        setTransactions([]);
        setAuditTotal(0);
      }
    };

    load();
  }, []);

  const overviewCards = useMemo(
    () => [
      {
        id: "total-loans",
        title: "Total Loans",
        value: loans.length,
        icon: <FileStack size={28} />,
        link: "/admin/portfolio",
        gradient: "linear-gradient(135deg, #00c28e 0%, #10b981 100%)",
      },
      {
        id: "loans-in-review",
        title: "Loans In Review",
        value: applications.filter((item) => ["PENDING", "UNDER_REVIEW"].includes(item.status)).length,
        icon: <FileText size={28} />,
        link: "/admin/loan-review",
        gradient: "linear-gradient(135deg, #3b82f6 0%, #2563eb 100%)",
      },
      {
        id: "kyc-pending",
        title: "KYC Pending",
        value: kycs.filter((item) => ["SUBMITTED", "UNDER_REVIEW", "PENDING"].includes(String(item.status || "").toUpperCase())).length,
        icon: <UserCheck size={28} />,
        link: "/admin/kyc-review",
        gradient: "linear-gradient(135deg, #f59e0b 0%, #d97706 100%)",
      },
      {
        id: "total-disbursed",
        title: "Total Disbursed",
        value: disbursements
          .filter((item) => ["DISBURSED", "PROCESSED"].includes(String(item.status || "").toUpperCase()))
          .reduce((sum, item) => sum + Number(item.amount || 0), 0),
        isCurrency: true,
        icon: <TrendingUp size={28} />,
        link: "/admin/disbursements",
        gradient: "linear-gradient(135deg, #0ea5e9 0%, #0369a1 100%)",
      },
      {
        id: "recovered-amount",
        title: "Recovered Amount",
        value: transactions
          .filter((item) =>
            ["SUCCESS", "SUCCESSFUL", "COMPLETED", "SETTLED"].includes(String(item.status || "").toUpperCase())
          )
          .reduce((sum, item) => sum + Number(item.amount || item.paidAmount || item.emiAmount || 0), 0),
        isCurrency: true,
        icon: <TrendingUp size={28} />,
        link: "/admin/repayments",
        gradient: "linear-gradient(135deg, #14b8a6 0%, #0f766e 100%)",
      },
      {
        id: "active-loans",
        title: "Active Loans",
        value: loans.filter((item) => item.status === "ACTIVE").length,
        icon: <Users size={28} />,
        link: "/admin/portfolio",
        gradient: "linear-gradient(135deg, #8b5cf6 0%, #6d28d9 100%)",
      },
      {
        id: "rejected-loans",
        title: "Rejected Loans",
        value: applications.filter((item) => item.status === "REJECTED").length,
        icon: <XCircle size={28} />,
        link: "/admin/loan-review",
        gradient: "linear-gradient(135deg, #ef4444 0%, #b91c1c 100%)",
      },
      {
        id: "audit-logs",
        title: "Audit Logs",
        value: auditTotal,
        icon: <Shield size={28} />,
        link: "/admin/audit-logs",
        gradient: "linear-gradient(135deg, #0f766e 0%, #115e59 100%)",
      },
    ],
    [applications, kycs, loans, disbursements, transactions, auditTotal]
  );

  return (
    <AdminLayout title="Operations Control Center" subtitle="Admin overview summary">
      <div className="dashboard-container">
        <div className="cards-grid">
          {overviewCards.map((card) => (
            <button
              key={card.id}
              type="button"
              className="dashboard-card dashboard-overview-card"
              style={{ "--card-gradient": card.gradient }}
              onClick={() => navigate(card.link)}
            >
              <div className="card-header">
                <div className="icon-wrapper">{card.icon}</div>
                <div className="card-badge">
                  <span className="badge-count">{card.isCurrency ? `Rs ${formatInr(card.value)}` : card.value}</span>
                </div>
              </div>

              <div className="card-body">
                <h3 className="card-title">{card.title}</h3>
                <p className="card-description">Click to open</p>
              </div>

              <div className="card-background-gradient" />
            </button>
          ))}
        </div>
      </div>
    </AdminLayout>
  );
};

export default AdminDashboard;
