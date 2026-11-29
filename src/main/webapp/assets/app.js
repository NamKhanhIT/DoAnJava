// Tăng cường nhỏ cho JSP; mọi thao tác vẫn chạy được khi tắt JavaScript.
(() => {
  const shell = document.getElementById('shell');
  // Ngăn kéo menu trên điện thoại: đồng bộ aria-expanded của nút mở.
  function setDrawer(open) {
    shell?.classList.toggle('nav-open', open);
    document.querySelector('[data-toggle-sidebar]')?.setAttribute('aria-expanded', String(open));
  }
  document.addEventListener('click', (event) => {
    const eye = event.target.closest('[data-toggle-password]');
    if (eye) {
      const field = document.getElementById(eye.dataset.togglePassword);
      const show = field.type === 'password';
      field.type = show ? 'text' : 'password';
      eye.textContent = show ? 'Ẩn' : 'Hiện';
      eye.setAttribute('aria-pressed', String(show));
      eye.setAttribute('aria-label', show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
      return;
    }
    if (event.target.closest('[data-toggle-sidebar]')) setDrawer(!shell?.classList.contains('nav-open'));
    else if (event.target.closest('[data-close-sidebar]')) setDrawer(false);
  });

  // Phím "/" đưa con trỏ vào ô tìm kiếm; Esc đóng điều hướng trên màn hẹp.
  document.addEventListener('keydown', (event) => {
    const typing = event.target.closest('input, textarea, select, [contenteditable]');
    if (event.key === '/' && !typing) {
      const box = document.querySelector('[data-hotkey="/"]');
      if (box) { event.preventDefault(); box.focus(); }
    }
    if (event.key === 'Escape') { setDrawer(false); closeFlyouts(); }
  });

  // Hỏi lại trước thao tác khó hoàn tác.
  document.addEventListener('submit', (event) => {
    const submitter = event.submitter;
    const message = submitter?.dataset.confirm || event.target.dataset.confirm;
    if (message && !window.confirm(message)) { event.preventDefault(); return; }
    // Chặn gửi hai lần cùng một commandId.
    if (event.target.method === 'post' && !event.defaultPrevented) {
      event.target.querySelectorAll('button[type=submit]').forEach((button) => {
        setTimeout(() => { button.disabled = true; }, 0);
      });
    }
  });

  // Lưới giờ của lịch mở ở quanh giờ hiện tại (hoặc 07:00) thay vì nửa đêm; mỗi hàng 15 phút cao 12px.
  document.querySelectorAll('.tg-body[data-scroll-row]').forEach((body) => {
    const row = Math.max(1, Number(body.dataset.scrollRow) || 1);
    body.scrollTop = (row - 1) * 12;
  });

  // Bộ lọc tự áp dụng khi đổi lựa chọn.
  document.querySelectorAll('[data-autosubmit] select').forEach((select) => {
    select.addEventListener('change', () => select.form.requestSubmit());
  });
  // Menu chia nhóm (Đợt 0). Nhóm là <details> nên vẫn mở được khi tắt JavaScript.
  // Nhớ menu thu gọn và các nhóm đang mở trên máy này; khi thu gọn, nhóm mở thành bảng nổi.
  const store = {
    get(key, fallback) { try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; } },
    set(key, value) { try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* chế độ riêng tư */ } },
  };
  const groups = [...document.querySelectorAll('.menu .grp')];
  const fold = document.querySelector('[data-fold]');
  function closeFlyouts(except) {
    if (!shell?.classList.contains('mini')) return;
    groups.forEach((g) => { const d = g.querySelector('details'); if (d && d !== except) d.open = false; });
  }
  function setMini(mini) {
    shell?.classList.toggle('mini', mini);
    if (fold) {
      fold.setAttribute('aria-expanded', String(!mini));
      fold.querySelector('.lbl').textContent = mini ? 'Mở rộng menu' : 'Thu gọn menu';
      fold.querySelector('use')?.setAttribute('href', mini ? '#i-right' : '#i-left');
    }
    if (mini) closeFlyouts();
  }
  if (shell && groups.length) {
    const opened = new Set(store.get('menuOpen', []));
    groups.forEach((g) => {
      const d = g.querySelector('details');
      if (opened.has(g.dataset.group)) d.open = true;
      d.addEventListener('toggle', () => {
        if (shell.classList.contains('mini')) { if (d.open) closeFlyouts(d); return; }
        const keys = new Set(store.get('menuOpen', []));
        if (d.open) keys.add(g.dataset.group); else keys.delete(g.dataset.group);
        store.set('menuOpen', [...keys]);
      });
    });
    // Thu gọn chỉ áp dụng trên màn rộng; trên điện thoại menu là ngăn kéo đầy đủ.
    setMini(store.get('menuMini', false) === true && window.matchMedia('(min-width: 768px)').matches);
    fold?.addEventListener('click', () => { const mini = !shell.classList.contains('mini'); store.set('menuMini', mini); setMini(mini); });
    document.addEventListener('click', (event) => { if (!event.target.closest('.menu .grp')) closeFlyouts(); });
  }
})();
