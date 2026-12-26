
import { useMemo, useState } from 'react';
import {
  ArrowDownToLine,
  ArrowUpFromLine,
  RefreshCw,
  Search,
  Filter
} from 'lucide-react';

const MOVEMENT_TYPES = [
  'IN',
  'OUT',
  'ADJUSTMENT',
  'TRANSFER_IN',
  'TRANSFER_OUT',
  'RETURN_IN',
  'RETURN_OUT',
  'PURCHASE_IN',
  'SALES_OUT'
];

function formatDate(value) {
  if (!value) return '—';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return '—';

  return date.toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short'
  });
}

function isStockIn(movement) {
  const type = movement.movementType;

  if (['IN', 'TRANSFER_IN', 'RETURN_IN', 'PURCHASE_IN'].includes(type)) {
    return true;
  }

  if (['OUT', 'TRANSFER_OUT', 'RETURN_OUT', 'SALES_OUT'].includes(type)) {
    return false;
  }

  if (type === 'ADJUSTMENT') {
    return Number(movement.newStock) >= Number(movement.previousStock);
  }

  return false;
}

function StockMovementTable({ movements, loading }) {
  const [search, setSearch] = useState('');
  const [movementType, setMovementType] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  const safeMovements = useMemo(
    () => (Array.isArray(movements) ? movements : []),
    [movements]
  );

  const filteredMovements = useMemo(() => {
    return safeMovements.filter((movement) => {
      const searchText = search.trim().toLowerCase();

      const matchesSearch =
        !searchText ||
        movement.productName?.toLowerCase().includes(searchText) ||
        movement.productSku?.toLowerCase().includes(searchText);

      const matchesType =
        !movementType || movement.movementType === movementType;

      const movementDate = movement.createdAt
        ? new Date(movement.createdAt)
        : null;

      const matchesStart =
        !startDate ||
        (movementDate &&
          !Number.isNaN(movementDate.getTime()) &&
          movementDate >= new Date(`${startDate}T00:00:00`));

      const matchesEnd =
        !endDate ||
        (movementDate &&
          !Number.isNaN(movementDate.getTime()) &&
          movementDate <= new Date(`${endDate}T23:59:59.999`));

      return (
        matchesSearch &&
        matchesType &&
        matchesStart &&
        matchesEnd
      );
    });
  }, [safeMovements, search, movementType, startDate, endDate]);

  const resetFilters = () => {
    setSearch('');
    setMovementType('');
    setStartDate('');
    setEndDate('');
  };

  if (loading) {
    return (
      <div className="inventory-state">
        Loading stock movements...
      </div>
    );
  }

  return (
    <div>
      <div
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          gap: '12px',
          marginBottom: '18px',
          alignItems: 'center'
        }}
      >
        <div style={{ flex: '1 1 200px', position: 'relative' }}>
          <Search
            size={17}
            style={{
              position: 'absolute',
              left: '12px',
              top: '50%',
              transform: 'translateY(-50%)'
            }}
          />

          <input
            type="text"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search product name or SKU"
            style={{
              width: '100%',
              padding: '10px 12px 10px 36px',
              border: '1px solid #ddd',
              borderRadius: '8px'
            }}
          />
        </div>

        <select
          value={movementType}
          onChange={(event) => setMovementType(event.target.value)}
          style={{
            padding: '10px',
            border: '1px solid #ddd',
            borderRadius: '8px'
          }}
        >
          <option value="">All Movement Types</option>

          {MOVEMENT_TYPES.map((type) => (
            <option key={type} value={type}>
              {type.replaceAll('_', ' ')}
            </option>
          ))}
        </select>

        <input
          type="date"
          value={startDate}
          max={endDate || undefined}
          onChange={(event) => setStartDate(event.target.value)}
          aria-label="Start date"
          style={{
            padding: '9px',
            border: '1px solid #ddd',
            borderRadius: '8px'
          }}
        />

        <input
          type="date"
          value={endDate}
          min={startDate || undefined}
          onChange={(event) => setEndDate(event.target.value)}
          aria-label="End date"
          style={{
            padding: '9px',
            border: '1px solid #ddd',
            borderRadius: '8px'
          }}
        />

        <button
          type="button"
          onClick={resetFilters}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '6px',
            padding: '10px 12px',
            border: '1px solid #ddd',
            borderRadius: '8px',
            cursor: 'pointer'
          }}
        >
          <RefreshCw size={15} />
          Reset
        </button>
      </div>

      <div style={{ marginBottom: '12px', color: '#64748b' }}>
        <Filter size={14} style={{ display: 'inline', marginRight: '5px' }} />
        Showing {filteredMovements.length} of {safeMovements.length} movements
      </div>

      {filteredMovements.length === 0 ? (
        <div className="inventory-state">
          <RefreshCw size={25} />
          <strong>No stock movements found</strong>
          <span>Try changing your search or filters.</span>
        </div>
      ) : (
        <div className="inventory-table-wrapper">
          <table className="inventory-table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Product</th>
                <th>Type</th>
                <th>Quantity</th>
                <th>Previous Stock</th>
                <th>New Stock</th>
                <th>Note</th>
              </tr>
            </thead>

            <tbody>
              {filteredMovements.map((movement) => {
                const isIn = isStockIn(movement);

                return (
                  <tr key={movement.id}>
                    <td>{formatDate(movement.createdAt)}</td>

                    <td>
                      <strong>{movement.productName || '—'}</strong>
                      <small>{movement.productSku || '—'}</small>
                    </td>

                    <td>
                      <span
                        className={`inventory-movement-badge ${
                          isIn ? 'movement-in' : 'movement-out'
                        }`}
                      >
                        {isIn ? (
                          <ArrowDownToLine size={14} />
                        ) : (
                          <ArrowUpFromLine size={14} />
                        )}

                        {movement.movementType || '—'}
                      </span>
                    </td>

                    <td>{movement.quantity ?? '—'}</td>
                    <td>{movement.previousStock ?? '—'}</td>
                    <td>{movement.newStock ?? '—'}</td>

                    <td className="inventory-note-cell">
                      {movement.note || '—'}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export default StockMovementTable;
