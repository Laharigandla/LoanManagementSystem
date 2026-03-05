import { useEffect, useRef, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { CheckCircle2, Loader2, XCircle } from "lucide-react";
import { createForeclosure } from "../services/foreclosureApi";
import { getCheckoutSessionStatus } from "../services/paymentApi";
import { processPayment } from "../services/transactionApi";
import { extractApiData, extractErrorMessage } from "../utils/apiHelpers";
import "../styles/paymentStatus.css";
 
const REDIRECT_SECONDS = 5;
 
const PaymentSuccess = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [status, setStatus] = useState("processing");
  const [message, setMessage] = useState("Verifying payment...");
  const [secondsLeft, setSecondsLeft] = useState(REDIRECT_SECONDS);
  const startedRef = useRef(false);
 
  useEffect(() => {
    if (startedRef.current) return;
    startedRef.current = true;
 
    const sessionId = params.get("session_id");
    const scheduleId = params.get("scheduleId");
    const loanIdFromQuery = params.get("loanId");
    const purpose = params.get("purpose");
    const amountParam = params.get("amount");

    if (!sessionId) {
      setStatus("error");
      setMessage("Stripe returned incomplete payment data.");
      return;
    }
 
    const finalize = async () => {
      try {
        const statusRes = await getCheckoutSessionStatus(sessionId);
        const session = extractApiData(statusRes);
 
        if (session?.paymentStatus !== "paid") {
          setStatus("error");
          setMessage(`Payment not completed (status: ${session?.paymentStatus || "unknown"}).`);
          return;
        }

        const effectiveScheduleId = scheduleId || session?.scheduleId;
        const effectiveLoanId = session?.loanId || loanIdFromQuery;
        const effectiveAmount = Number(amountParam || session?.amount || 0);

        if (effectiveScheduleId) {
          try {
            const txnRes = await processPayment(
              {
                scheduleId: effectiveScheduleId,
                amount: effectiveAmount,
                mode: "UPI",
                paymentGatewayReference: session?.paymentIntentId || sessionId,
                bankReference: sessionId,
                remarks: "Stripe Checkout EMI payment",
              },
              `stripe-session-${sessionId}`
            );
            const txn = extractApiData(txnRes);

            if (txn?.status === "SUCCESS") {
              setStatus("success");
              setMessage("Payment successful. EMI and progress are updated.");
            } else {
              setStatus("success");
              setMessage("Payment received. Dashboard will refresh the latest EMI status shortly.");
            }
          } catch {
            // Webhook processing may complete before/without explicit finalize call.
            setStatus("success");
            setMessage("Payment received. Dashboard will refresh the latest EMI status shortly.");
          }
          return;
        }

        const foreclosureFlow = !effectiveScheduleId && (purpose === "FORECLOSURE" || !!effectiveLoanId);

        if (foreclosureFlow && effectiveLoanId) {
          try {
            await createForeclosure({
              loanId: effectiveLoanId,
              amount: effectiveAmount,
              paymentMode: "UPI",
              remarks: "Stripe foreclosure payment",
            });
            setStatus("success");
            setMessage("Foreclosure payment successful. Loan closure is updated.");
          } catch (error) {
            const errMessage = extractErrorMessage(error, "");
            if (
              errMessage.includes("No pending schedules found for foreclosure") ||
              errMessage.includes("Current status: CLOSED")
            ) {
              setStatus("success");
              setMessage("Foreclosure payment received. Loan is already closed.");
            } else {
              setStatus("success");
              setMessage("Payment received. Foreclosure sync will reflect shortly on dashboard.");
            }
          }
        } else {
          setStatus("success");
          setMessage("Payment received. Dashboard will refresh the latest EMI status shortly.");
        }
      } catch (err) {
        setStatus("success");
        setMessage(extractErrorMessage(err, "Payment received. Redirecting to dashboard for status sync."));
      }
    };
 
    finalize();
  }, [params]);
 
  useEffect(() => {
    if (status === "processing") return;

    const timer = setInterval(() => {
      setSecondsLeft((prev) => Math.max(prev - 1, 0));
    }, 1000);

    return () => clearInterval(timer);
  }, [status]);

  useEffect(() => {
    if (status === "processing" || secondsLeft > 0) return;
    navigate("/user-dashboard?tab=loans&paymentUpdated=1", { replace: true });
  }, [status, secondsLeft, navigate]);
 
  return (
    <section className="paystat-page">
      <div className="paystat-card">
        {status === "processing" ? <Loader2 className="spin" size={44} /> : null}
        {status === "success" ? <CheckCircle2 size={44} /> : null}
        {status === "error" ? <XCircle size={44} /> : null}
        <h1>{status === "success" ? "Payment Successful" : status === "error" ? "Payment Update Failed" : "Processing Payment"}</h1>
        <p>{message}</p>
        {status !== "processing" ? <p>Redirecting to dashboard in {secondsLeft}s...</p> : null}
      </div>
    </section>
  );
};
 
export default PaymentSuccess;

