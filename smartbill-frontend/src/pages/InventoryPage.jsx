import { useCallback, useEffect, useMemo, useState } from 'react';

import {
  Boxes,
  AlertTriangle,
  RefreshCw,
  SlidersHorizontal,
  History,
  Package,
  ArrowLeftRight,
  Plus,
  Check,
  X,
  Truck,
  Eye,
  Ban
} from 'lucide-react';

import {
  getInventoryBranches,
  getBranchInventory,
  getLowStockItems,
  getBranchStockMovements,
  adjustStock,
  updateMinimumStock,
  getStockTransfers,
  getStockTransferById,
  createStockTransfer,
  approveStockTransfer,
  rejectStockTransfer,
  dispatchStockTransfer,
  receiveStockTransfer,
  cancelStockTransfer
} from '../services/inventoryService';

import StockAdjustmentModal from '../components/inventory/StockAdjustmentModal';
import MinimumStockModal from '../components/inventory/MinimumStockModal';
import StockMovementTable from '../components/inventory/StockMovementTable';

function getErrorMessage(error) {
  return error?.response?.data?.message ||
    error?.response?.data?.detail ||
    error?.message ||
    'Something went wrong. Please try again.';
}

const buttonStyle = {
  padding: '9px 13px',
  border: '1px solid #dce2eb',
  borderRadius: '8px',
  background: '#ffffff',
  cursor: 'pointer',
  display: 'inline-flex',
  alignItems: 'center',
  gap: '7px',
  fontSize: '13px',
  fontWeight: 600
};

const primaryButtonStyle = {
  ...buttonStyle,
  background: '#4f46e5',
  color: '#ffffff',
  border: '1px solid #4f46e5'
};

const inputStyle = {
  width: '100%',
  padding: '10px 12px',
  border: '1px solid #dce2eb',
  borderRadius: '8px',
  fontSize: '14px',
  boxSizing: 'border-box'
};

const modalOverlayStyle = {
  position: 'fixed',
  inset: 0,
  background: 'rgba(15, 23, 42, 0.55)',
  zIndex: 2000,
  display: 'flex',
  alignItems: 'center',
  justifyContent: 'center',
  padding: '16px'
};

const modalStyle = {
  background: '#ffffff',
  borderRadius: '14px',
  padding: '24px',
  width: '100%',
  maxWidth: '720px',
  maxHeight: '90vh',
  overflowY: 'auto',
  boxShadow: '0 20px 60px rgba(0,0,0,0.18)'
};

function formatDate(value) {
  if (!value) return '—';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return '—';

  return date.toLocaleString('en-IN');
}

function getStatusClass(status) {
  const classes = {
    REQUESTED: 'inventory-status-low',
    APPROVED: 'inventory-status-normal',
    DISPATCHED: 'inventory-status-normal',
    RECEIVED: 'inventory-status-normal',
    REJECTED: 'inventory-status-low',
    CANCELLED: 'inventory-status-low'
  };

  return classes[status] || 'inventory-status-normal';
}

/* ========================================
   STOCK TRANSFER FORM
======================================== */

