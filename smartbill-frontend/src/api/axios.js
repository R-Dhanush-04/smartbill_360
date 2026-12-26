
import axios from 'axios';

const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL ||
  'http://localhost:8080'
).replace(/\/+$/, '');

const TOKEN_KEY = 'sb_access_token';
const AUTH_STORAGE_KEY = 'sb_auth_state';

const api = axios.create({
  baseURL: API_BASE_URL,

  headers: {
    'Content-Type': 'application/json',
  },

  timeout: 15000,
});

// ========================================
// REQUEST INTERCEPTOR
// ========================================

api.interceptors.request.use(
  (config) => {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (token) {
      config.headers = config.headers || {};
      config.headers.Authorization = `Bearer ${token}`;
    }

    if (import.meta.env.DEV) {
      console.log('API REQUEST:', {
        method: config.method?.toUpperCase(),
        url: `${config.baseURL}${config.url}`,
      });
    }

    return config;
  },

  (error) => {
    if (import.meta.env.DEV) {
      console.error('API REQUEST ERROR:', error);
    }

    return Promise.reject(error);
  }
);

// ========================================
// RESPONSE INTERCEPTOR
// ========================================

api.interceptors.response.use(
  (response) => {
    if (import.meta.env.DEV) {
      console.log('API RESPONSE:', {
        status: response.status,
        url: response.config.url,
      });
    }

    return response;
  },

  (error) => {
    const status = error.response?.status;

    if (import.meta.env.DEV) {
      console.error('API ERROR:', {
        message: error.message,
        status,
        url: error.config
          ? `${error.config.baseURL}${error.config.url}`
          : null,
        response: error.response?.data,
      });
    }

    // ========================================
    // SESSION EXPIRED / INVALID TOKEN
    // ========================================

    if (status === 401) {
      const isAuthRequest =
        error.config?.url?.includes('/api/auth/login') ||
        error.config?.url?.includes('/api/auth/register');

      if (!isAuthRequest) {
        sessionStorage.removeItem(TOKEN_KEY);
        sessionStorage.removeItem(AUTH_STORAGE_KEY);

        const isAlreadyOnLoginPage =
          window.location.pathname === '/login';

        if (!isAlreadyOnLoginPage) {
          window.location.replace('/login');
        }
      }
    }

    // ========================================
    // NETWORK ERROR
    // ========================================

    if (!error.response) {
      error.message = error.code === 'ECONNABORTED'
        ? 'Request timed out. Please try again.'
        : 'Unable to connect to server. Please check your connection.';
    }

    return Promise.reject(error);
  }
);

export default api;
