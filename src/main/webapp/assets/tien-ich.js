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
      const last = cells[start + part.length - 1];
      last.focus({preventScroll: true});
      last.setSelectionRange(1, 1);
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
        // Chỉ chuyển khi nhận số tiếp theo. Chọn lại ô để sửa tại chỗ.
        const append = cell.value && cell.selectionStart === 1 && event.data.length === 1;
        if (append && (!cells[i + 1] || cells[i + 1].value)) return;
        put(append ? i + 1 : i, event.data);
      });
      cell.addEventListener('input', event => {
        // Dự phòng cho tự điền và bàn phím không cho hủy beforeinput.
        const value = digits(cell.value);
        if (value.length === 2 && event.data?.length === 1) {
          cell.value = value[0];
          if (cells[i + 1] && !cells[i + 1].value) put(i + 1, value[1]);
          return;
        }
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
        } else if (event.key === 'Backspace' && !cell.value && i) {
          event.preventDefault();
          cells[i - 1].value = '';
          cells[i - 1].focus();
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
    document.getElementById('code-hint').textContent =
      'Nhập liên tiếp hoặc dán cả 6 số. Chọn một ô để sửa số trong ô đó.';
    code.form.addEventListener('submit', sync);
    if (code.value) put(0, code.value);
    else cells[0].focus();
  }

  const copyBrief = document.querySelector('[data-copy-brief]');
  copyBrief?.addEventListener('click', async () => {
    const box = copyBrief.closest('.doc-brief');
    const text = box.querySelector('textarea');
    const status = box.querySelector('[role=status]');
    try {
      await navigator.clipboard.writeText(text.value);
      status.textContent = 'Đã sao chép.';
    } catch {
      text.select();
      status.textContent = 'Hãy sao chép phần văn bản đã chọn.';
    }
  });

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
