
import { useEffect, useState } from 'react';
import { motion } from 'framer-motion';

import { IndianRupee, ShoppingBag,  TrendingUp,} from 'lucide-react';

import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

import { getSalesAnalytics } from '../api/analyticsApi';

// ========================================
// DATE HELPERS
// ========================================

const getLocalDate = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
};

const formatChartDate = (value) => {
  if (!value || typeof value !== 'string') {
    return '';
  }

  const [year, month, day] = value.split('-').map(Number);

  if (!year || !month || !day) {
    return '';
  }

  return new Date(year, month - 1, day).toLocaleDateString(
    'en-IN',
    {
      day: '2-digit',
      month: 'short',
    }
  );
};

// ========================================
// NUMBER FORMATTERS
// ========================================

const formatCurrency = (value) => {
  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '₹0.00';
  }

  return `₹${amount.toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
};

const formatCompactCurrency = (value) => {
  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '₹0';
  }

  return `₹${new Intl.NumberFormat('en-IN', {
    notation: 'compact',
    maximumFractionDigits: 1,
  }).format(amount)}`;
};

// ========================================
// OWNER DASHBOARD
// ========================================

function OwnerDashboard() {
  const today = getLocalDate(new Date());

  const [fromDate, setFromDate] = useState(() => {
    const date = new Date();
    date.setDate(date.getDate() - 6);

    return getLocalDate(date);
  });

  const [toDate, setToDate] = useState(today);

  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);

  const dateError =
    !fromDate || !toDate || fromDate > toDate
      ? 'From date cannot be later than To date.'
      : '';

  const displayError = dateError || error;
  const isLoading = loading && !dateError;

  // ========================================
  // FETCH SALES ANALYTICS
  // ========================================

  useEffect(() => {
    if (dateError) {
      return;
    }

    const controller = new AbortController();

    async function fetchAnalytics() {
      setLoading(true);
      setError('');
      setAnalytics(null);

      try {
        const data = await getSalesAnalytics(
          fromDate,
          toDate,
          controller.signal
        );

        if (controller.signal.aborted) {
          return;
        }

        setAnalytics(data || null);

      } catch (err) {
        if (!controller.signal.aborted) {
          setError(
            err.response?.data?.message ||
            err.message ||
            'Unable to load sales analytics. Please try again.'
          );
        }

      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    fetchAnalytics();

    return () => {
      controller.abort();
    };
  }, [fromDate, toDate, refreshKey, dateError]);

  // ========================================
  // RESET DATE FILTER
  // ========================================

  function resetDates() {
    const currentDate = new Date();
    const previousDate = new Date();

    previousDate.setDate(currentDate.getDate() - 6);

    setFromDate(getLocalDate(previousDate));
    setToDate(getLocalDate(currentDate));
  }

  // ========================================
  // RETRY API REQUEST
  // ========================================

  function retryAnalytics() {
    setRefreshKey((previous) => previous + 1);
  }

  // ========================================
  // METRICS
  // ========================================

  const metrics = [
    {
      title: 'Total Revenue',
      value: analytics?.totalSales,
      icon: IndianRupee,
      description: 'Sales for selected period',
      format: formatCurrency,
    },
    {
      title: 'Total Invoices',
      value: analytics?.invoiceCount,
      icon: ShoppingBag,
      description: 'Invoices for selected period',
      format: (value) =>
        Number(value || 0).toLocaleString('en-IN'),
    },
    {
      title: 'Average Invoice Value',
      value: analytics?.averageInvoiceValue,
      icon: TrendingUp,
      description: 'Average value per invoice',
      format: formatCurrency,
    },
  ];

  // ========================================
  // CHART DATA
  // ========================================

  const dailySales = Array.isArray(analytics?.dailySales)
    ? analytics.dailySales
    : [];

  const chartData = dailySales
    .filter((item) => item?.date)
    .map((item) => ({
      date: item.date,
      dateLabel: formatChartDate(item.date),
      sales: Number.isFinite(Number(item.totalSales))
        ? Number(item.totalSales)
        : 0,
    }));

  // ========================================
  // RENDER
  // ========================================

  return (
    <motion.div
      className="sb-dashboard"
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.4 }}
    >

      {/* PAGE HEADER */}

      <div className="sb-page-heading">

        <div>
          <span className="sb-eyebrow">
            BUSINESS OVERVIEW
          </span>

          <h1 className="sb-page-title">
            Dashboard
          </h1>

          <p className="sb-muted">
            Monitor your business sales performance.
          </p>
        </div>

        {/* DATE FILTER */}

        <div className="sb-heading-actions sb-date-filters">

          <div>
            <label
              htmlFor="fromDate"
              className="form-label"
            >
              From
            </label>

            <input
              id="fromDate"
              type="date"
              className="form-control"
              value={fromDate}
              max={toDate < today ? toDate : today}
              onChange={(event) => setFromDate(event.target.value)}
            />
          </div>

          <div>
            <label
              htmlFor="toDate"
              className="form-label"
            >
              To
            </label>

            <input
              id="toDate"
              type="date"
              className="form-control"
              value={toDate}
              min={fromDate}
              max={today}
              onChange={(event) => setToDate(event.target.value)}
            />
          </div>

          <button
            type="button"
            className="btn btn-outline-secondary align-self-end"
            onClick={resetDates}
          >
            Reset dates
          </button>

        </div>
      </div>

      {/* ERROR MESSAGE */}

      {displayError && (
        <div
          className="alert alert-danger d-flex flex-wrap justify-content-between align-items-center gap-2"
          role="alert"
        >

          <span>{displayError}</span>

          <button
            type="button"
            className="btn btn-sm btn-outline-danger"
            onClick={retryAnalytics}
            disabled={isLoading}
          >
            Retry
          </button>

        </div>
      )}

      {/* METRIC CARDS */}

      <div className="sb-metrics-grid sb-owner-metrics-grid">

        {metrics.map((metric, index) => {
          const Icon = metric.icon;

          return (
            <motion.div
              className="sb-card sb-metric-card"
              key={metric.title}
              initial={{ opacity: 0, y: 18 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{
                delay: index * 0.08,
                duration: 0.35,
              }}
            >

              <div className="sb-metric-top">

                <span>{metric.title}</span>

                <div className="sb-metric-icon">
                  <Icon size={20} />
                </div>

              </div>

              <h2>
                {isLoading
                  ? 'Loading...'
                  : displayError
                    ? '—'
                    : metric.format(metric.value)}
              </h2>

              <div className="sb-metric-footer">
                <small>{metric.description}</small>
              </div>

            </motion.div>
          );
        })}

      </div>

      {/* SALES CHART */}

      <div className="sb-chart-card sb-card">

        <div className="sb-chart-heading">

          <div>
            <h3>Sales Overview</h3>

            <p className="sb-muted">
              Daily sales performance
            </p>
          </div>

          <span className="sb-chart-period">
            {fromDate} to {toDate}
          </span>

        </div>

        <div className="sb-chart-container">

          {isLoading ? (

            <div className="d-flex justify-content-center align-items-center h-100">
              Loading sales data...
            </div>

          ) : displayError ? (

            <div className="d-flex justify-content-center align-items-center h-100 text-danger">
              Sales chart unavailable.
            </div>

          ) : chartData.length === 0 ? (

            <div className="d-flex justify-content-center align-items-center h-100 text-muted">
              No sales data available for this period.
            </div>

          ) : (

            <ResponsiveContainer
              width="100%"
              height="100%"
            >

              <AreaChart
                data={chartData}
                margin={{
                  top: 10,
                  right: 12,
                  left: 8,
                  bottom: 0,
                }}
              >

                <defs>
                  <linearGradient id="salesGradient" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="#ff5d6d" stopOpacity={0.28} />
                    <stop offset="95%" stopColor="#ff5d6d" stopOpacity={0} />
                  </linearGradient>
                </defs>

                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f0e8eb" />

                <XAxis
                  dataKey="dateLabel"
                  axisLine={false}
                  tickLine={false}
                  tick={{ fill: '#8a8692', fontSize: 12 }}
                  minTickGap={20}
                />

                <YAxis
                  axisLine={false}
                  tickLine={false}
                  tick={{ fill: '#8a8692', fontSize: 12 }}
                  tickFormatter={formatCompactCurrency}
                  width={65}
                />

                <Tooltip
                  formatter={(value) => [formatCurrency(value), 'Sales']}
                  labelFormatter={(label) => `Date: ${label}`}
                  contentStyle={{ borderRadius: '10px', border: '1px solid #f0e8eb', boxShadow: '0 5px 20px rgba(78, 52, 66, 0.08)' }}
                />

                <Area type="monotone" dataKey="sales" stroke="#ff5d6d" strokeWidth={3} fill="url(#salesGradient)" activeDot={{ r: 6 }} />

              </AreaChart>

            </ResponsiveContainer>

          )}

        </div>
      </div>

      {/* WELCOME CARD */}

      <div className="sb-welcome-card">

        <div>
          <span>SMARTBILL 360</span>

          <h3>Your business, under control.</h3>

          <p>
            Manage sales, inventory, customers and reports
            from one intelligent platform.
          </p>
        </div>

        <TrendingUp
          size={54}
          strokeWidth={1.2}
        />

      </div>

    </motion.div>
  );
}

export default OwnerDashboard;
