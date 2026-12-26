
import { useEffect, useMemo, useState, useCallback } from "react";
import {
  Search,
  Eye,
  Printer,
  RefreshCw,
  FileText,
  IndianRupee,
  X
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import invoiceService from "../services/invoiceService";
import "../styles/invoices.css";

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

const getBalance = (invoice) =>
  Math.max(
    0,
    Number(invoice.totalAmount || 0) -
      Number(invoice.paidAmount || 0)
  );

// Prevent backend values from being interpreted as HTML.
const escapeHtml = (value) =>
  String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");

function InvoicePage() {
  const { role } = useAuth();

  const [invoices, setInvoices] = useState([]);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [selectedInvoice, setSelectedInvoice] = useState(null);

  const [loading, setLoading] = useState(true);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [error, setError] = useState("");

  const loadInvoices = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const data =
        role === "CASHIER"
          ? await invoiceService.getMine()
          : await invoiceService.getAll();

      setInvoices(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load invoices. Please try again."
      );
    } finally {
      setLoading(false);
    }
  }, [role]);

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

      if (active) {
        setInvoices(Array.isArray(data) ? data : []);
      }
    } catch (err) {
      if (active) {
        setError(
          err.response?.data?.message ||
            "Unable to load invoices. Please try again."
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

  const filteredInvoices = useMemo(() => {
    return invoices.filter((invoice) => {
      const searchText = search.trim().toLowerCase();

      const matchesSearch =
        String(invoice.invoiceNumber || "")
          .toLowerCase()
          .includes(searchText) ||
        String(invoice.customerName || "")
          .toLowerCase()
          .includes(searchText) ||
        String(invoice.branchName || "")
          .toLowerCase()
          .includes(searchText);

      const matchesStatus =
        statusFilter === "ALL" ||
        invoice.paymentStatus === statusFilter;

      return matchesSearch && matchesStatus;
    });
  }, [invoices, search, statusFilter]);

  const summary = useMemo(() => {
    return invoices.reduce(
      (result, invoice) => {
        result.total += Number(invoice.totalAmount || 0);
        result.paid += Number(invoice.paidAmount || 0);
        result.balance += getBalance(invoice);
        result.count += 1;

        return result;
      },
      {
        total: 0,
        paid: 0,
        balance: 0,
        count: 0
      }
    );
  }, [invoices]);

  const openInvoice = async (id) => {
    try {
      setDetailsLoading(true);
      setError("");

      const invoice = await invoiceService.getById(id);

      setSelectedInvoice(invoice);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load invoice details."
      );
    } finally {
      setDetailsLoading(false);
    }
  };

  const printInvoice = () => {
    if (!selectedInvoice) return;

    const invoice = selectedInvoice;
    const items = Array.isArray(invoice.items)
      ? invoice.items
      : [];

    const safe = escapeHtml;

    const itemRows = items
      .map(
        (item) => `
          <tr>
            <td>${safe(item.productName || "-")}</td>
            <td>${safe(item.productSku || "-")}</td>
            <td>${safe(item.hsnCode || "-")}</td>
            <td>${safe(item.quantity ?? 0)}</td>
            <td>${safe(formatMoney(item.unitPrice))}</td>
            <td>${safe(formatMoney(item.discountAmount))}</td>
            <td>${safe(Number(item.gstRate || 0))}%</td>
            <td>${safe(formatMoney(item.lineTotal))}</td>
          </tr>
        `
      )
      .join("");

    const printWindow = window.open(
      "",
      "_blank",
      "width=1000,height=800"
    );

    if (!printWindow) {
      setError("Please allow pop-ups to print the invoice.");
      return;
    }

    const invoiceNumber = safe(invoice.invoiceNumber || "-");

    printWindow.document.open();

    printWindow.document.write(`
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="UTF-8" />
        <title>Invoice ${invoiceNumber}</title>

        <style>
          body {
            font-family: Arial, sans-serif;
            padding: 28px;
            color: #222;
          }

          h1 {
            margin-bottom: 5px;
          }

          .muted {
            color: #666;
          }

          .details {
            display: flex;
            justify-content: space-between;
            gap: 20px;
            margin: 24px 0;
          }

          table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 20px;
          }

          th, td {
            border: 1px solid #ddd;
            padding: 9px;
            text-align: left;
            font-size: 12px;
          }

          th {
            background: #f2f5f7;
          }

          .totals {
            margin: 24px 0 0 auto;
            width: 320px;
          }

          .totals div {
            display: flex;
            justify-content: space-between;
            padding: 6px 0;
          }

          .grand {
            font-weight: bold;
            border-top: 2px solid #222;
          }

          @media print {
            body {
              padding: 0;
            }
          }
        </style>
      </head>

      <body>
        <h1>${safe(invoice.sellerLegalName || "SmartBill 360")}</h1>

        <p class="muted">
          GSTIN: ${safe(invoice.sellerGstNumber || "-")}
        </p>

        <h2>Tax Invoice</h2>

        <div class="details">
          <div>
            <strong>Invoice:</strong>
            ${invoiceNumber}
            <br />

            <strong>Date:</strong>
            ${safe(formatDate(invoice.createdAt))}
            <br />

            <strong>Branch:</strong>
            ${safe(invoice.branchName || "-")}
          </div>

          <div>
            <strong>Customer:</strong>
            ${safe(invoice.customerName || "Walk-in Customer")}
            <br />

            <strong>Customer GSTIN:</strong>
            ${safe(invoice.customerGstNumber || "-")}
            <br />

            <strong>Place of Supply:</strong>
            ${safe(invoice.placeOfSupplyStateCode || "-")}
          </div>
        </div>

        <table>
          <thead>
            <tr>
              <th>Product</th>
              <th>SKU</th>
              <th>HSN</th>
              <th>Qty</th>
              <th>Price</th>
              <th>Discount</th>
              <th>GST</th>
              <th>Total</th>
            </tr>
          </thead>

          <tbody>
            ${itemRows}
          </tbody>
        </table>

        <div class="totals">
          <div>
            <span>Subtotal</span>
            <span>${safe(formatMoney(invoice.subtotal))}</span>
          </div>

          <div>
            <span>Discount</span>
            <span>${safe(formatMoney(invoice.discountAmount))}</span>
          </div>

          <div>
            <span>Taxable Amount</span>
            <span>${safe(formatMoney(invoice.taxableAmount))}</span>
          </div>

          <div>
            <span>CGST</span>
            <span>${safe(formatMoney(invoice.cgstAmount))}</span>
          </div>

          <div>
            <span>SGST</span>
            <span>${safe(formatMoney(invoice.sgstAmount))}</span>
          </div>

          <div>
            <span>IGST</span>
            <span>${safe(formatMoney(invoice.igstAmount))}</span>
          </div>

          <div>
            <span>Total GST</span>
            <span>${safe(formatMoney(invoice.totalGstAmount))}</span>
          </div>

          <div class="grand">
            <span>Grand Total</span>
            <span>${safe(formatMoney(invoice.totalAmount))}</span>
          </div>

          <div>
            <span>Paid</span>
            <span>${safe(formatMoney(invoice.paidAmount))}</span>
          </div>

          <div>
            <span>Balance</span>
            <span>${safe(formatMoney(getBalance(invoice)))}</span>
          </div>
        </div>

        <p class="muted">
          Payment Status: ${safe(invoice.paymentStatus || "UNPAID")}
        </p>

        <script>
          window.onload = function() {
            window.focus();
            window.print();
          };
        </script>
      </body>
      </html>
    `);

    printWindow.document.close();
  };

  return (
    <div className="invoice-page">

      <div className="invoice-page-header">
        <div>
          <span className="invoice-eyebrow">
            BILLING MANAGEMENT
          </span>

          <h2>Invoices</h2>

          <p>
            View, search and manage your business invoices.
          </p>
        </div>

        <button
          className="invoice-refresh-btn"
          onClick={loadInvoices}
          disabled={loading}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="invoice-error" role="alert">
          {error}
        </div>
      )}

      <div className="invoice-summary-grid">

        <div className="invoice-summary-card">
          <div className="invoice-summary-icon blue">
            <FileText size={21} />
          </div>

          <span>Total Invoices</span>
          <strong>{summary.count}</strong>
        </div>

        <div className="invoice-summary-card">
          <div className="invoice-summary-icon purple">
            <IndianRupee size={21} />
          </div>

          <span>Total Billed</span>
          <strong>{formatMoney(summary.total)}</strong>
        </div>

        <div className="invoice-summary-card">
          <div className="invoice-summary-icon green">
            <IndianRupee size={21} />
          </div>

          <span>Total Received</span>
          <strong>{formatMoney(summary.paid)}</strong>
        </div>

        <div className="invoice-summary-card">
          <div className="invoice-summary-icon orange">
            <IndianRupee size={21} />
          </div>

          <span>Outstanding</span>
          <strong>{formatMoney(summary.balance)}</strong>
        </div>

      </div>

      <div className="invoice-content-card">

        <div className="invoice-toolbar">

          <div className="invoice-search">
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
            value={statusFilter}
            onChange={(event) =>
              setStatusFilter(event.target.value)
            }
          >
            <option value="ALL">All Payment Status</option>
            <option value="PAID">Paid</option>
            <option value="PARTIALLY_PAID">
              Partially Paid
            </option>
            <option value="UNPAID">Unpaid</option>
          </select>

        </div>

        {loading ? (
          <div className="invoice-empty">
            Loading invoices...
          </div>
        ) : filteredInvoices.length === 0 ? (
          <div className="invoice-empty">
            <FileText size={35} />

            <strong>No invoices found</strong>

            <span>
              Try changing your search or filter.
            </span>
          </div>
        ) : (
          <div className="invoice-table-wrapper">

            <table className="invoice-table">

              <thead>
                <tr>
                  <th>Invoice Number</th>
                  <th>Customer</th>
                  <th>Branch</th>
                  <th>Date</th>
                  <th>Total Amount</th>
                  <th>Paid</th>
                  <th>Balance</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {filteredInvoices.map((invoice) => (
                  <tr key={invoice.id}>

                    <td className="invoice-number">
                      {invoice.invoiceNumber || "-"}
                    </td>

                    <td>
                      {invoice.customerName || "Walk-in Customer"}
                    </td>

                    <td>
                      {invoice.branchName || "-"}
                    </td>

                    <td>
                      {formatDate(invoice.createdAt)}
                    </td>

                    <td>
                      {formatMoney(invoice.totalAmount)}
                    </td>

                    <td className="invoice-paid">
                      {formatMoney(invoice.paidAmount)}
                    </td>

                    <td className="invoice-balance">
                      {formatMoney(getBalance(invoice))}
                    </td>

                    <td>
                      <span
                        className={`invoice-status ${String(
                          invoice.paymentStatus || "UNPAID"
                        ).toLowerCase()}`}
                      >
                        {String(
                          invoice.paymentStatus || "UNPAID"
                        ).replaceAll("_", " ")}
                      </span>
                    </td>

                    <td>
                    <button className="invoice-view-btn" onClick={() => openInvoice(invoice.id)} title="View invoice" aria-label="View invoice" disabled={detailsLoading}>
                      <Eye size={17} />
                      </button>
                    </td>

                  </tr>
                ))}
              </tbody>

            </table>
          </div>
        )}

        <div className="invoice-table-footer">
          Showing {filteredInvoices.length} of {invoices.length} invoices
        </div>

      </div>

      {detailsLoading && (
        <div className="invoice-modal-overlay">
          <div className="invoice-modal-loading">
            Loading invoice details...
          </div>
        </div>
      )}

      {selectedInvoice && (
        <div
          className="invoice-modal-overlay"
          onClick={() => setSelectedInvoice(null)}
        >
          <div
            className="invoice-modal"
            onClick={(event) => event.stopPropagation()}
          >

            <div className="invoice-modal-header">

              <div>
                <span className="invoice-eyebrow">
                  INVOICE DETAILS
                </span>

                <h3>
                  {selectedInvoice.invoiceNumber}
                </h3>
              </div>

              <button
                className="invoice-close-btn"
                onClick={() => setSelectedInvoice(null)}
                aria-label="Close invoice details"
              >
                <X size={20} />
              </button>

            </div>

            <div className="invoice-detail-grid">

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
                <span>Created By</span>
                <strong>
                  {selectedInvoice.createdByName || "-"}
                </strong>
              </div>

              <div>
                <span>Invoice Date</span>
                <strong>
                  {formatDate(selectedInvoice.createdAt)}
                </strong>
              </div>

              <div>
                <span>Customer GSTIN</span>
                <strong>
                  {selectedInvoice.customerGstNumber || "-"}
                </strong>
              </div>

              <div>
                <span>Seller GSTIN</span>
                <strong>
                  {selectedInvoice.sellerGstNumber || "-"}
                </strong>
              </div>

              <div>
                <span>Place of Supply</span>
                <strong>
                  {selectedInvoice.placeOfSupplyStateCode || "-"}
                </strong>
              </div>

              <div>
                <span>Payment Status</span>
                <strong>
                  {selectedInvoice.paymentStatus || "UNPAID"}
                </strong>
              </div>

            </div>

            <h4 className="invoice-section-title">
              Invoice Items
            </h4>

            <div className="invoice-items-wrapper">

              <table className="invoice-table invoice-items-table">

                <thead>
                  <tr>
                    <th>Product</th>
                    <th>HSN</th>
                    <th>Qty</th>
                    <th>Price</th>
                    <th>Discount</th>
                    <th>GST Rate</th>
                    <th>GST Amount</th>
                    <th>Line Total</th>
                  </tr>
                </thead>

                <tbody>
                  {(Array.isArray(selectedInvoice.items) ? selectedInvoice.items : []).map((item) => (
                    <tr key={item.id}>

                      <td>
                        <strong>
                          {item.productName || "-"}
                        </strong>

                        <small>
                          {item.productSku || ""}
                        </small>
                      </td>

                      <td>{item.hsnCode || "-"}</td>

                      <td>{item.quantity ?? 0}</td>

                      <td>{formatMoney(item.unitPrice)}</td>

                      <td>{formatMoney(item.discountAmount)}</td>

                      <td>
                        {Number(item.gstRate || 0)}%
                      </td>

                      <td>{formatMoney(item.gstAmount)}</td>

                      <td>{formatMoney(item.lineTotal)}</td>

                    </tr>
                  ))}
                </tbody>

              </table>

            </div>

            <div className="invoice-tax-summary">

              <div>
                <span>Subtotal</span>
                <strong>
                  {formatMoney(selectedInvoice.subtotal)}
                </strong>
              </div>

              <div>
                <span>Discount</span>
                <strong>
                  {formatMoney(selectedInvoice.discountAmount)}
                </strong>
              </div>

              <div>
                <span>Taxable Amount</span>
                <strong>
                  {formatMoney(selectedInvoice.taxableAmount)}
                </strong>
              </div>

              <div>
                <span>CGST</span>
                <strong>
                  {formatMoney(selectedInvoice.cgstAmount)}
                </strong>
              </div>

              <div>
                <span>SGST</span>
                <strong>
                  {formatMoney(selectedInvoice.sgstAmount)}
                </strong>
              </div>

              <div>
                <span>IGST</span>
                <strong>
                  {formatMoney(selectedInvoice.igstAmount)}
                </strong>
              </div>

              <div>
                <span>Total GST</span>
                <strong>
                  {formatMoney(selectedInvoice.totalGstAmount)}
                </strong>
              </div>

              <div className="invoice-grand-total">
                <span>Grand Total</span>
                <strong>
                  {formatMoney(selectedInvoice.totalAmount)}
                </strong>
              </div>

              <div>
                <span>Paid Amount</span>
                <strong>
                  {formatMoney(selectedInvoice.paidAmount)}
                </strong>
              </div>

              <div>
                <span>Outstanding</span>
                <strong>
                  {formatMoney(getBalance(selectedInvoice))}
                </strong>
              </div>

            </div>

            <div className="invoice-modal-actions">

              <button
                className="invoice-print-btn"
                onClick={printInvoice}
              >
                <Printer size={17} />
                Print Invoice
              </button>

              <button
                className="invoice-cancel-btn"
                onClick={() => setSelectedInvoice(null)}
              >
                Close
              </button>

            </div>

          </div>
        </div>
      )}

    </div>
  );
}

export default InvoicePage;
