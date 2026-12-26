
import api from "../api/axios";

const BASE_URL = "/api/platform/plans";

const getAllPlans = async () => {
  const response = await api.get(BASE_URL);
  return response.data;
};

const createPlan = async (data) => {
  const response = await api.post(BASE_URL, data);
  return response.data;
};

const updatePlan = async (planId, data) => {
  const response = await api.put(`${BASE_URL}/${planId}`, data);
  return response.data;
};

const updatePlanStatus = async (planId, active) => {
  const response = await api.patch(`${BASE_URL}/${planId}/status`, null, { params: { active } });
  return response.data;
};

const superAdminPlanService = { getAllPlans, createPlan, updatePlan, updatePlanStatus };

export default superAdminPlanService;
