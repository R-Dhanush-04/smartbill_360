
import api from "../api/axios";

const subscriptionService = {
  getPlans: async () => {
    const response = await api.get("/api/subscriptions/plans");
    return response.data;
  },

  getCurrent: async () => {
    const response = await api.get("/api/subscriptions/current");
    return response.data;
  },

  getPayments: async () => {
    const response = await api.get("/api/subscriptions/payments");
    return response.data;
  },

  getHistory: async () => {
    const response = await api.get("/api/subscriptions/history");
    return response.data;
  },

  createCheckout: async (planId, customerPhone) => {
    const response = await api.post("/api/subscriptions/checkout", {
      planId,
      customerPhone,
    });
    return response.data;
  },

  cancel: async () => {
    const response = await api.post("/api/subscriptions/cancel");
    return response.data;
  },
};

export default subscriptionService;
