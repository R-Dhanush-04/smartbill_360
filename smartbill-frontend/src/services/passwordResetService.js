
import api from "../api/axios";

const passwordResetService = {
  forgotPassword: async (email) => {
    const response = await api.post("/api/auth/forgot-password", { email,
    });

    return response.data;
  },

  resetPassword: async (token, newPassword) => {
    const response = await api.post("/api/auth/reset-password", {
      token,
      newPassword,
    });

    return response.data;
  },
};

export default passwordResetService;
