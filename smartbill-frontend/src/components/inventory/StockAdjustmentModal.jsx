
import { useState } from 'react';
import { X, ArrowDownToLine, ArrowUpFromLine } from 'lucide-react';

function StockAdjustmentModal({ inventory, onClose, onSubmit, loading }) {
  const [productId, setProductId] = useState('');
  const [movementType, setMovementType] = useState('IN');
  const [quantity, setQuantity] = useState('');
  const [note, setNote] = useState('');
  const [error, setError] = useState('');

  const safeInventory = Array.isArray(inventory) ? inventory : [];

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');

    const parsedProductId = Number(productId);
    const parsedQuantity = Number(quantity);

    if (!parsedProductId || parsedProductId <= 0) {
      setError('Please select a product.');
      return;
    }

    if (!Number.isInteger(parsedQuantity) || parsedQuantity <= 0) {
      setError('Quantity must be a positive whole number.');
      return;
    }

    if (note.trim().length > 255) {
      setError('Note cannot exceed 255 characters.');
      return;
    }

    const selectedProduct = safeInventory.find(
      (item) => Number(item.productId) === parsedProductId
    );

    if (movementType === 'OUT' && selectedProduct &&
        parsedQuantity > Number(selectedProduct.quantity || 0)) {
      setError('Requested quantity exceeds the current stock. Reserved stock may also reduce availability.');
      return;
    }

    try {
      await onSubmit({
        productId: parsedProductId,
        quantity: parsedQuantity,
        movementType,
        note: note.trim() || null
      });
    } catch (submitError) {
      setError(submitError.message || 'Stock adjustment failed.');
    }
  };

  return (
    <div className="inventory-modal-overlay">
      <div className="inventory-modal">
        <div className="inventory-modal-header">
          <div>
            <h2>Adjust Stock</h2>
            <p>Record stock received or stock removed.</p>
          </div>
          <button type="button" className="inventory-icon-button" onClick={onClose} disabled={loading}>
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="inventory-form-group">
            <label htmlFor="adjust-product">Product</label>
            <select
              id="adjust-product"
              value={productId}
              onChange={(event) => setProductId(event.target.value)}
              required
            >
              <option value="">Select product</option>
              {safeInventory.map((item) => (
                <option key={item.productId} value={item.productId}>
                  {item.productName} ({item.sku})
                </option>
              ))}
            </select>
          </div>

          <div className="inventory-form-group">
            <label>Movement Type</label>
            <div className="inventory-movement-options">
              <button
                type="button"
                className={`inventory-movement-option ${movementType === 'IN' ? 'selected' : ''}`}
                onClick={() => setMovementType('IN')}
              >
                <ArrowDownToLine size={18} />
                Stock IN
              </button>
              <button
                type="button"
                className={`inventory-movement-option ${movementType === 'OUT' ? 'selected' : ''}`}
                onClick={() => setMovementType('OUT')}
              >
                <ArrowUpFromLine size={18} />
                Stock OUT
              </button>
            </div>
          </div>

          <div className="inventory-form-group">
            <label htmlFor="adjust-quantity">Quantity</label>
            <input
              id="adjust-quantity"
              type="number"
              min="1"
              step="1"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
              placeholder="Enter quantity"
              required
            />
          </div>

          <div className="inventory-form-group">
            <label htmlFor="adjust-note">Note (Optional)</label>
            <textarea
              id="adjust-note"
              value={note}
              onChange={(event) => setNote(event.target.value)}
              maxLength={255}
              rows={3}
              placeholder="Enter adjustment reason"
            />
          </div>

          {error && <div className="inventory-form-error">{error}</div>}

          <div className="inventory-modal-actions">
            <button type="button" className="inventory-secondary-button" onClick={onClose} disabled={loading}>
              Cancel
            </button>
            <button type="submit" className="inventory-primary-button" disabled={loading || safeInventory.length === 0}>
              {loading ? 'Saving...' : 'Save Adjustment'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default StockAdjustmentModal;
