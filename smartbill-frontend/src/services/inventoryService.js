import api from '../api/axios';

export const getInventoryBranches = async () => {
  const response = await api.get('/api/branches');
  return response.data;
};

export const getBranchInventory = async (branchId) => {
  if (!branchId) throw new Error('Please select a branch');

  const response = await api.get(
    `/api/branches/${encodeURIComponent(branchId)}/inventory`
  );

  return response.data;
};

export const getLowStockItems = async (branchId) => {
  if (!branchId) throw new Error('Please select a branch');

  const response = await api.get(
    `/api/branches/${encodeURIComponent(branchId)}/inventory/low-stock`
  );

  return response.data;
};

export const updateMinimumStock = async (branchId, productId, minimumStock) => {
  if (!branchId || !productId) {
    throw new Error('Branch and product are required');
  }

  const response = await api.patch(
    `/api/branches/${encodeURIComponent(branchId)}/inventory/${encodeURIComponent(productId)}/minimum-stock`,
    null,
    { params: { minimumStock } }
  );

  return response.data;
};

export const adjustStock = async (adjustmentData) => {
  const response = await api.post('/api/inventory/adjust', adjustmentData);
  return response.data;
};

export const getBranchStockMovements = async (branchId) => {
  if (!branchId) throw new Error('Please select a branch');

  const response = await api.get(
    `/api/stock-movements/branch/${encodeURIComponent(branchId)}`
  );

  return response.data;
};

/* ========================================
   STOCK TRANSFER APIs
======================================== */

const STOCK_TRANSFER_URL = '/api/stock-transfers';

export const getStockTransfers = async (page = 0, size = 100) => {
  const response = await api.get(STOCK_TRANSFER_URL, {
    params: { page, size, sort: 'requestedAt,desc' }
  });

  return response.data;
};

export const getStockTransferById = async (transferId) => {
  if (!transferId) throw new Error('Transfer ID is required');

  const response = await api.get(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}`
  );

  return response.data;
};

export const createStockTransfer = async (transferData) => {
  const response = await api.post(STOCK_TRANSFER_URL, transferData);
  return response.data;
};

export const approveStockTransfer = async (transferId) => {
  const response = await api.patch(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}/approve`
  );

  return response.data;
};

export const rejectStockTransfer = async (transferId, reason) => {
  const response = await api.patch(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}/reject`,
    { reason }
  );

  return response.data;
};

export const dispatchStockTransfer = async (transferId) => {
  const response = await api.patch(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}/dispatch`
  );

  return response.data;
};

export const receiveStockTransfer = async (transferId) => {
  const response = await api.patch(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}/receive`
  );

  return response.data;
};

export const cancelStockTransfer = async (transferId) => {
  const response = await api.patch(
    `${STOCK_TRANSFER_URL}/${encodeURIComponent(transferId)}/cancel`
  );

  return response.data;
};