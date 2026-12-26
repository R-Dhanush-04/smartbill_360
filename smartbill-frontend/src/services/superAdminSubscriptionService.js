
import api from "../api/axios";

const BASE_URL = "/api/platform/subscriptions";

const getAllSubscriptions = async (page = 0, size = 10) => {
    const response = await api.get(BASE_URL, {
        params: { page, size, sort: "id,desc" }
    });
    return response.data;
};

const getSubscriptionById = async (subscriptionId) => {
    const response = await api.get(`${BASE_URL}/${subscriptionId}`);
    return response.data;
};

const superAdminSubscriptionService = {
    getAllSubscriptions,
    getSubscriptionById
};

export default superAdminSubscriptionService;
