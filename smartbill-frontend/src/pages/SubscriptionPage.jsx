
import { useCallback, useEffect, useState } from "react";
import {
  RefreshCw,
  CreditCard,
  CheckCircle,
  AlertCircle,
  XCircle,
  Crown,
} from "lucide-react";

import subscriptionService from "../services/subscriptionService";
import "../styles/subscription.css";

const CASHFREE_SCRIPT = "https://sdk.cashfree.com/js/v3/cashfree.js";

function getArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
}

function formatCurrency(value) {
  return Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });
}

function formatDate(value) {
  if (!value) return "-";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "-";

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function getErrorMessage(error) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.detail ||
    error?.message ||
    "Something went wrong. Please try again."
  );
}

function loadCashfreeScript() {
  return new Promise((resolve, reject) => {
    if (window.Cashfree) {
      resolve();
      return;
    }

    const existingScript = document.querySelector(
      `script[src="${CASHFREE_SCRIPT}"]`
    );

    if (existingScript) {
      existingScript.addEventListener("load", resolve, { once: true });
      existingScript.addEventListener(
        "error",
        () => reject(new Error("Cashfree SDK could not be loaded.")),
        { once: true }
      );
      return;
    }

    const script = document.createElement("script");
    script.src = CASHFREE_SCRIPT;
    script.async = true;

    script.onload = resolve;
    script.onerror = () =>
      reject(new Error("Cashfree SDK could not be loaded."));

    document.body.appendChild(script);
  });
}

