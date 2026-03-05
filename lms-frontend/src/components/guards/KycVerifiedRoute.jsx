import { useEffect, useState } from "react";
import { Navigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { getKycByCustomerId } from "../../services/kycApi";
import { extractApiData } from "../../utils/apiHelpers";

const KycVerifiedRoute = ({ children }) => {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [verified, setVerified] = useState(false);

  useEffect(() => {
    const checkKyc = async () => {
      try {
        const response = await getKycByCustomerId(user?.customerId);
        const kyc = extractApiData(response);
        const status = String(kyc?.status || "").toUpperCase();
        setVerified(status === "APPROVED" || status === "VERIFIED");
      } catch {
        setVerified(false);
      } finally {
        setLoading(false);
      }
    };

    if (user?.customerId) {
      checkKyc();
      return;
    }

    setLoading(false);
    setVerified(false);
  }, [user?.customerId]);

  if (loading) {
    return <div style={{ padding: "24px" }}>Checking KYC status...</div>;
  }

  if (!verified) {
    return <Navigate to="/create-kyc" replace />;
  }

  return children;
};

export default KycVerifiedRoute;