function StockTransferForm({
  branches,
  selectedBranchId,
  inventory,
  onClose,
  onSubmit,
  loading
}) {
  const [destinationBranchId, setDestinationBranchId] = useState('');
  const [note, setNote] = useState('');

  const [items, setItems] = useState([
    { productId: '', quantity: '1' }
  ]);

  const availableBranches = branches.filter(
    (branch) => String(branch.id) !== String(selectedBranchId)
  );

  const updateItem = (index, field, value) => {
    setItems((previous) =>
      previous.map((item, itemIndex) =>
        itemIndex === index
          ? { ...item, [field]: value }
          : item
      )
    );
  };

  const addItem = () => {
    setItems((previous) => [
      ...previous,
      { productId: '', quantity: '1' }
    ]);
  };

  const removeItem = (index) => {
    setItems((previous) =>
      previous.filter((_, itemIndex) => itemIndex !== index)
    );
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (!selectedBranchId) {
      alert('Please select a source branch.');
      return;
    }

    if (!destinationBranchId) {
      alert('Please select a destination branch.');
      return;
    }

    if (String(selectedBranchId) === String(destinationBranchId)) {
      alert('Source and destination branches cannot be the same.');
      return;
    }

    if (items.length === 0) {
      alert('Add at least one product.');
      return;
    }

    const transferItems = items.map((item) => ({
      productId: Number(item.productId),
      quantity: Number(item.quantity)
    }));

    if (transferItems.some(
      (item) =>
        !item.productId ||
        !Number.isInteger(item.quantity) ||
        item.quantity <= 0
    )) {
      alert('Select a product and enter a valid quantity for every row.');
      return;
    }

    const uniqueProductIds = new Set(
      transferItems.map((item) => item.productId)
    );

    if (uniqueProductIds.size !== transferItems.length) {
      alert('A product can only be added once to a transfer.');
      return;
    }

    for (const transferItem of transferItems) {
      const stockItem = inventory.find(
        (item) => Number(item.productId) === transferItem.productId
      );

      if (!stockItem) {
        alert('Selected product is not available in this source branch.');
        return;
      }

      if (transferItem.quantity > Number(stockItem.quantity || 0)) {
        alert(
          `Insufficient stock for ${stockItem.productName}. Available: ${stockItem.quantity}`
        );
        return;
      }
    }

    await onSubmit({
      sourceBranchId: Number(selectedBranchId),
      destinationBranchId: Number(destinationBranchId),
      note: note.trim() || null,
      items: transferItems
    });
  };

  return (
    <div style={modalOverlayStyle}>
      <div style={modalStyle}>
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: '20px'
        }}>
          <div>
            <h2 style={{ margin: 0 }}>Create Stock Transfer</h2>
            <p style={{ color: '#64748b', margin: '6px 0 0', fontSize: '13px' }}>
              Request stock movement between branches.
            </p>
          </div>

          <button type="button" style={buttonStyle} onClick={onClose}>
            <X size={17} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
            gap: '14px',
            marginBottom: '18px'
          }}>
            <div>
              <label style={{ display: 'block', marginBottom: '7px', fontWeight: 600 }}>
                Source Branch
              </label>

              <select
                style={inputStyle}
                value={selectedBranchId}
                disabled
              >
                {branches
                  .filter((branch) => String(branch.id) === String(selectedBranchId))
                  .map((branch) => (
                    <option key={branch.id} value={branch.id}>
                      {branch.name}
                    </option>
                  ))}
              </select>
            </div>

            <div>
              <label style={{ display: 'block', marginBottom: '7px', fontWeight: 600 }}>
                Destination Branch *
              </label>

              <select
                style={inputStyle}
                value={destinationBranchId}
                onChange={(event) => setDestinationBranchId(event.target.value)}
                required
              >
                <option value="">Select destination</option>
                {availableBranches.map((branch) => (
                  <option key={branch.id} value={branch.id}>
                    {branch.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: '12px'
          }}>
            <h3 style={{ margin: 0, fontSize: '16px' }}>Products</h3>

            <button
              type="button"
              style={buttonStyle}
              onClick={addItem}
              disabled={inventory.length === 0}
            >
              <Plus size={15} />
              Add Product
            </button>
          </div>

          {items.map((item, index) => (
            <div
              key={index}
              style={{
                display: 'grid',
                gridTemplateColumns: 'minmax(0, 1fr) 110px 40px',
                gap: '10px',
                marginBottom: '10px',
                alignItems: 'center'
              }}
            >
              <select
                style={inputStyle}
                value={item.productId}
                onChange={(event) =>
                  updateItem(index, 'productId', event.target.value)
                }
                required
              >
                <option value="">Select product</option>

                {inventory.map((product) => (
                  <option
                    key={product.productId}
                    value={product.productId}
                  >
                    {product.productName} — {product.sku || 'No SKU'} (Stock: {product.quantity ?? 0})
                  </option>
                ))}
              </select>

              <input
                type="number"
                min="1"
                step="1"
                style={inputStyle}
                value={item.quantity}
                onChange={(event) =>
                  updateItem(index, 'quantity', event.target.value)
                }
                placeholder="Quantity"
                required
              />

              <button
                type="button"
                style={{ ...buttonStyle, padding: '9px' }}
                onClick={() => removeItem(index)}
                disabled={items.length === 1}
                aria-label="Remove product"
              >
                <X size={16} />
              </button>
            </div>
          ))}

          {inventory.length === 0 && (
            <p style={{ color: '#dc2626', fontSize: '13px' }}>
              No inventory products are available in the selected source branch.
            </p>
          )}

          <div style={{ marginTop: '18px' }}>
            <label style={{ display: 'block', marginBottom: '7px', fontWeight: 600 }}>
              Note (Optional)
            </label>

            <textarea
              style={{ ...inputStyle, minHeight: '75px', resize: 'vertical' }}
              maxLength={500}
              value={note}
              onChange={(event) => setNote(event.target.value)}
              placeholder="Enter transfer note..."
            />
          </div>

          <div style={{
            display: 'flex',
            justifyContent: 'flex-end',
            gap: '10px',
            marginTop: '22px'
          }}>
            <button type="button" style={buttonStyle} onClick={onClose}>
              Cancel
            </button>

            <button
              type="submit"
              style={primaryButtonStyle}
              disabled={loading || inventory.length === 0}
            >
              {loading ? 'Creating...' : 'Create Request'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

/* ========================================
   TRANSFER DETAILS
======================================== */

function StockTransferDetails({ transfer, onClose }) {
  if (!transfer) return null;

  return (
    <div style={modalOverlayStyle}>
      <div style={modalStyle}>
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: '18px'
        }}>
          <div>
            <h2 style={{ margin: 0 }}>Transfer Details</h2>
            <p style={{ color: '#64748b', margin: '5px 0 0' }}>
              {transfer.transferNumber}
            </p>
          </div>

          <button type="button" style={buttonStyle} onClick={onClose}>
            <X size={17} />
          </button>
        </div>

        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
          gap: '14px',
          marginBottom: '20px'
        }}>
          <div>
            <small>Source Branch</small>
            <strong style={{ display: 'block', marginTop: '5px' }}>
              {transfer.sourceBranchName || '—'}
            </strong>
          </div>

          <div>
            <small>Destination Branch</small>
            <strong style={{ display: 'block', marginTop: '5px' }}>
              {transfer.destinationBranchName || '—'}
            </strong>
          </div>

          <div>
            <small>Status</small>
            <strong style={{ display: 'block', marginTop: '5px' }}>
              {transfer.status || '—'}
            </strong>
          </div>

          <div>
            <small>Requested At</small>
            <strong style={{ display: 'block', marginTop: '5px' }}>
              {formatDate(transfer.requestedAt)}
            </strong>
          </div>
        </div>

        <h3 style={{ fontSize: '16px' }}>Transfer Products</h3>

        <div style={{ overflowX: 'auto' }}>
          <table className="inventory-table">
            <thead>
              <tr>
                <th>Product</th>
                <th>SKU</th>
                <th>Requested</th>
                <th>Dispatched</th>
                <th>Received</th>
              </tr>
            </thead>

            <tbody>
              {(transfer.items || []).map((item) => (
                <tr key={item.id || item.productId}>
                  <td>{item.productName || '—'}</td>
                  <td>{item.sku || '—'}</td>
                  <td>{item.requestedQuantity ?? 0}</td>
                  <td>{item.dispatchedQuantity ?? 0}</td>
                  <td>{item.receivedQuantity ?? 0}</td>
                </tr>
              ))}

              {(!transfer.items || transfer.items.length === 0) && (
                <tr>
                  <td colSpan="5">No transfer items found.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {transfer.note && (
          <p style={{ marginTop: '15px' }}>
            <strong>Note:</strong> {transfer.note}
          </p>
        )}

        {transfer.rejectionReason && (
          <p style={{ marginTop: '10px', color: '#dc2626' }}>
            <strong>Rejection Reason:</strong> {transfer.rejectionReason}
          </p>
        )}

        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
          gap: '12px',
          marginTop: '20px',
          fontSize: '13px'
        }}>
          <span>Approved: {formatDate(transfer.approvedAt)}</span>
          <span>Dispatched: {formatDate(transfer.dispatchedAt)}</span>
          <span>Received: {formatDate(transfer.receivedAt)}</span>
          <span>Cancelled: {formatDate(transfer.cancelledAt)}</span>
        </div>

        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '22px' }}>
          <button type="button" style={buttonStyle} onClick={onClose}>
            Close
          </button>
        </div>
      </div>
    </div>
  );
}

