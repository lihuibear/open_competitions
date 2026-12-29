import axios from 'axios';
import { ElMessage } from 'element-plus';

export const client = axios.create({ baseURL: import.meta.env.VITE_API_BASE || '/api' });

client.interceptors.request.use((config) => {
  const token = localStorage.getItem('saiji_token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

client.interceptors.response.use(
  (res) => res,
  (err) => {
    const msg = err.response?.data?.message || err.message || '请求失败';
    if (err.response?.status === 401 && location.pathname !== '/login') {
      localStorage.removeItem('saiji_token');
      localStorage.removeItem('saiji_user');
      location.href = '/login';
    } else {
      ElMessage.error(Array.isArray(msg) ? msg[0] : msg);
    }
    return Promise.reject(err);
  },
);
