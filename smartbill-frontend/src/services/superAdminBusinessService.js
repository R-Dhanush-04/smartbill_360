
import api from "../api/axios";

const BASE_URL = "/api/platform/businesses";

const superAdminBusinessService = {
  getAll: async (page = 0, size = 20) => {
    const response = await api.get(BASE_URL, {
      params: {
        page,
        size,
        sort: "createdAt,desc",
      },
    });

    return response.data;
  },

  search: async (keyword, page = 0, size = 20) => {
    const response = await api.get(`${BASE_URL}/search`, {
      params: {
        search: keyword,
        page,
        size,
        sort: "createdAt,desc",
      },
    });

    return response.data;
  },

  getById: async (businessId) => {
    const response = await api.get(`${BASE_URL}/${businessId}`);
    return response.data;
  },

  updateStatus: async (businessId, active) => {
    const response = await api.patch(
      `${BASE_URL}/${businessId}/status`,
      null,
      {
        params: { active },
      }
    );

    return response.data;
  },
};

export default superAdminBusinessService;
