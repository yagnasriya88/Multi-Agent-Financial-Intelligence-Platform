import axios from 'axios';

// Use relative paths for API calls - nginx/vite will proxy them
// In dev: vite.config.js proxies /api to http://localhost:8081/api
// In prod: nginx.conf proxies /api to http://backend:8081/api (Docker) or backend service
const api = axios.create({
  // baseURL: `${API_BASE}/api`,
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT token to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Redirect to login on 401
api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.href = '/login';
    }
    return Promise.reject(err);
  }
);

// ─── Auth ──────────────────────────────────────
export const authAPI = {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
};

// ─── Documents ─────────────────────────────────
export const documentAPI = {
  upload: (file, ticker) => {
    const form = new FormData();
    form.append('file', file);
    if (ticker) form.append('ticker', ticker);
    return api.post('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  list: () => api.get('/documents'),
  getStatus: (id) => api.get(`/documents/${id}/status`),
  getChunks: (id) => api.get(`/documents/${id}/chunks`),
};

// ─── Chat ──────────────────────────────────────
export const chatAPI = {
  streamChat: (query, sessionId) => {
    const token = localStorage.getItem('token');
    return fetch('/api/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({ query, sessionId }),
    });
  },
  getHistory: (sessionId) => api.get(`/chat/${sessionId}/history`),
  deleteSession: (sessionId) => api.delete(`/chat/${sessionId}`),
};

// ─── Agent Traces ──────────────────────────────
export const traceAPI = {
  getTrace: (queryId) => api.get(`/agents/trace/${queryId}`),
};

// ─── Alerts ────────────────────────────────────
export const alertAPI = {
  createRule: (data) => api.post('/alerts/rules', data),
  getRules: () => api.get('/alerts/rules'),
  getAlerts: () => api.get('/alerts'),
};

export default api;
