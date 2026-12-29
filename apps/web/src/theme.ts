export const THEMES = [
  { id: 'sky', name: '晴空蓝', desc: '清爽经典蓝' },
  { id: 'celadon', name: '青瓷绿', desc: '沉静青绿' },
  { id: 'dark', name: '暗夜', desc: '深色模式' },
] as const;

export type ThemeId = (typeof THEMES)[number]['id'];

export function applyTheme(id: ThemeId | string) {
  const html = document.documentElement;
  html.dataset.theme = id;
  html.classList.toggle('dark', id === 'dark');
  html.style.colorScheme = id === 'dark' ? 'dark' : 'light';
  localStorage.setItem('saiji_theme', id);
}

export function currentTheme(): string {
  return localStorage.getItem('saiji_theme') || 'sky';
}

export function initTheme() {
  applyTheme(currentTheme());
}
