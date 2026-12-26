
import { Link } from 'react-router-dom';

import { motion } from 'framer-motion';

import {
  Package,
  Warehouse,
  BarChart3,
  ArrowUpRight,
} from 'lucide-react';

// ========================================
// MANAGER MODULES
// ========================================

const modules = [
  {
    title: 'Products',
    description: 'Manage products, categories and pricing.',
    icon: Package,
    path: '/products',
    label: 'PRODUCT MANAGEMENT',
  },
  {
    title: 'Inventory',
    description: 'Monitor branch stock and inventory operations.',
    icon: Warehouse,
    path: '/inventory',
    label: 'STOCK MANAGEMENT',
  },
  {
    title: 'Analytics',
    description: 'Review sales performance and business reports.',
    icon: BarChart3,
    path: '/analytics',
    label: 'BUSINESS INSIGHTS',
  },
];

// ========================================
// MANAGER DASHBOARD
// ========================================

export default function ManagerDashboard() {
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
            OPERATIONS OVERVIEW
          </span>

          <h1 className="sb-page-title">
            Manager Dashboard
          </h1>

          <p className="sb-muted">
            Manage daily business operations from one place.
          </p>
        </div>

      </div>

      {/* MODULE CARDS */}

      <div className="sb-manager-modules">

        {modules.map((item, index) => {
          const Icon = item.icon;

          return (
            <motion.div
              key={item.title}
              initial={{ opacity: 0, y: 18 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{
                delay: index * 0.08,
                duration: 0.35,
              }}
              whileHover={{ y: -5 }}
            >

              <Link
                to={item.path}
                className="sb-card sb-manager-module text-decoration-none"
              >

                {/* CARD HEADER */}

                <div className="sb-manager-module-top">

                  <div className="sb-metric-icon">
                    <Icon size={22} />
                  </div>

                  <ArrowUpRight
                    size={19}
                    className="sb-manager-arrow"
                  />

                </div>

                {/* MODULE DETAILS */}

                <span className="sb-eyebrow">
                  {item.label}
                </span>

                <h3>
                  {item.title}
                </h3>

                <p className="sb-muted">
                  {item.description}
                </p>

                {/* MODULE ACTION */}

                <span className="sb-positive">
                  Open module
                  <ArrowUpRight size={15} />
                </span>

              </Link>

            </motion.div>
          );
        })}

      </div>

    </motion.div>
  );
}
