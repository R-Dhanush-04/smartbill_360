
import api from "../api/axios";

const invoiceService = {
  getAll: async () => {
    const response = await api.get("/api/invoices");
    return response.data;
  },

  getMine: async () => {
    const response = await api.get("/api/invoices/mine");
    return response.data;
  },

  getById: async (id) => {
    const response = await api.get(`/api/invoices/${id}`);
    return response.data;
  }
};

export default invoiceService;
