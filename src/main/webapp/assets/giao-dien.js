// Giao diện chọn ở trang Cấu hình (sáng/tối/theo hệ thống, cỡ chữ, phông chữ) và menu thu gọn, lưu trên máy này.
// Tệp nạp trong <head> không có defer để áp dụng trước khi trang hiện ra, tránh nháy màu sáng.
(() => {
  const root = document.documentElement;
  const dark = window.matchMedia('(prefers-color-scheme: dark)');
  const get = (key, fallback) => { try { return localStorage.getItem('ui.' + key) || fallback; } catch { return fallback; } };
  const menuMini = () => { try { return localStorage.getItem('menuMini') === 'true'; } catch { return false; } };
  function apply() {
    const theme = get('theme', 'sang');
    root.dataset.theme = theme === 'he-thong' ? (dark.matches ? 'toi' : 'sang') : theme;
    root.dataset.co = get('co', 'vua');
    root.dataset.font = get('font', 'mac-dinh');
    root.classList.toggle('mini', menuMini());
  }
  apply();
  dark.addEventListener('change', apply);   // "Theo hệ thống": đổi ngay khi máy chuyển sáng/tối
  window.giaoDien = { get, apply };
})();
