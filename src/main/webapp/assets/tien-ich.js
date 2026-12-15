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
      if (value.length >= 6) start = 0;
      const part = value.slice(0, 6 - start);
      for (let i = 0; i < part.length; i++) cells[start + i].value = part[i];
      sync();
      cells[Math.min(start + part.length, 5)].select();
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
      cell.addEventListener('input', () => {
        const value = digits(cell.value);
        cell.value = '';
        if (value) put(i, value);
        else sync();
      });
      cell.addEventListener('paste', event => {
        event.preventDefault();
        put(i, event.clipboardData.getData('text'));
      });
      cell.addEventListener('keydown', event => {
        if (event.key === 'Backspace' && !cell.value && i) {
          event.preventDefault();
          cells[i - 1].value = '';
          cells[i - 1].select();
          sync();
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
    code.form.addEventListener('submit', sync);
    put(0, code.value);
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
