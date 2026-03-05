import { useState, useEffect } from "react";
import {
  Receipt,
  CheckCircle2,
  XCircle,
  Clock,
  AlertCircle,
  ChevronDown,
  ChevronUp,
} from "lucide-react";
import { getTransactionsByLoanId } from "../services/transactionApi";
import "../styles/userTransactionsPage.css";

const extractList = (payload) => {
  if (Array.isArray(payload)) return payload;
  if (Array.isArray(payload?.content)) return payload.content;
  if (Array.isArray(payload?.items)) return payload.items;
  return [];
};

const TransactionHistory = ({ loanId }) => {
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [expanded, setExpanded] = useState({});

  useEffect(() => {
    if (loanId) {
      fetchTransactions();
    } else {
      setTransactions([]);
      setLoading(false);
    }
  }, [loanId]);

  const fetchTransactions = async () => {
    try {
      setLoading(true);
      setError("");
      const response = await getTransactionsByLoanId(loanId);
      const payload = response?.data?.data ?? response?.data;
      setTransactions(extractList(payload));
    } catch (err) {
      setError("Failed to load transaction history");
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const getStatusInfo = (status) => {
    const statusMap = {
      INITIATED: { icon: <Clock size={16} />, color: "#f59e0b", label: "Initiated" },
      SUCCESS: { icon: <CheckCircle2 size={16} />, color: "#10b981", label: "Success" },
      FAILED: { icon: <XCircle size={16} />, color: "#ef4444", label: "Failed" },
      RETRY_PENDING: { icon: <Clock size={16} />, color: "#fb923c", label: "Retry Pending" },
      REVERSED: { icon: <AlertCircle size={16} />, color: "#6b7280", label: "Reversed" },
    };
    return statusMap[status] || statusMap.INITIATED;
  };

  const toggleExpand = (txnId) => {
    setExpanded((prev) => ({ ...prev, [txnId]: !prev[txnId] }));
  };

  if (loading) {
    return (
      <div className="txn-loading">
        <div className="txn-loader"></div>
        <p>Loading transactions...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="txn-error">
        <AlertCircle size={24} />
        <p>{error}</p>
      </div>
    );
  }

  if (transactions.length === 0) {
    return (
      <div className="txn-empty">
        <Receipt size={48} />
        <p>No transactions yet</p>
        <span>Your payment history will appear here</span>
      </div>
    );
  }

  return (
    <div className="txn-history">
      <div className="txn-header">
        <Receipt size={20} />
        <h3>Transaction History</h3>
        <span className="txn-count">{transactions.length}</span>
      </div>

      <div className="txn-list">
        {transactions.map((txn) => {
          const statusInfo = getStatusInfo(txn.status);
          const isExpanded = expanded[txn.transactionId];

          return (
            <div key={txn.transactionId} className="txn-card">
              <div className="txn-card-header" onClick={() => toggleExpand(txn.transactionId)}>
                <div className="txn-card-left">
                  <div className="txn-icon" style={{ backgroundColor: `${statusInfo.color}15`, color: statusInfo.color }}>
                    {statusInfo.icon}
                  </div>
                  <div className="txn-info">
                    <p className="txn-amount">{"\u20B9"}{Number(txn.amount || 0).toLocaleString("en-IN")}</p>
                    <p className="txn-date">
                      {txn.transactionDate
                        ? new Date(txn.transactionDate).toLocaleDateString("en-IN", {
                            day: "numeric",
                            month: "short",
                            year: "numeric",
                          })
                        : "-"}
                    </p>
                  </div>
                </div>

                <div className="txn-card-right">
                  <span className="txn-status" style={{ backgroundColor: `${statusInfo.color}15`, color: statusInfo.color }}>
                    {statusInfo.label}
                  </span>
                  <button className="txn-expand-btn">
                    {isExpanded ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
                  </button>
                </div>
              </div>

              {isExpanded && (
                <div className="txn-card-body">
                  <div className="txn-details-grid">
                    <div className="txn-detail">
                      <span className="txn-detail-label">Transaction ID</span>
                      <span className="txn-detail-value mono">{txn.transactionId || "-"}</span>
                    </div>

                    <div className="txn-detail">
                      <span className="txn-detail-label">Payment Mode</span>
                      <span className="txn-detail-value">{txn.mode || "-"}</span>
                    </div>

                    {txn.paymentGatewayReference && (
                      <div className="txn-detail">
                        <span className="txn-detail-label">Gateway Ref</span>
                        <span className="txn-detail-value mono">{txn.paymentGatewayReference}</span>
                      </div>
                    )}

                    {txn.bankReference && (
                      <div className="txn-detail">
                        <span className="txn-detail-label">Bank Ref</span>
                        <span className="txn-detail-value mono">{txn.bankReference}</span>
                      </div>
                    )}

                    {txn.failureReason && (
                      <div className="txn-detail full-width">
                        <span className="txn-detail-label">Failure Reason</span>
                        <span className="txn-detail-value error">{txn.failureReason}</span>
                      </div>
                    )}

                    {txn.remarks && (
                      <div className="txn-detail full-width">
                        <span className="txn-detail-label">Remarks</span>
                        <span className="txn-detail-value">{txn.remarks}</span>
                      </div>
                    )}
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};

export default TransactionHistory;
