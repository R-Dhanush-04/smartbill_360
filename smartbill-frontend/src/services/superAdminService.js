
import api from "../api/axios";

const superAdminService = {
  getDashboard: async () => {
    const response = await api.get("/api/platform/dashboard");
    return response.data;
  },

  getPlatformSettings: async () => {
    const response = await api.get("/api/platform/settings");
    return response.data;
  },

  updatePlatformSettings: async (settings) => {
    const response = await api.put(
      "/api/platform/settings",
      settings
    );
    return response.data;
  },
};

export default superAdminService;
