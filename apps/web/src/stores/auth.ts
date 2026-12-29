import { defineStore } from 'pinia';
import { client } from '../api/client';

interface User {
  id: number;
  nickname: string;
  phone: string;
  email: string;
  role: 'USER' | 'ADMIN';
  creditScore: number;
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('saiji_token') || '',
    user: JSON.parse(localStorage.getItem('saiji_user') || 'null') as User | null,
  }),
  getters: {
    isLoggedIn: (s) => Boolean(s.token),
    isAdmin: (s) => s.user?.role === 'ADMIN',
  },
  actions: {
    async login(email: string, password: string) {
      const { data } = await client.post('/auth/login', { email, password });
      this.token = data.accessToken;
      this.user = data.user;
      localStorage.setItem('saiji_token', data.accessToken);
      localStorage.setItem('saiji_user', JSON.stringify(data.user));
    },
    logout() {
      this.token = '';
      this.user = null;
      localStorage.removeItem('saiji_token');
      localStorage.removeItem('saiji_user');
    },
  },
});
