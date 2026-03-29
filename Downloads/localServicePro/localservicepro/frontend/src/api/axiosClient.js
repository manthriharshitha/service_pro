import axios from 'axios';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
});

function isAuthEndpoint(url = '') {
  return url.startsWith('/auth/');
}

function extractErrorMessage(data) {
  if (!data) return '';
  if (typeof data === 'string') return data;
  return data.message || data.error || '';
}

function isAuthFailure(status, message) {
  if (status === 401) return true;
  if (status !== 403) return false;
  const normalized = (message || '').toLowerCase();
  return [
    'unauthorized',
    'forbidden',
    'access denied',
    'jwt',
    'token',
    'authentication',
    'invalid credentials',
  ].some((keyword) => normalized.includes(keyword));
}

axiosClient.interceptors.request.use((config) => {
  if (isAuthEndpoint(config.url || '')) {
    if (config.headers?.Authorization) {
      delete config.headers.Authorization;
    }
    return config;
  }

  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const message = extractErrorMessage(error.response?.data);

    if (isAuthFailure(status, message)) {
      localStorage.removeItem('token');
      localStorage.removeItem('role');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
