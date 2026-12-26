
import api from "../api/axios";

const branchService = {
  getAll: async () => {
    const response = await api.get("/api/branches");
    return response.data;
  },

  getById: async (id) => {
    const response = await api.get(`/api/branches/${id}`);
    return response.data;
  },

  create: async (branch) => {
    const response = await api.post("/api/branches", branch);
    return response.data;
  },

  update: async (id, branch) => {
    const response = await api.put(`/api/branches/${id}`, branch);
    return response.data;
  },

  deactivate: async (id) => {
    await api.delete(`/api/branches/${id}`);
  }
};

export default branchService;
