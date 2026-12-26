import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { AlertCircle, CheckCircle2, RefreshCw, ArrowLeft } from "lucide-react";
import subscriptionService from "../services/subscriptionService";

function SubscriptionResultPage() {
  const [subscription, setSubscription] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadSubscription = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const response = await subscriptionService.getCurrent();
      setSubscription(response || null);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          err.response?.data?.detail ||
          "Unable to retrieve the latest subscription status."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const fetchSubscription = async () => {
      try {
        const response = await subscriptionService.getCurrent();

        if (active) {
          setSubscription(response || null);
          setError("");
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              err.response?.data?.detail ||
              "Unable to retrieve the latest subscription status."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchSubscription();

    return () => {
      active = false;
    };
  }, []);

  const status = String(subscription?.status || "PENDING").toUpperCase();
  const isActive = status === "ACTIVE";

  return (
    <div className="subscription-page">
      <div className="subscription-header">
        <div>
          <span className="subscription-eyebrow">ACCOUNT BILLING</span>
          <h1>Subscription Verification</h1>
          <p>Review the latest subscription status received by SmartBill 360.</p>
        </div>

        <button
          type="button"
          className="subscription-refresh"
          onClick={loadSubscription}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh Status
        </button>
      </div>

      {error && (
        <div className="subscription-alert subscription-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div className="subscription-loading">
          <RefreshCw size={22} className="subscription-spin" />
          <p>Checking subscription status...</p>
        </div>
      ) : (
        <section className="subscription-current">
          <div className="subscription-current-icon">
            {isActive ? <CheckCircle2 size={25} /> : <AlertCircle size={25} />}
          </div>

          <div className="subscription-current-info">
            <span className="subscription-section-label">LATEST STATUS</span>
            <h2>{subscription?.planName || "Subscription update"}</h2>
            <p>
              Status: <strong>{status.replaceAll("_", " ")}</strong>
            </p>
          </div>

          <div className="subscription-current-dates">
            <div>
              <span>Start date</span>
              <strong>{subscription?.startDate || "—"}</strong>
            </div>
            <div>
              <span>End date</span>
              <strong>{subscription?.endDate || "—"}</strong>
            </div>
          </div>
        </section>
      )}

      <Link to="/subscription" className="subscription-refresh">
        <ArrowLeft size={16} />
        Back to Subscription
      </Link>
    </div>
  );
}

export default SubscriptionResultPage;
