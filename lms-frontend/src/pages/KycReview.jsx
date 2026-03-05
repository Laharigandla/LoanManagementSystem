import { useState, useEffect } from "react";
import { getKycByCustomerId, updateKycStatus } from "../services/kycApi";
import "../styles/createCustomer.css";

const KycReview = ({ customerId, onKycApproved, onKycRejected }) => {
  const [kycStatus, setKycStatus] = useState("SUBMITTED");
  const [kycId, setKycId] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [approving, setApproving] = useState(false);

  // Poll KYC status every 3 seconds
  useEffect(() => {
    const checkKycStatus = async () => {
      try {
        setLoading(true);
        const response = await getKycByCustomerId(customerId);
        const kyc = response.data;
        
        setKycId(kyc.id);
        setKycStatus(kyc.status);
        
        // If KYC is verified, notify parent component
        if (kyc.status === "VERIFIED") {
          setLoading(false);
          setTimeout(() => {
            alert("🎉 Congratulations! Your KYC has been verified. You can now proceed with your loan application.");
            if (onKycApproved) {
              onKycApproved();
            }
          }, 1000);
        } else if (kyc.status === "REJECTED") {
          setLoading(false);
          setError("Your KYC has been rejected. Please contact support.");
        } else {
          setLoading(false);
        }
      } catch (err) {
        console.error("Error checking KYC status:", err);
        setError("Failed to check KYC status. Please refresh the page.");
        setLoading(false);
      }
    };

    // Check immediately
    checkKycStatus();

    // Then check every 3 seconds
    const interval = setInterval(checkKycStatus, 3000);

    // Cleanup on unmount
    return () => clearInterval(interval);
  }, [customerId, onKycApproved]);

  const handleApprove = async () => {
    if (!kycId) {
      alert("KYC ID not found. Please refresh the page.");
      return;
    }

    try {
      setApproving(true);
      setError("");
      
      await updateKycStatus(kycId, "VERIFIED");
      
      setKycStatus("VERIFIED");
      alert("KYC Approved Successfully!");
      
      // Wait a bit then redirect
      setTimeout(() => {
        if (onKycApproved) {
          onKycApproved();
        }
      }, 1500);
      
    } catch (err) {
      console.error("Error approving KYC:", err);
      setError(err.response?.data?.message || "Failed to approve KYC. Please try again.");
      setApproving(false);
    }
  };

  const handleReject = async () => {
    if (!kycId) {
      alert("KYC ID not found. Please refresh the page.");
      return;
    }

    const confirmReject = window.confirm("Are you sure you want to reject this KYC?");
    if (!confirmReject) return;

    try {
      setApproving(true);
      setError("");
      
      await updateKycStatus(kycId, "REJECTED");
      
      setKycStatus("REJECTED");
      setError("KYC has been rejected.");
      alert("KYC Rejected");
      
      // Notify parent about rejection
      if (onKycRejected) {
        setTimeout(() => {
          onKycRejected();
        }, 1500);
      } else {
        setApproving(false);
      }
      
    } catch (err) {
      console.error("Error rejecting KYC:", err);
      setError(err.response?.data?.message || "Failed to reject KYC. Please try again.");
      setApproving(false);
    }
  };

  const getStatusMessage = () => {
    switch (kycStatus) {
      case "SUBMITTED":
      case "PENDING":
        return "KYC is pending review";
      case "UNDER_REVIEW":
        return "KYC is under review";
      case "VERIFIED":
        return "KYC Verified! Redirecting to loan application...";
      case "REJECTED":
        return "KYC has been rejected";
      default:
        return "Checking KYC status...";
    }
  };

  const getStatusIcon = () => {
    switch (kycStatus) {
      case "SUBMITTED":
      case "PENDING":
      case "UNDER_REVIEW":
        return "⏳";
      case "VERIFIED":
        return "✅";
      case "REJECTED":
        return "❌";
      default:
        return "⏳";
    }
  };

  return (
    <div className="form-body">
      <div className="loan-application-form">
        
        <div className="step-slider">
          <input
            type="range"
            name="stepSlider"
            min="1"
            max="3"
            step="1"
            className="slider steps"
            value={2}
            readOnly
            disabled
          />

          <div className="tenure-range" style={{ display: "flex", justifyContent: "space-between" }}>
            <span>KYC Submission</span>
            <span className="active-step">KYC Verification</span>
            <span>Loan Application</span>
          </div>
        </div>

        <div style={{ textAlign: "center", padding: "40px 20px" }}>
          <div style={{ fontSize: "64px", marginBottom: "20px" }}>
            {getStatusIcon()}
          </div>
          
          <h1 style={{ marginBottom: "10px" }}>KYC Verification</h1>
          
          <p style={{ fontSize: "18px", color: "#666", marginBottom: "30px" }}>
            {getStatusMessage()}
          </p>

          {/* Approval/Rejection Buttons */}
          {(kycStatus === "SUBMITTED" || kycStatus === "PENDING" || kycStatus === "UNDER_REVIEW") && (
            <div style={{ 
              marginBottom: "30px", 
              display: "flex", 
              gap: "15px", 
              justifyContent: "center",
              flexWrap: "wrap"
            }}>
              <button
                onClick={handleApprove}
                disabled={approving}
                style={{
                  padding: "15px 40px",
                  fontSize: "16px",
                  fontWeight: "bold",
                  background: "#28a745",
                  color: "white",
                  border: "none",
                  borderRadius: "8px",
                  cursor: approving ? "not-allowed" : "pointer",
                  opacity: approving ? 0.6 : 1,
                  transition: "all 0.3s",
                  boxShadow: "0 4px 6px rgba(0,0,0,0.1)"
                }}
                onMouseOver={(e) => {
                  if (!approving) e.target.style.background = "#218838";
                }}
                onMouseOut={(e) => {
                  if (!approving) e.target.style.background = "#28a745";
                }}
              >
                {approving ? "Processing..." : "Approve KYC"}
              </button>

              <button
                onClick={handleReject}
                disabled={approving}
                style={{
                  padding: "15px 40px",
                  fontSize: "16px",
                  fontWeight: "bold",
                  background: "#dc3545",
                  color: "white",
                  border: "none",
                  borderRadius: "8px",
                  cursor: approving ? "not-allowed" : "pointer",
                  opacity: approving ? 0.6 : 1,
                  transition: "all 0.3s",
                  boxShadow: "0 4px 6px rgba(0,0,0,0.1)"
                }}
                onMouseOver={(e) => {
                  if (!approving) e.target.style.background = "#c82333";
                }}
                onMouseOut={(e) => {
                  if (!approving) e.target.style.background = "#dc3545";
                }}
              >
                {approving ? "Processing..." : "Reject KYC"}
              </button>
            </div>
          )}

          {(kycStatus === "SUBMITTED" || kycStatus === "PENDING" || kycStatus === "UNDER_REVIEW") && !approving && (
            <div style={{ marginBottom: "20px" }}>
              <div className="spinner" style={{
                border: "4px solid #f3f3f3",
                borderTop: "4px solid #007bff",
                borderRadius: "50%",
                width: "40px",
                height: "40px",
                animation: "spin 1s linear infinite",
                margin: "0 auto"
              }}></div>
              <style>{`
                @keyframes spin {
                  0% { transform: rotate(0deg); }
                  100% { transform: rotate(360deg); }
                }
              `}</style>
            </div>
          )}

          {error && (
            <div style={{ 
              color: kycStatus === "REJECTED" ? "#dc3545" : "#856404", 
              padding: "15px", 
              background: kycStatus === "REJECTED" ? "#f8d7da" : "#fff3cd", 
              borderRadius: "4px",
              marginTop: "20px",
              border: `1px solid ${kycStatus === "REJECTED" ? "#f5c6cb" : "#ffeeba"}`
            }}>
              {error}
            </div>
          )}

          <div style={{ 
            marginTop: "30px", 
            padding: "20px", 
            background: "#f8f9fa", 
            borderRadius: "8px",
            textAlign: "left"
          }}>
            <h3 style={{ marginBottom: "10px", fontSize: "16px" }}>📋 KYC Details</h3>
            <div style={{ color: "#666", lineHeight: "1.8" }}>
              <p><strong>Customer ID:</strong> {customerId}</p>
              <p><strong>KYC ID:</strong> {kycId || "Loading..."}</p>
              <p><strong>Status:</strong> <span style={{
                padding: "4px 12px",
                borderRadius: "12px",
                background: kycStatus === "VERIFIED" ? "#d4edda" : 
                           kycStatus === "REJECTED" ? "#f8d7da" : "#fff3cd",
                color: kycStatus === "VERIFIED" ? "#155724" : 
                       kycStatus === "REJECTED" ? "#721c24" : "#856404",
                fontWeight: "bold"
              }}>{kycStatus}</span></p>
            </div>
          </div>

          {(kycStatus === "SUBMITTED" || kycStatus === "PENDING" || kycStatus === "UNDER_REVIEW") && (
            <div style={{ 
              marginTop: "20px", 
              padding: "15px", 
              background: "#d1ecf1", 
              border: "1px solid #bee5eb",
              borderRadius: "8px",
              textAlign: "left"
            }}>
              <h3 style={{ marginBottom: "10px", fontSize: "14px", color: "#0c5460" }}>
                Instructions
              </h3>
              <ul style={{ paddingLeft: "20px", color: "#0c5460", lineHeight: "1.8", fontSize: "14px" }}>
                <li>Review the KYC details above</li>
                <li>Click <strong>"Approve KYC"</strong> to verify and proceed</li>
                <li>Click <strong>"Reject KYC"</strong> if documents are invalid</li>
                <li>The page will auto-update after your action</li>
              </ul>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default KycReview;