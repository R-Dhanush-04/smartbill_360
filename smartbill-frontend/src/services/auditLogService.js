import api from "../api/axios";

const auditLogService = {
  getAll: async (page = 0, size = 20) => {
    const response = await api.get("/api/audit-logs", {
      params: { page, size },
    });

    return response.data;
  },
};

export default auditLogService;
