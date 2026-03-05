import { useMemo, useState } from "react";
import { AlertCircle, Loader2 } from "lucide-react";
import { createCheckoutSession } from "../services/paymentApi";
import { extractApiData, extractErrorMessage } from "../utils/apiHelpers";
 
const PaymentModal = ({ schedule, loan, customer, user, onClose }) => {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
 
  const amount = useMemo(() => Number(schedule?.totalDue ?? schedule?.emiAmount ?? 0), [schedule]);
 
  const customerPayload = useMemo(() => {
    const customerId = loan?.customerId || customer?.customerId || user?.customerId || "";
    const customerName = customer?.name || loan?.customerName || user?.name || "";
    const customerEmail = customer?.email || user?.email || "";
    const customerPhone = customer?.phone || customer?.phoneNumber || user?.phoneNumber || "";
    return { customerId, customerName, customerEmail, customerPhone };
  }, [loan, customer, user]);
 
  const openStripeCheckout = async () => {
    if (amount <= 0) {
      setError("Invalid EMI amount. Please refresh and retry.");
      return;
    }
 
    if (!customerPayload.customerId || !customerPayload.customerName || !customerPayload.customerEmail || !customerPayload.customerPhone) {
      setError("Customer profile is incomplete. Update name, email, and phone before payment.");
      return;
    }
 
    if (!/^[6-9]\d{9}$/.test(customerPayload.customerPhone)) {
      setError("Customer phone must be a valid 10-digit number.");
      return;
    }
 
    setLoading(true);
    setError("");
 
    try {
      const payload = {
        customerId: customerPayload.customerId,
        loanId: loan?.loanId,
        emiScheduleId: schedule?.scheduleId,
        amount,
        purpose: "EMI_PAYMENT",
        description: `EMI payment for schedule ${schedule?.emiNumber ?? ""}`.trim(),
        customerName: customerPayload.customerName,
        customerEmail: customerPayload.customerEmail,
        customerPhone: customerPayload.customerPhone,
      };
 
      const response = await createCheckoutSession(payload);
      const session = extractApiData(response);
      if (!session?.url) {
        throw new Error("Stripe checkout URL is not available.");
      }
      window.location.assign(session.url);
    } catch (err) {
      setError(`Payment Failed: ${extractErrorMessage(err, "Unable to open Stripe checkout.")}`);
      setLoading(false);
    }
  };
 
  return (
    <div className="uls-modal-overlay" onClick={onClose}>
      <div className="uls-modal uls-payment-modal" onClick={(event) => event.stopPropagation()}>
        <div className="uls-modal-header">
          <h3>Pay EMI #{schedule?.emiNumber}</h3>
          <button className="uls-modal-close" onClick={onClose}>x</button>
        </div>
        <div className="uls-modal-body">
          <div className="uls-payment-form">
            <div className="uls-payment-grid">
              <label>
                Amount
                <input type="text" value={`Rs ${amount.toLocaleString("en-IN")}`} readOnly />
              </label>
              <label>
                Loan ID
                <input type="text" value={loan?.loanId || "-"} readOnly />
              </label>
            </div>
 
            <p className="uls-payment-state info">
              You will be redirected to Stripe's secure hosted payment page.
            </p>
 
            {loading ? (
              <p className="uls-payment-state info"><Loader2 size={14} /> Redirecting to Stripe...</p>
            ) : null}
            {error ? (
              <p className="uls-payment-state error"><AlertCircle size={14} /> {error}</p>
            ) : null}
 
            <div className="uls-payment-actions">
              <button type="button" className="secondary" onClick={onClose} disabled={loading}>Cancel</button>
              <button type="button" onClick={openStripeCheckout} disabled={loading}>
                {loading ? "Opening..." : error ? "Retry Payment" : "Pay EMI"}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
 
export default PaymentModal;
