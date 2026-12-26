
import api from '../api/axios';

const expenseService = {
  getAll: async (filters = {}) => {
    const params = {};

    if (filters.branchId) params.branchId = filters.branchId;
    if (filters.category) params.category = filters.category;
    if (filters.startDate) params.startDate = filters.startDate;
    if (filters.endDate) params.endDate = filters.endDate;

    const response = await api.get('/api/expenses', { params });
    return response.data;
  },

  getSummary: async (filters = {}) => {
    const params = {};

    if (filters.branchId) params.branchId = filters.branchId;
    if (filters.category) params.category = filters.category;
    if (filters.startDate) params.startDate = filters.startDate;
    if (filters.endDate) params.endDate = filters.endDate;

    const response = await api.get('/api/expenses/summary', { params });
    return response.data;
  },

  create: async (data) => {
    const response = await api.post('/api/expenses', data);
    return response.data;
  },

  update: async (id, data) => {
    const response = await api.put(`/api/expenses/${id}`, data);
    return response.data;
  },

  deactivate: async (id) => {
    await api.delete(`/api/expenses/${id}`);
  }
};

export default expenseService;
