
import api from '../api/axios';

const customerLedgerService = {
  getLedger: async (customerId) => {
    const response = await api.get(`/api/customers/${customerId}/ledger`);
    return response.data;
  },

  getOutstanding: async (customerId) => {
    const response = await api.get(
      `/api/customers/${customerId}/outstanding`
    );
    return response.data;
  }
};

export default customerLedgerService;
