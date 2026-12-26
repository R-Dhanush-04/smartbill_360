
import api from "../api/axios";

const businessService = {
  getBusiness: async () => {
    const response = await api.get("/api/business");
    return response.data;
  },

  updateBusiness: async (businessData) => {
    const response = await api.put("/api/business", businessData);
    return response.data;
  },
};

export default businessService;
