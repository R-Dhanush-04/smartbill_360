
import api from "../api/axios";

const employeeService = {
  getAll: async () => {
    const response = await api.get("/api/employees");
    return response.data;
  },

  getById: async (id) => {
    const response = await api.get(`/api/employees/${id}`);
    return response.data;
  },

  create: async (employee) => {
    const response = await api.post("/api/employees", employee);
    return response.data;
  },

  update: async (id, employee) => {
    const response = await api.put(`/api/employees/${id}`, employee);
    return response.data;
  },

  deactivate: async (id) => {
    await api.delete(`/api/employees/${id}`);
  }
};

export default employeeService;
