
import api from "../api/axios";

const profitLossService = {
  getReport: async (startDate, endDate, branchId) => {
    const params = { startDate, endDate };

    if (branchId) {
      params.branchId = branchId;
    }

    const response = await api.get("/api/reports/profit-loss", {
      params,
    });

    return response.data;
  },
};

export default profitLossService;
