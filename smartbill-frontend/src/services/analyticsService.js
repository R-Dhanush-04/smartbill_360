
import api from "../api/axios";

const analyticsService = {
  getDailySales: async ({ startDate, endDate, branchId }) => {
    const response = await api.get("/api/analytics/sales/daily", {
      params: {
        startDate,
        endDate,
        ...(branchId != null ? { branchId } : {}),
      },
    });

    return response.data;
  },

  getMonthlySales: async ({ year, branchId }) => {
    const response = await api.get("/api/analytics/sales/monthly", {
      params: {
        year,
        ...(branchId != null ? { branchId } : {}),
      },
    });

    return response.data;
  },

  getYearlySales: async ({ startYear, endYear, branchId }) => {
    const response = await api.get("/api/analytics/sales/yearly", {
      params: {
        startYear,
        endYear,
        ...(branchId != null ? { branchId } : {}),
      },
    });

    return response.data;
  },

  getBestSellingProducts: async ({
    startDate,
    endDate,
    limit = 10,
    branchId,
  }) => {
    const response = await api.get(
      "/api/analytics/sales/best-selling-products",
      {
        params: {
          startDate,
          endDate,
          limit,
          ...(branchId != null ? { branchId } : {}),
        },
      }
    );

    return response.data;
  },
};

export default analyticsService;
