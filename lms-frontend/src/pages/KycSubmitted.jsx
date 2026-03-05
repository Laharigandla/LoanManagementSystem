import { useNavigate } from "react-router-dom";
import "../styles/createCustomer.css";
import { Paperclip, ThumbsUp } from "lucide-react";

const KycSubmitted = ({ customerId, onProceedToLoan }) => {
  const navigate = useNavigate();

  const handleGoToOverview = () => {
    navigate("/admin/kyc-review");
  };

  const handleProceedToLoan = () => {
    if (onProceedToLoan) {
      onProceedToLoan();
    }
  };

  const handleGoHome = () => {
    navigate("/");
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

        <div style={{ textAlign: "center", padding: "40px 10px" }}>
          <div style={{marginBottom: "10px" }}>
            <ThumbsUp size={60}/>
          </div>
          
          <h1 style={{ marginBottom: "15px", fontSize: "32px" }}>KYC Submitted Successfully!</h1>
          
          <p style={{ fontSize: "18px", color: "#666", marginBottom: "10px", lineHeight: "1.6" }}>
            Your KYC has been submitted and is currently under review.
          </p>
          
          <p style={{ fontSize: "16px", color: "#999", marginBottom: "40px", lineHeight: "1.6" }}>
            Our team will review your documents and approve your request shortly. 
            You can check the status in the KYC Overview page.
          </p>

          <div style={{ 
            marginBottom: "40px", 
            display: "flex", 
            gap: "15px", 
            justifyContent: "center",
            flexWrap: "wrap"
          }}>
            <button
              onClick={handleProceedToLoan}
              style={{
                padding: "15px 40px",
                fontSize: "16px",
                fontWeight: "bold",
                background: "#059669",
                color: "white",
                border: "none",
                borderRadius: "8px",
                cursor: "pointer",
                transition: "all 0.3s",
                boxShadow: "0 4px 6px rgba(0,0,0,0.1)"
              }}
              onMouseOver={(e) => {
                e.target.style.background = "#047857";
              }}
              onMouseOut={(e) => {
                e.target.style.background = "#059669";
              }}
            >
              Proceed to Loan Application
            </button>

            <button
              onClick={handleGoToOverview}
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
              Check KYC Status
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
              Back Home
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
              <Paperclip/> What happens next?
            </h3>
            <ul style={{ 
              paddingLeft: "20px", 
              color: "#1e40af", 
              lineHeight: "2", 
              fontSize: "14px",
              margin: 0
            }}>
              <li>Our admin team will review your submitted documents</li>
              <li>You'll receive a notification once your KYC is approved</li>
              <li>After approval, you can proceed with your loan application</li>
              <li>Check the KYC Overview page regularly for status updates</li>
            </ul>
          </div>

          <div style={{ 
            marginTop: "30px", 
            padding: "15px", 
            background: "#f0fdf4", 
            borderRadius: "8px",
            fontSize: "14px",
            color: "#166534"
          }}>
            <strong>Customer ID:</strong> {customerId}
          </div>
        </div>
      </div>
    </div>
  );
};

export default KycSubmitted;

