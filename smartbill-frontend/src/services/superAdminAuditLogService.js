
import api from "../api/axios";

const BASE_URL = "/api/platform/audit-logs";

const getAuditLogs = async (filters = {}) => {
    const params = {
        page: filters.page ?? 0,
        size: filters.size ?? 20
    };

    if (filters.businessId) params.businessId = filters.businessId;
    if (filters.action) params.action = filters.action;
    if (filters.entityType) params.entityType = filters.entityType;
    if (filters.fromDate) params.fromDate = filters.fromDate;
    if (filters.toDate) params.toDate = filters.toDate;

    const response = await api.get(BASE_URL, { params });
    return response.data;
};

const superAdminAuditLogService = {
    getAuditLogs
};

export default superAdminAuditLogService;
