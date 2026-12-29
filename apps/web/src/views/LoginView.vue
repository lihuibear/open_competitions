<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <span class="mark"><el-icon :size="20"><Trophy /></el-icon></span>
        <h1>赛集 · 竞赛收录平台</h1>
        <p>官方录入 + 社区共建，双重审核保证准确</p>
      </div>

      <el-tabs v-model="tab">
        <el-tab-pane label="登录" name="login">
          <el-form @submit.prevent>
            <el-form-item>
              <el-input v-model="loginForm.email" placeholder="注册邮箱（当前版本不支持手机号登录）" size="large">
                <template #prefix><el-icon><Message /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-input v-model="loginForm.password" type="password" placeholder="密码" size="large" show-password @keyup.enter="doLogin">
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doLogin">登 录</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="注册" name="reg">
          <el-alert type="info" :closable="false" class="notice"
            title="本平台使用邮箱注册（需邮箱验证码）；手机号仅作资料收集，暂不支持手机号注册 / 登录。" />
          <el-form @submit.prevent>
            <el-form-item><el-input v-model="regForm.nickname" placeholder="昵称" size="large" /></el-form-item>
            <el-form-item>
              <div class="code-row">
                <el-input v-model="regForm.email" placeholder="邮箱（不支持一次性邮箱）" size="large" />
                <el-button size="large" :disabled="cooldown > 0" @click="sendCode">
                  {{ cooldown > 0 ? `${cooldown}s` : '发送验证码' }}
                </el-button>
              </div>
            </el-form-item>
            <el-form-item><el-input v-model="regForm.code" placeholder="6 位邮箱验证码" size="large" maxlength="6" /></el-form-item>
            <el-form-item>
              <el-input v-model="regForm.phone" placeholder="手机号（资料收集，不用于验证）" size="large">
                <template #prefix><el-icon><Iphone /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item><el-input v-model="regForm.password" type="password" placeholder="密码（至少 8 位）" size="large" show-password /></el-form-item>
            <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doRegister">注 册</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { Trophy, Message, Lock, Iphone } from '@element-plus/icons-vue';
import { client } from '../api/client';
import { useAuthStore } from '../stores/auth';

const router = useRouter();
const auth = useAuthStore();
const tab = ref('login');
const loading = ref(false);
const cooldown = ref(0);
const loginForm = reactive({ email: '', password: '' });
const regForm = reactive({ nickname: '', email: '', code: '', phone: '', password: '' });

async function sendCode() {
  if (!regForm.email.includes('@')) return ElMessage.warning('请先输入邮箱');
  const { data } = await client.post('/auth/email/code', { email: regForm.email });
  ElMessage.success(`${data.message}${data.devCode ? `（开发期验证码：${data.devCode}，已自动填入）` : ''}`);
  if (data.devCode) regForm.code = data.devCode;
  cooldown.value = 60;
  const timer = setInterval(() => {
    cooldown.value--;
    if (cooldown.value <= 0) clearInterval(timer);
  }, 1000);
}

async function doLogin() {
  loading.value = true;
  try {
    await auth.login(loginForm.email, loginForm.password);
    ElMessage.success('登录成功');
    router.push('/');
  } finally {
    loading.value = false;
  }
}

async function doRegister() {
  loading.value = true;
  try {
    const { data } = await client.post('/auth/register', regForm);
    auth.token = data.accessToken;
    auth.user = data.user;
    localStorage.setItem('saiji_token', data.accessToken);
    localStorage.setItem('saiji_user', JSON.stringify(data.user));
    ElMessage.success(`注册成功（${data.emailCheck.message}）`);
    router.push('/');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 20px; background: var(--hero-bg); }
.login-card { width: 430px; max-width: 100%; background: var(--surface); border-radius: 18px; padding: 30px 32px 26px; box-shadow: var(--shadow-lg); }
.brand { text-align: center; margin-bottom: 18px; }
.mark { width: 44px; height: 44px; border-radius: 12px; background: var(--grad); display: inline-flex; align-items: center; justify-content: center; color: #fff; margin-bottom: 10px; }
.brand h1 { font-size: 18px; margin-bottom: 4px; }
.brand p { color: var(--ink-2); font-size: 12.5px; }
.notice { margin-bottom: 14px; }
.code-row { display: flex; gap: 8px; width: 100%; }
/* ═══════════ 手机端适配 ═══════════ */
@media (max-width: 768px) {
  .login-card { width: 100%; border-radius: 14px; padding: 22px 18px 20px; }
}
</style>
