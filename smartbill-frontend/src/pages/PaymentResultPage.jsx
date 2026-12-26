import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { AlertCircle, CheckCircle2, RefreshCw, ArrowLeft } from "lucide-react";
import paymentService from "../services/paymentService";

function PaymentResultPage() {
  const [searchParams] = useSearchParams();
  const orderId = searchParams.get("order_id") || "";

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!orderId) return undefined;

    let active = true;

    const verifyPayment = async () => {
      setLoading(true);
      setError("");

      try {
        const response = await paymentService.verifyCashfreePayment(orderId);

        if (active) {
          setResult(response);
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              err.response?.data?.detail ||
              "Unable to verify the payment. Please check payment history."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    verifyPayment();

    return () => {
      active = false;
    };
  }, [orderId]);

  const paymentStatus = String(
    result?.payment_status || result?.paymentStatus || "UNKNOWN"
  ).toUpperCase();

  const isSuccessful = paymentStatus === "SUCCESS";

  return (
    <div className="payment-page">
      <div className="payment-page-header">
        <div>
          <span className="payment-eyebrow">ONLINE PAYMENT</span>
          <h2>Payment Verification</h2>
          <p>Confirm the latest status returned by Cashfree.</p>
        </div>
      </div>

      {!orderId && (
        <div className="payment-alert error" role="alert">
          <AlertCircle size={18} />
          Cashfree order ID is missing. Open payment history to verify the order.
        </div>
      )}

      {error && (
        <div className="payment-alert error" role="alert">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {loading && orderId ? (
        <div className="payment-content-card">
          <RefreshCw size={22} />
          Verifying payment...
        </div>
      ) : result ? (
        <div className="payment-content-card">
          <div className={`payment-alert ${isSuccessful ? "success" : "error"}`}>
            {isSuccessful ? <CheckCircle2 size={20} /> : <AlertCircle size={20} />}
            Payment status: {paymentStatus}
          </div>

          <div className="payment-summary-grid">
            <div className="payment-summary-card">
              <span>Order ID</span>
              <strong>{result.order_id || result.orderId || orderId}</strong>
            </div>
            <div className="payment-summary-card">
              <span>Amount</span>
              <strong>
                {result.payment_amount ?? result.paymentAmount ?? "—"}
              </strong>
            </div>
            <div className="payment-summary-card">
              <span>Payment method</span>
              <strong>{result.payment_group || result.paymentGroup || "—"}</strong>
            </div>
            <div className="payment-summary-card">
              <span>Bank reference</span>
              <strong>{result.bank_reference || result.bankReference || "—"}</strong>
            </div>
          </div>
        </div>
      ) : null}

      <Link to="/payments" className="payment-refresh-btn">
        <ArrowLeft size={16} />
        Back to Payments
      </Link>
    </div>
  );
}

export default PaymentResultPage;
