<template>
  <router-view />
</template>

<style>
/* ═══════════ 主题系统：三套配色，html[data-theme] 切换，Element Plus 变量同步映射 ═══════════ */

html[data-theme='sky'], :root {
  --brand: #2563eb; --brand-deep: #1d4ed8; --brand-soft: #eff6ff; --brand-soft-2: #dbeafe; --brand-border: #bfdbfe;
  --grad: linear-gradient(135deg, #1e40af, #2563eb 55%, #3b82f6);
  --page: #f5f7fb; --surface: #ffffff; --line: #e6eaf2; --line-2: #eef1f7;
  --ink: #0f172a; --ink-2: #475569; --ink-3: #94a3b8;
  --soft-neutral: #f1f4f9; --topbar-bg: rgba(255, 255, 255, 0.9);
  --hero-bg: radial-gradient(1000px 460px at 88% -20%, rgba(96, 165, 250, 0.35), transparent 60%), linear-gradient(135deg, #1e3a8a, #1d4ed8 55%, #2563eb);
  --shadow-lg: 0 16px 44px rgba(15, 23, 42, 0.14);
  --ok: #047857; --ok-soft: #ecfdf5;
  --warn: #b45309; --warn-soft: #fdf3df;
  --danger: #dc2626; --danger-soft: #fef2f2;
  --side-bg: #131a2b; --side-ink: #e7ecf6; --side-ink-2: #8b96b0; --side-hover: rgba(255,255,255,0.05); --side-active: rgba(37,99,235,0.22);
  --el-color-primary: #2563eb; --el-color-primary-dark-2: #1d4ed8;
  --el-color-primary-light-3: #5b8def; --el-color-primary-light-5: #8aaaf4;
  --el-color-primary-light-7: #bac8f9; --el-color-primary-light-9: #e7eefc;
}

html[data-theme='celadon'] {
  --brand: #0f766e; --brand-deep: #115e59; --brand-soft: #f0fdfa; --brand-soft-2: #ccfbf1; --brand-border: #99f6e4;
  --grad: linear-gradient(135deg, #134e4a, #0f766e 55%, #14b8a6);
  --page: #f6f8f7; --surface: #ffffff; --line: #e5ebe8; --line-2: #eef3f0;
  --ink: #16221f; --ink-2: #495b57; --ink-3: #93a5a0;
  --soft-neutral: #eff3f1; --topbar-bg: rgba(255, 255, 255, 0.9);
  --hero-bg: radial-gradient(1000px 460px at 88% -20%, rgba(45, 212, 191, 0.3), transparent 60%), linear-gradient(135deg, #0f3d3a, #0f766e 55%, #14b8a6);
  --shadow-lg: 0 16px 44px rgba(15, 42, 39, 0.16);
  --ok: #047857; --ok-soft: #ecfdf5;
  --warn: #b45309; --warn-soft: #fdf3df;
  --danger: #dc2626; --danger-soft: #fef2f2;
  --side-bg: #10201d; --side-ink: #e6f2ef; --side-ink-2: #8aa39d; --side-hover: rgba(255,255,255,0.05); --side-active: rgba(20,184,166,0.2);
  --el-color-primary: #0f766e; --el-color-primary-dark-2: #115e59;
  --el-color-primary-light-3: #47938c; --el-color-primary-light-5: #7ab3ac;
  --el-color-primary-light-7: #acd4cf; --el-color-primary-light-9: #def0ed;
}

html.dark[data-theme='dark'] {
  --brand: #2dd4bf; --brand-deep: #5eead4; --brand-soft: rgba(45, 212, 191, 0.1); --brand-soft-2: rgba(45, 212, 191, 0.16); --brand-border: rgba(45, 212, 191, 0.35);
  --grad: linear-gradient(135deg, #0e766e, #14b8a6 60%, #2dd4bf);
  --page: #0b1220; --surface: #111a2c; --line: #22304d; --line-2: #1a2540;
  --ink: #e6ebf5; --ink-2: #9aa7bd; --ink-3: #64748b;
  --soft-neutral: #182338; --topbar-bg: rgba(17, 26, 44, 0.9);
  --hero-bg: radial-gradient(1000px 460px at 88% -20%, rgba(45, 212, 191, 0.18), transparent 60%), linear-gradient(135deg, #0c1626, #0f3d3a 55%, #115e59);
  --shadow-lg: 0 16px 44px rgba(0, 0, 0, 0.5);
  --ok: #34d399; --ok-soft: rgba(52, 211, 153, 0.12);
  --warn: #fbbf24; --warn-soft: rgba(251, 191, 36, 0.12);
  --danger: #f87171; --danger-soft: rgba(248, 113, 113, 0.12);
  --side-bg: #0a101d; --side-ink: #e6ebf5; --side-ink-2: #7c88a3; --side-hover: rgba(255,255,255,0.04); --side-active: rgba(45,212,191,0.16);
  --el-color-primary: #2dd4bf; --el-color-primary-dark-2: #5eead4;
  --el-color-primary-light-3: #26a59a; --el-color-primary-light-5: #1f8379;
  --el-color-primary-light-7: #176259; --el-color-primary-light-9: #103f39;
  --el-bg-color: #111a2c; --el-bg-color-page: #0b1220; --el-bg-color-overlay: #16213a;
  --el-text-color-primary: #e6ebf5; --el-text-color-regular: #9aa7bd; --el-text-color-secondary: #64748b;
  --el-border-color: #22304d; --el-border-color-light: #1a2540; --el-border-color-lighter: #16203a;
  --el-fill-color-blank: #111a2c; --el-fill-color-light: #182338; --el-fill-color: #1a2740;
  --el-mask-color: rgba(2, 6, 17, 0.7);
}

/* ═══════════ 全局基础 ═══════════ */
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: 'PingFang SC', 'HarmonyOS Sans SC', 'Microsoft YaHei UI', 'Microsoft YaHei', system-ui, sans-serif;
  background: var(--page);
  color: var(--ink);
  font-size: 14px;
  line-height: 1.65;
}
html { transition: background-color 0.25s ease; }
body, .el-card, .el-pagination { transition: background-color 0.25s ease, border-color 0.25s ease, color 0.25s ease; }
.el-card { --el-card-bg-color: var(--surface); border-radius: 14px; border-color: var(--line); }
.el-table { --el-table-bg-color: var(--surface); --el-table-tr-bg-color: var(--surface); --el-table-header-bg-color: var(--soft-neutral); --el-table-border-color: var(--line-2); }
.el-dialog { --el-dialog-bg-color: var(--surface); border-radius: 16px; }
a { color: var(--brand); text-decoration: none; }
::selection { background: var(--brand-soft-2); }
::-webkit-scrollbar { width: 10px; height: 10px; }
::-webkit-scrollbar-thumb { background: var(--ink-3); border-radius: 6px; opacity: 0.4; }
::-webkit-scrollbar-track { background: transparent; }
</style>
