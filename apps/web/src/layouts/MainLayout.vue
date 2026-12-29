<template>
  <div>
    <header class="topbar">
      <div class="wrap">
        <div class="logo" @click="$router.push('/')">
          <span class="mark"><el-icon :size="18"><Trophy /></el-icon></span>
          <span class="word"><b>赛集</b><small>CompetitionHub</small></span>
        </div>
        <nav>
          <router-link to="/">竞赛库</router-link>
          <router-link to="/submit">提交竞赛</router-link>
        </nav>
        <div class="right">
          <el-dropdown @command="onTheme">
            <el-button circle :title="'主题：' + themeName">
              <el-icon><Brush /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-for="t in THEMES" :key="t.id" :command="t.id">
                  <span class="theme-dot" :style="{ background: DOT[t.id] }" />
                  {{ t.name }}
                  <span class="theme-desc">{{ t.desc }}</span>
                  <el-icon v-if="t.id === current"><Check /></el-icon>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <el-popover v-if="auth.isLoggedIn" placement="bottom-end" :width="340" trigger="click" @show="loadNotifications">
            <template #reference>
              <el-badge :value="unread" :hidden="!unread" :max="99">
                <el-button circle><el-icon><Bell /></el-icon></el-button>
              </el-badge>
            </template>
            <div class="noti-head">
              <b>通知</b>
              <el-button v-if="unread" link size="small" @click="markRead">全部已读</el-button>
            </div>
            <div v-if="notifications.length" class="noti-list">
              <div v-for="n in notifications" :key="n.id" class="noti-item" :class="{ unread: !n.isRead }">
                <b>{{ n.title }}</b>
                <p>{{ n.body }}</p>
                <small>{{ n.createdAt }}</small>
              </div>
            </div>
            <el-empty v-else description="暂无通知" :image-size="50" />
          </el-popover>

          <template v-if="auth.isLoggedIn">
            <el-dropdown>
              <span class="userchip">
                <span class="av">{{ auth.user?.nickname[0] }}</span>
                {{ auth.user?.nickname }}
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="pwdVisible = true">修改密码</el-dropdown-item>
                  <el-dropdown-item divided @click="auth.logout(); $router.push('/login')">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <el-button v-else type="primary" @click="$router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </header>
    <main class="wrap page">
      <el-alert
        v-if="announcement && String(announcement.id) !== dismissedAnnId"
        class="ann-banner"
        type="info"
        show-icon
        :closable="true"
        @close="dismissAnn"
      >
        <template #title>
          <b>平台公告 · {{ announcement.title }}</b>
          <span class="ann-date">{{ announcement.createdAt }}</span>
        </template>
        {{ announcement.body }}
      </el-alert>
      <router-view />
    </main>

    <!-- 修改密码 -->
    <el-dialog v-model="pwdVisible" title="修改密码" width="400px">
      <el-form label-width="76px">
        <el-form-item label="原密码"><el-input v-model="pwdForm.oldPassword" type="password" show-password /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少 8 位" /></el-form-item>
        <el-form-item label="确认新密码"><el-input v-model="pwdForm.confirm" type="password" show-password /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdPosting" @click="savePassword">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { Trophy, ArrowDown, Bell, Brush, Check } from '@element-plus/icons-vue';
import { client } from '../api/client';
import { useAuthStore } from '../stores/auth';
import { THEMES, applyTheme, currentTheme } from '../theme';

const DOT: Record<string, string> = { sky: '#2563eb', celadon: '#0f766e', dark: '#0b1220' };

const auth = useAuthStore();
const unread = ref(0);
const notifications = ref<any[]>([]);
const current = ref(currentTheme());

const pwdVisible = ref(false);
const pwdPosting = ref(false);
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' });

// ── 公告横幅（最新一条，可关闭，按公告 id 记住已读） ──
const announcement = ref<any>(null);
const dismissedAnnId = localStorage.getItem('saiji_ann_dismissed') || '';

async function loadAnnouncement() {
  try {
    const { data } = await client.get('/announcements/latest');
    announcement.value = data;
  } catch {
    announcement.value = null;
  }
}

function dismissAnn() {
  if (announcement.value?.id) localStorage.setItem('saiji_ann_dismissed', String(announcement.value.id));
}

