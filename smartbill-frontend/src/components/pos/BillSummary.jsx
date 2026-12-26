
export default function BillSummary({ subtotal, discount, itemCount, onCheckout, loading }) {
  const safeSubtotal = Number(subtotal) || 0;
  const safeDiscount = Number(discount) || 0;
  const safeItemCount = Number(itemCount) || 0;
  const taxableBeforeServerCalculation = Math.max(0, safeSubtotal - safeDiscount);

  return (
    <div className="pos-bill-summary">
      <h2>Bill Summary</h2>

      <div className="pos-summary-row">
        <span>Items</span>
        <strong>{safeItemCount}</strong>
      </div>

      <div className="pos-summary-row">
        <span>Subtotal</span>
        <strong>₹{safeSubtotal.toFixed(2)}</strong>
      </div>

      <div className="pos-summary-row">
        <span>Item discounts</span>
        <strong className="pos-discount-text">-₹{safeDiscount.toFixed(2)}</strong>
      </div>

      <div className="pos-summary-total">
        <span>Subtotal after discount</span>
        <strong>₹{taxableBeforeServerCalculation.toFixed(2)}</strong>
      </div>

      <p className="pos-tax-note">
        Final GST and invoice total will be calculated by the backend.
      </p>

      <button type="button" className="pos-checkout-btn" disabled={loading || safeItemCount === 0} onClick={onCheckout}>
        {loading ? 'Creating invoice...' : 'Continue to Payment'}
      </button>
    </div>
  );
}
