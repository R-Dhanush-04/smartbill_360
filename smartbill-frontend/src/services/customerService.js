
import api from "../api/axios";

const customerService = {
  getAll: async () => {
    const response = await api.get("/api/customers");
    return response.data;
  },

  getById: async (id) => {
    const response = await api.get(`/api/customers/${id}`);
    return response.data;
  },

  create: async (customer) => {
    const response = await api.post("/api/customers", customer);
    return response.data;
  },

  update: async (id, customer) => {
    const response = await api.put(`/api/customers/${id}`, customer);
    return response.data;
  },

  deactivate: async (id) => {
    await api.delete(`/api/customers/${id}`);
  }
};

export default customerService;
