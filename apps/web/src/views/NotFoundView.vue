<template>
  <div class="nf">
    <svg class="nf-art" viewBox="0 0 200 120" aria-hidden="true">
      <circle cx="52" cy="60" r="30" fill="var(--brand-soft)" />
      <circle cx="148" cy="60" r="30" fill="var(--brand-soft-2)" />
      <path d="M52 30 A30 30 0 0 1 52 90" fill="none" stroke="var(--brand)" stroke-width="4" stroke-linecap="round" />
      <path d="M148 30 A30 30 0 0 0 148 90" fill="none" stroke="var(--brand)" stroke-width="4" stroke-linecap="round" />
      <circle cx="100" cy="60" r="10" fill="none" stroke="var(--warn)" stroke-width="4" stroke-dasharray="8 6" />
    </svg>
    <h1>404</h1>
    <p class="tip">页面不存在或已被下架，可能只是链接打错了</p>
    <div class="ops">
      <el-button type="primary" round @click="$router.replace('/')">返回首页</el-button>
      <el-button round @click="$router.replace('/competitions')">逛逛竞赛库</el-button>
    </div>
  </div>
</template>

<style scoped>
.nf { min-height: 62vh; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; padding: 40px 20px; }
.nf-art { width: 190px; height: 115px; margin-bottom: 6px; }
.nf h1 { font-size: 56px; font-weight: 800; letter-spacing: .06em; color: var(--ink); line-height: 1; }
.tip { color: var(--ink-3); font-size: 14px; margin: 10px 0 22px; }
.ops { display: flex; gap: 12px; }

@media (max-width: 768px) {
  .nf h1 { font-size: 44px; }
}
</style>
