import api from "../api/axios";

const BASE_URL = "/api/platform/users";

const getUsers = async (filters = {}) => {
    const params = {
        page: filters.page ?? 0,
        size: filters.size ?? 10,
        sort: "createdAt,desc"
    };

    if (filters.search?.trim()) {
        params.search = filters.search.trim();
    }

    if (filters.active !== "" && filters.active !== undefined) {
        params.active = filters.active;
    }

    if (filters.role) {
        params.role = filters.role;
    }

    const response = await api.get(BASE_URL, { params });
    return response.data;
};

const updateUserStatus = async (userId, active) => {
    const response = await api.patch(
        `${BASE_URL}/${userId}/status`,null,  { params: { active } }
    );

    return response.data;
};

const superAdminUserService = {
    getUsers,
    updateUserStatus
};

export default superAdminUserService;