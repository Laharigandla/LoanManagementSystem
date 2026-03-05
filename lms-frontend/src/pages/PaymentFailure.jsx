import { useMemo } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { XCircle } from "lucide-react";
import "../styles/paymentStatus.css";

const PaymentFailure = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const details = useMemo(() => {
    const reason = params.get("reason");
    const message = params.get("message");
    const error = params.get("error");
    const failureReason = params.get("failure_reason");
    const failureCode = params.get("failure_code");
    const paymentIntentStatus = params.get("payment_intent_status");
    const stripeResult = params.get("stripeResult");

    const cancelled = stripeResult === "cancelled" || paymentIntentStatus === "canceled";
    const heading = cancelled ? "Payment Cancelled" : "Payment Failed";
    const finalMessage =
      reason ||
      message ||
      error ||
      failureReason ||
      (cancelled
        ? "Payment was cancelled on Stripe checkout."
        : "Payment failed or was not completed. Please retry.");

    return {
      heading,
      message: finalMessage,
      cancelled,
      failureCode,
      paymentIntentStatus,
    };
  }, [params]);

  return (
    <section className="paystat-page">
      <div className="paystat-card">
        <XCircle size={44} />
        <h1>{details.heading}</h1>
        <p>{details.message}</p>
        {details.failureCode ? <p className="paystat-detail">Failure code: {details.failureCode}</p> : null}
        {details.paymentIntentStatus ? <p className="paystat-detail">Intent status: {details.paymentIntentStatus}</p> : null}

        <div className="paystat-actions">
          <button type="button" onClick={() => navigate("/user-dashboard?tab=loans")}>
            Retry Payment
          </button>
          <button type="button" className="secondary" onClick={() => navigate("/user-dashboard?tab=loans", { replace: true })}>
            Go Back to Dashboard
          </button>
        </div>
      </div>
    </section>
  );
};
export default PaymentFailure;
