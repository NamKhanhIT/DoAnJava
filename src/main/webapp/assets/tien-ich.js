(() => {
  const code = document.querySelector('[data-otp]');
  if (code) {
    // Giữ trường gốc cho trình duyệt không chạy JS và cho hợp đồng POST của Servlet.
    const group = document.createElement('div');
    group.className = 'otp-boxes';
    group.setAttribute('role', 'group');
    group.setAttribute('aria-label', 'Mã xác thực gồm 6 chữ số');
    const cells = [];
    const sync = () => { code.value = cells.map(cell => cell.value).join(''); };
    const digits = text => text.replace(/[^0-9]/g, '');
    function put(start, raw) {
      const value = digits(raw);
      if (!value) return;
      if (value.length >= 6) start = 0;
      const part = value.slice(0, 6 - start);
      for (let i = 0; i < part.length; i++) cells[start + i].value = part[i];
      sync();
    }
    for (let i = 0; i < 6; i++) {
      const cell = document.createElement('input');
      cell.type = 'text';
      cell.id = 'otp-' + i;
      cell.inputMode = 'numeric';
      cell.autocomplete = i ? 'off' : 'one-time-code';
      cell.required = true;
      cell.pattern = '[0-9]';
      cell.maxLength = 6;
      cell.setAttribute('aria-label', 'Chữ số ' + (i + 1) + ' trên 6');
      cell.setAttribute('aria-describedby', 'code-hint');
      cell.addEventListener('focus', () => cell.select());
      cell.addEventListener('click', () => cell.select());
      cell.addEventListener('beforeinput', event => {
        if (!event.cancelable || event.inputType !== 'insertText' || !event.data) return;
        event.preventDefault();
        // Một phím chỉ thay đổi một ô, kể cả khi con trỏ nằm sau số cũ.
        put(i, event.data);
      });
      cell.addEventListener('input', event => {
        // Dự phòng cho tự điền và bàn phím không cho hủy beforeinput.
        const value = digits(event.data || cell.value);
        cell.value = '';
        if (value) put(i, value);
        else sync();
      });
      cell.addEventListener('paste', event => {
        event.preventDefault();
        put(i, event.clipboardData.getData('text'));
      });
      cell.addEventListener('keydown', event => {
        if (event.repeat && /^[0-9]$/.test(event.key)) {
          event.preventDefault();
        } else if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
          event.preventDefault();
          cells[i + (event.key === 'ArrowLeft' ? -1 : 1)]?.select();
        }
      });
      group.append(cell);
      cells.push(cell);
    }
    document.querySelector('label[for="code"]').htmlFor = cells[0].id;
    code.type = 'hidden';
    code.after(group);
    document.getElementById('code-hint').textContent =
      'Chọn từng ô, dùng Tab hoặc phím mũi tên để chuyển ô. Bạn cũng có thể dán cả 6 số.';
    code.form.addEventListener('submit', sync);
    if (code.value) put(0, code.value);
    else cells[0].focus();
  }

  const panel = document.querySelector('.bell-panel');
  if (panel) {
    document.addEventListener('click', event => {
      if (!panel.contains(event.target)) panel.open = false;
    });
    document.addEventListener('keydown', event => {
      if (event.key === 'Escape' && panel.open) {
        panel.open = false;
        panel.querySelector('summary').focus();
      }
    });
  }

  const popup = document.querySelector('[data-success]');
  if (popup) {
    const close = () => popup.remove();
    popup.querySelector('button').addEventListener('click', close);
    setTimeout(close, 4500);
    window.addEventListener('pagehide', close, {once:true});
  }
})();
