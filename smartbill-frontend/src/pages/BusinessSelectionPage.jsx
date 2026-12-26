
import { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';

import {
  Store,
  ArrowRight,
  Building2,
} from 'lucide-react';

import { motion } from 'framer-motion';

import { useAuth } from '../context/AuthContext';

import '../styles/business-selection.css';

export default function BusinessSelectionPage() {
  const {
    businesses = [],
    selectBusiness,
    isAuthenticated,
    role,
  } = useAuth();

  const navigate = useNavigate();

  const [loadingId, setLoadingId] = useState(null);
  const [error, setError] = useState('');

  // ========================================
  // AUTHENTICATION CHECK
  // ========================================

  useEffect(() => {
    if (!isAuthenticated) {
      navigate('/login', { replace: true });
    } else if (role === 'SUPER_ADMIN') {
      navigate('/super-admin', { replace: true });
    }
  }, [isAuthenticated, role, navigate]);

  // ========================================
  // SELECT BUSINESS
  // ========================================

  const handleSelect = async (business) => {
    if (
      !business?.businessId ||
      loadingId !== null
    ) {
      return;
    }

    try {
      setLoadingId(business.businessId);
      setError('');

      await selectBusiness(business.businessId);

      navigate('/dashboard', { replace: true });

    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.message ||
        'Unable to select this business. Please try again.'
      );

      setLoadingId(null);
    }
  };

  // ========================================
  // AUTHENTICATION LOADING CHECK
  // ========================================

  if (!isAuthenticated || role === 'SUPER_ADMIN') {
    return null;
  }

  // ========================================
  // SAFE BUSINESS LIST
  // ========================================

  const availableBusinesses = Array.isArray(businesses)
    ? businesses.filter(
        (business) => business?.businessId
      )
    : [];

  // ========================================
  // UI
  // ========================================

  return (
    <div className="business-selection-page">

      <motion.div
        className="business-selection-card"
        initial={{ opacity: 0, y: 18 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.35 }}
      >

        {/* BRAND */}

        <div className="business-selection-brand">

          <div className="business-selection-logo">
            <Store size={25} />
          </div>

          <h2>
            SmartBill <span>360</span>
          </h2>

          <p>Select a business to continue</p>

        </div>

        {/* HEADING */}

        <div className="business-selection-heading">

          <h3>Choose your business</h3>

          <p>
            Select the business workspace you want to access.
          </p>

        </div>

        {/* ERROR MESSAGE */}

        {error && (
          <div
            className="alert alert-danger"
            role="alert"
          >
            {error}
          </div>
        )}

        {/* BUSINESS LIST */}

        {availableBusinesses.length === 0 ? (

          <div className="business-selection-empty">

            <Building2 size={38} />

            <h4>No businesses available</h4>

            <p>
              Your account does not have an available
              business workspace.
            </p>

            <Link
              to="/register"
              className="btn btn-primary"
            >
              Create a business
            </Link>

          </div>

        ) : (

          <div className="business-selection-list">

            {availableBusinesses.map((business) => (

              <div
                className="business-selection-item"
                key={business.businessId}
              >

                {/* BUSINESS ICON */}

                <div className="business-selection-item-icon">
                  <Building2 size={22} />
                </div>

                {/* BUSINESS DETAILS */}

                <div className="business-selection-info">

                  <h4>
                    {business.businessName || 'Unnamed Business'}
                  </h4>

                  <span>
                    {String(business.role || '')
                      .replaceAll('_', ' ')}
                  </span>

                </div>

                {/* SELECT BUTTON */}

                <button
                  type="button"
                  className="business-select-button"
                  onClick={() => handleSelect(business)}
                  disabled={loadingId !== null}
                >

                  {loadingId === business.businessId ? (
                    'Selecting...'
                  ) : (
                    <>
                      Select
                      <ArrowRight size={16} />
                    </>
                  )}

                </button>

              </div>

            ))}

          </div>

        )}

        {/* FOOTER */}

        <p className="business-selection-footer">

          Wrong account?

          <button
            type="button"
            onClick={() => navigate('/login')}
            disabled={loadingId !== null}
          >
            Sign in with another account
          </button>

        </p>

      </motion.div>

    </div>
  );
}