function SubscriptionPage() {
  const [plans, setPlans] = useState([]);
  const [currentSubscription, setCurrentSubscription] = useState(null);
  const [payments, setPayments] = useState([]);
  const [history, setHistory] = useState([]);

  const [customerPhone, setCustomerPhone] = useState("");
  const [selectedPlan, setSelectedPlan] = useState(null);

  const [loading, setLoading] = useState(true);
  const [checkoutLoading, setCheckoutLoading] = useState(false);
  const [cancelLoading, setCancelLoading] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const results = await Promise.allSettled([
        subscriptionService.getPlans(),
        subscriptionService.getCurrent(),
        subscriptionService.getPayments(),
        subscriptionService.getHistory(),
      ]);

      const [plansResult, currentResult, paymentsResult, historyResult] =
        results;

      if (plansResult.status === "fulfilled") {
        setPlans(getArray(plansResult.value));
      } else {
        setPlans([]);
      }

      if (currentResult.status === "fulfilled") {
        setCurrentSubscription(currentResult.value || null);
      } else {
        setCurrentSubscription(null);
      }

      if (paymentsResult.status === "fulfilled") {
        setPayments(getArray(paymentsResult.value));
      } else {
        setPayments([]);
      }

      if (historyResult.status === "fulfilled") {
        setHistory(getArray(historyResult.value));
      } else {
        setHistory([]);
      }

      if (results.every((result) => result.status === "rejected")) {
        throw new Error("Unable to load subscription information.");
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const fetchSubscriptionData = async () => {
      setLoading(true);
      setError("");

      try {
        const results = await Promise.allSettled([
          subscriptionService.getPlans(),
          subscriptionService.getCurrent(),
          subscriptionService.getPayments(),
          subscriptionService.getHistory(),
        ]);

        if (!active) return;

        const [plansResult, currentResult, paymentsResult, historyResult] =
          results;

        setPlans(
          plansResult.status === "fulfilled"
            ? getArray(plansResult.value)
            : []
        );
        setCurrentSubscription(
          currentResult.status === "fulfilled"
            ? currentResult.value || null
            : null
        );
        setPayments(
          paymentsResult.status === "fulfilled"
            ? getArray(paymentsResult.value)
            : []
        );
        setHistory(
          historyResult.status === "fulfilled"
            ? getArray(historyResult.value)
            : []
        );

        if (results.every((result) => result.status === "rejected")) {
          throw new Error("Unable to load subscription information.");
        }
      } catch (err) {
        if (active) {
          setError(getErrorMessage(err));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchSubscriptionData();

    return () => {
      active = false;
    };
  }, []);

  const handleCheckout = async () => {
    setError("");
    setSuccess("");

    if (!selectedPlan) {
      setError("Please select a subscription plan.");
      return;
    }

    if (!/^[6-9][0-9]{9}$/.test(customerPhone)) {
      setError("Enter a valid 10-digit Indian mobile number.");
      return;
    }

    setCheckoutLoading(true);

    try {
      const result = await subscriptionService.createCheckout(
        selectedPlan.id,
        customerPhone
      );

      const sessionId = result?.subscriptionSessionId;

      if (!sessionId) {
        throw new Error("Subscription session was not returned by the server.");
      }

      await loadCashfreeScript();

      if (!window.Cashfree) {
        throw new Error("Cashfree SDK is unavailable.");
      }

      const cashfree = window.Cashfree({
        mode:
          import.meta.env.VITE_CASHFREE_MODE === "production"
            ? "production"
            : "sandbox",
      });

      await cashfree.checkout({
        subsSessionId: sessionId,
        redirectTarget: "_self",
      });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setCheckoutLoading(false);
    }
  };

  const handleCancel = async () => {
    const confirmed = window.confirm(
      "Are you sure you want to cancel your subscription?"
    );

    if (!confirmed) return;

    setCancelLoading(true);
    setError("");
    setSuccess("");

    try {
      await subscriptionService.cancel();
      setSuccess("Cancellation request submitted successfully.");
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setCancelLoading(false);
    }
  };

  const subscriptionStatus = currentSubscription?.status || "NO_SUBSCRIPTION";

  if (loading) {
    return (
      <div className="subscription-loading">
        <RefreshCw size={22} className="subscription-spin" />
        <p>Loading subscription details...</p>
      </div>
    );
  }

  return (
    <div className="subscription-page">
      <div className="subscription-header">
        <div>
          <span className="subscription-eyebrow">ACCOUNT BILLING</span>
          <h1>Subscription Management</h1>
          <p>Manage your plan, billing details and subscription history.</p>
        </div>

        <button
          type="button"
          className="subscription-refresh"
          onClick={loadData}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="subscription-alert subscription-alert-error">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {success && (
        <div className="subscription-alert subscription-alert-success">
          <CheckCircle size={18} />
          <span>{success}</span>
        </div>
      )}

      <section className="subscription-current">
        <div className="subscription-current-icon">
          <Crown size={25} />
        </div>

        <div className="subscription-current-info">
          <span className="subscription-section-label">CURRENT PLAN</span>
          <h2>{currentSubscription?.planName || "No active plan"}</h2>
          <p>
            Status:{" "}
            <strong>{subscriptionStatus.replaceAll("_", " ")}</strong>
          </p>
        </div>

        <div className="subscription-current-dates">
          <div>
            <span>Start date</span>
            <strong>{formatDate(currentSubscription?.startDate)}</strong>
          </div>
          <div>
            <span>End date</span>
            <strong>{formatDate(currentSubscription?.endDate)}</strong>
          </div>
          <div>
            <span>Next billing</span>
            <strong>{formatDate(currentSubscription?.nextBillingDate)}</strong>
          </div>
        </div>

        {currentSubscription && (
          <button
            type="button"
            className="subscription-cancel-button"
            onClick={handleCancel}
            disabled={cancelLoading}
          >
            <XCircle size={16} />
            {cancelLoading ? "Processing..." : "Cancel subscription"}
          </button>
        )}
      </section>

      <section className="subscription-section">
        <div className="subscription-section-heading">
          <div>
            <h2>Available Plans</h2>
            <p>Choose a plan that suits your business.</p>
          </div>
        </div>

        {plans.length === 0 ? (
          <div className="subscription-empty">
            No subscription plans are currently available.
          </div>
        ) : (
          <div className="subscription-plan-grid">
            {plans.map((plan) => (
              <article
                key={plan.id}
                className={`subscription-plan-card ${
                  selectedPlan?.id === plan.id ? "selected" : ""
                }`}
              >
                <div className="subscription-plan-top">
                  <h3>{plan.name}</h3>
                  {selectedPlan?.id === plan.id && (
                    <span className="subscription-selected-label">
                      Selected
                    </span>
                  )}
                </div>

                <div className="subscription-plan-price">
                  {formatCurrency(plan.price)}
                </div>

                <p className="subscription-plan-duration">
                  {plan.durationDays
                    ? `${plan.durationDays} days`
                    : "Billing duration not specified"}
                </p>

                <p className="subscription-plan-description">
                  {plan.description || "Business subscription plan"}
                </p>

                <div className="subscription-plan-limits">
                  <div>
                    <span>Maximum employees</span>
                    <strong>{plan.maxEmployees ?? "-"}</strong>
                  </div>
                  <div>
                    <span>Maximum products</span>
                    <strong>{plan.maxProducts ?? "-"}</strong>
                  </div>
                </div>

                <button
                  type="button"
                  className="subscription-select-button"
                  onClick={() => setSelectedPlan(plan)}
                >
                  {selectedPlan?.id === plan.id
                    ? "Selected plan"
                    : "Choose plan"}
                </button>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="subscription-checkout">
        <div>
          <h2>Continue to Checkout</h2>
          <p>
            Select a plan and enter the mobile number used for subscription
            authorization.
          </p>
        </div>

        <div className="subscription-checkout-form">
          <label htmlFor="subscription-phone">Customer mobile number</label>
          <input
            id="subscription-phone"
            type="tel"
            inputMode="numeric"
            maxLength={10}
            placeholder="10-digit mobile number"
            value={customerPhone}
            onChange={(event) =>
              setCustomerPhone(event.target.value.replace(/\D/g, "").slice(0, 10))
            }
          />

          <button
            type="button"
            onClick={handleCheckout}
            disabled={checkoutLoading || !selectedPlan}
          >
            <CreditCard size={17} />
            {checkoutLoading ? "Opening checkout..." : "Proceed to Checkout"}
          </button>
        </div>
      </section>

      <section className="subscription-section">
        <div className="subscription-section-heading">
          <div>
            <h2>Payment History</h2>
            <p>Previous subscription payment records.</p>
          </div>
        </div>

        <div className="subscription-table-wrapper">
          <table className="subscription-table">
            <thead>
              <tr>
                <th>Payment ID</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Date</th>
              </tr>
            </thead>
            <tbody>
              {payments.length === 0 ? (
                <tr>
                  <td colSpan="4" className="subscription-table-empty">
                    No payment records found.
                  </td>
                </tr>
              ) : (
                payments.map((payment, index) => (
                  <tr key={payment.id || index}>
                    <td>{payment.id || payment.paymentId || "-"}</td>
                    <td>{formatCurrency(payment.amount)}</td>
                    <td>
                      <span className="subscription-status">
                        {payment.status || payment.paymentStatus || "-"}
                      </span>
                    </td>
                    <td>
                      {formatDate(
                        payment.createdAt || payment.paymentDate
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="subscription-section">
        <div className="subscription-section-heading">
          <div>
            <h2>Subscription History</h2>
            <p>Previous and current subscription records.</p>
          </div>
        </div>

        <div className="subscription-table-wrapper">
          <table className="subscription-table">
            <thead>
              <tr>
                <th>Plan</th>
                <th>Status</th>
                <th>Start date</th>
                <th>End date</th>
              </tr>
            </thead>
            <tbody>
              {history.length === 0 ? (
                <tr>
                  <td colSpan="4" className="subscription-table-empty">
                    No subscription history found.
                  </td>
                </tr>
              ) : (
                history.map((item, index) => (
                  <tr key={item.id || index}>
                    <td>{item.planName || "-"}</td>
                    <td>
                      <span className="subscription-status">
                        {item.status || "-"}
                      </span>
                    </td>
                    <td>{formatDate(item.startDate)}</td>
                    <td>{formatDate(item.endDate)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

export default SubscriptionPage;
