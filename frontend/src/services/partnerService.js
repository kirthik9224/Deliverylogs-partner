import api from './api';

export const partnerService = {
  async getProfile() {
    const { data } = await api.get('/profile');
    return data;
  },
  async updateProfile(payload) {
    const { data } = await api.put('/profile', payload);
    return data;
  },
  async updateAvailability(availabilityStatus) {
    const { data } = await api.patch('/profile/availability', { availabilityStatus });
    return data;
  },
  async uploadProfilePhoto(file, onUploadProgress) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await api.post('/profile/photo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress,
    });
    return data;
  },
  async getProfilePhotoBlob() {
    const response = await api.get('/profile/photo', { responseType: 'blob' });
    return response.data;
  },
  async deleteProfilePhoto() {
    const { data } = await api.delete('/profile/photo');
    return data;
  },
  async getAccounts() {
    const { data } = await api.get('/accounts');
    return data;
  },
  async connectAccount(payload) {
    const { data } = await api.post('/accounts/connect', payload);
    return data;
  },
  async disconnectAccount(id) {
    const { data } = await api.delete(`/accounts/${id}`);
    return data;
  },
  async getShifts() {
    const { data } = await api.get('/shifts');
    return data;
  },
  async startShift(payload = {}) {
    const { data } = await api.post('/shifts/start', payload);
    return data;
  },
  async endShift(payload = {}) {
    const { data } = await api.post('/shifts/end', payload);
    return data;
  },
  async scheduleShift(payload) {
    const { data } = await api.post('/shifts/schedule', payload);
    return data;
  },
  async cancelShift(id) {
    const { data } = await api.patch(`/shifts/${id}/cancel`);
    return data;
  },
  async getNotifications(page = 0, size = 20, category = 'ALL', unreadOnly = false) {
    const { data } = await api.get('/notifications', { params: { page, size, category, unreadOnly } });
    return data;
  },
  async markNotificationRead(id) {
    const { data } = await api.patch(`/notifications/${id}/read`);
    return data;
  },
  async markAllNotificationsRead() {
    const { data } = await api.patch('/notifications/read-all');
    return data;
  },
  async getSupportTickets() {
    const { data } = await api.get('/support/tickets');
    return data;
  },
  async createSupportTicket(payload) {
    const { data } = await api.post('/support/tickets', payload);
    return data;
  },
  async getFaqs() {
    const { data } = await api.get('/support/faqs');
    return data;
  },
  async getWalletSummary() {
    const { data } = await api.get('/wallet');
    return data;
  },
  async getWalletTransactions(page = 0, size = 20, filters = {}) {
    const params = { page, size };
    if (filters.q && filters.q.trim()) params.q = filters.q.trim();
    if (filters.from) params.from = filters.from;
    if (filters.to) params.to = filters.to;
    const { data } = await api.get('/wallet/transactions', { params });
    return data;
  },
  async withdrawFromWallet(payload) {
    const { data } = await api.post('/wallet/withdraw', payload);
    return data;
  },
  async calculateSalary(payload) {
    const { data } = await api.post('/wallet/calculate-salary', payload);
    return data;
  },
  async getProblemCatalog() {
    const { data } = await api.get('/complaints/problems');
    return data;
  },
  async getComplaints(stage = 'ALL', category = 'ALL') {
    const { data } = await api.get('/complaints', { params: { stage, category } });
    return data;
  },
  async raiseCustomerComplaint(payload) {
    const { data } = await api.post('/complaints/customer-raise', payload);
    return data;
  },
  async analyzeComplaint(id, analysisNotes) {
    const { data } = await api.post(`/complaints/${id}/analyze`, { analysisNotes });
    return data;
  },
  async escalateComplaint(id, payload) {
    const { data } = await api.post(`/complaints/${id}/escalate`, payload);
    return data;
  },
  async addComplaintMessage(id, payload) {
    const { data } = await api.post(`/complaints/${id}/messages`, payload);
    return data;
  },
  async resolveComplaint(id, payload) {
    const { data } = await api.post(`/complaints/${id}/resolve`, payload);
    return data;
  },
  async getReviews() {
    const { data } = await api.get('/reviews');
    return data;
  },
  async submitOrderReview(orderId, payload) {
    const { data } = await api.post(`/reviews/order/${orderId}`, payload);
    return data;
  },
  async adminGetComplaints(stage = 'ALL', category = 'ALL') {
    const { data } = await api.get('/admin/complaints', { params: { stage, category } });
    return data;
  },
  async adminAnalyzeComplaint(id, analysisNotes) {
    const { data } = await api.post(`/admin/complaints/${id}/analyze`, { analysisNotes });
    return data;
  },
  async adminEscalateComplaint(id, payload) {
    const { data } = await api.post(`/admin/complaints/${id}/escalate`, payload);
    return data;
  },
  async adminResolveComplaint(id, payload) {
    const { data } = await api.post(`/admin/complaints/${id}/resolve`, payload);
    return data;
  },
  async adminGetSupportTickets() {
    const { data } = await api.get('/admin/support/tickets');
    return data;
  },
  async adminUpdateSupportTicket(id, payload) {
    const { data } = await api.patch(`/admin/support/tickets/${id}`, payload);
    return data;
  },
  async adminGetPartners() {
    const { data } = await api.get('/admin/partners');
    return data;
  },
  async adminIssueResetToken(userId) {
    const { data } = await api.post(`/admin/users/${userId}/reset-token`);
    return data;
  },
  async getAttendance(page = 0, size = 10, filters = {}) {
    const params = { page, size };
    if (filters.from) params.from = filters.from;
    if (filters.to) params.to = filters.to;
    const { data } = await api.get('/attendance', { params });
    return data;
  },
  async checkInAttendance(notes = '') {
    const { data } = await api.post('/attendance/check-in', { notes });
    return data;
  },
  async checkOutAttendance(notes = '') {
    const { data } = await api.post('/attendance/check-out', { notes });
    return data;
  },
  async getPartnerAnalytics(period = 'WEEKLY') {
    const { data } = await api.get('/analytics/performance', { params: { period } });
    return data;
  },
  async getActivityFeed(page = 0, size = 15) {
    const { data } = await api.get('/activity', { params: { page, size } });
    return data;
  },
  async exportWalletCsv(filters = {}) {
    const params = {};
    if (filters.q && filters.q.trim()) params.q = filters.q.trim();
    if (filters.from) params.from = filters.from;
    if (filters.to) params.to = filters.to;
    const response = await api.get('/wallet/transactions/export', { params, responseType: 'blob' });
    return response.data;
  },
  async adminGetOverview() {
    const { data } = await api.get('/admin/overview');
    return data;
  },
  async adminGetOrders(status = 'ALL', q = '', page = 0, size = 10) {
    const params = { status, page, size };
    if (q && q.trim()) params.q = q.trim();
    const { data } = await api.get('/admin/orders', { params });
    return data;
  },
  async adminCreateOrder(payload) {
    const { data } = await api.post('/admin/orders', payload);
    return data;
  },
  async adminAssignOrder(orderId, payload) {
    const { data } = await api.post(`/admin/orders/${orderId}/assign`, payload);
    return data;
  },
  async adminSearchPartners(q = '', page = 0, size = 15) {
    const params = { page, size };
    if (q && q.trim()) params.q = q.trim();
    const { data } = await api.get('/admin/partners/search', { params });
    return data;
  },
  async adminUpdatePartnerStatus(partnerId, payload) {
    const { data } = await api.patch(`/admin/partners/${partnerId}/status`, payload);
    return data;
  },
  async adminGetShifts(page = 0, size = 15) {
    const { data } = await api.get('/admin/shifts', { params: { page, size } });
    return data;
  },
  async adminCreateShift(payload) {
    const { data } = await api.post('/admin/shifts', payload);
    return data;
  },
  async adminCancelShift(shiftId) {
    const { data } = await api.patch(`/admin/shifts/${shiftId}/cancel`);
    return data;
  },
  async adminGetAnalytics(period = 'WEEKLY') {
    const { data } = await api.get('/admin/analytics', { params: { period } });
    return data;
  },
  async adminExportOperationsCsv(period = 'WEEKLY') {
    const response = await api.get('/admin/reports/operations.csv', {
      params: { period },
      responseType: 'blob',
    });
    return response.data;
  },
  async adminGetAuditLogs(page = 0, size = 15) {
    const { data } = await api.get('/admin/audit-logs', { params: { page, size } });
    return data;
  },
  async adminGetAttendance(adherence = 'ALL', q = '', page = 0, size = 12) {
    const params = { adherence, page, size };
    if (q && q.trim()) params.q = q.trim();
    const { data } = await api.get('/admin/attendance', { params });
    return data;
  },
  async adminGetPayouts(status = 'ALL', page = 0, size = 12) {
    const { data } = await api.get('/admin/payouts', { params: { status, page, size } });
    return data;
  },
  async adminCreatePayout(payload) {
    const { data } = await api.post('/admin/payouts', payload);
    return data;
  },
  async adminSettlePayout(payoutId) {
    const { data } = await api.post(`/admin/payouts/${payoutId}/settle`);
    return data;
  },
};
