
import api from "../api/axios";

const paymentService = {
  create: async (payment) => {
    const response = await api.post("/api/payments", payment);
    return response.data;
  },

  getHistory: async (invoiceId) => {
    const response = await api.get(
      `/api/payments/invoice/${invoiceId}`
    );
    return response.data;
  },

  getSummary: async (invoiceId) => {
    const response = await api.get(
      `/api/payments/invoice/${invoiceId}/summary`
    );
    return response.data;
  },

  createCashfreeCheckout: async (checkoutRequest) => {
    const response = await api.post(
      "/api/payments/cashfree/checkout",
      checkoutRequest
    );
    return response.data;
  },

  verifyCashfreePayment: async (orderId) => {
    const response = await api.post(
      `/api/payments/cashfree/verify/${encodeURIComponent(orderId)}`
    );
    return response.data;
  }
};

export default paymentService;
