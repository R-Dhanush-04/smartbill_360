
import api from "../api/axios";

const BASE_URL = "/api/platform/payments";

const getAllPayments = async (params = {}) => {
    const response = await api.get(BASE_URL, { params });
    return response.data;
};

const getPaymentSummary = async () => {
    const response = await api.get(`${BASE_URL}/summary`);
    return response.data;
};

const superAdminPaymentService = {
    getAllPayments,
    getPaymentSummary
};

export default superAdminPaymentService;
