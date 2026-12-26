
import { useCallback, useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';

import {
  RefreshCw,
  Building2,
  Users,
  Store,
  CreditCard,
  Wallet,
  Clock3,
  CheckCircle,
  AlertCircle,
  XCircle,
} from 'lucide-react';

import { useAuth } from '../context/AuthContext';

import OwnerDashboard from './OwnerDashboard';
import ManagerDashboard from './ManagerDashboard';
import CashierDashboard from './CashierDashboard';

import superAdminService from '../services/superAdminService';
import '../styles/super-admin.css';

// ========================================
// FORMAT HELPERS
// ========================================

function formatCurrency(value) {
  return Number(value || 0).toLocaleString('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  });
}

function formatDate(value) {
  if (!value) return '-';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return '-';

  return date.toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

// ========================================
// STAT CARD
// ========================================

function StatCard({ title, value, icon: Icon, description }) {
  return (
    <article className="sa-stat-card">
      <div className="sa-stat-content">
        <span>{title}</span>
        <h2>{value ?? 0}</h2>
        <small>{description}</small>
      </div>

      <div className="sa-stat-icon">
        <Icon size={23} />
      </div>
    </article>
  );
}

// ========================================
// STATUS BADGE
// ========================================

function StatusBadge({ status }) {
  const value = String(status || 'UNKNOWN').toUpperCase();

  let className = 'sa-status-neutral';

  if (['ACTIVE', 'SUCCESS', 'PAID'].includes(value)) {
    className = 'sa-status-success';
  } else if (['PENDING', 'PAST_DUE'].includes(value)) {
    className = 'sa-status-warning';
  } else if (
    ['CANCELLED', 'EXPIRED', 'FAILED', 'INACTIVE'].includes(value)
  ) {
    className = 'sa-status-danger';
  }

  return (
    <span className={`sa-status ${className}`}>
      {value.replaceAll('_', ' ')}
    </span>
  );
}

// ========================================
// SUPER ADMIN DASHBOARD
// ========================================

function SuperAdminDashboardPage() {
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');

    try {
      const response = await superAdminService.getDashboard();
      setDashboard(response);
    } catch (err) {
      setError(
        err?.response?.data?.message ||
        err?.response?.data?.detail ||
        'Unable to load platform dashboard.'
      );
    } finally {
      setLoading(false);
    }
  }, []);

 useEffect(() => {
  let active = true;

  const fetchDashboard = async () => {
    try {
      const response = await superAdminService.getDashboard();

      if (active) {
        setDashboard(response);
        setError('');
      }
    } catch (err) {
      if (active) {
        setError(
          err?.response?.data?.message ||
          err?.response?.data?.detail ||
          'Unable to load platform dashboard.'
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchDashboard();

  return () => {
    active = false;
  };
}, []);

  if (loading) {
    return (
      <div className="sa-loading">
        <RefreshCw className="sa-spin" size={22} />
        Loading platform dashboard...
      </div>
    );
  }

  if (error && !dashboard) {
    return (
      <div className="sa-page">
        <div className="sa-error">
          <AlertCircle size={20} />
          <span>{error}</span>

          <button type="button" onClick={loadDashboard}>
            Retry
          </button>
        </div>
      </div>
    );
  }

  const data = dashboard || {};

  const recentBusinesses = Array.isArray(data.recentBusinesses)
    ? data.recentBusinesses
    : [];

  const recentSubscriptions = Array.isArray(data.recentSubscriptions)
    ? data.recentSubscriptions
    : [];

  const recentPayments = Array.isArray(data.recentPayments)
    ? data.recentPayments
    : [];

  return (
    <main className="sa-page">

      <header className="sa-header">
        <div>
          <span className="sa-eyebrow">
            SMARTBILL 360 PLATFORM
          </span>

          <h1>Super Admin Dashboard</h1>

          <p>
            Monitor businesses, users, subscriptions and platform revenue.
          </p>
        </div>

        <button
          type="button"
          className="sa-refresh-button"
          onClick={loadDashboard}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </header>

      {error && (
        <div className="sa-error">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {/* PLATFORM OVERVIEW */}

      <section className="sa-section">
        <h2>Platform Overview</h2>

        <div className="sa-stats-grid">

          <StatCard
            title="Total Businesses"
            value={data.totalBusinesses}
            icon={Building2}
            description={`${data.activeBusinesses ?? 0} active · ${data.inactiveBusinesses ?? 0} inactive`}
          />

          <StatCard
            title="Total Users"
            value={data.totalUsers}
            icon={Users}
            description={`${data.activeUsers ?? 0} active · ${data.inactiveUsers ?? 0} inactive`}
          />

          <StatCard
            title="Total Branches"
            value={data.totalBranches}
            icon={Store}
            description={`${data.activeBranches ?? 0} active · ${data.inactiveBranches ?? 0} inactive`}
          />

          <StatCard
            title="Successful Payments"
            value={data.successfulPayments}
            icon={CreditCard}
            description="Successful subscription payments"
          />

          <StatCard
            title="Subscription Revenue"
            value={formatCurrency(data.totalSubscriptionRevenue)}
            icon={Wallet}
            description="Total recorded subscription revenue"
          />

        </div>
      </section>

      {/* SUBSCRIPTION OVERVIEW */}

      <section className="sa-section">
        <h2>Subscription Overview</h2>

        <div className="sa-subscription-grid">

          <div className="sa-subscription-card">
            <Clock3 size={20} />
            <span>Pending</span>
            <strong>{data.pendingSubscriptions ?? 0}</strong>
          </div>

          <div className="sa-subscription-card">
            <CheckCircle size={20} />
            <span>Active</span>
            <strong>{data.activeSubscriptions ?? 0}</strong>
          </div>

          <div className="sa-subscription-card">
            <AlertCircle size={20} />
            <span>Past Due</span>
            <strong>{data.pastDueSubscriptions ?? 0}</strong>
          </div>

          <div className="sa-subscription-card">
            <XCircle size={20} />
            <span>Cancelled</span>
            <strong>{data.cancelledSubscriptions ?? 0}</strong>
          </div>

          <div className="sa-subscription-card">
            <Clock3 size={20} />
            <span>Expired</span>
            <strong>{data.expiredSubscriptions ?? 0}</strong>
          </div>

        </div>
      </section>

      {/* RECENT BUSINESSES */}

      <section className="sa-section">
        <h2>Recent Businesses</h2>

        <div className="sa-table-wrapper">
          <table className="sa-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Business Name</th>
                <th>Status</th>
                <th>Created At</th>
              </tr>
            </thead>

            <tbody>
              {recentBusinesses.length === 0 ? (
                <tr>
                  <td colSpan="4" className="sa-empty">
                    No recent businesses found.
                  </td>
                </tr>
              ) : (
                recentBusinesses.map((business) => (
                  <tr key={business.id}>
                    <td>{business.id}</td>
                    <td>{business.name}</td>
                    <td>
                      <StatusBadge
                        status={business.active ? 'ACTIVE' : 'INACTIVE'}
                      />
                    </td>
                    <td>{formatDate(business.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* RECENT SUBSCRIPTIONS */}

      <section className="sa-section">
        <h2>Recent Subscriptions</h2>

        <div className="sa-table-wrapper">
          <table className="sa-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Business</th>
                <th>Plan</th>
                <th>Status</th>
                <th>Created At</th>
              </tr>
            </thead>

            <tbody>
              {recentSubscriptions.length === 0 ? (
                <tr>
                  <td colSpan="5" className="sa-empty">
                    No recent subscriptions found.
                  </td>
                </tr>
              ) : (
                recentSubscriptions.map((subscription) => (
                  <tr key={subscription.id}>
                    <td>{subscription.id}</td>
                    <td>{subscription.businessName}</td>
                    <td>{subscription.planName}</td>
                    <td>
                      <StatusBadge status={subscription.status} />
                    </td>
                    <td>{formatDate(subscription.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* RECENT PAYMENTS */}

      <section className="sa-section">
        <h2>Recent Subscription Payments</h2>

        <div className="sa-table-wrapper">
          <table className="sa-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Amount</th>
                <th>Currency</th>
                <th>Payment Status</th>
                <th>Created At</th>
                <th>Paid At</th>
              </tr>
            </thead>

            <tbody>
              {recentPayments.length === 0 ? (
                <tr>
                  <td colSpan="6" className="sa-empty">
                    No recent payments found.
                  </td>
                </tr>
              ) : (
                recentPayments.map((payment) => (
                  <tr key={payment.id}>
                    <td>{payment.id}</td>
                    <td>{formatCurrency(payment.amount)}</td>
                    <td>{payment.currency || 'INR'}</td>
                    <td>
                      <StatusBadge status={payment.paymentStatus} />
                    </td>
                    <td>{formatDate(payment.createdAt)}</td>
                    <td>{formatDate(payment.paidAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

    </main>
  );
}

// ========================================
// MAIN ROLE-BASED DASHBOARD
// ========================================

export default function DashboardPage() {
  const { role } = useAuth();

  switch (role) {
    case 'SUPER_ADMIN':
      return <SuperAdminDashboardPage />;

    case 'OWNER':
      return <OwnerDashboard />;

    case 'MANAGER':
      return <ManagerDashboard />;

    case 'CASHIER':
      return <CashierDashboard />;

    default:
      return <Navigate to="/unauthorized" replace />;
  }
}
