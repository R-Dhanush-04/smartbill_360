
import api from "../api/axios";

const notificationService = {
  getAll: async () => {
    const response = await api.get("/api/notifications");
    return response.data;
  },

  getUnreadCount: async () => {
    const response = await api.get("/api/notifications/unread-count");
    return response.data;
  },

  markAsRead: async (notificationId) => {
    const response = await api.patch(
      `/api/notifications/${notificationId}/read`
    );
    return response.data;
  },

  markAllAsRead: async () => {
    const response = await api.patch("/api/notifications/read-all");
    return response.data;
  },

  delete: async (notificationId) => {
    const response = await api.delete(
      `/api/notifications/${notificationId}`
    );
    return response.data;
  },
};

export default notificationService;
