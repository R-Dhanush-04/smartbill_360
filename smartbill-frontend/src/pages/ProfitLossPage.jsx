
import { useCallback, useEffect, useState } from "react";
import {
  BarChart3,
  CalendarDays,
  RefreshCw,
  TrendingDown,
  TrendingUp,
  Wallet,
} from "lucide-react";

import api from "../api/axios";
import profitLossService from "../services/profitLossService";
import "../styles/profit-loss.css";

const getToday = () => {
  const date = new Date();
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
};

const getMonthStart = () => {
  const date = new Date();
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");

  return `${year}-${month}-01`;
};

const formatCurrency = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));

const formatDate = (value) => {
  if (!value) return "-";

  const date = new Date(`${value}T00:00:00`);

  if (Number.isNaN(date.getTime())) return "-";

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

function ProfitLossPage() {
  const [startDate, setStartDate] = useState(getMonthStart);
  const [endDate, setEndDate] = useState(getToday);
  const [branchId, setBranchId] = useState("");
  const [branches, setBranches] = useState([]);
  const [report, setReport] = useState(null);

  const [loading, setLoading] = useState(false);
  const [branchLoading, setBranchLoading] = useState(false);
  const [error, setError] = useState("");

  // Manual report refresh and Generate Report action.
  const loadReport = useCallback(async () => {
    if (!startDate || !endDate) {
      setError("Please select both start date and end date.");
      return;
    }

    if (startDate > endDate) {
      setError("Start date cannot be after end date.");
      return;
    }

    setLoading(true);
    setError("");

    try {
      const data = await profitLossService.getReport(
        startDate,
        endDate,
        branchId
      );

      setReport(data);
    } catch (err) {
      setReport(null);
      setError(
        err.response?.data?.message ||
          "Unable to generate Profit & Loss report."
      );
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate, branchId]);

  // Load branches when the page opens.
  useEffect(() => {
    let active = true;

    const fetchBranches = async () => {
      setBranchLoading(true);

      try {
        const response = await api.get("/api/branches");
        const data = response.data;

        if (!active) return;

        setBranches(
          Array.isArray(data) ? data : data?.content ?? []
        );
      } catch (err) {
        if (active) {
          setBranches([]);
          setError(
            err.response?.data?.message || "Unable to load branches."
          );
        }
      } finally {
        if (active) {
          setBranchLoading(false);
        }
      }
    };

    fetchBranches();

    return () => {
      active = false;
    };
  }, []);

  // Automatically generate report when filters change.
  useEffect(() => {
    let active = true;

    const fetchReport = async () => {
      if (!startDate || !endDate) {
        setError("Please select both start date and end date.");
        setReport(null);
        setLoading(false);
        return;
      }

      if (startDate > endDate) {
        setError("Start date cannot be after end date.");
        setReport(null);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError("");

      try {
        const data = await profitLossService.getReport(
          startDate,
          endDate,
          branchId
        );

        if (active) {
          setReport(data);
        }
      } catch (err) {
        if (active) {
          setReport(null);
          setError(
            err.response?.data?.message ||
              "Unable to generate Profit & Loss report."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchReport();

    return () => {
      active = false;
    };
  }, [startDate, endDate, branchId]);

  const summaryCards = report
    ? [
        {
          title: "Total Sales",
          value: report.totalSales,
          icon: TrendingUp,
          type: "blue",
        },
        {
          title: "Sales Returns",
          value: report.salesReturns,
          icon: TrendingDown,
          type: "rose",
        },
        {
          title: "Net Sales",
          value: report.netSales,
          icon: Wallet,
          type: "mint",
        },
        {
          title: "Gross Profit",
          value: report.grossProfit,
          icon: BarChart3,
          type: "purple",
        },
        {
          title: "Operating Expenses",
          value: report.operatingExpenses,
          icon: TrendingDown,
          type: "orange",
        },
        {
          title: "Net Profit",
          value: report.netProfit,
          icon: Wallet,
          type: Number(report.netProfit ?? 0) >= 0 ? "mint" : "rose",
        },
      ]
    : [];

  const reportRows = report
    ? [
        ["Total Sales", report.totalSales],
        ["Less: Sales Returns", report.salesReturns],
        ["Net Sales", report.netSales],
        ["Gross Cost of Goods Sold", report.grossCogs],
        ["Less: Returned Cost of Goods", report.returnedCogs],
        ["Net Cost of Goods Sold", report.netCogs],
        ["Gross Profit", report.grossProfit],
        ["Operating Expenses", report.operatingExpenses],
        ["Net Profit", report.netProfit],
      ]
    : [];

  return (
    <div className="profit-loss-page">
      <div className="profit-loss-header">
        <div>
          <span className="profit-loss-eyebrow">FINANCIAL REPORTS</span>
          <h1>Profit & Loss Report</h1>
          <p>
            Understand your business revenue, costs, expenses and profitability.
          </p>
        </div>

        <button
          type="button"
          className="pl-refresh-btn"
          onClick={loadReport}
          disabled={loading}
        >
          <RefreshCw size={17} />
          {loading ? "Loading..." : "Refresh Report"}
        </button>
      </div>

      <section className="pl-filter-card">
        <div className="pl-filter-heading">
          <CalendarDays size={19} />
          <h2>Report Filters</h2>
        </div>

        <div className="pl-filter-grid">
          <div className="pl-field">
            <label htmlFor="pl-start-date">Start Date</label>
            <input
              id="pl-start-date"
              type="date"
              value={startDate}
              max={endDate || getToday()}
              onChange={(event) => setStartDate(event.target.value)}
            />
          </div>

          <div className="pl-field">
            <label htmlFor="pl-end-date">End Date</label>
            <input
              id="pl-end-date"
              type="date"
              value={endDate}
              min={startDate}
              max={getToday()}
              onChange={(event) => setEndDate(event.target.value)}
            />
          </div>

          <div className="pl-field">
            <label htmlFor="pl-branch">Branch</label>
            <select
              id="pl-branch"
              value={branchId}
              onChange={(event) => setBranchId(event.target.value)}
              disabled={branchLoading}
            >
              <option value="">All Branches</option>

              {branches.map((branch) => (
                <option key={branch.id} value={branch.id}>
                  {branch.name}
                </option>
              ))}
            </select>
          </div>

          <div className="pl-filter-action">
            <button
              type="button"
              onClick={loadReport}
              disabled={loading}
            >
              <BarChart3 size={17} />
              Generate Report
            </button>
          </div>
        </div>
      </section>

      {error && (
        <div className="pl-error" role="alert">
          {error}
        </div>
      )}

      {loading && (
        <div className="pl-loading">
          Generating your financial report...
        </div>
      )}

      {!loading && report && (
        <>
          <div className="pl-report-period">
            <div>
              <span>REPORT PERIOD</span>
              <strong>
                {formatDate(report.startDate)} - {formatDate(report.endDate)}
              </strong>
            </div>

            <span className="pl-report-status">Report Generated</span>
          </div>

          <section className="pl-summary-grid">
            {summaryCards.map((card) => {
              const Icon = card.icon;

              return (
                <article className="pl-summary-card" key={card.title}>
                  <div className={`pl-summary-icon ${card.type}`}>
                    <Icon size={20} />
                  </div>

                  <span>{card.title}</span>
                  <strong>{formatCurrency(card.value)}</strong>
                </article>
              );
            })}
          </section>

          <section className="pl-details-card">
            <div className="pl-details-heading">
              <div>
                <h2>Profit & Loss Statement</h2>
                <p>
                  Detailed financial breakdown for the selected period.
                </p>
              </div>
            </div>

            <div className="pl-table-wrapper">
              <table className="pl-table">
                <thead>
                  <tr>
                    <th>Particulars</th>
                    <th className="pl-amount-heading">Amount</th>
                  </tr>
                </thead>

                <tbody>
                  {reportRows.map(([label, amount]) => {
                    const isNetSales = label === "Net Sales";
                    const isGrossProfit = label === "Gross Profit";
                    const isNetProfit = label === "Net Profit";

                    return (
                      <tr
                        key={label}
                        className={
                          isNetSales
                            ? "pl-highlight-row"
                            : isGrossProfit
                              ? "pl-gross-row"
                              : isNetProfit
                                ? "pl-net-row"
                                : ""
                        }
                      >
                        <td>{label}</td>
                        <td className="pl-amount">
                          {formatCurrency(amount)}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}

      {!loading && !report && !error && (
        <div className="pl-empty-state">
          No Profit & Loss report available for the selected period.
        </div>
      )}
    </div>
  );
}

export default ProfitLossPage;
