
import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  RefreshCw,
  Wallet,
  ReceiptText
} from 'lucide-react';

import customerLedgerService from '../services/customerLedgerService';
import customerService from '../services/customerService';
import '../styles/customer-ledger.css';

function formatAmount(value) {
  const amount = Number(value ?? 0);

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR'
  }).format(Number.isFinite(amount) ? amount : 0);
}

function formatDate(value) {
  if (!value) return '-';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return '-';

  return date.toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short'
  });
}

function CustomerLedgerPage() {
  const { customerId } = useParams();
  const navigate = useNavigate();

  const [customer, setCustomer] = useState(null);
  const [ledger, setLedger] = useState([]);
  const [outstanding, setOutstanding] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadLedger = useCallback(async () => {
    if (!customerId || !/^\d+$/.test(customerId)) {
      setError('Invalid customer ID.');
      setLoading(false);
      return;
    }

    setLoading(true);
    setError('');

    try {
      const [customerData, ledgerData, outstandingData] =
        await Promise.all([
          customerService.getById(customerId),
          customerLedgerService.getLedger(customerId),
          customerLedgerService.getOutstanding(customerId)
        ]);

      setCustomer(customerData);
      setLedger(Array.isArray(ledgerData) ? ledgerData : []);
      setOutstanding(Number(outstandingData ?? 0));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to load customer ledger.'
      );
    } finally {
      setLoading(false);
    }
  }, [customerId]);

  useEffect(() => {
    let active = true;

    const fetchLedger = async () => {
      if (!customerId || !/^\d+$/.test(customerId)) {
        setError('Invalid customer ID.');
        setLoading(false);
        return;
      }

      setLoading(true);
      setError('');

      try {
        const [customerData, ledgerData, outstandingData] =
          await Promise.all([
            customerService.getById(customerId),
            customerLedgerService.getLedger(customerId),
            customerLedgerService.getOutstanding(customerId)
          ]);

        if (active) {
          setCustomer(customerData);
          setLedger(Array.isArray(ledgerData) ? ledgerData : []);
          setOutstanding(Number(outstandingData ?? 0));
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
            'Unable to load customer ledger.'
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchLedger();

    return () => {
      active = false;
    };
  }, [customerId]);

  return (
    <div className="customer-ledger-page">
      <div className="customer-ledger-header">
        <div>
          <button
            className="ledger-back-button"
            onClick={() => navigate('/customers')}
          >
            <ArrowLeft size={17} />
            Back to Customers
          </button>

          <h1>Customer Ledger</h1>
          <p>Customer transactions and outstanding balance</p>
        </div>

        <button
          className="ledger-refresh-button"
          onClick={loadLedger}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="ledger-error">
          {error}
        </div>
      )}

      {loading ? (
        <div className="ledger-loading">
          Loading customer ledger...
        </div>
      ) : (
        <>
          <div className="ledger-customer-card">
            <div className="ledger-customer-icon">
              <ReceiptText size={24} />
            </div>

            <div>
              <h2>{customer?.name || 'Customer'}</h2>
              <p>{customer?.phone || '-'}</p>
              <small>{customer?.email || 'No email provided'}</small>
            </div>
          </div>

          <div className="ledger-summary-card">
            <div className="ledger-summary-icon">
              <Wallet size={23} />
            </div>

            <div>
              <span>Outstanding Balance</span>
              <h2>{formatAmount(outstanding)}</h2>
            </div>
          </div>

          <section className="ledger-table-section">
            <div className="ledger-section-heading">
              <div>
                <h2>Transaction History</h2>
                <p>{ledger.length} transaction(s)</p>
              </div>
            </div>

            {ledger.length === 0 ? (
              <div className="ledger-empty">
                No ledger transactions found for this customer.
              </div>
            ) : (
              <div className="ledger-table-wrapper">
                <table className="ledger-table">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Type</th>
                      <th>Reference</th>
                      <th>Description</th>
                      <th>Debit</th>
                      <th>Credit</th>
                      <th>Balance</th>
                    </tr>
                  </thead>

                  <tbody>
                    {ledger.map((item) => (
                      <tr key={item.id}>
                        <td>
                          {formatDate(
                            item.transactionDate || item.createdAt
                          )}
                        </td>

                        <td>
                          <span className="ledger-type">
                            {item.transactionType || '-'}
                          </span>
                        </td>

                        <td>{item.referenceNumber || '-'}</td>
                        <td>{item.description || '-'}</td>

                        <td className="ledger-debit">
                          {formatAmount(item.debitAmount)}
                        </td>

                        <td className="ledger-credit">
                          {formatAmount(item.creditAmount)}
                        </td>

                        <td className="ledger-balance">
                          {formatAmount(item.balanceAfter)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}

export default CustomerLedgerPage;
