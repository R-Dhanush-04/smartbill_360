
import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Plus,
  Search,
  RefreshCw,
  Receipt,
  Wallet,
  Pencil,
  Trash2,
  CalendarDays,
  X
} from 'lucide-react';

import { useAuth } from '../context/AuthContext';
import expenseService from '../services/ExpenseService';
import ExpenseForm from '../components/expenses/ExpenseForm';
import '../styles/expenses.css';

const CATEGORIES = [
  'RENT',
  'ELECTRICITY',
  'WATER',
  'INTERNET',
  'SALARY',
  'TRANSPORT',
  'MAINTENANCE',
  'OFFICE_SUPPLIES',
  'MARKETING',
  'FOOD',
  'TRAVEL',
  'TAX',
  'OTHER'
];

function formatAmount(value) {
  const amount = Number(value ?? 0);

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(Number.isFinite(amount) ? amount : 0);
}

function formatDate(value) {
  if (!value) return '-';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return '-';

  return date.toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  });
}

function getErrorMessage(err, fallback) {
  return (
    err.response?.data?.message ||
    err.response?.data?.error ||
    fallback
  );
}

function ExpensePage() {
  const { role } = useAuth();
  const canManage = role === 'OWNER' || role === 'MANAGER';

  const [expenses, setExpenses] = useState([]);
  const [summary, setSummary] = useState(0);

  const [filters, setFilters] = useState({
    branchId: '',
    category: '',
    startDate: '',
    endDate: ''
  });

  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [editingExpense, setEditingExpense] = useState(null);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadExpenses = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      setSuccess('');

      const [expenseData, summaryData] = await Promise.all([
        expenseService.getAll(filters),
        expenseService.getSummary(filters)
      ]);

      setExpenses(Array.isArray(expenseData) ? expenseData : []);
      setSummary(Number(summaryData ?? 0));
    } catch (err) {
      setError(
        getErrorMessage(err, 'Unable to load expenses.')
      );
    } finally {
      setLoading(false);
    }
  }, [filters]);

