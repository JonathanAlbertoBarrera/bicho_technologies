export type Theme = 'system' | 'light' | 'dark';
const key = 'bicho.workspace.theme';

export function readTheme(): Theme {
  try {
    const saved = localStorage.getItem(key);
    return saved === 'light' || saved === 'dark' ? saved : 'system';
  } catch {
    return 'system';
  }
}

export function saveTheme(theme: Theme) {
  try { localStorage.setItem(key, theme); } catch { /* Keep the preference for this page. */ }
}
