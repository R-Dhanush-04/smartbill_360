
import { useEffect, useState } from 'react';
import { X } from 'lucide-react';

import branchService from '../../services/branchService';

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

const PAYMENT_MODES = [
  'CASH',
  'UPI',
  'CARD',
  'BANK_TRANSFER',
  'CHEQUE',
  'OTHER'
];

const initialForm = {
  branchId: '',
  title: '',
  description: '',
  category: 'OTHER',
  paymentMode: 'CASH',
  amount: '',
  expenseDate: '',
  referenceNumber: ''
};

function getRows(response) {
  if (Array.isArray(response)) return response;
  if (Array.isArray(response?.content)) return response.content;
  if (Array.isArray(response?.data)) return response.data;
  return [];
}

function getLocalToday() {
  const today = new Date();

  return [
    today.getFullYear(),
    String(today.getMonth() + 1).padStart(2, '0'),
    String(today.getDate()).padStart(2, '0')
  ].join('-');
}

export default function ExpenseForm(props) {
  return (
    <ExpenseFormContent
      key={JSON.stringify(props.initialData ?? null)}
      {...props}
    />
  );
}

function ExpenseFormContent({
  initialData,
  onSubmit,
  onClose,
  saving
}) {
  const [form, setForm] = useState(() =>
    initialData
      ? {
          branchId: String(initialData.branchId ?? ''),
          title: initialData.title ?? '',
          description: initialData.description ?? '',
          category: initialData.category ?? 'OTHER',
          paymentMode: initialData.paymentMode ?? 'CASH',
          amount: String(initialData.amount ?? ''),
          expenseDate: initialData.expenseDate ?? '',
          referenceNumber: initialData.referenceNumber ?? ''
        }
      : { ...initialForm }
  );

  const [branches, setBranches] = useState([]);
  const [loadingBranches, setLoadingBranches] = useState(true);
  const [formError, setFormError] = useState('');

  useEffect(() => {
    let mounted = true;

    const loadBranches = async () => {
      try {
        setLoadingBranches(true);
        setFormError('');

        const response = await branchService.getAll();

        if (mounted) {
          setBranches(
            getRows(response).filter(
              (branch) => branch.active !== false
            )
          );
        }
      } catch (err) {
        if (mounted) {
          setFormError(
            err.response?.data?.message ||
            'Unable to load branches.'
          );
        }
      } finally {
        if (mounted) {
          setLoadingBranches(false);
        }
      }
    };

    loadBranches();

    return () => {
      mounted = false;
    };
  }, []);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value
    }));

    setFormError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFormError('');

    const amountText = form.amount.trim();
    const amount = Number(amountText);

    if (!form.branchId) {
      setFormError('Please select a branch.');
      return;
    }

    if (!form.title.trim()) {
      setFormError('Expense title is required.');
      return;
    }

    if (form.title.trim().length > 150) {
      setFormError('Expense title cannot exceed 150 characters.');
      return;
    }

    if (
      !/^\d+(\.\d{1,2})?$/.test(amountText) ||
      !Number.isFinite(amount) ||
      amount < 0.01 ||
      amount > 9999999999.99
    ) {
      setFormError('Enter a valid amount with up to 2 decimal places.');
      return;
    }

    if (!form.expenseDate) {
      setFormError('Expense date is required.');
      return;
    }

    if (form.expenseDate > getLocalToday()) {
      setFormError('Future expense dates are not allowed.');
      return;
    }

    const payload = {
      branchId: Number(form.branchId),
      title: form.title.trim(),
      description: form.description.trim() || null,
      category: form.category,
      paymentMode: form.paymentMode,
      amount,
      expenseDate: form.expenseDate,
      referenceNumber: form.referenceNumber.trim() || null
    };

    try {
      await onSubmit(payload);
    } catch (err) {
      setFormError(
        err.response?.data?.message ||
        'Unable to save expense.'
      );
    }
  };

  return (
    <div className="expense-modal-overlay">
      <div className="expense-modal">
        <div className="expense-modal-header">
          <div>
            <h2>{initialData ? 'Edit Expense' : 'Add Expense'}</h2>
            <p>Enter the expense details.</p>
          </div>

          <button
            type="button"
            className="expense-close-btn"
            onClick={onClose}
            disabled={saving}
            aria-label="Close form"
          >
            <X size={20} />
          </button>
        </div>

        {formError && (
          <div className="expense-error" role="alert">
            {formError}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="expense-form-grid">
            <div className="expense-form-group">
              <label htmlFor="expense-branch">Branch *</label>
              <select
                id="expense-branch"
                name="branchId"
                value={form.branchId}
                onChange={handleChange}
                required
                disabled={loadingBranches || saving}
              >
                <option value="">
                  {loadingBranches ? 'Loading branches...' : 'Select branch'}
                </option>

                {branches.map((branch) => (
                  <option key={branch.id} value={branch.id}>
                    {branch.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-title">Expense Title *</label>
              <input
                id="expense-title"
                name="title"
                value={form.title}
                onChange={handleChange}
                maxLength={150}
                placeholder="Example: Shop rent"
                required
                disabled={saving}
              />
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-category">Category *</label>
              <select
                id="expense-category"
                name="category"
                value={form.category}
                onChange={handleChange}
                required
                disabled={saving}
              >
                {CATEGORIES.map((category) => (
                  <option key={category} value={category}>
                    {category.replaceAll('_', ' ')}
                  </option>
                ))}
              </select>
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-payment">Payment Mode *</label>
              <select
                id="expense-payment"
                name="paymentMode"
                value={form.paymentMode}
                onChange={handleChange}
                required
                disabled={saving}
              >
                {PAYMENT_MODES.map((mode) => (
                  <option key={mode} value={mode}>
                    {mode.replaceAll('_', ' ')}
                  </option>
                ))}
              </select>
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-amount">Amount (₹) *</label>
              <input
                id="expense-amount"
                type="number"
                name="amount"
                value={form.amount}
                onChange={handleChange}
                min="0.01"
                max="9999999999.99"
                step="0.01"
                placeholder="0.00"
                required
                disabled={saving}
              />
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-date">Expense Date *</label>
              <input
                id="expense-date"
                type="date"
                name="expenseDate"
                value={form.expenseDate}
                onChange={handleChange}
                max={getLocalToday()}
                required
                disabled={saving}
              />
            </div>

            <div className="expense-form-group">
              <label htmlFor="expense-reference">Reference Number</label>
              <input
                id="expense-reference"
                name="referenceNumber"
                value={form.referenceNumber}
                onChange={handleChange}
                maxLength={100}
                placeholder="Optional reference"
                disabled={saving}
              />
            </div>

            <div className="expense-form-group expense-full-width">
              <label htmlFor="expense-description">Description</label>
              <textarea
                id="expense-description"
                name="description"
                value={form.description}
                onChange={handleChange}
                maxLength={1000}
                rows={3}
                placeholder="Additional details (optional)"
                disabled={saving}
              />
            </div>
          </div>

          <div className="expense-form-actions">
            <button
              type="button"
              className="expense-cancel-btn"
              onClick={onClose}
              disabled={saving}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="expense-save-btn"
              disabled={saving || loadingBranches || branches.length === 0}
            >
              {saving
                ? 'Saving...'
                : initialData
                  ? 'Update Expense'
                  : 'Create Expense'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
