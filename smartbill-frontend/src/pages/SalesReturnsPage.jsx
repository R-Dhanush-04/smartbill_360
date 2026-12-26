
import { useEffect, useState } from "react";
import {
  RefreshCw,
  RotateCcw,
  Search,
  Eye,
  IndianRupee,
  AlertCircle,
  CheckCircle,
} from "lucide-react";
import api from "../api/axios";
import salesReturnService from "../services/salesReturnService";
import { useAuth } from "../context/AuthContext";
import "../styles/sales-returns.css";

const formatAmount = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });

const formatDate = (value) => {
  if (!value) return "-";
  return new Date(value).toLocaleString("en-IN");
};

const getErrorMessage = (error) =>
  error.response?.data?.message ||
  error.response?.data?.error ||
  error.message ||
  "Something went wrong.";

function SalesReturnsPage() {
  const { role } = useAuth();

  const [invoices, setInvoices] = useState([]);
  const [returns, setReturns] = useState([]);
  const [selectedInvoiceId, setSelectedInvoiceId] = useState("");
  const [selectedInvoice, setSelectedInvoice] = useState(null);
  const [returnItems, setReturnItems] = useState({});
  const [reason, setReason] = useState("");
  const [selectedReturn, setSelectedReturn] = useState(null);
  const [search, setSearch] = useState("");

  const [loading, setLoading] = useState(false);
  const [invoiceLoading, setInvoiceLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadInvoices = async () => {
    setInvoiceLoading(true);
    try {
      const endpoint =
        role === "CASHIER" ? "/api/invoices/mine" : "/api/invoices";

      const response = await api.get(endpoint);
      setInvoices(Array.isArray(response.data) ? response.data : []);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setInvoiceLoading(false);
    }
  };

  const loadReturns = async () => {
    setLoading(true);
    try {
      const data = await salesReturnService.getAll();
      setReturns(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;

    const fetchInvoices = async () => {
      setInvoiceLoading(true);
      try {
        const endpoint =
          role === "CASHIER" ? "/api/invoices/mine" : "/api/invoices";
        const response = await api.get(endpoint);

        if (active) {
          setInvoices(Array.isArray(response.data) ? response.data : []);
        }
      } catch (err) {
        if (active) {
          setError(getErrorMessage(err));
        }
      } finally {
        if (active) {
          setInvoiceLoading(false);
        }
      }
    };

    const fetchReturns = async () => {
      setLoading(true);
      try {
        const data = await salesReturnService.getAll();

        if (active) {
          setReturns(Array.isArray(data) ? data : []);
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

    fetchInvoices();
    fetchReturns();

    return () => {
      active = false;
    };
  }, [role]);

  const loadInvoiceDetails = async (invoiceId) => {
    setSelectedInvoiceId(invoiceId);
    setSelectedInvoice(null);
    setReturnItems({});
    setError("");
    setSuccess("");

    if (!invoiceId) return;

    setInvoiceLoading(true);
    try {
      const response = await api.get(`/api/invoices/${invoiceId}`);
      const invoice = response.data;
      setSelectedInvoice(invoice);

      const items = invoice.items || invoice.invoiceItems || [];
      const initialItems = {};

      items.forEach((item) => {
        initialItems[item.id] = {
          selected: false,
          quantity: "",
        };
      });

      setReturnItems(initialItems);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setInvoiceLoading(false);
    }
  };

  const updateReturnItem = (itemId, field, value) => {
    setReturnItems((previous) => ({
      ...previous,
      [itemId]: {
        ...previous[itemId],
        [field]: value,
      },
    }));
  };

  const createReturn = async (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");

    if (!selectedInvoice) {
      setError("Please select an invoice.");
      return;
    }

    if (!reason.trim()) {
      setError("Please enter the return reason.");
      return;
    }

    const invoiceItems =
      selectedInvoice.items || selectedInvoice.invoiceItems || [];

    const items = invoiceItems
      .filter((item) => returnItems[item.id]?.selected)
      .map((item) => ({
        invoiceItemId: item.id,
        quantity: Number(returnItems[item.id].quantity),
      }));

    if (items.length === 0) {
      setError("Select at least one product to return.");
      return;
    }

    const invalidItem = items.some(
      (item) => !Number.isFinite(item.quantity) || item.quantity <= 0
    );

    if (invalidItem) {
      setError("Enter a valid return quantity for selected products.");
      return;
    }

    setSaving(true);
    try {
      await salesReturnService.create({
        invoiceId: Number(selectedInvoiceId),
        reason: reason.trim(),
        items,
      });

      setSuccess("Sales return created successfully.");
      setReason("");
      setSelectedInvoice(null);
      setSelectedInvoiceId("");
      setReturnItems({});
      await loadReturns();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const viewReturn = async (returnId) => {
    setError("");
    setSuccess("");
    try {
      const data = await salesReturnService.getById(returnId);
      setSelectedReturn(data);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleRefundAction = async (returnId, action) => {
    setError("");
    setSuccess("");
    setActionLoading(true);

    try {
      const response =
        action === "initiate"
          ? await salesReturnService.initiateRefund(returnId)
          : await salesReturnService.verifyRefund(returnId);

      setSuccess(
        action === "initiate"
          ? `Refund request submitted. Status: ${response.refundStatus || "Processing"}`
          : `Refund verification completed. Status: ${response.refundStatus || "Updated"}`
      );

      const updatedReturn = await salesReturnService.getById(returnId);
      setSelectedReturn(updatedReturn);
      await loadReturns();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setActionLoading(false);
    }
  };

  const filteredReturns = returns.filter((item) => {
    const value = search.toLowerCase();
    return (
      String(item.returnNumber || "").toLowerCase().includes(value) ||
      String(item.invoiceId || "").includes(value) ||
      String(item.reason || "").toLowerCase().includes(value) ||
      String(item.status || "").toLowerCase().includes(value)
    );
  });

  const invoiceItems = selectedInvoice
    ? selectedInvoice.items || selectedInvoice.invoiceItems || []
    : [];

  const refundStatus = selectedReturn?.refundStatus;

  return (
    <div className="sales-returns-page">
      <div className="sr-page-header">
        <div>
          <span className="sr-eyebrow">BILLING MANAGEMENT</span>
          <h1>Sales Returns & Refunds</h1>
          <p>Manage product returns and track refund processing.</p>
        </div>

        <button
          className="sr-outline-button"
          onClick={() => {
            loadReturns();
            loadInvoices();
          }}
          disabled={loading || invoiceLoading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="sr-alert sr-alert-error">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {success && (
        <div className="sr-alert sr-alert-success">
          <CheckCircle size={18} />
          <span>{success}</span>
        </div>
      )}

      <section className="sr-panel">
        <div className="sr-section-heading">
          <div>
            <h2>Create Sales Return</h2>
            <p>Select an invoice and choose the products being returned.</p>
          </div>
          <RotateCcw size={22} />
        </div>

        <div className="sr-form-group">
          <label htmlFor="sr-invoice">Select Invoice</label>
          <select
            id="sr-invoice"
            value={selectedInvoiceId}
            onChange={(event) => loadInvoiceDetails(event.target.value)}
            disabled={invoiceLoading}
          >
            <option value="">Choose an invoice</option>
            {invoices.map((invoice) => (
              <option key={invoice.id} value={invoice.id}>
                {invoice.invoiceNumber || `Invoice #${invoice.id}`}
              </option>
            ))}
          </select>
        </div>

        {invoiceLoading && (
          <p className="sr-muted">Loading invoice details...</p>
        )}

        {selectedInvoice && (
          <form onSubmit={createReturn}>
            <div className="sr-invoice-info">
              <div>
                <span>Invoice Number</span>
                <strong>
                  {selectedInvoice.invoiceNumber || `#${selectedInvoice.id}`}
                </strong>
              </div>
              <div>
                <span>Invoice Total</span>
                <strong>
                  {formatAmount(
                    selectedInvoice.totalAmount ??
                      selectedInvoice.grandTotal
                  )}
                </strong>
              </div>
            </div>

            <div className="sr-table-wrap">
              <table className="sr-table">
                <thead>
                  <tr>
                    <th>Select</th>
                    <th>Product</th>
                    <th>Purchased Qty</th>
                    <th>Return Qty</th>
                    <th>Line Total</th>
                  </tr>
                </thead>
                <tbody>
                  {invoiceItems.map((item) => (
                    <tr key={item.id}>
                      <td>
                        <input
                          type="checkbox"
                          checked={!!returnItems[item.id]?.selected}
                          onChange={(event) =>
                            updateReturnItem(
                              item.id,
                              "selected",
                              event.target.checked
                            )
                          }
                        />
                      </td>
                      <td>
                        <strong>
                          {item.productName ||
                            item.product?.name ||
                            `Product #${item.productId}`}
                        </strong>
                      </td>
                      <td>{item.quantity}</td>
                      <td>
                        <input
                          className="sr-quantity-input"
                          type="number"
                          min="0.001"
                          max={item.quantity}
                          step="0.001"
                          value={returnItems[item.id]?.quantity || ""}
                          disabled={!returnItems[item.id]?.selected}
                          onChange={(event) =>
                            updateReturnItem(
                              item.id,
                              "quantity",
                              event.target.value
                            )
                          }
                          placeholder="Qty"
                        />
                      </td>
                      <td>
                        {formatAmount(item.lineTotal ?? item.totalAmount)}
                      </td>
                    </tr>
                  ))}

                  {invoiceItems.length === 0 && (
                    <tr>
                      <td colSpan="5" className="sr-empty">
                        No invoice items found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            <div className="sr-form-group sr-reason-field">
              <label htmlFor="sr-reason">Return Reason</label>
              <textarea
                id="sr-reason"
                value={reason}
                onChange={(event) => setReason(event.target.value)}
                maxLength={500}
                rows={3}
                placeholder="Enter the reason for this return"
              />
            </div>

            <button
              className="sr-primary-button"
              type="submit"
              disabled={saving || invoiceItems.length === 0}
            >
              <RotateCcw size={16} />
              {saving ? "Creating Return..." : "Create Return"}
            </button>
          </form>
        )}
      </section>

      <section className="sr-panel">
        <div className="sr-section-heading sr-list-heading">
          <div>
            <h2>Return History</h2>
            <p>View returns and monitor their refund status.</p>
          </div>

          <div className="sr-search">
            <Search size={17} />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search returns..."
            />
          </div>
        </div>

        <div className="sr-table-wrap">
          <table className="sr-table">
            <thead>
              <tr>
                <th>Return Number</th>
                <th>Invoice ID</th>
                <th>Refund Amount</th>
                <th>Return Status</th>
                <th>Refund Status</th>
                <th>Date</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {filteredReturns.map((item) => (
                <tr key={item.id}>
                  <td>
                    <strong>{item.returnNumber || `#${item.id}`}</strong>
                  </td>
                  <td>{item.invoiceId}</td>
                  <td>{formatAmount(item.refundAmount)}</td>
                  <td>
                    <span className="sr-status sr-status-completed">
                      {item.status || "-"}
                    </span>
                  </td>
                  <td>
                    <span
                      className={`sr-status sr-refund-${String(
                        item.refundStatus || "pending"
                      ).toLowerCase()}`}
                    >
                      {item.refundStatus || "-"}
                    </span>
                  </td>
                  <td>{formatDate(item.createdAt)}</td>
                  <td>
                    <button
                      className="sr-icon-button"
                      onClick={() => viewReturn(item.id)}
                      title="View return"
                    >
                      <Eye size={17} />
                    </button>
                  </td>
                </tr>
              ))}

              {!loading && filteredReturns.length === 0 && (
                <tr>
                  <td colSpan="7" className="sr-empty">
                    No sales returns found.
                  </td>
                </tr>
              )}

              {loading && (
                <tr>
                  <td colSpan="7" className="sr-empty">
                    Loading returns...
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      {selectedReturn && (
        <div
          className="sr-modal-backdrop"
          onClick={() => setSelectedReturn(null)}
        >
          <div
            className="sr-modal"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="sr-modal-header">
              <div>
                <span className="sr-eyebrow">RETURN DETAILS</span>
                <h2>{selectedReturn.returnNumber || `Return #${selectedReturn.id}`}</h2>
              </div>
              <button
                className="sr-close-button"
                onClick={() => setSelectedReturn(null)}
                aria-label="Close"
              >
                ×
              </button>
            </div>

            <div className="sr-detail-grid">
              <div>
                <span>Invoice ID</span>
                <strong>{selectedReturn.invoiceId}</strong>
              </div>
              <div>
                <span>Refund Amount</span>
                <strong>{formatAmount(selectedReturn.refundAmount)}</strong>
              </div>
              <div>
                <span>Return Status</span>
                <strong>{selectedReturn.status}</strong>
              </div>
              <div>
                <span>Refund Status</span>
                <strong>{refundStatus || "-"}</strong>
              </div>
              <div>
                <span>Created At</span>
                <strong>{formatDate(selectedReturn.createdAt)}</strong>
              </div>
            </div>

            <div className="sr-detail-reason">
              <span>Reason</span>
              <p>{selectedReturn.reason || "-"}</p>
            </div>

            <h3>Returned Products</h3>
            <div className="sr-table-wrap">
              <table className="sr-table">
                <thead>
                  <tr>
                    <th>Product</th>
                    <th>Quantity</th>
                    <th>Refund</th>
                  </tr>
                </thead>
                <tbody>
                  {(selectedReturn.items || []).map((item, index) => (
                    <tr key={`${item.invoiceItemId}-${index}`}>
                      <td>{item.productName || `Product #${item.productId}`}</td>
                      <td>{item.returnedQuantity}</td>
                      <td>{formatAmount(item.refundAmount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {Number(selectedReturn.refundAmount || 0) > 0 &&
              selectedReturn.status === "COMPLETED" && (
                <div className="sr-refund-actions">
                  {refundStatus === "PENDING" && (
                    <button
                      className="sr-primary-button"
                      disabled={actionLoading}
                      onClick={() =>
                        handleRefundAction(selectedReturn.id, "initiate")
                      }
                    >
                      <IndianRupee size={16} />
                      {actionLoading ? "Processing..." : "Initiate Refund"}
                    </button>
                  )}

                  {refundStatus === "PROCESSING" && (
                    <button
                      className="sr-primary-button"
                      disabled={actionLoading}
                      onClick={() =>
                        handleRefundAction(selectedReturn.id, "verify")
                      }
                    >
                      <RefreshCw size={16} />
                      {actionLoading ? "Verifying..." : "Verify Refund"}
                    </button>
                  )}

                  {refundStatus === "COMPLETED" && (
                    <p className="sr-refund-complete">
                      <CheckCircle size={17} />
                      Refund completed.
                    </p>
                  )}

                  {refundStatus === "FAILED" && (
                    <p className="sr-warning">
                      Refund failed. Check the backend/payment status before
                      attempting another refund.
                    </p>
                  )}
                </div>
              )}
          </div>
        </div>
      )}
    </div>
  );
}

export default SalesReturnsPage;
