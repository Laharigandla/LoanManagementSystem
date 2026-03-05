import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AlertTriangle } from "lucide-react";
import "../styles/paymentStatus.css";
 
const PaymentCancelled = () => {
  const navigate = useNavigate();
  const [secondsLeft, setSecondsLeft] = useState(4);
 
  useEffect(() => {
    const timer = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          navigate("/user-dashboard?tab=loans", { replace: true });
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(timer);
  }, [navigate]);
 
  return (
    <section className="paystat-page">
      <div className="paystat-card">
        <AlertTriangle size={44} />
        <h1>Payment Cancelled</h1>
        <p>You cancelled the Stripe payment. No EMI update was made.</p>
        <p>Redirecting to dashboard in {secondsLeft}s...</p>
      </div>
    </section>
  );
};
 
export default PaymentCancelled;