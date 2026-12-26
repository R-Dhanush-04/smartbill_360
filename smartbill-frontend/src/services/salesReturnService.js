
import api from "../api/axios";

const salesReturnService = {
  create: async (data) => {
    const response = await api.post("/api/sales-returns", data);
    return response.data;
  },

  getAll: async () => {
    const response = await api.get("/api/sales-returns");
    return response.data;
  },

  getByInvoice: async (invoiceId) => {
    const response = await api.get(
      `/api/sales-returns/invoice/${invoiceId}`
    );
    return response.data;
  },

  getById: async (returnId) => {
    const response = await api.get(`/api/sales-returns/${returnId}`);
    return response.data;
  },

  initiateRefund: async (returnId) => {
    const response = await api.post(
      `/api/sales-returns/${returnId}/refund`
    );
    return response.data;
  },

  verifyRefund: async (returnId) => {
    const response = await api.post(
      `/api/sales-returns/${returnId}/refund/verify`
    );
    return response.data;
  },
};

export default salesReturnService;
