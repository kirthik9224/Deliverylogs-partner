import api from './api';

export const authService = {
  async login(payload) {
    const { data } = await api.post('/auth/login', payload);
    return data;
  },
  async register(payload) {
    const { data } = await api.post('/auth/register', payload);
    return data;
  },
  async forgotPassword(identifier) {
    const { data } = await api.post('/auth/forgot-password', { identifier });
    return data;
  },
  async refresh(refreshToken) {
    const { data } = await api.post('/auth/refresh', { refreshToken });
    return data;
  },
};
