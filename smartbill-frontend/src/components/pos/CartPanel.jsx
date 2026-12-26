
import { Minus, Plus, ShoppingCart, Trash2 } from 'lucide-react';

export default function CartPanel({ items, onQuantityChange, onDiscountChange, onRemove }) {
  const safeItems = Array.isArray(items) ? items : [];

  return (
    <div className="pos-cart">
      <div className="pos-cart-heading">
        <div>
          <h2>Current Order</h2>
          <p>{safeItems.length} different products</p>
        </div>
        <ShoppingCart size={23} />
      </div>

      {safeItems.length === 0 ? (
        <div className="pos-cart-empty">
          <ShoppingCart size={36} />
          <h3>Your cart is empty</h3>
          <p>Add products to start billing.</p>
        </div>
      ) : (
        <div className="pos-cart-items">
          {safeItems.map((item) => {
            const lineTotal = Number(item.price || 0) * Number(item.quantity || 0);

            return (
              <div className="pos-cart-item" key={item.productId}>
                <div className="pos-cart-item-info">
                  <strong>{item.productName}</strong>
                  <span>₹{Number(item.price || 0).toFixed(2)} each</span>
                </div>

                <div className="pos-cart-controls">
                  <button type="button" disabled={item.quantity <= 1} onClick={() => onQuantityChange(item.productId, item.quantity - 1)} aria-label="Decrease quantity">
                    <Minus size={14} />
                  </button>
                  <span>{item.quantity}</span>
                  <button type="button" disabled={item.quantity >= item.availableQuantity} onClick={() => onQuantityChange(item.productId, item.quantity + 1)} aria-label="Increase quantity">
                    <Plus size={14} />
                  </button>
                </div>

                <div className="pos-cart-line-total">
                  ₹{lineTotal.toFixed(2)}
                </div>

                <label className="pos-discount-field">
                  Item discount (₹)
                  <input
                    type="number"
                    min="0"
                    max={lineTotal}
                    step="0.01"
                    value={item.discountAmount ?? 0}
                    onChange={(event) => {
                      const value = event.target.value;
                      const amount = Number(value);

                      if (value === '' || (Number.isFinite(amount) && amount >= 0 && amount <= lineTotal)) {
                        onDiscountChange(item.productId, value);
                      }
                    }}
                  />
                </label>

                <button type="button" className="pos-remove" onClick={() => onRemove(item.productId)} aria-label="Remove product">
                  <Trash2 size={17} />
                  Remove
                </button>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
