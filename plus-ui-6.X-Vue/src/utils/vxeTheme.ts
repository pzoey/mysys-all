import { VxeUI } from 'vxe-pc-ui';

/**
 * VXE 的暗色变量挂在 data-vxe-ui-theme 上，不会跟着 html.dark 走。
 * 这里只同步现有暗色开关，不另建一套主题。
 */
export const syncVxeTheme = () => {
  if (typeof document === 'undefined') {
    return;
  }
  const dark = document.documentElement.classList.contains('dark');
  VxeUI.setTheme(dark ? 'dark' : 'light');
};

export const bindVxeTheme = () => {
  syncVxeTheme();
  if (typeof document === 'undefined' || typeof MutationObserver === 'undefined') {
    return;
  }
  const observer = new MutationObserver(() => {
    syncVxeTheme();
  });
  observer.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
};
