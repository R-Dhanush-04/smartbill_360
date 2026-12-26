
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import AppLayout from './layouts/AppLayout';
import DashboardPage from './pages/DashboardPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import BusinessSelectionPage from './pages/BusinessSelectionPage';
import UnauthorizedPage from './pages/UnauthorizedPage';

import POSPage from './pages/POSPage';
import ProductPage from './pages/ProductPage';
import CategoryPage from './pages/CategoryPage';
import InventoryPage from './pages/InventoryPage';
import SupplierPage from './pages/SupplierPage';
import PurchasePage from './pages/PurchasePage';
import EmployeePage from './pages/EmployeePage';
import CustomerPage from './pages/CustomerPage';
import CustomerLedgerPage from './pages/CustomerLedgerPage';
import ExpensePage from './pages/ExpensePage';
import PaymentPage from './pages/PaymentPage';
import BranchPage from './pages/BranchPage';
import InvoicePage from './pages/InvoicePage';
import SalesReturnsPage from './pages/SalesReturnsPage';
import SalesAnalyticsPage from './pages/SalesAnalyticsPage';
import ProfitLossPage from './pages/ProfitLossPage';
import ReportExportPage from './pages/ReportExportPage';
import NotificationsPage from './pages/NotificationsPage';
import AuditLogsPage from './pages/AuditLogsPage';
import SubscriptionPage from './pages/SubscriptionPage';
import PaymentResultPage from './pages/PaymentResultPage';
import SubscriptionResultPage from './pages/SubscriptionResultPage';
import AnalyticsPage from './pages/AnalyticsPage';
import ReportsPage from './pages/ReportsPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import ResetPasswordPage from './pages/ResetPasswordPage';
import BusinessSettingsPage from './pages/BusinessSettingsPage';

import SuperAdminUsersPage from './pages/SuperAdminUsersPage';
import SuperAdminAuditLogsPage from './pages/SuperAdminAuditLogsPage';
import SuperAdminPaymentsPage from './pages/SuperAdminPaymentsPage';
import SuperAdminPlansPage from './pages/SuperAdminPlansPage';
import SuperAdminSubscriptionsPage from './pages/SuperAdminSubscriptionsPage';
import SuperAdminDashboardPage from './pages/SuperAdminDashboardPage';
import SuperAdminBusinessesPage from './pages/SuperAdminBusinessesPage';
import PlatformSettingsPage from './pages/PlatformSettingsPage';
import GstReportPage from './pages/GstReportPage';

import ProtectedRoute from './components/ProtectedRoute';
import RoleBasedRoute from './components/RoleBasedRoute';

function App() {
  return (
    <BrowserRouter>
      <Routes>

        {/* PUBLIC ROUTES */}
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/select-business" element={<BusinessSelectionPage />} />
        <Route path="/unauthorized" element={<UnauthorizedPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />

        {/* PROTECTED BUSINESS ROUTES */}
        <Route element={<ProtectedRoute />}>
          <Route element={<AppLayout />}>
            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />

            {/* OWNER ONLY */}
            <Route element={<RoleBasedRoute allowedRoles={['OWNER']} />}>
              <Route path="/customers" element={<CustomerPage />} />
              <Route path="/customers/:customerId/ledger" element={<CustomerLedgerPage />} />
              <Route path="/subscription" element={<SubscriptionPage />} />
              <Route path="/subscription-result" element={<SubscriptionResultPage />} />
              <Route path="/settings" element={<BusinessSettingsPage />} />
            </Route>

            {/* OWNER AND MANAGER */}
            <Route element={<RoleBasedRoute allowedRoles={['OWNER', 'MANAGER']} />}>
              <Route path="/products" element={<ProductPage />} />
              <Route path="/branches" element={<BranchPage />} />
              <Route path="/expenses" element={<ExpensePage />} />
              <Route path="/categories" element={<CategoryPage />} />
              <Route path="/inventory" element={<InventoryPage />} />
              <Route path="/suppliers" element={<SupplierPage />} />
              <Route path="/purchases" element={<PurchasePage />} />
              <Route path="/employees" element={<EmployeePage />} />
              <Route path="/analytics/sales" element={<SalesAnalyticsPage />} />
              <Route path="/profit-loss" element={<ProfitLossPage />} />
              <Route path="/reports/exports" element={<ReportExportPage />} />
              <Route path="/analytics" element={<AnalyticsPage />} />
              <Route path="/reports" element={<ReportsPage />} />
              <Route path="/reports/gst" element={<GstReportPage />} />
              <Route path="/audit-logs" element={<AuditLogsPage />} />
            </Route>

            {/* OWNER, MANAGER AND CASHIER */}
            <Route element={<RoleBasedRoute allowedRoles={['OWNER', 'MANAGER', 'CASHIER']} />}>
              <Route path="/pos" element={<POSPage />} />
              <Route path="/invoices" element={<InvoicePage />} />
              <Route path="/payments" element={<PaymentPage />} />
              <Route path="/payment-result" element={<PaymentResultPage />} />
              <Route path="/sales-returns" element={<SalesReturnsPage />} />
              <Route path="/notifications" element={<NotificationsPage />} />
              <Route path="/returns" element={<Navigate to="/sales-returns" replace />} />
            </Route>
          </Route>
        </Route>

        {/* SUPER ADMIN ROUTES */}
        <Route element={<ProtectedRoute requireBusiness={false} />}>
          <Route element={<RoleBasedRoute allowedRoles={['SUPER_ADMIN']} />}>
            <Route element={<AppLayout />}>
              <Route path="/super-admin" element={<SuperAdminDashboardPage />} />
              <Route path="/super-admin/businesses" element={<SuperAdminBusinessesPage />} />
              <Route path="/super-admin/plans" element={<SuperAdminPlansPage />} />
              <Route path="/super-admin/subscriptions" element={<SuperAdminSubscriptionsPage />} />
              <Route path="/super-admin/payments" element={<SuperAdminPaymentsPage />} />
              <Route path="/super-admin/audit-logs" element={<SuperAdminAuditLogsPage />} />
              <Route path="/super-admin/users" element={<SuperAdminUsersPage />} />
              <Route path="/super-admin/settings" element={<PlatformSettingsPage />} />
            </Route>
          </Route>
        </Route>

        {/* UNKNOWN ROUTES */}
        <Route path="*" element={<Navigate to="/" replace />} />

      </Routes>
    </BrowserRouter>
  );
}

export default App;