/* ========================================
   MAIN INVENTORY PAGE
======================================== */

function InventoryPage() {
  const [branches, setBranches] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState('');

  const [inventory, setInventory] = useState([]);
  const [lowStockItems, setLowStockItems] = useState([]);
  const [movements, setMovements] = useState([]);

  const [transfers, setTransfers] = useState([]);
  const [activeTab, setActiveTab] = useState('inventory');

  const [loadingBranches, setLoadingBranches] = useState(true);
  const [loadingData, setLoadingData] = useState(false);
  const [loadingTransfers, setLoadingTransfers] = useState(false);
  const [saving, setSaving] = useState(false);

  const [pageError, setPageError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [search, setSearch] = useState('');

  const [showAdjustment, setShowAdjustment] = useState(false);
  const [minimumStockItem, setMinimumStockItem] = useState(null);
  const [showTransferForm, setShowTransferForm] = useState(false);
  const [selectedTransfer, setSelectedTransfer] = useState(null);

  /* LOAD BRANCHES */

  useEffect(() => {
    let active = true;

    const loadBranches = async () => {
      setLoadingBranches(true);
      setPageError('');

      try {
        const response = await getInventoryBranches();
        const safeBranches = Array.isArray(response) ? response : [];

        const activeBranches = safeBranches.filter(
          (branch) => branch.active !== false
        );

        if (!active) return;

        setBranches(activeBranches);

        if (activeBranches.length === 1) {
          setSelectedBranchId(String(activeBranches[0].id));
        }
      } catch (error) {
        if (active) setPageError(getErrorMessage(error));
      } finally {
        if (active) setLoadingBranches(false);
      }
    };

    loadBranches();

    return () => {
      active = false;
    };
  }, []);

  /* LOAD INVENTORY DATA */

  const loadInventoryData = useCallback(async () => {
    if (!selectedBranchId) {
      setInventory([]);
      setLowStockItems([]);
      setMovements([]);
      return;
    }

    setLoadingData(true);
    setPageError('');

    try {
      const [
        inventoryResult,
        lowStockResult,
        movementResult
      ] = await Promise.all([
        getBranchInventory(selectedBranchId),
        getLowStockItems(selectedBranchId),
        getBranchStockMovements(selectedBranchId)
      ]);

      setInventory(Array.isArray(inventoryResult) ? inventoryResult : []);
      setLowStockItems(Array.isArray(lowStockResult) ? lowStockResult : []);
      setMovements(Array.isArray(movementResult) ? movementResult : []);
  } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
}finally {
      setLoadingData(false);
    }
  }, [selectedBranchId]);

  useEffect(() => {
  let active = true;

  const fetchInventoryData = async () => {
    if (!selectedBranchId) {
      setInventory([]);
      setLowStockItems([]);
      setMovements([]);
      setLoadingData(false);
      return;
    }

    setLoadingData(true);
    setPageError('');

    try {
      const [
        inventoryResult,
        lowStockResult,
        movementResult
      ] = await Promise.all([
        getBranchInventory(selectedBranchId),
        getLowStockItems(selectedBranchId),
        getBranchStockMovements(selectedBranchId)
      ]);

      if (active) {
        setInventory(Array.isArray(inventoryResult) ? inventoryResult : []);
        setLowStockItems(Array.isArray(lowStockResult) ? lowStockResult : []);
        setMovements(Array.isArray(movementResult) ? movementResult : []);
      }
    } catch (error) {
      if (active) {
        setPageError(getErrorMessage(error));
      }
    } finally {
      if (active) {
        setLoadingData(false);
      }
    }
  };

  fetchInventoryData();

  return () => {
    active = false;
  };
}, [selectedBranchId]);

  /* LOAD STOCK TRANSFERS */

  const loadTransfers = useCallback(async () => {
    setLoadingTransfers(true);
    setPageError('');

    try {
      const response = await getStockTransfers(0, 100);

      const records = Array.isArray(response)
        ? response
        : Array.isArray(response?.content)
          ? response.content
          : [];

      setTransfers(records);
   } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
} finally {
      setLoadingTransfers(false);
    }
  }, []);

  useEffect(() => {
  if (activeTab !== 'transfers') return;

  let active = true;

  const fetchTransfers = async () => {
    setLoadingTransfers(true);
    setPageError('');

    try {
      const response = await getStockTransfers(0, 100);

      const records = Array.isArray(response)
        ? response
        : Array.isArray(response?.content)
          ? response.content
          : [];

      if (active) {
        setTransfers(records);
      }
    } catch (error) {
      if (active) {
        setPageError(getErrorMessage(error));
      }
    } finally {
      if (active) {
        setLoadingTransfers(false);
      }
    }
  };

  fetchTransfers();

  return () => {
    active = false;
  };
}, [activeTab]);

  /* SEARCH */

  const filteredInventory = useMemo(() => {
    const value = search.trim().toLowerCase();

    if (!value) return inventory;

    return inventory.filter((item) =>
      [item.productName, item.sku].some((field) =>
        String(field || '').toLowerCase().includes(value)
      )
    );
  }, [inventory, search]);

  const totalProducts = inventory.length;

  const totalStock = inventory.reduce(
    (total, item) => total + Number(item.quantity || 0),
    0
  );

  const lowStockCount = lowStockItems.length;

  const selectedBranch = branches.find(
    (branch) => String(branch.id) === String(selectedBranchId)
  );

  /* STOCK ADJUSTMENT */

  const handleAdjustment = async (adjustmentData) => {
    setSaving(true);
    setSuccessMessage('');

    try {
      await adjustStock({
        branchId: Number(selectedBranchId),
        ...adjustmentData
      });

      setShowAdjustment(false);
      setSuccessMessage('Stock adjustment saved successfully.');
      await loadInventoryData();

      } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
    } finally {
      setSaving(false);
    }
  };

  /* MINIMUM STOCK */

  const handleMinimumStockUpdate = async (minimumStock) => {
    if (!minimumStockItem) return;

    setSaving(true);
    setSuccessMessage('');

    try {
      await updateMinimumStock(
        selectedBranchId,
        minimumStockItem.productId,
        minimumStock
      );

      setMinimumStockItem(null);
      setSuccessMessage('Minimum stock level updated successfully.');
      await loadInventoryData();
    } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
}finally {
      setSaving(false);
    }
  };

  /* CREATE TRANSFER */

  const handleCreateTransfer = async (transferData) => {
    setSaving(true);
    setSuccessMessage('');

    try {
      await createStockTransfer(transferData);

      setShowTransferForm(false);
      setSuccessMessage('Stock transfer request created successfully.');

      await loadTransfers();
    } catch (error) {
      alert(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  /* TRANSFER ACTIONS */

  const runTransferAction = async (action, transfer, successText) => {
    if (!transfer?.id) return;

    setSaving(true);
    setPageError('');
    setSuccessMessage('');

    try {
      await action(transfer.id);

      setSuccessMessage(successText);
      await loadTransfers();

      if (selectedTransfer?.id === transfer.id) {
        const updated = await getStockTransferById(transfer.id);
        setSelectedTransfer(updated);
      }
    } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
} finally {
      setSaving(false);
    }
  };

  const handleReject = async (transfer) => {
    const reason = window.prompt('Enter rejection reason:');

    if (reason === null) return;

    if (!reason.trim()) {
      setPageError('Rejection reason is required.');
      return;
    }

    if (reason.trim().length > 500) {
      setPageError('Rejection reason cannot exceed 500 characters.');
      return;
    }

    setSaving(true);
    setPageError('');
    setSuccessMessage('');

    try {
      await rejectStockTransfer(transfer.id, reason.trim());

      setSuccessMessage('Stock transfer rejected successfully.');
      await loadTransfers();
   } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
}finally {
      setSaving(false);
    }
  };

  const handleCancel = async (transfer) => {
    const confirmed = window.confirm(
      `Cancel transfer ${transfer.transferNumber}?`
    );

    if (!confirmed) return;

    await runTransferAction(
      cancelStockTransfer,
      transfer,
      'Stock transfer cancelled successfully.'
    );
  };

  const handleViewTransfer = async (transferId) => {
    try {
      setPageError('');
      const response = await getStockTransferById(transferId);
      setSelectedTransfer(response);
   } catch (error) {
  throw new Error(getErrorMessage(error), { cause: error });
}
  };

  return (
    <div className="inventory-page">

      {/* HEADER */}

      <div className="inventory-page-header">
        <div>
          <span className="inventory-eyebrow">STOCK MANAGEMENT</span>
          <h1>Inventory</h1>
          <p>
            Monitor branch stock, manage stock levels and track movements.
          </p>
        </div>

        <div className="inventory-header-actions">
          <button
            type="button"
            className="inventory-secondary-button"
            onClick={() => {
              loadInventoryData();
              if (activeTab === 'transfers') loadTransfers();
            }}
            disabled={!selectedBranchId || loadingData || loadingTransfers}
          >
            <RefreshCw
              size={17}
              className={
                loadingData || loadingTransfers
                  ? 'inventory-spinning'
                  : ''
              }
            />
            Refresh
          </button>

          <button
            type="button"
            className="inventory-primary-button"
            onClick={() => setShowAdjustment(true)}
            disabled={!selectedBranchId || inventory.length === 0 || loadingData}
          >
            <SlidersHorizontal size={17} />
            Adjust Stock
          </button>
        </div>
      </div>

      {/* BRANCH SELECTOR */}

      <div className="inventory-toolbar">
        <div className="inventory-branch-select">
          <label htmlFor="inventory-branch">Select Source Branch</label>

          <select
            id="inventory-branch"
            value={selectedBranchId}
            onChange={(event) => {
              setSelectedBranchId(event.target.value);
              setSuccessMessage('');
              setSearch('');
            }}
            disabled={loadingBranches}
          >
            <option value="">
              {loadingBranches ? 'Loading branches...' : 'Choose a branch'}
            </option>

            {branches.map((branch) => (
              <option key={branch.id} value={branch.id}>
                {branch.name}
                {branch.branchCode ? ` (${branch.branchCode})` : ''}
              </option>
            ))}
          </select>
        </div>

        {selectedBranch && (
          <div className="inventory-selected-branch">
            <Package size={16} />
            {selectedBranch.name}
          </div>
        )}
      </div>

      {/* ALERTS */}

      {pageError && (
        <div className="inventory-alert inventory-alert-error">
          <AlertTriangle size={18} />
          <span>{pageError}</span>
          <button type="button" onClick={() => setPageError('')}>
            Dismiss
          </button>
        </div>
      )}

      {successMessage && (
        <div className="inventory-alert inventory-alert-success">
          {successMessage}
          <button
            type="button"
            onClick={() => setSuccessMessage('')}
          >
            Dismiss
          </button>
        </div>
      )}

      {!loadingBranches && branches.length === 0 && !pageError && (
        <div className="inventory-empty-branch">
          <Boxes size={32} />
          <h3>No active branches found</h3>
          <p>Create or activate a branch before managing its inventory.</p>
        </div>
      )}

      {selectedBranchId && (
        <>
          {/* STATISTICS */}

          <div className="inventory-stats-grid">
            <div className="inventory-stat-card">
              <div className="inventory-stat-icon inventory-stat-indigo">
                <Package size={21} />
              </div>
              <div>
                <span>Products in branch</span>
                <strong>{loadingData ? '—' : totalProducts}</strong>
              </div>
            </div>

            <div className="inventory-stat-card">
              <div className="inventory-stat-icon inventory-stat-mint">
                <Boxes size={21} />
              </div>
              <div>
                <span>Total stock units</span>
                <strong>
                  {loadingData ? '—' : totalStock.toLocaleString('en-IN')}
                </strong>
              </div>
            </div>

            <div className="inventory-stat-card">
              <div className="inventory-stat-icon inventory-stat-rose">
                <AlertTriangle size={21} />
              </div>
              <div>
                <span>Low-stock products</span>
                <strong>{loadingData ? '—' : lowStockCount}</strong>
              </div>
            </div>

            <div className="inventory-stat-card">
              <div className="inventory-stat-icon inventory-stat-sky">
                <History size={21} />
              </div>
              <div>
                <span>Stock movements</span>
                <strong>{loadingData ? '—' : movements.length}</strong>
              </div>
            </div>
          </div>

          {/* CONTENT */}

          <div className="inventory-content-card">

            {/* TABS */}

            <div className="inventory-tabs">
              <button
                type="button"
                className={activeTab === 'inventory' ? 'active' : ''}
                onClick={() => setActiveTab('inventory')}
              >
                <Boxes size={17} />
                Branch Inventory
              </button>

              <button
                type="button"
                className={activeTab === 'low-stock' ? 'active' : ''}
                onClick={() => setActiveTab('low-stock')}
              >
                <AlertTriangle size={17} />
                Low Stock
                {lowStockCount > 0 && <span>{lowStockCount}</span>}
              </button>

              <button
                type="button"
                className={activeTab === 'movements' ? 'active' : ''}
                onClick={() => setActiveTab('movements')}
              >
                <History size={17} />
                Stock Movements
              </button>

              <button
                type="button"
                className={activeTab === 'transfers' ? 'active' : ''}
                onClick={() => setActiveTab('transfers')}
              >
                <ArrowLeftRight size={17} />
                Stock Transfers
              </button>
            </div>

            {/* INVENTORY AND LOW STOCK */}

            {(activeTab === 'inventory' || activeTab === 'low-stock') && (
              <>
                <div className="inventory-table-toolbar">
                  <div>
                    <h2>
                      {activeTab === 'inventory'
                        ? 'Branch Stock'
                        : 'Low Stock Alerts'}
                    </h2>

                    <p>
                      {activeTab === 'inventory'
                        ? 'Current product quantities and minimum stock levels.'
                        : 'Products whose quantity has reached their configured minimum level.'}
                    </p>
                  </div>

                  <input
                    type="search"
                    value={search}
                    onChange={(event) => setSearch(event.target.value)}
                    placeholder="Search product or SKU..."
                    aria-label="Search inventory"
                  />
                </div>

                <div className="inventory-table-wrapper">
                  {loadingData ? (
                    <div className="inventory-state">
                      Loading inventory...
                    </div>
                  ) : (
                    (() => {
                      const source =
                        activeTab === 'low-stock'
                          ? lowStockItems
                          : filteredInventory;

                      const value = search.trim().toLowerCase();

                      const rows =
                        activeTab === 'low-stock' && value
                          ? source.filter((item) =>
                              [item.productName, item.sku].some((field) =>
                                String(field || '').toLowerCase().includes(value)
                              )
                            )
                          : source;

                      if (rows.length === 0) {
                        return (
                          <div className="inventory-state">
                            <Boxes size={26} />

                            <strong>
                              {activeTab === 'low-stock'
                                ? 'No low-stock products'
                                : 'No inventory records found'}
                            </strong>

                            <span>
                              {activeTab === 'low-stock'
                                ? 'No products currently match the low-stock alert condition.'
                                : 'No products match your search in this branch.'}
                            </span>
                          </div>
                        );
                      }

                      return (
                        <table className="inventory-table">
                          <thead>
                            <tr>
                              <th>Product</th>
                              <th>SKU</th>
                              <th>Available Quantity</th>
                              <th>Minimum Stock</th>
                              <th>Status</th>
                              <th>Action</th>
                            </tr>
                          </thead>

                          <tbody>
                            {rows.map((item) => (
                              <tr key={item.id || item.productId}>
                                <td>
                                  <strong>{item.productName || '—'}</strong>
                                </td>

                                <td>{item.sku || '—'}</td>

                                <td>
                                  <strong>{item.quantity ?? 0}</strong>
                                </td>

                                <td>{item.minimumStock ?? 0}</td>

                                <td>
                                  <span className={`inventory-status-badge ${
                                    item.lowStock
                                      ? 'inventory-status-low'
                                      : 'inventory-status-normal'
                                  }`}>
                                    {item.lowStock ? 'Low Stock' : 'In Stock'}
                                  </span>
                                </td>

                                <td>
                                  <button
                                    type="button"
                                    className="inventory-text-button"
                                    onClick={() => setMinimumStockItem(item)}
                                  >
                                    Edit Minimum
                                  </button>
                                </td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      );
                    })()
                  )}
                </div>
              </>
            )}

            {/* STOCK MOVEMENTS */}

            {activeTab === 'movements' && (
              <>
                <div className="inventory-table-toolbar">
                  <div>
                    <h2>Stock Movement History</h2>
                    <p>Branch-wise stock IN and OUT records.</p>
                  </div>
                </div>

                <StockMovementTable
                  movements={movements}
                  loading={loadingData}
                />
              </>
            )}

            {/* STOCK TRANSFERS */}

            {activeTab === 'transfers' && (
              <>
                <div className="inventory-table-toolbar">
                  <div>
                    <h2>Stock Transfer Management</h2>
                    <p>
                      Transfer products between branches and track each stage.
                    </p>
                  </div>

                  <button
                    type="button"
                    className="inventory-primary-button"
                    onClick={() => setShowTransferForm(true)}
                    disabled={
                      loadingData ||
                      branches.length < 2 ||
                      inventory.length === 0
                    }
                  >
                    <Plus size={17} />
                    New Transfer
                  </button>
                </div>

                {branches.length < 2 && (
                  <div className="inventory-state">
                    <GitBranchIcon />
                    <strong>At least two active branches are required.</strong>
                    <span>Create another branch to transfer stock.</span>
                  </div>
                )}

                {loadingTransfers ? (
                  <div className="inventory-state">
                    Loading stock transfers...
                  </div>
                ) : transfers.length === 0 ? (
                  <div className="inventory-state">
                    <ArrowLeftRight size={28} />
                    <strong>No stock transfers found</strong>
                    <span>Create a transfer request to get started.</span>
                  </div>
                ) : (
                  <div className="inventory-table-wrapper">
                    <table className="inventory-table">
                      <thead>
                        <tr>
                          <th>Transfer Number</th>
                          <th>Source Branch</th>
                          <th>Destination Branch</th>
                          <th>Requested Date</th>
                          <th>Status</th>
                          <th>Actions</th>
                        </tr>
                      </thead>

                      <tbody>
                        {transfers.map((transfer) => (
                          <tr key={transfer.id}>
                            <td>
                              <strong>{transfer.transferNumber || '—'}</strong>
                            </td>

                            <td>{transfer.sourceBranchName || '—'}</td>

                            <td>{transfer.destinationBranchName || '—'}</td>

                            <td>{formatDate(transfer.requestedAt)}</td>

                            <td>
                              <span className={`inventory-status-badge ${
                                getStatusClass(transfer.status)
                              }`}>
                                {transfer.status || 'UNKNOWN'}
                              </span>
                            </td>

                            <td>
                              <div style={{
                                display: 'flex',
                                gap: '6px',
                                flexWrap: 'wrap'
                              }}>
                                <button
                                  type="button"
                                  style={buttonStyle}
                                  title="View details"
                                  onClick={() => handleViewTransfer(transfer.id)}
                                >
                                  <Eye size={15} />
                                </button>

                                {transfer.status === 'REQUESTED' && (
                                  <>
                                    <button
                                      type="button"
                                      style={{
                                        ...buttonStyle,
                                        color: 'var(--sb-mint-text)'
                                      }}
                                      disabled={saving}
                                      onClick={() => runTransferAction(
                                        approveStockTransfer,
                                        transfer,
                                        'Stock transfer approved successfully.'
                                      )}
                                    >
                                      <Check size={15} />
                                      Approve
                                    </button>

                                    <button
                                      type="button"
                                      style={{
                                        ...buttonStyle,
                                        color: '#dc2626'
                                      }}
                                      disabled={saving}
                                      onClick={() => handleReject(transfer)}
                                    >
                                      <X size={15} />
                                      Reject
                                    </button>
                                  </>
                                )}

                                {transfer.status === 'APPROVED' && (
                                  <button
                                    type="button"
                                    style={primaryButtonStyle}
                                    disabled={saving}
                                    onClick={() => runTransferAction(
                                      dispatchStockTransfer,
                                      transfer,
                                      'Stock dispatched successfully.'
                                    )}
                                  >
                                    <Truck size={15} />
                                    Dispatch
                                  </button>
                                )}

                                {transfer.status === 'DISPATCHED' && (
                                  <button
                                    type="button"
                                    style={{
                                      ...buttonStyle,
                                      color: 'var(--sb-mint-text)'
                                    }}
                                    disabled={saving}
                                    onClick={() => runTransferAction(
                                      receiveStockTransfer,
                                      transfer,
                                      'Stock received successfully.'
                                    )}
                                  >
                                    <Check size={15} />
                                    Receive
                                  </button>
                                )}

                                {['REQUESTED', 'APPROVED'].includes(transfer.status) && (
                                  <button
                                    type="button"
                                    style={{
                                      ...buttonStyle,
                                      color: '#dc2626'
                                    }}
                                    disabled={saving}
                                    onClick={() => handleCancel(transfer)}
                                  >
                                    <Ban size={15} />
                                    Cancel
                                  </button>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </>
            )}
          </div>
        </>
      )}

      {/* EXISTING MODALS */}

      {showAdjustment && (
        <StockAdjustmentModal
          inventory={inventory}
          onClose={() => setShowAdjustment(false)}
          onSubmit={handleAdjustment}
          loading={saving}
        />
      )}

      {minimumStockItem && (
        <MinimumStockModal
          item={minimumStockItem}
          onClose={() => setMinimumStockItem(null)}
          onSubmit={handleMinimumStockUpdate}
          loading={saving}
        />
      )}

      {/* STOCK TRANSFER MODAL */}

      {showTransferForm && (
        <StockTransferForm
          branches={branches}
          selectedBranchId={selectedBranchId}
          inventory={inventory}
          onClose={() => setShowTransferForm(false)}
          onSubmit={handleCreateTransfer}
          loading={saving}
        />
      )}

      {/* TRANSFER DETAILS MODAL */}

      {selectedTransfer && (
        <StockTransferDetails
          transfer={selectedTransfer}
          onClose={() => setSelectedTransfer(null)}
        />
      )}
    </div>
  );
}

function GitBranchIcon() {
  return <ArrowLeftRight size={28} />;
}

export default InventoryPage;