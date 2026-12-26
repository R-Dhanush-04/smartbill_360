
import api from './axios';

// ========================================
// GET SALES ANALYTICS
// ========================================

export const getSalesAnalytics = async (from, to, signal) => {
  const response = await api.get('/api/analytics/sales', {
    params: {
      from,
      to,
    },
    signal,
  });

  return response.data;
};
