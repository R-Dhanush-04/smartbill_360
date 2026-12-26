import {
  LayoutDashboard,
  ShoppingCart,
  Package,
  Boxes,
  Users,
  Truck,
  Receipt,
  ChartNoAxesCombined,
  Settings,
  GitBranch,
  FileSpreadsheet,
  Bell,
  Wallet,
  Crown,
  Building2,
  CreditCard,
  ClipboardList
} from 'lucide-react';

// ========================================
// ROLE-BASED NAVIGATION CONFIG
// Shared by Sidebar and Topbar search
// ========================================

export const roleLabels = {
  OWNER: 'Business Owner',
  MANAGER: 'Business Manager',
  CASHIER: 'Cashier',
  SUPER_ADMIN: 'Super Administrator'
};

export const menuByRole = {
  OWNER: [
    { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard },
    { label: 'Notifications', path: '/notifications', icon: Bell },
    { label: 'Audit Logs', path: '/audit-logs', icon: ClipboardList },
    { label: 'Point of Sale', path: '/pos', icon: ShoppingCart },
    { label: 'Payments', path: '/payments', icon: CreditCard },
    { label: 'Sales Returns', path: '/sales-returns', icon: Receipt },
    { label: 'Products', path: '/products', icon: Package },
    { label: 'Categories', path: '/categories', icon: FileSpreadsheet },
    { label: 'Invoices', path: '/invoices', icon: Receipt },
    { label: 'Inventory', path: '/inventory', icon: Boxes },
    { label: 'Branches', path: '/branches', icon: GitBranch },
    { label: 'Customers', path: '/customers', icon: Users },
    { label: 'Suppliers', path: '/suppliers', icon: Truck },
    { label: 'Purchases', path: '/purchases', icon: ShoppingCart },
    { label: 'Expenses', path: '/expenses', icon: Receipt },
    { label: 'Analytics', path: '/analytics', icon: ChartNoAxesCombined },
    { label: 'Profit & Loss', path: '/profit-loss', icon: Wallet },
    { label: 'Reports Center', path: '/reports', icon: FileSpreadsheet },
    { label: 'PDF & Excel Reports', path: '/reports/exports', icon: FileSpreadsheet },
    { label: 'Subscription', path: '/subscription', icon: Crown },
    { label: 'Employees', path: '/employees', icon: Users }
  ],

  MANAGER: [
    { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard },
    { label: 'Notifications', path: '/notifications', icon: Bell },
    { label: 'Audit Logs', path: '/audit-logs', icon: ClipboardList },
    { label: 'Point of Sale', path: '/pos', icon: ShoppingCart },
    { label: 'Payments', path: '/payments', icon: CreditCard },
    { label: 'Sales Returns', path: '/sales-returns', icon: Receipt },
    { label: 'Products', path: '/products', icon: Package },
    { label: 'Categories', path: '/categories', icon: FileSpreadsheet },
    { label: 'Invoices', path: '/invoices', icon: Receipt },
    { label: 'Inventory', path: '/inventory', icon: Boxes },
    { label: 'Branches', path: '/branches', icon: GitBranch },
    { label: 'Suppliers', path: '/suppliers', icon: Truck },
    { label: 'Employees', path: '/employees', icon: Users },
    { label: 'Expenses', path: '/expenses', icon: Receipt },
    { label: 'Purchases', path: '/purchases', icon: ShoppingCart },
    { label: 'Analytics', path: '/analytics', icon: ChartNoAxesCombined },
    { label: 'Profit & Loss', path: '/profit-loss', icon: Wallet },
    { label: 'Reports Center', path: '/reports', icon: FileSpreadsheet },
    { label: 'PDF & Excel Reports', path: '/reports/exports', icon: FileSpreadsheet }
  ],

  CASHIER: [
    { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard },
    { label: 'Notifications', path: '/notifications', icon: Bell },
    { label: 'Point of Sale', path: '/pos', icon: ShoppingCart },
    { label: 'Invoices', path: '/invoices', icon: Receipt },
    { label: 'Payments', path: '/payments', icon: CreditCard },
    { label: 'Sales Returns', path: '/sales-returns', icon: Wallet }
  ],

  SUPER_ADMIN: [
    { label: 'Dashboard', path: '/super-admin', icon: LayoutDashboard },
    { label: 'Businesses', path: '/super-admin/businesses', icon: Building2 },
    { label: 'Subscription Plans', path: '/super-admin/plans', icon: CreditCard },
    { label: 'Subscriptions', path: '/super-admin/subscriptions', icon: CreditCard },
    { label: 'Payments', path: '/super-admin/payments', icon: CreditCard },
    { label: 'Audit Logs', path: '/super-admin/audit-logs', icon: ClipboardList },
    { label: 'Users', path: '/super-admin/users', icon: Users },
    { label: 'Platform Settings', path: '/super-admin/settings', icon: Settings }
  ]
};

export const getRoleMenu = (role) => menuByRole[role] || [];
