import { X, Calendar, CreditCard, Building2, User, FileText, AlertCircle, CheckCircle2, Clock, XCircle } from "lucide-react";
import "../styles/disbursementModal.css";

const DisbursementModal = ({ disbursement, onClose }) => {
  if (!disbursement) return null;

  const getStatusInfo = (status) => {
    const statusMap = {
      PENDING: { icon: <Clock size={20} />, color: "#f59e0b", label: "Pending Approval" },
      APPROVED: { icon: <CheckCircle2 size={20} />, color: "#10b981", label: "Approved" },
      PROCESSING: { icon: <Clock size={20} />, color: "#3b82f6", label: "Processing" },
      DISBURSED: { icon: <CheckCircle2 size={20} />, color: "#059669", label: "Disbursed" },
      FAILED: { icon: <XCircle size={20} />, color: "#ef4444", label: "Failed" },
      CANCELLED: { icon: <XCircle size={20} />, color: "#6b7280", label: "Cancelled" },
      REJECTED: { icon: <XCircle size={20} />, color: "#dc2626", label: "Rejected" }
    };
    return statusMap[status] || statusMap.PENDING;
  };

  const statusInfo = getStatusInfo(disbursement.status);

  return (
    <div className="disbursement-modal-overlay" onClick={onClose}>
      <div className="disbursement-modal" onClick={(e) => e.stopPropagation()}>
        <div className="disbursement-modal-header">
          <div className="disbursement-modal-title">
            <CreditCard size={24} />
            <div>
              <h2>Disbursement Details</h2>
              <p className="disbursement-id">ID: {disbursement.disbursementId}</p>
            </div>
          </div>
          <button className="disbursement-modal-close" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div className="disbursement-modal-body">
          {/* Status Section */}
          <div className="disbursement-status-section">
            <div className="disbursement-status-badge" style={{ backgroundColor: `${statusInfo.color}15`, color: statusInfo.color }}>
              {statusInfo.icon}
              <span>{statusInfo.label}</span>
            </div>
            {disbursement.failureReason && (
              <div className="disbursement-error-message">
                <AlertCircle size={16} />
                <span>{disbursement.failureReason}</span>
              </div>
            )}
          </div>

          {/* Amount & Mode */}
          <div className="disbursement-info-grid">
            <div className="disbursement-info-card highlight">
              <div className="disbursement-info-label">
                <CreditCard size={16} />
                <span>Disbursement Amount</span>
              </div>
              <div className="disbursement-info-value amount">
                ₹{Number(disbursement.amount).toLocaleString("en-IN")}
              </div>
            </div>

            <div className="disbursement-info-card">
              <div className="disbursement-info-label">
                <FileText size={16} />
                <span>Mode</span>
              </div>
              <div className="disbursement-info-value">{disbursement.mode}</div>
            </div>
          </div>

          {/* Bank Details */}
          <div className="disbursement-section">
            <h3 className="disbursement-section-title">
              <Building2 size={18} />
              Bank Account Details
            </h3>
            <div className="disbursement-details-grid">
              <div className="disbursement-detail-row">
                <span className="detail-label">Account Holder</span>
                <span className="detail-value">{disbursement.accountHolderName || "—"}</span>
              </div>
              <div className="disbursement-detail-row">
                <span className="detail-label">Account Number</span>
                <span className="detail-value mono">{disbursement.accountNumber || "—"}</span>
              </div>
              <div className="disbursement-detail-row">
                <span className="detail-label">IFSC Code</span>
                <span className="detail-value mono">{disbursement.ifscCode || "—"}</span>
              </div>
              <div className="disbursement-detail-row">
                <span className="detail-label">Bank Name</span>
                <span className="detail-value">{disbursement.bankName || "—"}</span>
              </div>
              {disbursement.branchName && (
                <div className="disbursement-detail-row">
                  <span className="detail-label">Branch</span>
                  <span className="detail-value">{disbursement.branchName}</span>
                </div>
              )}
            </div>
          </div>

          {/* Transaction References */}
          {(disbursement.transactionReference || disbursement.utrNumber) && (
            <div className="disbursement-section">
              <h3 className="disbursement-section-title">
                <FileText size={18} />
                Transaction References
              </h3>
              <div className="disbursement-details-grid">
                {disbursement.transactionReference && (
                  <div className="disbursement-detail-row">
                    <span className="detail-label">Transaction Ref</span>
                    <span className="detail-value mono">{disbursement.transactionReference}</span>
                  </div>
                )}
                {disbursement.utrNumber && (
                  <div className="disbursement-detail-row">
                    <span className="detail-label">UTR Number</span>
                    <span className="detail-value mono">{disbursement.utrNumber}</span>
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Dates */}
          <div className="disbursement-section">
            <h3 className="disbursement-section-title">
              <Calendar size={18} />
              Timeline
            </h3>
            <div className="disbursement-details-grid">
              <div className="disbursement-detail-row">
                <span className="detail-label">Requested Date</span>
                <span className="detail-value">
                  {disbursement.requestedDate 
                    ? new Date(disbursement.requestedDate).toLocaleDateString("en-IN") 
                    : "—"}
                </span>
              </div>
              {disbursement.approvedDate && (
                <div className="disbursement-detail-row">
                  <span className="detail-label">Approved Date</span>
                  <span className="detail-value">
                    {new Date(disbursement.approvedDate).toLocaleDateString("en-IN")}
                  </span>
                </div>
              )}
              {disbursement.disbursedDate && (
                <div className="disbursement-detail-row">
                  <span className="detail-label">Disbursed Date</span>
                  <span className="detail-value">
                    {new Date(disbursement.disbursedDate).toLocaleDateString("en-IN")}
                  </span>
                </div>
              )}
            </div>
          </div>

          {/* Approval/Rejection Info */}
          {(disbursement.approvedBy || disbursement.rejectedBy) && (
            <div className="disbursement-section">
              <h3 className="disbursement-section-title">
                <User size={18} />
                Approval Information
              </h3>
              <div className="disbursement-details-grid">
                {disbursement.approvedBy && (
                  <div className="disbursement-detail-row">
                    <span className="detail-label">Approved By</span>
                    <span className="detail-value">{disbursement.approvedBy}</span>
                  </div>
                )}
                {disbursement.rejectedBy && (
                  <div className="disbursement-detail-row">
                    <span className="detail-label">Rejected By</span>
                    <span className="detail-value">{disbursement.rejectedBy}</span>
                  </div>
                )}
                {disbursement.rejectionReason && (
                  <div className="disbursement-detail-row full-width">
                    <span className="detail-label">Rejection Reason</span>
                    <span className="detail-value error">{disbursement.rejectionReason}</span>
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Remarks */}
          {disbursement.remarks && (
            <div className="disbursement-section">
              <h3 className="disbursement-section-title">
                <FileText size={18} />
                Remarks
              </h3>
              <p className="disbursement-remarks">{disbursement.remarks}</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default DisbursementModal;