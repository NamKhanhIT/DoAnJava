// Tăng cường nhỏ cho JSP; mọi thao tác vẫn chạy được khi tắt JavaScript.
(() => {
  const shell = document.getElementById('shell');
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
    if (event.target.closest('[data-toggle-sidebar]')) shell?.classList.toggle('sb-open');
    else if (event.target.closest('[data-close-sidebar]')) shell?.classList.remove('sb-open');
  });

  // Phím "/" đưa con trỏ vào ô tìm kiếm; Esc đóng điều hướng trên màn hẹp.
  document.addEventListener('keydown', (event) => {
    const typing = event.target.closest('input, textarea, select, [contenteditable]');
    if (event.key === '/' && !typing) {
      const box = document.querySelector('[data-hotkey="/"]');
      if (box) { event.preventDefault(); box.focus(); }
    }
    if (event.key === 'Escape') shell?.classList.remove('sb-open');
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
})();
