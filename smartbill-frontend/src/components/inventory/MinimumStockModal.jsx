
import { useState } from 'react';
import { X } from 'lucide-react';

function MinimumStockModal({ item, onClose, onSubmit, loading }) {
  const [minimumStock, setMinimumStock] = useState(
    item?.minimumStock ?? 5
  );
  const [error, setError] = useState('');

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');

    const value = Number(minimumStock);

    if (!Number.isInteger(value) || value < 0 || value > 1000000) {
      setError(
        'Minimum stock must be a whole number between 0 and 1000000.'
      );
      return;
    }

    try {
      await onSubmit(value);
    } catch (submitError) {
      setError(
        submitError.message || 'Unable to update minimum stock.'
      );
    }
  };

  if (!item) return null;

  return (
    <div className="inventory-modal-overlay">
      <div className="inventory-modal inventory-small-modal">
        <div className="inventory-modal-header">
          <div>
            <h2>Minimum Stock Level</h2>
            <p>{item.productName}</p>
          </div>

          <button
            type="button"
            className="inventory-icon-button"
            onClick={onClose}
            disabled={loading}
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="inventory-form-group">
            <label htmlFor="minimum-stock">
              Alert when stock reaches
            </label>

            <input
              id="minimum-stock"
              type="number"
              min="0"
              max="1000000"
              step="1"
              value={minimumStock}
              onChange={(event) =>
                setMinimumStock(event.target.value)
              }
              required
            />

            <small>
              Low-stock alert is based on the threshold saved in the backend.
            </small>
          </div>

          {error && (
            <div className="inventory-form-error">{error}</div>
          )}

          <div className="inventory-modal-actions">
            <button
              type="button"
              className="inventory-secondary-button"
              onClick={onClose}
              disabled={loading}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="inventory-primary-button"
              disabled={loading}
            >
              {loading ? 'Updating...' : 'Update Level'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default MinimumStockModal;
