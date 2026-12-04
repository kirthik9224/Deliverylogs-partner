import api from './api';

export const orderService = {
  async getDashboardSummary() {
    const { data } = await api.get('/dashboard/summary');
    return data;
  },
  async getAssignments() {
    const { data } = await api.get('/orders/assignments');
    return data;
  },
  async getActiveOrders() {
    const { data } = await api.get('/orders/active');
    return data;
  },
  async getHistory(status = 'ALL', page = 0, size = 10, timing = 'ALL', q = '') {
    const params = { status, timing, page, size };
    if (q && q.trim()) params.q = q.trim();
    const { data } = await api.get('/orders/history', { params });
    return data;
  },
  async exportHistoryCsv(status = 'ALL', q = '') {
    const params = { status };
    if (q && q.trim()) params.q = q.trim();
    const response = await api.get('/orders/history/export', { params, responseType: 'blob' });
    return response.data;
  },
  async getOrder(id) {
    const { data } = await api.get(`/orders/${id}`);
    return data;
  },
  async getRejectionReasons() {
    const { data } = await api.get('/orders/rejection-reasons');
    return data;
  },
  async acceptOrder(id) {
    const { data } = await api.post(`/orders/${id}/accept`);
    return data;
  },
  async rejectOrder(id, payload) {
    const { data } = await api.post(`/orders/${id}/reject`, payload);
    return data;
  },
  async updateStatus(id, payload) {
    const { data } = await api.patch(`/orders/${id}/status`, payload);
    return data;
  },
  async getTracking(orderId) {
    const { data } = await api.get(`/tracking/${orderId}`);
    return data;
  },
  async updateLocation(orderId, payload) {
    const { data } = await api.post(`/tracking/${orderId}/location`, payload);
    return data;
  },
};
