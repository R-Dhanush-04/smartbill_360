
import api from "../api/axios";

const PURCHASE_URL = "/api/purchases";
const RECEIPT_URL = "/api/goods-receipts";

const purchaseService = {
  // Purchase list
  getAll: async () => {
    const response = await api.get(PURCHASE_URL);
    return response.data;
  },

  // Filter and search purchases
  filter: async (params = {}) => {
    const response = await api.get(`${PURCHASE_URL}/filter`, {
      params,
    });
    return response.data;
  },

  // Single purchase details
  getById: async (purchaseId) => {
    const response = await api.get(`${PURCHASE_URL}/${purchaseId}`);
    return response.data;
  },

  // Create purchase
  create: async (purchaseData) => {
    const response = await api.post(PURCHASE_URL, purchaseData);
    return response.data;
  },

  // Receive purchase
  receive: async (purchaseId) => {
    const response = await api.post(
      `${PURCHASE_URL}/${purchaseId}/receive`
    );
    return response.data;
  },

  // Cancel purchase
  cancel: async (purchaseId) => {
    const response = await api.post(
      `${PURCHASE_URL}/${purchaseId}/cancel`
    );
    return response.data;
  },

  // Add purchase payment
  addPayment: async (purchaseId, paymentData) => {
    const response = await api.post(
      `${PURCHASE_URL}/${purchaseId}/payments`,
      paymentData
    );
    return response.data;
  },

  // Purchase payment history
  getPayments: async (purchaseId) => {
    const response = await api.get(
      `${PURCHASE_URL}/${purchaseId}/payments`
    );
    return response.data;
  },

  // Supplier outstanding
  getSupplierOutstanding: async () => {
    const response = await api.get(
      `${PURCHASE_URL}/supplier-outstanding`
    );
    return response.data;
  },

  // Create purchase return
  createReturn: async (returnData) => {
    const response = await api.post(
      `${PURCHASE_URL}/returns`,
      returnData
    );
    return response.data;
  },

  // All purchase returns
  getReturns: async () => {
    const response = await api.get(`${PURCHASE_URL}/returns`);
    return response.data;
  },

  // Purchase-specific returns
  getPurchaseReturns: async (purchaseId) => {
    const response = await api.get(
      `${PURCHASE_URL}/${purchaseId}/returns`
    );
    return response.data;
  },

  // Create Goods Receipt
  createGoodsReceipt: async (receiptData) => {
    const response = await api.post(RECEIPT_URL, receiptData);
    return response.data;
  },

  // All Goods Receipts
  getGoodsReceipts: async () => {
    const response = await api.get(RECEIPT_URL);
    return response.data;
  },

  // Goods Receipts for a purchase
  getPurchaseGoodsReceipts: async (purchaseId) => {
    const response = await api.get(
      `${RECEIPT_URL}/purchase/${purchaseId}`
    );
    return response.data;
  },

  // Single Goods Receipt
  getGoodsReceiptById: async (receiptId) => {
    const response = await api.get(
      `${RECEIPT_URL}/${receiptId}`
    );
    return response.data;
  },
};

export default purchaseService;
