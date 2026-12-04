import api from './api';

export const earningsService = {
  async getSummary(range = 'WEEK') {
    const { data } = await api.get('/earnings/summary', { params: { range } });
    return data;
  },
  async getHistory(range = 'MONTH', page = 0, size = 10) {
    const { data } = await api.get('/earnings/history', { params: { range, page, size } });
    return data;
  },
  async getPayouts() {
    const { data } = await api.get('/payouts');
    return data;
  },
  async exportStatementCsv(range = 'MONTH') {
    const response = await api.get('/earnings/export', {
      params: { range },
      responseType: 'blob',
    });
    return response.data;
  },
};
