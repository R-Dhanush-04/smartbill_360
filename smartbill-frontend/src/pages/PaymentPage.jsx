
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Search,
  RefreshCw,
  IndianRupee,
  CreditCard,
  Receipt,
  Wallet,
  Clock,
  CheckCircle,
  AlertCircle,
  X
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import invoiceService from "../services/invoiceService";
import paymentService from "../services/paymentService";
import "../styles/payments.css";

const PAYMENT_METHODS = [
  "CASH",
  "UPI",
  "CARD",
  "BANK_TRANSFER",
  "CHEQUE",
  "ONLINE",
  "OTHER"
];

const formatMoney = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2
  });

const formatDate = (value) => {
  if (!value) return "-";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "-";

  return date.toLocaleString("en-IN", {
    dateStyle: "medium",
    timeStyle: "short"
  });
};

const getPaymentStatus = (status) =>
  String(status || "UNKNOWN").toUpperCase();

function PaymentPage() {
  const { role } = useAuth();

  const [invoices, setInvoices] = useState([]);
  const [selectedInvoiceId, setSelectedInvoiceId] = useState("");

  const [summary, setSummary] = useState(null);
  const [payments, setPayments] = useState([]);

  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [showPaymentForm, setShowPaymentForm] = useState(false);

  const [paymentForm, setPaymentForm] = useState({
    amount: "",
    paymentMethod: "CASH",
    transactionReference: "",
    note: ""
  });

  const [cashfreeForm, setCashfreeForm] = useState({
    customerPhone: "",
    customerEmail: ""
  });

  const [cashfreeOrderId, setCashfreeOrderId] = useState("");
  const [cashfreeSessionId, setCashfreeSessionId] = useState("");

  const loadInvoices = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const data =
        role === "CASHIER"
          ? await invoiceService.getMine()
          : await invoiceService.getAll();

      const invoiceList = Array.isArray(data) ? data : [];

      setInvoices(invoiceList);

      setSelectedInvoiceId((current) => {
        if (
          current &&
          invoiceList.some(
            (invoice) => String(invoice.id) === String(current)
          )
        ) {
          return current;
        }

        return "";
      });
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load invoices."
      );
    } finally {
      setLoading(false);
    }
  }, [role]);

  const loadPaymentDetails = useCallback(async (invoiceId) => {
    if (!invoiceId) {
      setSummary(null);
      setPayments([]);
      return;
    }

    try {
      setHistoryLoading(true);
      setError("");

      const [summaryData, historyData] = await Promise.all([
        paymentService.getSummary(invoiceId),
        paymentService.getHistory(invoiceId)
      ]);

      setSummary(summaryData);
      setPayments(Array.isArray(historyData) ? historyData : []);
    } catch (err) {
      setSummary(null);
      setPayments([]);

      setError(
        err.response?.data?.message ||
          "Unable to load payment history."
      );
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const fetchInvoices = async () => {
      try {
        setLoading(true);
        setError("");

        const data =
          role === "CASHIER"
            ? await invoiceService.getMine()
            : await invoiceService.getAll();

        if (!active) return;

        const invoiceList = Array.isArray(data) ? data : [];
        setInvoices(invoiceList);
        setSelectedInvoiceId((current) => (
          current &&
          invoiceList.some(
            (invoice) => String(invoice.id) === String(current)
          )
            ? current
            : ""
        ));
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              "Unable to load invoices."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchInvoices();

    return () => {
      active = false;
    };
  }, [role]);

  useEffect(() => {
    let active = true;

    const fetchPaymentDetails = async () => {
      if (!selectedInvoiceId) {
        setSummary(null);
        setPayments([]);
        setHistoryLoading(false);
        return;
      }

      try {
        setHistoryLoading(true);
        setError("");

        const [summaryData, historyData] = await Promise.all([
          paymentService.getSummary(selectedInvoiceId),
          paymentService.getHistory(selectedInvoiceId)
        ]);

        if (!active) return;

        setSummary(summaryData);
        setPayments(Array.isArray(historyData) ? historyData : []);
      } catch (err) {
        if (!active) return;

        setSummary(null);
        setPayments([]);
        setError(
          err.response?.data?.message ||
            "Unable to load payment history."
        );
      } finally {
        if (active) {
          setHistoryLoading(false);
        }
      }
    };

    fetchPaymentDetails();

    return () => {
      active = false;
    };
  }, [selectedInvoiceId]);

  const filteredInvoices = useMemo(() => {
    const searchText = search.trim().toLowerCase();

    return invoices.filter((invoice) => {
      return (
        String(invoice.invoiceNumber || "")
          .toLowerCase()
          .includes(searchText) ||
        String(invoice.customerName || "")
          .toLowerCase()
          .includes(searchText) ||
        String(invoice.branchName || "")
          .toLowerCase()
          .includes(searchText)
      );
    });
  }, [invoices, search]);

  const selectedInvoice = useMemo(
    () =>
      invoices.find(
        (invoice) =>
          String(invoice.id) === String(selectedInvoiceId)
      ) || null,
    [invoices, selectedInvoiceId]
  );

  const balanceAmount = Number(summary?.balanceAmount || 0);
  const totalPaid = Number(summary?.totalPaid || 0);
  const invoiceAmount = Number(summary?.invoiceAmount || 0);

  const updatePaymentField = (event) => {
    const { name, value } = event.target;

    setPaymentForm((current) => ({
      ...current,
      [name]: value
    }));
  };

  const updateCashfreeField = (event) => {
    const { name, value } = event.target;

    setCashfreeForm((current) => ({
      ...current,
      [name]: value
    }));
  };

  const resetPaymentForm = () => {
    setPaymentForm({
      amount: "",
      paymentMethod: "CASH",
      transactionReference: "",
      note: ""
    });

    setCashfreeForm({
      customerPhone: "",
      customerEmail: ""
    });

    setShowPaymentForm(false);
  };

  const handleCreatePayment = async (event) => {
    event.preventDefault();

    if (!selectedInvoiceId) {
      setError("Please select an invoice.");
      return;
    }

    const amount = Number(paymentForm.amount);

    if (!Number.isFinite(amount) || amount <= 0) {
      setError("Enter a valid payment amount.");
      return;
    }

    if (amount > balanceAmount) {
      setError("Payment amount cannot exceed the outstanding balance.");
      return;
    }

    if (paymentForm.paymentMethod === "ONLINE") {
      setError(
        "Use the Cashfree checkout option for online payments."
      );
      return;
    }

    try {
      setSubmitting(true);
      setError("");
      setSuccess("");

      const request = {
        invoiceId: Number(selectedInvoiceId),
        amount: amount,
        paymentMethod: paymentForm.paymentMethod,
        transactionReference:
          paymentForm.transactionReference.trim(),
        note: paymentForm.note.trim()
      };

      const response = await paymentService.create(request);

      setSuccess(
        `Payment recorded successfully. Payment ID: ${response.id}`
      );

      resetPaymentForm();

      await Promise.all([
        loadPaymentDetails(selectedInvoiceId),
        loadInvoices()
      ]);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to record payment."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleCashfreeCheckout = async (event) => {
    event.preventDefault();

    if (!selectedInvoiceId) {
      setError("Please select an invoice.");
      return;
    }

    if (balanceAmount <= 0) {
      setError("This invoice has no outstanding balance.");
      return;
    }

    const phone = cashfreeForm.customerPhone.trim();
    const email = cashfreeForm.customerEmail.trim();

    if (!/^[6-9][0-9]{9}$/.test(phone)) {
      setError("Enter a valid 10-digit Indian mobile number.");
      return;
    }

    if (
      email &&
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
    ) {
      setError("Enter a valid email address.");
      return;
    }

    if (!window.Cashfree) {
      setError(
        "Cashfree SDK is not loaded. Please check the SDK script in index.html."
      );
      return;
    }

    try {
      setSubmitting(true);
      setError("");
      setSuccess("");

      const checkoutRequest = {
        invoiceId: Number(selectedInvoiceId),
        amount: Number(balanceAmount.toFixed(2)),
        customerPhone: phone,
        customerEmail: email || null,
        idempotencyKey: crypto.randomUUID()
      };

      const checkoutResponse =
        await paymentService.createCashfreeCheckout(
          checkoutRequest
        );

      if (!checkoutResponse.paymentSessionId) {
        throw new Error(
          "Cashfree payment session was not received."
        );
      }

      setCashfreeOrderId(checkoutResponse.orderId);
      setCashfreeSessionId(checkoutResponse.paymentSessionId);

      const cashfree = window.Cashfree({
        mode:
          import.meta.env.VITE_CASHFREE_MODE || "sandbox"
      });

      const checkoutResult = await cashfree.checkout({
        paymentSessionId: checkoutResponse.paymentSessionId,
        redirectTarget: "_modal"
      });

      if (checkoutResult?.error) {
        setError(
          checkoutResult.error.message ||
            "Cashfree checkout could not be completed."
        );
        return;
      }

      setSuccess(
        "Checkout returned. Verify the payment status before treating it as paid."
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          err.message ||
          "Unable to start Cashfree checkout."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleVerifyCashfree = async () => {
    if (!cashfreeOrderId) {
      setError("No Cashfree order is available to verify.");
      return;
    }

    try {
      setSubmitting(true);
      setError("");
      setSuccess("");

      const result =
        await paymentService.verifyCashfreePayment(
          cashfreeOrderId
        );

      const status = String(
        result.payment_status || result.paymentStatus || ""
      ).toUpperCase();

      setSuccess(
        `Cashfree verification completed. Status: ${status || "UNKNOWN"}`
      );

      await Promise.all([
        loadPaymentDetails(selectedInvoiceId),
        loadInvoices()
      ]);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to verify Cashfree payment."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const refreshAll = async () => {
    await loadInvoices();

    if (selectedInvoiceId) {
      await loadPaymentDetails(selectedInvoiceId);
    }
  };

  return (
    <div className="payment-page">

      <div className="payment-page-header">
        <div>
          <span className="payment-eyebrow">
            BILLING MANAGEMENT
          </span>

          <h2>Payments</h2>

          <p>
            Record payments and view invoice payment history.
          </p>
        </div>

        <button
          className="payment-refresh-btn"
          onClick={refreshAll}
          disabled={loading || historyLoading}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="payment-alert error" role="alert">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {success && (
        <div className="payment-alert success" role="status">
          <CheckCircle size={18} />
          {success}
        </div>
      )}

      <div className="payment-summary-grid">

        <div className="payment-summary-card">
          <div className="payment-summary-icon blue">
            <Receipt size={21} />
          </div>

          <span>Invoice Amount</span>

          <strong>{formatMoney(invoiceAmount)}</strong>
        </div>

        <div className="payment-summary-card">
          <div className="payment-summary-icon green">
            <Wallet size={21} />
          </div>

          <span>Total Received</span>

          <strong>{formatMoney(totalPaid)}</strong>
        </div>

        <div className="payment-summary-card">
          <div className="payment-summary-icon orange">
            <IndianRupee size={21} />
          </div>

          <span>Outstanding</span>

          <strong>{formatMoney(balanceAmount)}</strong>
        </div>

        <div className="payment-summary-card">
          <div className="payment-summary-icon purple">
            <CreditCard size={21} />
          </div>

          <span>Payment Status</span>

          <strong className="payment-summary-status">
            {summary?.paymentStatus || "Select Invoice"}
          </strong>
        </div>

      </div>

      <div className="payment-content-card">

        <div className="payment-section-header">
          <div>
            <h3>Select Invoice</h3>
            <p>
              Choose an invoice to view its payment details.
            </p>
          </div>
        </div>

        <div className="payment-invoice-toolbar">

          <div className="payment-search">
            <Search size={18} />

            <input
              type="text"
              placeholder="Search invoice, customer or branch..."
              value={search}
              onChange={(event) =>
                setSearch(event.target.value)
              }
            />
          </div>

          <select
            value={selectedInvoiceId}
            onChange={(event) =>
              setSelectedInvoiceId(event.target.value)
            }
            disabled={loading}
          >
            <option value="">Select an invoice</option>

            {filteredInvoices.map((invoice) => (
              <option
                key={invoice.id}
                value={invoice.id}
              >
                {invoice.invoiceNumber || `Invoice ${invoice.id}`}
                {" - "}
                {invoice.customerName || "Walk-in Customer"}
                {" - "}
                {formatMoney(invoice.totalAmount)}
              </option>
            ))}
          </select>

        </div>

        {loading ? (
          <div className="payment-empty">
            Loading invoices...
          </div>
        ) : invoices.length === 0 ? (
          <div className="payment-empty">
            <Receipt size={34} />
            <strong>No invoices available</strong>
            <span>Create an invoice before recording a payment.</span>
          </div>
        ) : filteredInvoices.length === 0 ? (
          <div className="payment-empty">
            No invoices match your search.
          </div>
        ) : null}

        {selectedInvoice && (
          <div className="payment-selected-invoice">

            <div>
              <span>Selected Invoice</span>

              <strong>
                {selectedInvoice.invoiceNumber || "-"}
              </strong>
            </div>

            <div>
              <span>Customer</span>

              <strong>
                {selectedInvoice.customerName || "Walk-in Customer"}
              </strong>
            </div>

            <div>
              <span>Branch</span>

              <strong>
                {selectedInvoice.branchName || "-"}
              </strong>
            </div>

            <div>
              <span>Invoice Total</span>

              <strong>
                {formatMoney(selectedInvoice.totalAmount)}
              </strong>
            </div>

          </div>
        )}

      </div>

      {selectedInvoice && (
        <>
          <div className="payment-actions-card">

            <div>
              <h3>Record Payment</h3>

              <p>
                Outstanding balance:{" "}
                <strong>{formatMoney(balanceAmount)}</strong>
              </p>
            </div>

            <button
              className="payment-primary-btn"
              onClick={() => {
                setError("");
                setSuccess("");
                setShowPaymentForm(true);
                setPaymentForm((current) => ({
                  ...current,
                  amount:
                    balanceAmount > 0
                      ? balanceAmount.toFixed(2)
                      : ""
                }));
              }}
              disabled={balanceAmount <= 0 || submitting}
            >
              <IndianRupee size={17} />
              Add Payment
            </button>

          </div>

          {showPaymentForm && (
            <div className="payment-form-card">

              <div className="payment-form-header">
                <div>
                  <h3>New Payment</h3>
                  <p>
                    Enter the payment information below.
                  </p>
                </div>

                <button
                  className="payment-close-btn"
                  onClick={resetPaymentForm}
                  disabled={submitting}
                  aria-label="Close payment form"
                >
                  <X size={19} />
                </button>
              </div>

              <form onSubmit={handleCreatePayment}>

                <div className="payment-form-grid">

                  <div className="payment-field">
                    <label htmlFor="paymentAmount">
                      Payment Amount *
                    </label>

                    <input
                      id="paymentAmount"
                      type="number"
                      name="amount"
                      min="0.01"
                      max={balanceAmount}
                      step="0.01"
                      value={paymentForm.amount}
                      onChange={updatePaymentField}
                      required
                      disabled={submitting}
                    />

                    <small>
                      Maximum: {formatMoney(balanceAmount)}
                    </small>
                  </div>

                  <div className="payment-field">
                    <label htmlFor="paymentMethod">
                      Payment Method *
                    </label>

                    <select
                      id="paymentMethod"
                      name="paymentMethod"
                      value={paymentForm.paymentMethod}
                      onChange={updatePaymentField}
                      required
                      disabled={submitting}
                    >
                      {PAYMENT_METHODS.map((method) => (
                        <option key={method} value={method}>
                          {method.replaceAll("_", " ")}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="payment-field">
                    <label htmlFor="transactionReference">
                      Transaction Reference
                    </label>

                    <input
                      id="transactionReference"
                      type="text"
                      name="transactionReference"
                      maxLength="100"
                      value={paymentForm.transactionReference}
                      onChange={updatePaymentField}
                      placeholder="UPI reference / transaction ID"
                      disabled={submitting}
                    />
                  </div>

                  <div className="payment-field">
                    <label htmlFor="paymentNote">
                      Note
                    </label>

                    <input
                      id="paymentNote"
                      type="text"
                      name="note"
                      maxLength="255"
                      value={paymentForm.note}
                      onChange={updatePaymentField}
                      placeholder="Optional payment note"
                      disabled={submitting}
                    />
                  </div>

                </div>

                <div className="payment-form-actions">

                  <button
                    type="button"
                    className="payment-cancel-btn"
                    onClick={resetPaymentForm}
                    disabled={submitting}
                  >
                    Cancel
                  </button>

                  <button
                    type="submit"
                    className="payment-primary-btn"
                    disabled={submitting}
                  >
                    {submitting
                      ? "Processing..."
                      : "Save Payment"}
                  </button>

                </div>

              </form>

              <div className="payment-divider">
                <span>OR</span>
              </div>

              <form
                onSubmit={handleCashfreeCheckout}
                className="cashfree-form"
              >
                <h4>Pay Online with Cashfree</h4>

                <div className="payment-form-grid">

                  <div className="payment-field">
                    <label htmlFor="cashfreePhone">
                      Customer Mobile *
                    </label>

                    <input
                      id="cashfreePhone"
                      type="tel"
                      name="customerPhone"
                      maxLength="10"
                      pattern="[6-9][0-9]{9}"
                      value={cashfreeForm.customerPhone}
                      onChange={updateCashfreeField}
                      placeholder="10-digit mobile number"
                      required
                      disabled={submitting}
                    />
                  </div>

                  <div className="payment-field">
                    <label htmlFor="cashfreeEmail">
                      Customer Email
                    </label>

                    <input
                      id="cashfreeEmail"
                      type="email"
                      name="customerEmail"
                      maxLength="150"
                      value={cashfreeForm.customerEmail}
                      onChange={updateCashfreeField}
                      placeholder="Optional email address"
                      disabled={submitting}
                    />
                  </div>

                </div>

                <button
                  type="submit"
                  className="cashfree-btn"
                  disabled={submitting || balanceAmount <= 0}
                >
                  <CreditCard size={17} />
                  {submitting
                    ? "Connecting..."
                    : `Pay ${formatMoney(balanceAmount)} Online`}
                </button>

              </form>

            </div>
          )}

          {cashfreeOrderId && (
            <div className="cashfree-verification-card">

              <div>
                <strong>Cashfree Order Created</strong>

                <span>
                  Order ID: {cashfreeOrderId}
                </span>

                <small>
                  Session: {cashfreeSessionId ? "Available" : "Unavailable"}
                </small>
              </div>

              <button
                className="payment-primary-btn"
                onClick={handleVerifyCashfree}
                disabled={submitting}
              >
                {submitting
                  ? "Verifying..."
                  : "Verify Payment"}
              </button>

            </div>
          )}

          <div className="payment-history-card">

            <div className="payment-section-header">
              <div>
                <h3>Payment History</h3>

                <p>
                  All recorded payments for this invoice.
                </p>
              </div>

              <span className="payment-count">
                {payments.length} Payments
              </span>
            </div>

            {historyLoading ? (
              <div className="payment-empty">
                Loading payment history...
              </div>
            ) : payments.length === 0 ? (
              <div className="payment-empty">
                <Clock size={34} />

                <strong>No payments recorded</strong>

                <span>
                  Payments for this invoice will appear here.
                </span>
              </div>
            ) : (
              <div className="payment-table-wrapper">

                <table className="payment-table">

                  <thead>
                    <tr>
                      <th>Payment ID</th>
                      <th>Date</th>
                      <th>Method</th>
                      <th>Reference</th>
                      <th>Amount</th>
                      <th>Status</th>
                      <th>Note</th>
                    </tr>
                  </thead>

                  <tbody>
                    {payments.map((payment) => (
                      <tr key={payment.id}>

                        <td className="payment-id">
                          #{payment.id}
                        </td>

                        <td>
                          {formatDate(payment.createdAt)}
                        </td>

                        <td>
                          {String(payment.paymentMethod || "-")
                            .replaceAll("_", " ")}
                        </td>

                        <td>
                          {payment.transactionReference ||
                            payment.gatewayOrderId ||
                            "-"}
                        </td>

                        <td className="payment-amount">
                          {formatMoney(payment.amount)}
                        </td>

                        <td>
                          <span
                            className={`payment-status ${getPaymentStatus(
                              payment.paymentStatus
                            ).toLowerCase()}`}
                          >
                            {getPaymentStatus(payment.paymentStatus)
                              .replaceAll("_", " ")}
                          </span>
                        </td>

                        <td>
                          {payment.note || "-"}
                        </td>

                      </tr>
                    ))}
                  </tbody>

                </table>

              </div>
            )}

          </div>
        </>
      )}

    </div>
  );
}

export default PaymentPage;
