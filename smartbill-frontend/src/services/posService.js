
import api from '../api/axios';

export const getBranches = async () => {
  const response = await api.get('/api/branches');
  return response.data;
};

export const searchPosProducts = async (branchId, search = '') => {
  if (!branchId) {
    throw new Error('Please select a branch');
  }

  const searchValue = typeof search === 'string' ? search.trim() : '';

  const response = await api.get(
    `/api/branches/${encodeURIComponent(branchId)}/inventory/pos/products`,
    {
      params: searchValue ? { search: searchValue } : {},
    }
  );

  return response.data;
};

export const createInvoice = async (invoiceData) => {
  const response = await api.post('/api/invoices', invoiceData);
  return response.data;
};

export const createPayment = async (paymentData) => {
  const response = await api.post('/api/payments', paymentData);
  return response.data;
};

export const getPaymentSummary = async (invoiceId) => {
  if (!invoiceId) {
    throw new Error('Invoice ID is required');
  }

  const response = await api.get(
    `/api/payments/invoice/${encodeURIComponent(invoiceId)}/summary`
  );

  return response.data;
};

