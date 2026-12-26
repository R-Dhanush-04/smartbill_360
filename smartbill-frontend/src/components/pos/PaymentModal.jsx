
import { useState } from 'react';
import { CreditCard, Banknote, Smartphone, X } from 'lucide-react';

const paymentMethods = [
  { value: 'CASH', label: 'Cash', icon: Banknote },
  { value: 'UPI', label: 'UPI', icon: Smartphone },
  { value: 'CARD', label: 'Card', icon: CreditCard },
];

export default function PaymentModal({ invoice, onClose, onPay, loading }) {
  const totalAmount = Number(invoice?.totalAmount) || 0;
  const paidAmount = Number(invoice?.paidAmount) || 0;
  const balance = Math.max(0, totalAmount - paidAmount);

  const [method, setMethod] = useState('CASH');
  const [amount, setAmount] = useState(balance.toFixed(2));
  const [cashReceived, setCashReceived] = useState(balance.toFixed(2));
  const [transactionReference, setTransactionReference] = useState('');
  const [note, setNote] = useState('');

  const paymentAmount = Number(amount);
  const receivedAmount = Number(cashReceived);

  const validPayment = Number.isFinite(paymentAmount) &&
    paymentAmount > 0 && paymentAmount <= balance;

  const validCash = method !== 'CASH' ||
    (Number.isFinite(receivedAmount) && receivedAmount >= paymentAmount);

  const change = method === 'CASH' && validCash
    ? Math.max(0, receivedAmount - paymentAmount)
    : 0;

  const handleSubmit = (event) => {
    event.preventDefault();

    if (loading || balance <= 0 || !validPayment || !validCash) return;

    onPay({
      invoiceId: invoice.id,
      amount: paymentAmount.toFixed(2),
      paymentMethod: method,
      transactionReference: transactionReference.trim() || null,
      note: note.trim() || null,
    });
  };

  return (
    <div className="pos-modal-backdrop">
      <div className="pos-payment-modal" role="dialog" aria-modal="true" aria-labelledby="pos-payment-title">
        <div className="pos-modal-heading">
          <div>
            <span>Invoice {invoice.invoiceNumber}</span>
            <h2 id="pos-payment-title">Complete Payment</h2>
          </div>

          <button type="button" onClick={onClose} disabled={loading} aria-label="Close payment">
            <X size={20} />
          </button>
        </div>

        <div className="pos-payment-total">
          <span>Invoice total</span>
          <strong>₹{totalAmount.toFixed(2)}</strong>
          <small>Balance due: ₹{balance.toFixed(2)}</small>
        </div>

        {balance <= 0 ? (
          <div className="pos-empty">
            <p>This invoice is already fully paid.</p>
          </div>
        ) : (
          <form onSubmit={handleSubmit}>
            <label className="pos-form-label">Payment method</label>

            <div className="pos-payment-methods">
              {paymentMethods.map((item) => {
                const Icon = item.icon;

                return (
                  <button
                    type="button"
                    key={item.value}
                    className={method === item.value ? 'selected' : ''}
                    onClick={() => setMethod(item.value)}
                    disabled={loading}
                  >
                    <Icon size={20} />
                    {item.label}
                  </button>
                );
              })}
            </div>

            <label className="pos-form-label" htmlFor="paymentAmount">
              Payment amount (₹)
            </label>

            <input
              id="paymentAmount"
              className="pos-form-input"
              type="number"
              min="0.01"
              max={balance}
              step="0.01"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              required
            />

            {method === 'CASH' && (
              <>
                <label className="pos-form-label" htmlFor="cashReceived">
                  Cash received (₹)
                </label>

                <input
                  id="cashReceived"
                  className="pos-form-input"
                  type="number"
                  min={validPayment ? paymentAmount : 0.01}
                  step="0.01"
                  value={cashReceived}
                  onChange={(event) => setCashReceived(event.target.value)}
                  required
                />

                <div className="pos-change-row">
                  <span>Change to return</span>
                  <strong>₹{change.toFixed(2)}</strong>
                </div>
              </>
            )}

            {method !== 'CASH' && (
              <>
                <label className="pos-form-label" htmlFor="transactionReference">
                  Transaction reference (optional)
                </label>

                <input
                  id="transactionReference"
                  className="pos-form-input"
                  type="text"
                  maxLength={100}
                  value={transactionReference}
                  onChange={(event) => setTransactionReference(event.target.value)}
                  placeholder="Enter transaction reference"
                />
              </>
            )}

            <label className="pos-form-label" htmlFor="paymentNote">
              Note (optional)
            </label>

            <input
              id="paymentNote"
              className="pos-form-input"
              type="text"
              maxLength={255}
              value={note}
              onChange={(event) => setNote(event.target.value)}
              placeholder="Payment note"
            />

            <button
              type="submit"
              className="pos-checkout-btn"
              disabled={loading || !validPayment || !validCash}
            >
              {loading ? 'Processing...' : 'Record Payment'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
