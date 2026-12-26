
import { useEffect, useMemo, useRef, useState } from "react";
import {
  BarChart3,
  RefreshCw,
  TrendingUp,
  FileText,
  IndianRupee,
  Package,
  CalendarDays,
  AlertCircle,
} from "lucide-react";
import api from "../api/axios";
import analyticsService from "../services/analyticsService";
import "../styles/sales-analytics.css";

const today = new Date();
const dateString = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

const formatAmount = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });

const formatNumber = (value) =>
  Number(value || 0).toLocaleString("en-IN");

const getErrorMessage = (error) =>
  error.response?.data?.message ||
  error.response?.data?.error ||
  error.message ||
  "Unable to load analytics.";

const toArray = (data) => {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  if (Array.isArray(data?.dailySales)) return data.dailySales;
  if (Array.isArray(data?.monthlySales)) return data.monthlySales;
  if (Array.isArray(data?.yearlySales)) return data.yearlySales;
  return data ? [data] : [];
};

function SalesAnalyticsPage() {
  const [period, setPeriod] = useState("daily");
  const [startDate, setStartDate] = useState(
    dateString(new Date(today.getFullYear(), today.getMonth(), 1))
  );
  const [endDate, setEndDate] = useState(dateString(today));
  const [year, setYear] = useState(String(today.getFullYear()));
  const [startYear, setStartYear] = useState(
    String(today.getFullYear() - 4)
  );
  const [endYear, setEndYear] = useState(String(today.getFullYear()));
  const [branchId, setBranchId] = useState("");

  const [branches, setBranches] = useState([]);
  const [salesData, setSalesData] = useState([]);
  const [bestSellingProducts, setBestSellingProducts] = useState([]);

  const [loading, setLoading] = useState(false);
  const [branchLoading, setBranchLoading] = useState(true);
  const [error, setError] = useState("");
  const initialFiltersRef = useRef({
    period,
    startDate,
    endDate,
    year,
    startYear,
    endYear,
    branchId,
  });

  useEffect(() => {
    const loadBranches = async () => {
      try {
        const response = await api.get("/api/branches");
        setBranches(Array.isArray(response.data) ? response.data : []);
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setBranchLoading(false);
      }
    };

    loadBranches();
  }, []);

  const loadAnalytics = async () => {
    setError("");

    if (period === "daily" && startDate > endDate) {
      setError("Start date cannot be after end date.");
      return;
    }

    if (
      period === "yearly" &&
      (Number(startYear) > Number(endYear) ||
        !Number.isInteger(Number(startYear)) ||
        !Number.isInteger(Number(endYear)))
    ) {
      setError("Please enter a valid year range.");
      return;
    }

    setLoading(true);

    try {
      let response;

      if (period === "daily") {
        response = await analyticsService.getDailySales({
          startDate,
          endDate,
          branchId,
        });
      } else if (period === "monthly") {
        response = await analyticsService.getMonthlySales({
          year: Number(year),
          branchId,
        });
      } else {
        response = await analyticsService.getYearlySales({
          startYear: Number(startYear),
          endYear: Number(endYear),
          branchId,
        });
      }

      setSalesData(toArray(response));

      const productsResponse =
        period === "daily"
          ? await analyticsService.getBestSellingProducts({
              startDate,
              endDate,
              limit: 10,
              branchId,
            })
          : await analyticsService.getBestSellingProducts({
              startDate:
                period === "monthly"
                  ? `${year}-01-01`
                  : `${startYear}-01-01`,
              endDate:
                period === "monthly"
                  ? `${year}-12-31`
                  : `${endYear}-12-31`,
              limit: 10,
              branchId,
            });

      setBestSellingProducts(toArray(productsResponse));
    } catch (err) {
      setSalesData([]);
      setBestSellingProducts([]);
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    const {
      period: initialPeriod,
      startDate: initialStartDate,
      endDate: initialEndDate,
      year: initialYear,
      startYear: initialStartYear,
      endYear: initialEndYear,
      branchId: initialBranchId,
    } = initialFiltersRef.current;

    const fetchInitialAnalytics = async () => {
      setError("");

      if (initialPeriod === "daily" && initialStartDate > initialEndDate) {
        setError("Start date cannot be after end date.");
        return;
      }

      if (
        initialPeriod === "yearly" &&
        (Number(initialStartYear) > Number(initialEndYear) ||
          !Number.isInteger(Number(initialStartYear)) ||
          !Number.isInteger(Number(initialEndYear)))
      ) {
        setError("Please enter a valid year range.");
        return;
      }

      setLoading(true);

      try {
        let response;

        if (initialPeriod === "daily") {
          response = await analyticsService.getDailySales({
            startDate: initialStartDate,
            endDate: initialEndDate,
            branchId: initialBranchId,
          });
        } else if (initialPeriod === "monthly") {
          response = await analyticsService.getMonthlySales({
            year: Number(initialYear),
            branchId: initialBranchId,
          });
        } else {
          response = await analyticsService.getYearlySales({
            startYear: Number(initialStartYear),
            endYear: Number(initialEndYear),
            branchId: initialBranchId,
          });
        }

        if (!active) return;

        setSalesData(toArray(response));

        const productsResponse =
          initialPeriod === "daily"
            ? await analyticsService.getBestSellingProducts({
                startDate: initialStartDate,
                endDate: initialEndDate,
                limit: 10,
                branchId: initialBranchId,
              })
            : await analyticsService.getBestSellingProducts({
                startDate:
                  initialPeriod === "monthly"
                    ? `${initialYear}-01-01`
                    : `${initialStartYear}-01-01`,
                endDate:
                  initialPeriod === "monthly"
                    ? `${initialYear}-12-31`
                    : `${initialEndYear}-12-31`,
                limit: 10,
                branchId: initialBranchId,
              });

        if (active) {
          setBestSellingProducts(toArray(productsResponse));
        }
      } catch (err) {
        if (active) {
          setSalesData([]);
          setBestSellingProducts([]);
          setError(getErrorMessage(err));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchInitialAnalytics();

    return () => {
      active = false;
    };
  }, []);

  const summary = useMemo(() => {
    return salesData.reduce(
      (result, item) => ({
        totalSales:
          result.totalSales + Number(item.totalSales || 0),
        invoiceCount:
          result.invoiceCount + Number(item.invoiceCount || 0),
      }),
      { totalSales: 0, invoiceCount: 0 }
    );
  }, [salesData]);

  const averageInvoiceValue =
    summary.invoiceCount > 0
      ? summary.totalSales / summary.invoiceCount
      : 0;

  const chartData = useMemo(() => {
    return salesData.map((item, index) => ({
      label:
        item.period ||
        item.date ||
        item.month ||
        item.year ||
        `Record ${index + 1}`,
      sales: Number(item.totalSales || 0),
      invoices: Number(item.invoiceCount || 0),
    }));
  }, [salesData]);

  const maxSales = Math.max(
    ...chartData.map((item) => item.sales),
    1
  );

  const getProductName = (item) =>
    item.productName ||
    item.name ||
    item.product?.name ||
    `Product #${item.productId ?? item.id ?? "-"}`;

  const getProductQuantity = (item) =>
    item.totalQuantity ??
    item.quantitySold ??
    item.quantity ??
    item.totalSold ??
    0;

  const getProductSales = (item) =>
    item.totalSales ??
    item.salesAmount ??
    item.revenue ??
    item.totalAmount ??
    0;

  return (
    <div className="sales-analytics-page">
      <div className="sa-header">
        <div>
          <span className="sa-eyebrow">BUSINESS INTELLIGENCE</span>
          <h1>Sales Analytics</h1>
          <p>Monitor sales performance and product trends.</p>
        </div>

        <button
          className="sa-refresh-button"
          onClick={loadAnalytics}
          disabled={loading}
        >
          <RefreshCw size={16} />
          {loading ? "Loading..." : "Refresh"}
        </button>
      </div>

      {error && (
        <div className="sa-alert">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      <section className="sa-panel sa-filter-panel">
        <div className="sa-filter-heading">
          <div>
            <h2>Report Filters</h2>
            <p>Select a reporting period and branch.</p>
          </div>
          <CalendarDays size={21} />
        </div>

        <div className="sa-period-tabs">
          <button
            className={period === "daily" ? "active" : ""}
            onClick={() => setPeriod("daily")}
          >
            Daily
          </button>
          <button
            className={period === "monthly" ? "active" : ""}
            onClick={() => setPeriod("monthly")}
          >
            Monthly
          </button>
          <button
            className={period === "yearly" ? "active" : ""}
            onClick={() => setPeriod("yearly")}
          >
            Yearly
          </button>
        </div>

        <div className="sa-filter-fields">
          {period === "daily" && (
            <>
              <div className="sa-field">
                <label htmlFor="sa-start-date">Start Date</label>
                <input
                  id="sa-start-date"
                  type="date"
                  value={startDate}
                  max={endDate}
                  onChange={(event) => setStartDate(event.target.value)}
                />
              </div>

              <div className="sa-field">
                <label htmlFor="sa-end-date">End Date</label>
                <input
                  id="sa-end-date"
                  type="date"
                  value={endDate}
                  min={startDate}
                  max={dateString(today)}
                  onChange={(event) => setEndDate(event.target.value)}
                />
              </div>
            </>
          )}

          {period === "monthly" && (
            <div className="sa-field">
              <label htmlFor="sa-year">Year</label>
              <input
                id="sa-year"
                type="number"
                min="2000"
                max={today.getFullYear()}
                value={year}
                onChange={(event) => setYear(event.target.value)}
              />
            </div>
          )}

          {period === "yearly" && (
            <>
              <div className="sa-field">
                <label htmlFor="sa-start-year">Start Year</label>
                <input
                  id="sa-start-year"
                  type="number"
                  min="2000"
                  max={today.getFullYear()}
                  value={startYear}
                  onChange={(event) => setStartYear(event.target.value)}
                />
              </div>

              <div className="sa-field">
                <label htmlFor="sa-end-year">End Year</label>
                <input
                  id="sa-end-year"
                  type="number"
                  min="2000"
                  max={today.getFullYear()}
                  value={endYear}
                  onChange={(event) => setEndYear(event.target.value)}
                />
              </div>
            </>
          )}

          <div className="sa-field">
            <label htmlFor="sa-branch">Branch</label>
            <select
              id="sa-branch"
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

          <button
            className="sa-apply-button"
            onClick={loadAnalytics}
            disabled={loading}
          >
            <BarChart3 size={16} />
            Apply Filters
          </button>
        </div>
      </section>

      <section className="sa-summary-grid">
        <div className="sa-summary-card sa-card-teal">
          <div className="sa-card-icon">
            <IndianRupee size={21} />
          </div>
          <span>Total Sales</span>
          <strong>{formatAmount(summary.totalSales)}</strong>
          <small>For selected reporting period</small>
        </div>

        <div className="sa-summary-card sa-card-lavender">
          <div className="sa-card-icon">
            <FileText size={21} />
          </div>
          <span>Total Invoices</span>
          <strong>{formatNumber(summary.invoiceCount)}</strong>
          <small>Invoices in selected period</small>
        </div>

        <div className="sa-summary-card sa-card-peach">
          <div className="sa-card-icon">
            <TrendingUp size={21} />
          </div>
          <span>Average Invoice Value</span>
          <strong>{formatAmount(averageInvoiceValue)}</strong>
          <small>Sales divided by invoice count</small>
        </div>
      </section>

      <section className="sa-panel">
        <div className="sa-section-heading">
          <div>
            <h2>Sales Performance</h2>
            <p>Sales amount for each returned reporting period.</p>
          </div>
          <BarChart3 size={21} />
        </div>

        {loading ? (
          <div className="sa-empty">Loading sales data...</div>
        ) : chartData.length === 0 ? (
          <div className="sa-empty">No sales data available for this period.</div>
        ) : (
          <div className="sa-chart">
            {chartData.map((item, index) => (
              <div className="sa-chart-row" key={`${item.label}-${index}`}>
                <div className="sa-chart-label" title={item.label}>
                  {item.label}
                </div>
                <div className="sa-bar-track">
                  <div
                    className="sa-bar"
                    style={{
                      width: `${Math.max(
                        (item.sales / maxSales) * 100,
                        item.sales > 0 ? 1 : 0
                      )}%`,
                    }}
                    title={formatAmount(item.sales)}
                  />
                </div>
                <div className="sa-chart-value">
                  {formatAmount(item.sales)}
                </div>
                <div className="sa-chart-invoices">
                  {formatNumber(item.invoices)} invoices
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="sa-panel">
        <div className="sa-section-heading">
          <div>
            <h2>Best-Selling Products</h2>
            <p>Top products returned by the analytics API.</p>
          </div>
          <Package size={21} />
        </div>

        <div className="sa-table-wrap">
          <table className="sa-table">
            <thead>
              <tr>
                <th>Product</th>
                <th>Quantity Sold</th>
                <th>Sales Amount</th>
              </tr>
            </thead>
            <tbody>
              {bestSellingProducts.map((item, index) => (
                <tr key={item.productId || item.id || index}>
                  <td>
                    <strong>{getProductName(item)}</strong>
                  </td>
                  <td>{formatNumber(getProductQuantity(item))}</td>
                  <td>{formatAmount(getProductSales(item))}</td>
                </tr>
              ))}

              {!loading && bestSellingProducts.length === 0 && (
                <tr>
                  <td colSpan="3" className="sa-empty">
                    No best-selling product data available.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

export default SalesAnalyticsPage;
