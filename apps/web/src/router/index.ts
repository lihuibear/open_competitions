import { createRouter, createWebHistory } from 'vue-router';

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
    },
    {
      path: '/',
      component: () => import('../layouts/MainLayout.vue'),
      children: [
        { path: '', name: 'competitions', component: () => import('../views/CompetitionsView.vue') },
        { path: 'competitions/:id', name: 'competition-detail', component: () => import('../views/CompetitionDetailView.vue') },
        { path: 'submit', name: 'submit', component: () => import('../views/SubmitView.vue'), meta: { auth: true } },
        // 兜底 404：未匹配的任何路径（含 /admin/xxx 误输入）
        { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('../views/NotFoundView.vue') },
      ],
    },
    // 后台控制台：独立外壳，不挂前台布局，仅通过 /admin 直达
    {
      path: '/admin',
      name: 'admin',
      component: () => import('../views/AdminView.vue'),
      meta: { auth: true, admin: true },
    },
  ],
});

router.beforeEach((to) => {
  const token = localStorage.getItem('saiji_token');
  const user = JSON.parse(localStorage.getItem('saiji_user') || 'null');
  if (to.meta.auth && !token) return { path: '/login' };
  if (to.meta.admin && user?.role !== 'ADMIN') return { path: '/' };
});

export default router;
