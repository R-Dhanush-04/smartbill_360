import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useState,
} from 'react';

import api from '../api/axios';

const AuthContext = createContext(null);

const STORAGE_KEY = 'sb_auth_state';
const TOKEN_KEY = 'sb_access_token';

// GET STORED AUTHENTICATION

function getStoredAuth() {
  try {
    const saved = sessionStorage.getItem(STORAGE_KEY);
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!saved || !token) {
      sessionStorage.removeItem(STORAGE_KEY);
      sessionStorage.removeItem(TOKEN_KEY);
      return null;
    }

    const authData = JSON.parse(saved);

    if (
      !authData?.accessToken ||
      authData.accessToken !== token
    ) {
      sessionStorage.removeItem(STORAGE_KEY);
      sessionStorage.removeItem(TOKEN_KEY);
      return null;
    }

    return authData;
  } catch {
    sessionStorage.removeItem(STORAGE_KEY);
    sessionStorage.removeItem(TOKEN_KEY);
    return null;
  }
}

// AUTH PROVIDER

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(getStoredAuth);

  // SAVE AUTHENTICATION

  const saveAuth = useCallback((data) => {
    sessionStorage.setItem(
      TOKEN_KEY,
      data.accessToken
    );

    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(data)
    );

    setAuth(data);
  }, []);

  // LOGIN

  const login = useCallback(async (credentials) => {
    const response = await api.post(
      '/api/auth/login',
      credentials
    );

    const data = response.data;

    if (!data?.accessToken) {
      throw new Error(
        'Login failed: Access token missing.'
      );
    }

    const authData = {
      accessToken: data.accessToken,

      user: {
        userId: data.userId,
        name: data.name,
        email: data.email,
      },

      platformRole: data.platformRole || "USER",

      businesses: data.businesses || [],

      selectedBusiness: null,
    };

    saveAuth(authData);

    return authData;
  }, [saveAuth]);

  // REGISTER

  const register = useCallback(async (registerData) => {
    const response = await api.post(
      '/api/auth/register',
      registerData
    );

    const data = response.data;

    if (!data?.accessToken) {
      throw new Error(
        'Registration failed: Access token missing.'
      );
    }

    const authData = {
      accessToken: data.accessToken,

      user: {
        userId: data.userId,
        name: data.name,
        email: data.email,
      },

      platformRole: data.platformRole || "USER",

      businesses: data.businesses || [],

      selectedBusiness: null,
    };

    saveAuth(authData);

    return authData;
  }, [saveAuth]);

  // SELECT BUSINESS

  const selectBusiness = useCallback(async (businessId) => {
    if (!auth?.accessToken) {
      throw new Error('Please login first.');
    }

    if (!businessId) {
      throw new Error(
        'Please select a valid business.'
      );
    }

    const response = await api.post(
      '/api/auth/select-business',
      { businessId }
    );

    const data = response.data;

    if (
      !data?.accessToken ||
      !data?.businessId ||
      !data?.role
    ) {
      throw new Error(
        'Business selection failed: Invalid server response.'
      );
    }

    const authData = {
      ...auth,

      accessToken: data.accessToken,

      selectedBusiness: {
        businessId: data.businessId,
        businessName: data.businessName,
        role: data.role,
      },
    };

    saveAuth(authData);

    return authData;
  }, [auth, saveAuth]);

  // LOGOUT

  const logout = useCallback(() => {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(STORAGE_KEY);

    setAuth(null);
  }, []);

  // AUTH CONTEXT VALUE

  const value = useMemo(
    () => ({
      auth,

      user: auth?.user || null,

      businesses: auth?.businesses || [],

      selectedBusiness: auth?.selectedBusiness || null,

      role: auth?.selectedBusiness?.role || auth?.platformRole || null,

      isAuthenticated: Boolean(auth?.accessToken),

      hasSelectedBusiness: Boolean(
        auth?.selectedBusiness?.businessId
      ),

      login,
      register,
      selectBusiness,
      logout,
    }),
    [
      auth,
      login,
      register,
      selectBusiness,
      logout,
    ]
  );

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

// CUSTOM AUTH HOOK

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error(
      'useAuth must be used inside AuthProvider'
    );
  }

  return context;
}