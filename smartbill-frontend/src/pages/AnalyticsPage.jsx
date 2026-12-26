
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import analyticsService from "../services/analyticsService";
import branchService from "../services/branchService";
import "../styles/analytics.css";

const getToday = () => {
  const date = new Date();
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

const getMonthStart = () => {
  const today = getToday();
  return `${today.slice(0, 7)}-01`;
};

const formatCurrency = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(value) || 0);

const formatNumber = (value) =>
  new Intl.NumberFormat("en-IN").format(Number(value) || 0);

const getBranchId = (branch) => branch.id ?? branch.branchId;

const AnalyticsPage = () => {
  const [startDate, setStartDate] = useState(getMonthStart);
  const [endDate, setEndDate] = useState(getToday);
  const [branchId, setBranchId] = useState("");

  const [branches, setBranches] = useState([]);
  const [dailySales, setDailySales] = useState([]);
  const [monthlySales, setMonthlySales] = useState([]);
  const [yearlySales, setYearlySales] = useState([]);
  const [bestProducts, setBestProducts] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const requestIdRef = useRef(0);

  const loadAnalytics = useCallback(async () => {
    if (!startDate || !endDate) return;

    if (startDate > endDate) {
      setError("Start date cannot be after end date.");
      setLoading(false);
      return;
    }

    if (endDate > getToday()) {
      setError("Future dates are not allowed.");
      setLoading(false);
      return;
    }

    const currentRequestId = ++requestIdRef.current;

    setLoading(true);
    setError("");

    const selectedBranch = branchId
      ? Number(branchId)
      : undefined;

    const startYear = Number(startDate.slice(0, 4));
    const endYear = Number(endDate.slice(0, 4));

    try {
      const [daily, monthly, yearly, products] = await Promise.all([
        analyticsService.getDailySales({
          startDate,
          endDate,
          branchId: selectedBranch,
        }),

        analyticsService.getMonthlySales({
          year: endYear,
          branchId: selectedBranch,
        }),

        analyticsService.getYearlySales({
          startYear,
          endYear,
          branchId: selectedBranch,
        }),

        analyticsService.getBestSellingProducts({
          startDate,
          endDate,
          limit: 10,
          branchId: selectedBranch,
        }),
      ]);

      if (currentRequestId !== requestIdRef.current) return;

      setDailySales(Array.isArray(daily) ? daily : []);
      setMonthlySales(Array.isArray(monthly) ? monthly : []);
      setYearlySales(Array.isArray(yearly) ? yearly : []);
      setBestProducts(Array.isArray(products) ? products : []);
    } catch (err) {
      if (currentRequestId !== requestIdRef.current) return;

      setError(
        err.response?.data?.message ||
          err.response?.data?.detail ||
          "Unable to load analytics data."
      );

      setDailySales([]);
      setMonthlySales([]);
      setYearlySales([]);
      setBestProducts([]);
    } finally {
      if (currentRequestId === requestIdRef.current) {
        setLoading(false);
      }
    }
  }, [startDate, endDate, branchId]);

  // Fetch branches only once
  useEffect(() => {
    let active = true;

    const fetchBranches = async () => {
      try {
        const data = await branchService.getAll();

        const branchList = Array.isArray(data)
          ? data
          : data?.content ?? data?.branches ?? [];

        if (active) {
          setBranches(branchList);
        }
      } catch {
        if (active) {
          setBranches([]);
        }
      }
    };

    fetchBranches();

    return () => {
      active = false;
    };
  }, []);

  // Load analytics whenever filters change
  useEffect(() => {
    loadAnalytics();

    return () => {
      requestIdRef.current += 1;
    };
  }, [loadAnalytics]);

  const summary = useMemo(() => {
    const totalSales = dailySales.reduce(
      (sum, item) => sum + (Number(item.totalSales) || 0),
      0
    );

    const invoiceCount = dailySales.reduce(
      (sum, item) => sum + (Number(item.invoiceCount) || 0),
      0
    );

    const averageInvoiceValue =
      invoiceCount > 0 ? totalSales / invoiceCount : 0;

    return {
      totalSales,
      invoiceCount,
      averageInvoiceValue,
    };
  }, [dailySales]);

  const dailyMax = Math.max(
    ...dailySales.map((item) => Number(item.totalSales) || 0),
    1
  );

  const monthlyMax = Math.max(
    ...monthlySales.map((item) => Number(item.totalSales) || 0),
    1
  );

  const yearlyMax = Math.max(
    ...yearlySales.map((item) => Number(item.totalSales) || 0),
    1
  );

  const productMax = Math.max(
    ...bestProducts.map((item) => Number(item.totalSales) || 0),
    1
  );

  const renderSalesChart = (items, maxValue, label) => {
    if (!items.length) {
      return <div className="analytics-empty">No sales data available.</div>;
    }

    return (
      <div className="analytics-chart">
        {items.map((item, index) => {
          const amount = Number(item.totalSales) || 0;
          const percentage = (amount / maxValue) * 100;

          return (
            <div
              className="analytics-chart-row"
              key={`${label}-${item.period ?? item.date}-${index}`}
            >
              <div className="analytics-chart-label">
                {item.period ?? item.date}
              </div>

              <div className="analytics-chart-track">
                <div
                  className="analytics-chart-bar"
                  style={{
                    width: `${Math.max(
                      percentage,
                      amount > 0 ? 2 : 0
                    )}%`,
                  }}
                  title={formatCurrency(amount)}
                />
              </div>

              <div className="analytics-chart-value">
                {formatCurrency(amount)}
              </div>

              <div className="analytics-chart-count">
                {formatNumber(item.invoiceCount)} invoices
              </div>
            </div>
          );
        })}
      </div>
    );
  };

  return (
    <div className="analytics-page">
      <div className="analytics-header">
        <div>
          <h1>Business Analytics</h1>
          <p>Track your sales performance and business revenue.</p>
        </div>

        <button
          className="analytics-refresh-button"
          onClick={loadAnalytics}
          disabled={loading}
        >
          {loading ? "Loading..." : "Refresh Data"}
        </button>
      </div>

      <section className="analytics-filter-card">
        <div className="analytics-filter-field">
          <label htmlFor="analytics-start-date">Start Date</label>
          <input
            id="analytics-start-date"
            type="date"
            value={startDate}
            max={endDate || getToday()}
            onChange={(event) => setStartDate(event.target.value)}
          />
        </div>

        <div className="analytics-filter-field">
          <label htmlFor="analytics-end-date">End Date</label>
          <input
            id="analytics-end-date"
            type="date"
            value={endDate}
            min={startDate}
            max={getToday()}
            onChange={(event) => setEndDate(event.target.value)}
          />
        </div>

        <div className="analytics-filter-field">
          <label htmlFor="analytics-branch">Branch</label>
          <select
            id="analytics-branch"
            value={branchId}
            onChange={(event) => setBranchId(event.target.value)}
          >
            <option value="">All Branches</option>

            {branches.map((branch) => (
              <option
                key={getBranchId(branch)}
                value={getBranchId(branch)}
              >
                {branch.branchName ??
                  branch.name ??
                  `Branch ${getBranchId(branch)}`}
              </option>
            ))}
          </select>
        </div>
      </section>

      {error && (
        <div className="analytics-error" role="alert">
          {error}
        </div>
      )}

      <section className="analytics-kpi-grid">
        <div className="analytics-kpi-card revenue">
          <span>Total Revenue</span>
          <h2>
            {loading ? "Loading..." : formatCurrency(summary.totalSales)}
          </h2>
          <small>Selected date range</small>
        </div>

        <div className="analytics-kpi-card invoices">
          <span>Total Invoices</span>
          <h2>
            {loading ? "Loading..." : formatNumber(summary.invoiceCount)}
          </h2>
          <small>Invoices generated</small>
        </div>

        <div className="analytics-kpi-card average">
          <span>Average Invoice Value</span>
          <h2>
            {loading
              ? "Loading..."
              : formatCurrency(summary.averageInvoiceValue)}
          </h2>
          <small>Revenue per invoice</small>
        </div>

        <div className="analytics-kpi-card products">
          <span>Best-selling Products</span>
          <h2>
            {loading ? "Loading..." : formatNumber(bestProducts.length)}
          </h2>
          <small>Top products in selected range</small>
        </div>
      </section>

      {loading ? (
        <div className="analytics-loading">
          Loading analytics reports...
        </div>
      ) : (
        <>
          <section className="analytics-section-grid">
            <div className="analytics-panel">
              <div className="analytics-panel-heading">
                <div>
                  <h3>Daily Sales</h3>
                  <p>Revenue by day</p>
                </div>
                <span className="analytics-panel-icon daily">D</span>
              </div>

              {renderSalesChart(dailySales, dailyMax, "daily")}
            </div>

            <div className="analytics-panel">
              <div className="analytics-panel-heading">
                <div>
                  <h3>Monthly Sales</h3>
                  <p>Revenue by month in {endDate.slice(0, 4)}</p>
                </div>
                <span className="analytics-panel-icon monthly">M</span>
              </div>

              {renderSalesChart(monthlySales, monthlyMax, "monthly")}
            </div>

            <div className="analytics-panel">
              <div className="analytics-panel-heading">
                <div>
                  <h3>Yearly Sales</h3>
                  <p>Annual revenue comparison</p>
                </div>
                <span className="analytics-panel-icon yearly">Y</span>
              </div>

              {renderSalesChart(yearlySales, yearlyMax, "yearly")}
            </div>
          </section>

          <section className="analytics-panel analytics-products-panel">
            <div className="analytics-panel-heading">
              <div>
                <h3>Best-selling Products</h3>
                <p>
                  Top products based on sales in the selected period
                </p>
              </div>
              <span className="analytics-panel-icon products-icon">P</span>
            </div>

            {bestProducts.length === 0 ? (
              <div className="analytics-empty">
                No best-selling product data available.
              </div>
            ) : (
              <div className="analytics-table-wrapper">
                <table className="analytics-table">
                  <thead>
                    <tr>
                      <th>Rank</th>
                      <th>Product</th>
                      <th>SKU</th>
                      <th>Quantity Sold</th>
                      <th>Total Sales</th>
                      <th>Sales Share</th>
                    </tr>
                  </thead>

                  <tbody>
                    {bestProducts.map((product, index) => {
                      const sales = Number(product.totalSales) || 0;
                      const share =
                        productMax > 0
                          ? (sales / productMax) * 100
                          : 0;

                      return (
                        <tr key={product.productId}>
                          <td>
                            <span
                              className={`analytics-rank rank-${index + 1}`}
                            >
                              {index + 1}
                            </span>
                          </td>

                          <td className="analytics-product-name">
                            {product.productName}
                          </td>

                          <td>{product.productSku || "—"}</td>

                          <td>
                            {formatNumber(product.totalQuantitySold)}
                          </td>

                          <td className="analytics-sales-amount">
                            {formatCurrency(sales)}
                          </td>

                          <td>
                            <div className="analytics-share">
                              <div className="analytics-share-track">
                                <div
                                  style={{ width: `${share}%` }}
                                />
                              </div>
                              <span>{share.toFixed(0)}%</span>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
};

export default AnalyticsPage;
