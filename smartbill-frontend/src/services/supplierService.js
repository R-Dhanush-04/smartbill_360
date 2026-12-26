
import api from "../api/axios";

const BASE_URL = "/api/suppliers";

const supplierService = {
  getAll: async (search = "") => {
    const response = await api.get(BASE_URL, {
      params: search.trim() ? { search: search.trim() } : {},
    });
    return response.data;
  },

  getById: async (supplierId) => {
    const response = await api.get(`${BASE_URL}/${supplierId}`);
    return response.data;
  },

  create: async (supplierData) => {
    const response = await api.post(BASE_URL, supplierData);
    return response.data;
  },

  update: async (supplierId, supplierData) => {
    const response = await api.put(
      `${BASE_URL}/${supplierId}`,
      supplierData
    );
    return response.data;
  },

  deactivate: async (supplierId) => {
    await api.delete(`${BASE_URL}/${supplierId}`);
  },

  getLedger: async (supplierId) => {
    const response = await api.get(
      `${BASE_URL}/${supplierId}/ledger`
    );
    return response.data;
  },

  getOutstanding: async (supplierId) => {
    const response = await api.get(
      `${BASE_URL}/${supplierId}/outstanding`
    );
    return response.data;
  },
};

export default supplierService;
