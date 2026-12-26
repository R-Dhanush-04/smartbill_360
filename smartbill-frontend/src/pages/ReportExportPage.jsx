
import { useCallback, useEffect, useState } from "react";
import {
  FileSpreadsheet,
  FileText,
  Download,
  CalendarDays,
  RefreshCw,
} from "lucide-react";

import api from "../api/axios";
import reportExportService from "../services/reportExportService";
import "../styles/report-export.css";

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

function getErrorMessage(error) {
  const responseData = error.response?.data;

  if (responseData instanceof Blob) {
    return responseData.text().then((text) => {
      try {
        const parsed = JSON.parse(text);
        return parsed.message || parsed.error || "Export failed.";
      } catch {
        return "Export failed. Please try again.";
      }
    });
  }

  return Promise.resolve(
    responseData?.message ||
      error.message ||
      "Unable to export report."
  );
}

function downloadBlob(blob, filename) {
  const fileUrl = window.URL.createObjectURL(blob);
  const link = document.createElement("a");

  link.href = fileUrl;
  link.download = filename;

  document.body.appendChild(link);
  link.click();
  link.remove();

  window.URL.revokeObjectURL(fileUrl);
}

function ReportExportPage() {
  const [startDate, setStartDate] = useState(getMonthStart);
  const [endDate, setEndDate] = useState(getToday);
  const [branchId, setBranchId] = useState("");

  const [branches, setBranches] = useState([]);
  const [loadingBranches, setLoadingBranches] = useState(false);
  const [activeDownload, setActiveDownload] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadBranches = useCallback(async () => {
    setLoadingBranches(true);

    try {
      const response = await api.get("/api/branches");
      const data = response.data;

      setBranches(
        Array.isArray(data) ? data : data?.content ?? []
      );
    } catch (err) {
      setBranches([]);
      setError(
        err.response?.data?.message ||
          "Unable to load branches."
      );
    } finally {
      setLoadingBranches(false);
    }
  }, []);

  useEffect(() => {
  let active = true;

  const fetchBranches = async () => {
    setLoadingBranches(true);

    try {
      const response = await api.get("/api/branches");
      const data = response.data;

      if (active) {
        setBranches(
          Array.isArray(data) ? data : data?.content ?? []
        );
      }
    } catch (err) {
      if (active) {
        setBranches([]);
        setError(
          err.response?.data?.message ||
            "Unable to load branches."
        );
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

  const validateFilters = () => {
    if (!startDate || !endDate) {
      setError("Please select both start date and end date.");
      return false;
    }

    if (startDate > endDate) {
      setError("Start date cannot be after end date.");
      return false;
    }

    if (endDate > getToday()) {
      setError("End date cannot be in the future.");
      return false;
    }

    return true;
  };

  const handleDownload = async (reportType, fileType) => {
    setError("");
    setSuccess("");

    if (!validateFilters()) {
      return;
    }

    const downloadKey = `${reportType}-${fileType}`;

    setActiveDownload(downloadKey);

    try {
      let response;

      if (reportType === "gst-summary" && fileType === "pdf") {
        response = await reportExportService.downloadGstSummaryPdf(
          startDate,
          endDate,
          branchId
        );
      } else if (
        reportType === "gst-summary" &&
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
      const reportName =
        reportType === "gst-summary" ? "GST-Summary" : "GSTR-1";

      const filename =
        `${reportName}_${startDate}_to_${endDate}.${extension}`;

      downloadBlob(response.data, filename);

      setSuccess(`${reportName} ${fileType.toUpperCase()} downloaded successfully.`);
    } catch (err) {
      const message = await getErrorMessage(err);
      setError(message);
    } finally {
      setActiveDownload("");
    }
  };

  const isDownloading = (reportType, fileType) =>
    activeDownload === `${reportType}-${fileType}`;

  return (
    <div className="report-export-page">
      <div className="re-header">
        <div>
          <span className="re-eyebrow">REPORT CENTER</span>
          <h1>PDF & Excel Exports</h1>
          <p>
            Download your GST reports in PDF and Excel formats.
          </p>
        </div>

        <button
          type="button"
          className="re-refresh-button"
          onClick={loadBranches}
          disabled={loadingBranches}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      <section className="re-filter-card">
        <div className="re-section-heading">
          <CalendarDays size={19} />
          <h2>Export Filters</h2>
        </div>

        <div className="re-filter-grid">
          <div className="re-field">
            <label htmlFor="re-start-date">Start Date</label>
            <input
              id="re-start-date"
              type="date"
              value={startDate}
              max={endDate || getToday()}
              onChange={(event) => setStartDate(event.target.value)}
            />
          </div>

          <div className="re-field">
            <label htmlFor="re-end-date">End Date</label>
            <input
              id="re-end-date"
              type="date"
              value={endDate}
              min={startDate}
              max={getToday()}
              onChange={(event) => setEndDate(event.target.value)}
            />
          </div>

          <div className="re-field">
            <label htmlFor="re-branch">Branch</label>
            <select
              id="re-branch"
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
      </section>

      {error && (
        <div className="re-alert re-alert-error" role="alert">
          {error}
        </div>
      )}

      {success && (
        <div className="re-alert re-alert-success" role="status">
          {success}
        </div>
      )}

      <section className="re-report-grid">
        <article className="re-report-card">
          <div className="re-report-icon gst">
            <FileText size={23} />
          </div>

          <div className="re-report-content">
            <h2>GST Summary Report</h2>
            <p>
              Export the GST summary for your selected date range
              and branch.
            </p>
          </div>

          <div className="re-download-actions">
            <button
              type="button"
              className="re-pdf-button"
              onClick={() => handleDownload("gst-summary", "pdf")}
              disabled={Boolean(activeDownload)}
            >
              <FileText size={17} />
              {isDownloading("gst-summary", "pdf")
                ? "Preparing PDF..."
                : "Download PDF"}
            </button>

            <button
              type="button"
              className="re-excel-button"
              onClick={() => handleDownload("gst-summary", "excel")}
              disabled={Boolean(activeDownload)}
            >
              <FileSpreadsheet size={17} />
              {isDownloading("gst-summary", "excel")
                ? "Preparing Excel..."
                : "Download Excel"}
            </button>
          </div>
        </article>

        <article className="re-report-card">
          <div className="re-report-icon gstr">
            <FileSpreadsheet size={23} />
          </div>

          <div className="re-report-content">
            <h2>GSTR-1 Report</h2>
            <p>
              Export invoice details for your selected date range
              and branch.
            </p>
          </div>

          <div className="re-download-actions">
            <button
              type="button"
              className="re-pdf-button"
              onClick={() => handleDownload("gstr1", "pdf")}
              disabled={Boolean(activeDownload)}
            >
              <FileText size={17} />
              {isDownloading("gstr1", "pdf")
                ? "Preparing PDF..."
                : "Download PDF"}
            </button>

            <button
              type="button"
              className="re-excel-button"
              onClick={() => handleDownload("gstr1", "excel")}
              disabled={Boolean(activeDownload)}
            >
              <FileSpreadsheet size={17} />
              {isDownloading("gstr1", "excel")
                ? "Preparing Excel..."
                : "Download Excel"}
            </button>
          </div>
        </article>
      </section>

      <div className="re-note">
        <Download size={17} />
        <p>
          Export access is controlled by your backend permissions.
          Only reports supported by the backend export APIs are shown here.
        </p>
      </div>
    </div>
  );
}

export default ReportExportPage;