async function savePassword() {
  if (pwdForm.newPassword.length < 8) return ElMessage.warning('新密码至少 8 位');
  if (pwdForm.newPassword !== pwdForm.confirm) return ElMessage.warning('两次输入的新密码不一致');
  pwdPosting.value = true;
  try {
    await client.put('/auth/password', { oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword });
    ElMessage.success('密码已修改，下次登录请使用新密码');
    pwdVisible.value = false;
    pwdForm.oldPassword = pwdForm.newPassword = pwdForm.confirm = '';
  } finally {
    pwdPosting.value = false;
  }
}

loadAnnouncement();

const themeName = computed(() => THEMES.find((t) => t.id === current.value)?.name || '');

function onTheme(id: string) {
  applyTheme(id);
  current.value = id;
}

async function loadNotifications() {
  const { data } = await client.get('/notifications');
  notifications.value = data.items;
  unread.value = data.unread;
}

async function markRead() {
  await client.put('/notifications/read');
  unread.value = 0;
  notifications.value = notifications.value.map((n) => ({ ...n, isRead: true }));
}
</script>

<style scoped>
.topbar { position: sticky; top: 0; z-index: 100; background: var(--topbar-bg); backdrop-filter: blur(10px); border-bottom: 1px solid var(--line); }
.wrap { max-width: 1140px; margin: 0 auto; padding: 0 22px; }
.topbar .wrap { display: flex; align-items: center; gap: 28px; height: 60px; }
.logo { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.mark { width: 32px; height: 32px; border-radius: 9px; background: var(--grad); display: flex; align-items: center; justify-content: center; color: #fff; }
.word { display: flex; flex-direction: column; line-height: 1.2; }
.word b { font-size: 17px; letter-spacing: .04em; color: var(--ink); }
.word small { font-size: 9px; color: var(--ink-3); letter-spacing: .16em; text-transform: uppercase; }
nav { display: flex; gap: 2px; }
nav a { color: var(--ink-2); font-size: 14px; font-weight: 500; text-decoration: none; padding: 7px 14px; border-radius: 9px; }
nav a:hover { background: var(--soft-neutral); color: var(--ink); }
nav a.router-link-active { color: var(--brand); background: var(--brand-soft); }
.right { margin-left: auto; display: flex; gap: 10px; align-items: center; }
.userchip { display: flex; align-items: center; gap: 8px; background: var(--soft-neutral); border: 1px solid var(--line); border-radius: 20px; padding: 3px 12px 3px 4px; font-size: 13px; cursor: pointer; outline: none; color: var(--ink); }
.av { width: 26px; height: 26px; border-radius: 50%; background: var(--grad); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 12px; }
.page { padding: 26px 22px 70px; }
.theme-dot { display: inline-block; width: 10px; height: 10px; border-radius: 50%; margin-right: 8px; border: 1px solid var(--line); }
.theme-desc { color: var(--ink-3); font-size: 12px; margin-left: 6px; }
.noti-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.noti-list { max-height: 320px; overflow: auto; }
.noti-item { padding: 9px 4px; border-bottom: 1px solid var(--line-2); }
.noti-item.unread b::before { content: ''; display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: var(--brand); margin-right: 6px; vertical-align: 2px; }
.noti-item p { font-size: 12.5px; color: var(--ink-2); margin: 3px 0; }
.noti-item small { color: var(--ink-3); font-size: 11px; }
.ann-banner { margin-bottom: 18px; border-radius: 12px; }
.ann-banner :deep(.el-alert__title) { display: flex; align-items: baseline; gap: 10px; font-size: 13.5px; }
.ann-date { color: var(--ink-3); font-size: 12px; font-weight: 400; }
.ann-banner :deep(.el-alert__description) { font-size: 13px; margin-top: 2px; }
/* ═══════════ 手机端适配 ═══════════ */
@media (max-width: 768px) {
  .topbar .wrap { flex-wrap: wrap; height: auto; padding-top: 8px; padding-bottom: 8px; gap: 8px 14px; }
  .word small { display: none; }
  nav { order: 3; width: 100%; overflow-x: auto; }
  nav a { padding: 6px 10px; white-space: nowrap; }
  .page { padding: 14px 12px 46px; }
  .ann-banner :deep(.el-alert__title) { flex-wrap: wrap; }
}
</style>
