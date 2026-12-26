import api from "../api/axios";

const gstReportService = {
  getSummary: async (startDate, endDate, branchId) => {
    const response = await api.get("/api/reports/gst/summary", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
    });

    return response.data;
  },

  getGstr1: async (startDate, endDate, branchId) => {
    const response = await api.get("/api/reports/gst/gstr1", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
    });

    return response.data;
  },
};

export default gstReportService;