useEffect(() => {
  let active = true;

  const fetchExpenses = async () => {
    try {
      setLoading(true);
      setError('');

      const [expenseData, summaryData] = await Promise.all([
        expenseService.getAll(filters),
        expenseService.getSummary(filters)
      ]);

      if (active) {
        setExpenses(Array.isArray(expenseData) ? expenseData : []);
        setSummary(Number(summaryData ?? 0));
      }
    } catch (err) {
      if (active) {
        setError(
          getErrorMessage(err, 'Unable to load expenses.')
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchExpenses();

  return () => {
    active = false;
  };
}, [filters]);

  const filteredExpenses = useMemo(() => {
    const term = search.trim().toLowerCase();

    if (!term) return expenses;

    return expenses.filter((expense) => {
      return (
        expense.title?.toLowerCase().includes(term) ||
        expense.referenceNumber?.toLowerCase().includes(term) ||
        expense.branchName?.toLowerCase().includes(term) ||
        expense.category?.toLowerCase().includes(term) ||
        expense.paymentMode?.toLowerCase().includes(term)
      );
    });
  }, [expenses, search]);

  const filteredTotal = useMemo(() => {
    return filteredExpenses.reduce(
      (total, expense) => total + Number(expense.amount ?? 0),
      0
    );
  }, [filteredExpenses]);

  const handleFilterChange = (event) => {
    const { name, value } = event.target;

    setFilters((previous) => ({
      ...previous,
      [name]: value
    }));
  };

  const clearFilters = () => {
    setFilters({
      branchId: '',
      category: '',
      startDate: '',
      endDate: ''
    });
    setSearch('');
  };

  const openCreateForm = () => {
    setEditingExpense(null);
    setError('');
    setSuccess('');
    setShowForm(true);
  };

  const openEditForm = (expense) => {
    setEditingExpense(expense);
    setError('');
    setSuccess('');
    setShowForm(true);
  };

  const closeForm = () => {
    if (saving) return;

    setShowForm(false);
    setEditingExpense(null);
  };

  const handleSave = async (payload) => {
    try {
      setSaving(true);
      setError('');
      setSuccess('');

      if (editingExpense) {
        await expenseService.update(editingExpense.id, payload);
        setSuccess('Expense updated successfully.');
      } else {
        await expenseService.create(payload);
        setSuccess('Expense created successfully.');
      }

      setShowForm(false);
      setEditingExpense(null);

      await loadExpenses();
    } catch (err) {
      setError(
        getErrorMessage(err, 'Unable to save expense.')
      );
      throw err;
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async (expense) => {
    const confirmed = window.confirm(
      `Deactivate expense "${expense.title}"?`
    );

    if (!confirmed) return;

    try {
      setError('');
      setSuccess('');

      await expenseService.deactivate(expense.id);

      setSuccess('Expense deactivated successfully.');
      await loadExpenses();
    } catch (err) {
      setError(
        getErrorMessage(err, 'Unable to deactivate expense.')
      );
    }
  };

  const hasFilters = Object.values(filters).some(Boolean);

  return (
    <div className="expense-page">
      <div className="expense-page-header">
        <div>
          <h1>Expense Management</h1>
          <p>Track and manage your business expenses.</p>
        </div>

        <div className="expense-header-actions">
          <button
            className="expense-refresh-btn"
            onClick={loadExpenses}
            disabled={loading}
          >
            <RefreshCw size={16} />
            Refresh
          </button>

          {canManage && (
            <button
              className="expense-add-btn"
              onClick={openCreateForm}
            >
              <Plus size={18} />
              Add Expense
            </button>
          )}
        </div>
      </div>

      {error && (
        <div className="expense-alert expense-alert-error">
          {error}
          <button onClick={() => setError('')} aria-label="Dismiss error">
            <X size={16} />
          </button>
        </div>
      )}

      {success && (
        <div className="expense-alert expense-alert-success">
          {success}
          <button onClick={() => setSuccess('')} aria-label="Dismiss success">
            <X size={16} />
          </button>
        </div>
      )}

      <div className="expense-summary-grid">
        <div className="expense-summary-card expense-summary-primary">
          <div className="expense-summary-icon">
            <Wallet size={23} />
          </div>
          <div>
            <span>Total Expense</span>
            <h2>{formatAmount(summary)}</h2>
            <small>Based on selected filters</small>
          </div>
        </div>

        <div className="expense-summary-card">
          <div className="expense-summary-icon expense-icon-lavender">
            <Receipt size={23} />
          </div>
          <div>
            <span>Transactions</span>
            <h2>{filteredExpenses.length}</h2>
            <small>Matching records</small>
          </div>
        </div>

        <div className="expense-summary-card">
          <div className="expense-summary-icon expense-icon-peach">
            <CalendarDays size={23} />
          </div>
          <div>
            <span>Visible Total</span>
            <h2>{formatAmount(filteredTotal)}</h2>
            <small>After text search</small>
          </div>
        </div>
      </div>

      <section className="expense-filter-card">
        <div className="expense-filter-heading">
          <div>
            <h2>Filter Expenses</h2>
            <p>Choose branch, category or date range.</p>
          </div>

          <button
            className="expense-clear-btn"
            onClick={clearFilters}
            disabled={!hasFilters && !search}
          >
            Clear filters
          </button>
        </div>

        <div className="expense-filter-grid">
          <div className="expense-filter-search">
            <Search size={17} />
            <input
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search title, reference, branch..."
            />
          </div>

          <select
            name="branchId"
            value={filters.branchId}
            onChange={handleFilterChange}
          >
            <option value="">All branches</option>
            {[...new Map(
              expenses
                .filter((expense) => expense.branchId != null)
                .map((expense) => [
                  String(expense.branchId),
                  {
                    id: expense.branchId,
                    name: expense.branchName || `Branch ${expense.branchId}`
                  }
                ])
            ).values()].map((branch) => (
              <option key={branch.id} value={branch.id}>
                {branch.name}
              </option>
            ))}
          </select>

          <select
            name="category"
            value={filters.category}
            onChange={handleFilterChange}
          >
            <option value="">All categories</option>
            {CATEGORIES.map((category) => (
              <option key={category} value={category}>
                {category.replaceAll('_', ' ')}
              </option>
            ))}
          </select>

          <input
            type="date"
            name="startDate"
            value={filters.startDate}
            onChange={handleFilterChange}
            aria-label="Start date"
          />

          <input
            type="date"
            name="endDate"
            value={filters.endDate}
            min={filters.startDate || undefined}
            onChange={handleFilterChange}
            aria-label="End date"
          />
        </div>
      </section>

      <section className="expense-table-card">
        <div className="expense-table-heading">
          <div>
            <h2>Expense Transactions</h2>
            <p>{filteredExpenses.length} record(s) found</p>
          </div>
        </div>

        {loading ? (
          <div className="expense-state">
            Loading expenses...
          </div>
        ) : filteredExpenses.length === 0 ? (
          <div className="expense-empty">
            <Receipt size={36} />
            <h3>No expenses found</h3>
            <p>
              {search || hasFilters
                ? 'Try changing your search or filters.'
                : 'Create your first expense to get started.'}
            </p>
          </div>
        ) : (
          <div className="expense-table-wrapper">
            <table className="expense-table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Expense</th>
                  <th>Branch</th>
                  <th>Category</th>
                  <th>Payment</th>
                  <th>Reference</th>
                  <th>Amount</th>
                  {canManage && <th>Actions</th>}
                </tr>
              </thead>

              <tbody>
                {filteredExpenses.map((expense) => (
                  <tr key={expense.id}>
                    <td>{formatDate(expense.expenseDate)}</td>

                    <td>
                      <div className="expense-title-cell">
                        <strong>{expense.title}</strong>
                        {expense.description && (
                          <small>{expense.description}</small>
                        )}
                      </div>
                    </td>

                    <td>{expense.branchName || '-'}</td>

                    <td>
                      <span className="expense-category-badge">
                        {expense.category?.replaceAll('_', ' ') || '-'}
                      </span>
                    </td>

                    <td>
                      {expense.paymentMode?.replaceAll('_', ' ') || '-'}
                    </td>

                    <td>{expense.referenceNumber || '-'}</td>

                    <td className="expense-amount">
                      {formatAmount(expense.amount)}
                    </td>

                    {canManage && (
                      <td>
                        <div className="expense-row-actions">
                          <button
                            className="expense-edit-btn"
                            onClick={() => openEditForm(expense)}
                            title="Edit expense"
                            aria-label={`Edit ${expense.title}`}
                          >
                            <Pencil size={16} />
                          </button>

                          <button
                            className="expense-delete-btn"
                            onClick={() => handleDeactivate(expense)}
                            title="Deactivate expense"
                            aria-label={`Deactivate ${expense.title}`}
                          >
                            <Trash2 size={16} />
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {showForm && (
        <ExpenseForm
          initialData={editingExpense}
          onSubmit={handleSave}
          onClose={closeForm}
          saving={saving}
        />
      )}
    </div>
  );
}

export default ExpensePage;
