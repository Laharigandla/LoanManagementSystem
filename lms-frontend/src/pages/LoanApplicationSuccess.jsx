import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import "../styles/createCustomer.css";

const LoanApplicationSuccess = ({ applicationData }) => {
  const navigate = useNavigate();

  useEffect(() => {
    // Auto-redirect after 5 seconds
    const timer = setTimeout(() => {
      navigate("/");
    }, 9000);

    return () => clearTimeout(timer);
  }, [navigate]);

  const handleGoHome = () => {
    navigate("/");
  };

  const handleGoToLoans = () => {
    navigate("/loans");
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
            value={3}
            readOnly
            disabled
          />

          <div className="tenure-range" style={{ display: "flex", justifyContent: "space-between" }}>
            <span>KYC Submission</span>
            <span>KYC Verification</span>
            <span className="active-step">Loan Application</span>
          </div>
        </div>

        <div style={{ textAlign: "center", padding: "60px 20px" }}>
          <div style={{ fontSize: "100px", marginBottom: "30px", animation: "bounce 0.6s ease-in-out" }}>
            ✅
          </div>
          
          <style>{`
            @keyframes bounce {
              0%, 100% { transform: scale(1); }
              50% { transform: scale(1.1); }
            }
          `}</style>
          
          <h1 style={{ marginBottom: "15px", fontSize: "36px", color: "#10b981" }}>
            Loan Application Submitted!
          </h1>
          
          <p style={{ fontSize: "18px", color: "#666", marginBottom: "40px", lineHeight: "1.6" }}>
            Your loan application has been successfully submitted. 
          </p>

          <div style={{ 
            marginBottom: "40px", 
            padding: "25px", 
            background: "#f0fdf4", 
            border: "2px solid #10b981",
            borderRadius: "12px",
            textAlign: "left"
          }}>
            <h3 style={{ marginBottom: "15px", fontSize: "18px", color: "#047857" }}>
              📊 Application Details
            </h3>
            <div style={{ color: "#666", lineHeight: "2", fontSize: "15px" }}>
              <p><strong>Customer ID:</strong> {applicationData?.customerId}</p>
              <p><strong>Customer Name:</strong> {applicationData?.customerName}</p>
              <p><strong>Requested Amount:</strong> ₹{applicationData?.requestedAmount?.toLocaleString()}</p>
              <p><strong>Loan Purpose:</strong> {applicationData?.purpose}</p>
              <p><strong>Loan Tenure:</strong> {applicationData?.requestedTenure} months</p>
              <p><strong>Status:</strong> <span style={{
                padding: "4px 12px",
                borderRadius: "12px",
                background: "#d4edda",
                color: "#155724",
                fontWeight: "bold"
              }}>SUBMITTED</span></p>
            </div>
          </div>

          <div style={{ 
            marginBottom: "40px", 
            display: "flex", 
            gap: "15px", 
            justifyContent: "center",
            flexWrap: "wrap"
          }}>
            <button
              onClick={handleGoToLoans}
              style={{
                padding: "15px 40px",
                fontSize: "16px",
                fontWeight: "bold",
                background: "#10b981",
                color: "white",
                border: "none",
                borderRadius: "8px",
                cursor: "pointer",
                transition: "all 0.3s",
                boxShadow: "0 4px 6px rgba(0,0,0,0.1)"
              }}
              onMouseOver={(e) => {
                e.target.style.background = "#059669";
              }}
              onMouseOut={(e) => {
                e.target.style.background = "#10b981";
              }}
            >
              🏦 Explore More Loans
            </button>

            <button
              onClick={handleGoHome}
              style={{
                padding: "15px 40px",
                fontSize: "16px",
                fontWeight: "bold",
                background: "#6b7280",
                color: "white",
                border: "none",
                borderRadius: "8px",
                cursor: "pointer",
                transition: "all 0.3s",
                boxShadow: "0 4px 6px rgba(0,0,0,0.1)"
              }}
              onMouseOver={(e) => {
                e.target.style.background = "#4b5563";
              }}
              onMouseOut={(e) => {
                e.target.style.background = "#6b7280";
              }}
            >
              🏠 Go to Home
            </button>
          </div>

          <div style={{ 
            padding: "20px", 
            background: "#eff6ff", 
            border: "2px solid #3b82f6",
            borderRadius: "8px",
            textAlign: "left"
          }}>
            <h3 style={{ marginBottom: "12px", fontSize: "16px", color: "#1e40af" }}>
              ⏱️ What happens next?
            </h3>
            <ul style={{ 
              paddingLeft: "20px", 
              color: "#1e40af", 
              lineHeight: "2", 
              fontSize: "14px",
              margin: 0
            }}>
              <li>Our team will review your loan application within 2-3 business days</li>
              <li>You'll receive an email notification about the approval status</li>
              <li>If approved, the funds will be credited to your account within 24 hours</li>
              <li>You can track your application status in your dashboard</li>
            </ul>
          </div>

          <div style={{ 
            marginTop: "30px", 
            padding: "12px", 
            background: "#fef3c7", 
            border: "1px solid #fcd34d",
            borderRadius: "8px",
            fontSize: "14px",
            color: "#92400e"
          }}>
            ⏰ Redirecting to home in 5 seconds... Click a button above if you don't want to wait.
          </div>
        </div>
      </div>
    </div>
  );
};

export default LoanApplicationSuccess;
