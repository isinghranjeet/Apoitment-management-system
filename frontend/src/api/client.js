import axios from 'axios';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  headers: { 'Content-Type': 'application/json' },
  timeout: 15000,
});

export function getApiError(error) {
  if (axios.isAxiosError(error)) {
    if (error.response?.data?.details?.length) return error.response.data.details.join(', ');
    if (error.response?.data?.message) return error.response.data.message;
    if (error.response) return `Request failed (${error.response.status}). Please try again.`;
    if (error.code === 'ECONNABORTED') return 'The server took too long to respond. Please try again.';
    return 'We could not reach the hospital server. Check your connection and try again.';
  }
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.';
}

let unauthorizedHandler;

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

function isPublicRequest(config) {
  const method = (config.method || 'get').toLowerCase();
  const path = (config.url || '').split('?')[0].replace(/\/+$/, '') || '/';
  if (method === 'post' && ['/auth/login', '/auth/register'].includes(path)) return true;
  if (method !== 'get') return false;
  return path === '/specializations' || path === '/doctors/availability/suggestions'
    || /^\/doctors\/\d+\/reviews$/.test(path)
    || /^\/doctors(?:\/\d+(?:\/availability)?)?$/.test(path);
}

api.interceptors.request.use((config) => {
  if (isPublicRequest(config)) {
    if (typeof config.headers?.delete === 'function') {
      config.headers.delete('Authorization');
    } else if (config.headers) {
      delete config.headers.Authorization;
      delete config.headers.authorization;
    }
    return config;
  }
  const token = sessionStorage.getItem('hospital.accessToken');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !isPublicRequest(error.config || {})
      && sessionStorage.getItem('hospital.accessToken')) {
      unauthorizedHandler?.();
    }
    return Promise.reject(error);
  },
);
