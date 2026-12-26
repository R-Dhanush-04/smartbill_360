import { useCallback, useEffect, useState } from "react";
import {
  CalendarDays,
  RefreshCw,
  FileSpreadsheet,
  FileText,
  Download,
  ReceiptText,
  IndianRupee,
  TrendingUp,
  Building2,
  AlertCircle,
} from "lucide-react";

import branchService from "../services/branchService";
import gstReportService from "../services/gstReportService";
import reportExportService from "../services/reportExportService";

import "../styles/gst-reports.css";

const getToday = () => {
  const date = new Date();

  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, "0"),
    String(date.getDate()).padStart(2, "0"),
  ].join("-");
};

const getMonthStart = () => {
  const date = new Date();

  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, "0"),
    "01",
  ].join("-");
};

const formatCurrency = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));

const formatDate = (value) => {
  if (!value) return "-";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "-";

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

const getErrorMessage = (error) => {
  const data = error.response?.data;

  if (typeof data === "string") return data;

  return (
    data?.message ||
    data?.detail ||
    error.message ||
    "Unable to load GST reports."
  );
};

const downloadBlob = (blob, filename) => {
  const fileUrl = window.URL.createObjectURL(blob);
  const link = document.createElement("a");

  link.href = fileUrl;
  link.download = filename;

  document.body.appendChild(link);
  link.click();
  link.remove();

  window.setTimeout(() => {
    window.URL.revokeObjectURL(fileUrl);
  }, 1000);
};

function GstReportPage() {
  const [startDate, setStartDate] = useState(getMonthStart);
  const [endDate, setEndDate] = useState(getToday);
  const [branchId, setBranchId] = useState("");

  const [branches, setBranches] = useState([]);
  const [summary, setSummary] = useState(null);
  const [invoices, setInvoices] = useState([]);

  const [loading, setLoading] = useState(true);
  const [loadingBranches, setLoadingBranches] = useState(false);
  const [activeDownload, setActiveDownload] = useState("");

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadBranches = useCallback(async () => {
    setLoadingBranches(true);

    try {
      const data = await branchService.getAll();

      setBranches(
        Array.isArray(data) ? data : data?.content ?? []
      );
    } catch (err) {
      setBranches([]);
      setError(getErrorMessage(err));
    } finally {
      setLoadingBranches(false);
    }
  }, []);

  const loadReports = useCallback(async () => {
    if (!startDate || !endDate) {
      setError("Please select both dates.");
      return;
    }

    if (startDate > endDate) {
      setError("Start date cannot be after end date.");
      return;
    }

    if (endDate > getToday()) {
      setError("End date cannot be in the future.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");

    try {
      const [summaryData, invoiceData] = await Promise.all([
        gstReportService.getSummary(
          startDate,
          endDate,
          branchId
        ),
        gstReportService.getGstr1(
          startDate,
          endDate,
          branchId
        ),
      ]);

      setSummary(summaryData);
      setInvoices(
        Array.isArray(invoiceData) ? invoiceData : []
      );
    } catch (err) {
      setSummary(null);
      setInvoices([]);
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate, branchId]);

 

 useEffect(() => {
  let active = true;

  const fetchBranches = async () => {
    setLoadingBranches(true);

    try {
      const data = await branchService.getAll();

      if (active) {
        setBranches(
          Array.isArray(data) ? data : data?.content ?? []
        );
      }
    } catch (err) {
      if (active) {
        setBranches([]);
        setError(getErrorMessage(err));
      }
    } finally {
      if (active) {
        setLoadingBranches(false);
      }
    }
  };

  fetchBranches();

  return () => {
    active = false;
  };
}, []);

useEffect(() => {
  let active = true;

  const fetchReports = async () => {
    if (!startDate || !endDate) {
      setError("Please select both dates.");
      setLoading(false);
      return;
    }

    if (startDate > endDate) {
      setError("Start date cannot be after end date.");
      setLoading(false);
      return;
    }

    if (endDate > getToday()) {
      setError("End date cannot be in the future.");
      setLoading(false);
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");

    try {
      const [summaryData, invoiceData] = await Promise.all([
        gstReportService.getSummary(startDate, endDate, branchId),
        gstReportService.getGstr1(startDate, endDate, branchId),
      ]);

      if (active) {
        setSummary(summaryData);
        setInvoices(
          Array.isArray(invoiceData) ? invoiceData : []
        );
      }
    } catch (err) {
      if (active) {
        setSummary(null);
        setInvoices([]);
        setError(getErrorMessage(err));
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchReports();

  return () => {
    active = false;
  };
}, [startDate, endDate, branchId]);

  const handleDownload = async (reportType, fileType) => {
    setError("");
    setSuccess("");

    if (!startDate || !endDate || startDate > endDate || endDate > getToday()) {
  setError("Please select a valid date range. End date cannot be in the future.");
  return;
}

    const downloadKey = `${reportType}-${fileType}`;

    setActiveDownload(downloadKey);

    try {
      let response;

      if (reportType === "summary" && fileType === "pdf") {
        response = await reportExportService.downloadGstSummaryPdf(
          startDate,
          endDate,
          branchId
        );
      } else if (
        reportType === "summary" &&
        fileType === "excel"
      ) {
        response = await reportExportService.downloadGstSummaryExcel(
          startDate,
          endDate,
          branchId
        );
      } else if (reportType === "gstr1" && fileType === "pdf") {
        response = await reportExportService.downloadGstr1Pdf(
          startDate,
          endDate,
          branchId
        );
      } else {
        response = await reportExportService.downloadGstr1Excel(
          startDate,
          endDate,
          branchId
        );
      }

      if (!(response.data instanceof Blob) || response.data.size === 0) {
        throw new Error("The server returned an empty file.");
      }

      const extension = fileType === "pdf" ? "pdf" : "xlsx";

      const filename =
        `${reportType === "summary" ? "GST-Summary" : "GSTR-1"}` +
        `_${startDate}_to_${endDate}.${extension}`;

      downloadBlob(response.data, filename);

      setSuccess(`${filename} downloaded successfully.`);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setActiveDownload("");
    }
  };

  const isDownloading = (reportType, fileType) =>
    activeDownload === `${reportType}-${fileType}`;

  const summaryCards = [
    {
      title: "Taxable Value",
      value: summary?.taxableValue,
      icon: IndianRupee,
      color: "lavender",
    },
    {
      title: "CGST",
      value: summary?.cgstAmount,
      icon: TrendingUp,
      color: "mint",
    },
    {
      title: "SGST",
      value: summary?.sgstAmount,
      icon: TrendingUp,
      color: "peach",
    },
    {
      title: "IGST",
      value: summary?.igstAmount,
      icon: TrendingUp,
      color: "sky",
    },
    {
      title: "Total GST",
      value: summary?.totalGstAmount,
      icon: ReceiptText,
      color: "rose",
    },
    {
      title: "Invoice Value",
      value: summary?.totalInvoiceValue,
      icon: IndianRupee,
      color: "yellow",
    },
  ];

  return (
    <div className="gst-page">
      <header className="gst-header">
        <div>
          <span className="gst-eyebrow">TAX & COMPLIANCE</span>

          <h1>GST Reports</h1>

          <p>
            Monitor GST collections and review invoice-wise GSTR-1 data.
          </p>
        </div>

        <button
          type="button"
          className="gst-refresh-button"
          onClick={() => {
            loadBranches();
            loadReports();
          }}
          disabled={loading || loadingBranches}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </header>

      <section className="gst-filter-card">
        <div className="gst-section-heading">
          <CalendarDays size={19} />
          <h2>Report Filters</h2>
        </div>

        <div className="gst-filter-grid">
          <div className="gst-field">
            <label htmlFor="gst-start-date">Start Date</label>

            <input
              id="gst-start-date"
              type="date"
              value={startDate}
              max={endDate || getToday()}
              onChange={(event) => setStartDate(event.target.value)}
            />
          </div>

          <div className="gst-field">
            <label htmlFor="gst-end-date">End Date</label>

            <input
              id="gst-end-date"
              type="date"
              value={endDate}
              min={startDate}
              max={getToday()}
              onChange={(event) => setEndDate(event.target.value)}
            />
          </div>

          <div className="gst-field">
            <label htmlFor="gst-branch">
              <Building2 size={15} />
              Branch
            </label>

            <select
              id="gst-branch"
              value={branchId}
              onChange={(event) => setBranchId(event.target.value)}
              disabled={loadingBranches}
            >
              <option value="">All Branches</option>

              {branches.map((branch) => (
                <option key={branch.id} value={branch.id}>
                  {branch.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="gst-filter-footer">
          <span>
            {summary
              ? `${summary.invoiceCount ?? 0} invoices found`
              : "Select your reporting period"}
          </span>

          <button
            type="button"
            className="gst-apply-button"
            onClick={loadReports}
            disabled={loading}
          >
            <TrendingUp size={16} />
            Apply Filters
          </button>
        </div>
      </section>

      {error && (
        <div className="gst-alert gst-alert-error" role="alert">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {success && (
        <div className="gst-alert gst-alert-success" role="status">
          {success}
        </div>
      )}

      <section className="gst-summary-section">
        <div className="gst-section-title">
          <div>
            <h2>GST Summary</h2>
            <p>Tax breakdown for the selected reporting period.</p>
          </div>

          <span className="gst-period">
            {startDate} – {endDate}
          </span>
        </div>

        {loading ? (
          <div className="gst-loading">
            <span className="gst-spinner" />
            Loading GST summary...
          </div>
        ) : (
          <div className="gst-summary-grid">
            {summaryCards.map((card) => {
              const Icon = card.icon;

              return (
                <article
                  className="gst-summary-card"
                  key={card.title}
                >
                  <div className={`gst-summary-icon ${card.color}`}>
                    <Icon size={21} />
                  </div>

                  <div>
                    <span>{card.title}</span>
                    <strong>{formatCurrency(card.value)}</strong>
                  </div>
                </article>
              );
            })}

            <article className="gst-summary-card gst-count-card">
              <div className="gst-summary-icon indigo">
                <ReceiptText size={21} />
              </div>

              <div>
                <span>Invoice Count</span>
                <strong>{summary?.invoiceCount ?? 0}</strong>
              </div>
            </article>
          </div>
        )}
      </section>

      <section className="gst-export-section">
        <div className="gst-section-title">
          <div>
            <h2>Download Reports</h2>
            <p>Export reports using the selected date and branch filters.</p>
          </div>
        </div>

        <div className="gst-export-grid">
          {[
            {
              type: "summary",
              title: "GST Summary",
              description: "Taxable value and GST component breakdown.",
              color: "lavender",
            },
            {
              type: "gstr1",
              title: "GSTR-1",
              description: "Invoice-wise GST reporting details.",
              color: "mint",
            },
          ].map((report) => (
            <article className="gst-export-card" key={report.type}>
              <div className={`gst-export-icon ${report.color}`}>
                {report.type === "summary" ? (
                  <FileText size={23} />
                ) : (
                  <FileSpreadsheet size={23} />
                )}
              </div>

              <div className="gst-export-content">
                <h3>{report.title}</h3>
                <p>{report.description}</p>
              </div>

              <div className="gst-export-actions">
                <button
                  type="button"
                  className="gst-pdf-button"
                  onClick={() => handleDownload(report.type, "pdf")}
                  disabled={Boolean(activeDownload)}
                >
                  <FileText size={16} />
                  {isDownloading(report.type, "pdf")
                    ? "Preparing..."
                    : "PDF"}
                </button>

                <button
                  type="button"
                  className="gst-excel-button"
                  onClick={() => handleDownload(report.type, "excel")}
                  disabled={Boolean(activeDownload)}
                >
                  <FileSpreadsheet size={16} />
                  {isDownloading(report.type, "excel")
                    ? "Preparing..."
                    : "Excel"}
                </button>
              </div>
            </article>
          ))}
        </div>
      </section>

      <section className="gst-table-section">
        <div className="gst-section-title">
          <div>
            <h2>GSTR-1 Invoice Details</h2>
            <p>Invoice-wise taxable values and GST components.</p>
          </div>

          <span className="gst-record-count">
            {invoices.length} Records
          </span>
        </div>

        {loading ? (
          <div className="gst-loading">
            <span className="gst-spinner" />
            Loading invoice details...
          </div>
        ) : invoices.length === 0 ? (
          <div className="gst-empty">
            <FileSpreadsheet size={35} />
            <h3>No GST invoices found</h3>
            <p>
              No invoice records are available for the selected filters.
            </p>
          </div>
        ) : (
          <div className="gst-table-wrapper">
            <table className="gst-table">
              <thead>
                <tr>
                  <th>Invoice No.</th>
                  <th>Date</th>
                  <th>Customer</th>
                  <th>Customer GSTIN</th>
                  <th>Place of Supply</th>
                  <th>Taxable Value</th>
                  <th>CGST</th>
                  <th>SGST</th>
                  <th>IGST</th>
                  <th>Total GST</th>
                  <th>Invoice Value</th>
                </tr>
              </thead>

              <tbody>
                {invoices.map((invoice) => (
                  <tr key={invoice.invoiceId ?? invoice.invoiceNumber}>
                    <td className="gst-invoice-number">
                      {invoice.invoiceNumber || "-"}
                    </td>

                    <td>{formatDate(invoice.invoiceDate)}</td>

                    <td>{invoice.customerName || "Walk-in Customer"}</td>

                    <td>{invoice.customerGstNumber || "-"}</td>

                    <td>{invoice.placeOfSupplyStateCode || "-"}</td>

                    <td>{formatCurrency(invoice.taxableAmount)}</td>

                    <td>{formatCurrency(invoice.cgstAmount)}</td>

                    <td>{formatCurrency(invoice.sgstAmount)}</td>

                    <td>{formatCurrency(invoice.igstAmount)}</td>

                    <td className="gst-total-cell">
                      {formatCurrency(invoice.totalGstAmount)}
                    </td>

                    <td className="gst-total-cell">
                      {formatCurrency(invoice.totalInvoiceValue)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <div className="gst-note">
        <Download size={17} />
        <p>
          GST report exports use the same date range and branch filters.
          Access is enforced by backend role permissions.
        </p>
      </div>
    </div>
  );
}

export default GstReportPage;