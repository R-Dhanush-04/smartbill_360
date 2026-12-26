
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { ShoppingCart, Receipt, ScanBarcode, ArrowUpRight } from 'lucide-react';

const modules = [
  { title: 'New Sale', heading: 'Start Billing', description: 'Scan barcodes, search products and create customer invoices.', label: 'POINT OF SALE', icon: ShoppingCart, path: '/pos', primary: true },
  { title: 'Invoices', heading: 'View Invoices', description: 'Access billing records and review previous transactions.', label: 'BILLING HISTORY', icon: Receipt, path: '/invoices', primary: false }
];

export default function CashierDashboard() {
  return (
    <motion.div className="sb-dashboard" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.4 }}>
      <div className="sb-page-heading">
        <div>
          <span className="sb-eyebrow">BILLING WORKSPACE</span>
          <h1 className="sb-page-title">Cashier Dashboard</h1>
          <p className="sb-muted">Start billing and manage customer transactions.</p>
        </div>
      </div>

      <div className="sb-cashier-modules">
        {modules.map((item, index) => {
          const Icon = item.icon;
          return (
            <motion.div key={item.title} initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * 0.1, duration: 0.35 }} whileHover={{ y: -5 }}>
              <Link to={item.path} className={`sb-card sb-cashier-module ${item.primary ? 'sb-cashier-primary' : ''}`}>
                <div className="sb-cashier-module-top">
                  <div className="sb-metric-icon"><Icon size={24} /></div>
                  <ArrowUpRight size={20} className="sb-cashier-arrow" />
                </div>
                <span className="sb-eyebrow">{item.label}</span>
                <h2>{item.heading}</h2>
                <p>{item.description}</p>
                <span className="sb-cashier-action">{item.primary ? 'Open POS' : 'View history'}<ArrowUpRight size={16} /></span>
              </Link>
            </motion.div>
          );
        })}
      </div>

      <div className="sb-cashier-note">
        <div className="sb-cashier-note-icon"><ScanBarcode size={23} /></div>
        <div>
          <h3>Fast checkout workspace</h3>
          <p>Use barcode scanning, product search and quick product selection inside the POS to create invoices efficiently.</p>
        </div>
      </div>
    </motion.div>
  );
}
