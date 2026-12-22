(() => {
  // Ô mã chỉ nhận chữ số, kể cả khi dán hoặc dùng bộ gõ tiếng Việt
  document.addEventListener('input', (e) => {
    if (!e.target.matches('[data-chi-so]') || e.isComposing) return;
    const so = e.target.value.replace(/[^0-9]/g, '');
    if (so !== e.target.value) e.target.value = so;
  });
  document.addEventListener('compositionend', (e) => {
    if (e.target.matches('[data-chi-so]')) e.target.value = e.target.value.replace(/[^0-9]/g, '');
  });

  const code = document.querySelector('[data-otp]');
  if (code) {
    // Bộ gõ có thể giữ nhiều chữ số trong một lần soạn. Chỉ chia ô hiển thị.
    const group = document.createElement('div');
    group.className = 'otp-boxes';
    code.before(group);
    group.append(code);
    const cells = Array.from({length: 6}, () => {
      const cell = document.createElement('span');
      cell.setAttribute('aria-hidden', 'true');
      group.append(cell);
      return cell;
    });
    const digits = text => text.replace(/[^0-9]/g, '').slice(0, cells.length);
    function render() {
      const value = digits(code.value);
      const active = Math.min(code.selectionStart, value.length, cells.length - 1);
      cells.forEach((cell, i) => {
        cell.textContent = value[i] || '';
        cell.classList.toggle('current', i === active);
        cell.classList.toggle('selected', i >= code.selectionStart && i < code.selectionEnd);
      });
    }
    function normalize() {
      const value = digits(code.value);
      if (value !== code.value) {
        const pos = digits(code.value.slice(0, code.selectionStart)).length;
        code.value = value;
        code.setSelectionRange(pos, pos);
      }
      render();
    }
    let held = null;
    code.addEventListener('keydown', event => {
      if (event.isComposing || event.ctrlKey || event.metaKey || event.altKey) return;
      if (/^[0-9]$/.test(event.key)) {
        if (event.repeat) event.preventDefault();
        else held = {digit: event.key, received: false};
      }
    });
    code.addEventListener('keyup', () => { held = null; });
    code.addEventListener('blur', () => { held = null; });
    code.addEventListener('beforeinput', event => {
      if (event.isComposing || event.inputType !== 'insertText') return;
      if (held?.received && event.data === held.digit) event.preventDefault();
    });
    code.addEventListener('input', event => {
      if (event.isComposing) {
        render();
        return;
      }
      if (held && event.data === held.digit) held.received = true;
      normalize();
    });
    code.addEventListener('compositionend', normalize);
    code.addEventListener('selectionchange', render);
    code.addEventListener('click', event => {
      const index = cells.findIndex(cell => event.clientX <= cell.getBoundingClientRect().right);
      const pos = Math.min(index < 0 ? cells.length - 1 : index, code.value.length);
      code.setSelectionRange(pos, Math.min(pos + 1, code.value.length));
      render();
    });
    code.addEventListener('paste', event => {
      event.preventDefault();
      const value = digits(event.clipboardData.getData('text'));
      if (!value) return;
      if (value.length === cells.length) code.value = value;
      else code.setRangeText(value, code.selectionStart, code.selectionEnd, 'end');
      normalize();
    });
    document.getElementById('code-hint').textContent =
      'Gõ từng số để tự chuyển sang ô tiếp theo hoặc dán cả 6 số.';
    normalize();
    code.focus();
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

  // Chuông và menu người dùng: bấm ra ngoài hoặc Esc thì đóng
  document.querySelectorAll('.bell-panel, .me-menu').forEach(panel => {
    document.addEventListener('click', event => {
      if (!panel.contains(event.target)) panel.open = false;
    });
    document.addEventListener('keydown', event => {
      if (event.key === 'Escape' && panel.open) {
        panel.open = false;
        panel.querySelector('summary').focus();
      }
    });
  });

  // Bấm công tắc xong thì trang giữ nguyên chỗ đang xem
  document.querySelectorAll('[data-cong-tac]').forEach(form => form.addEventListener('submit', () => {
    sessionStorage.setItem('cong-tac', JSON.stringify([form.querySelector('.tgl').id, scrollY]));
  }));
  const vuaBam = JSON.parse(sessionStorage.getItem('cong-tac') || 'null');
  if (vuaBam) {
    sessionStorage.removeItem('cong-tac');
    document.getElementById(vuaBam[0])?.focus({preventScroll: true});
    scrollTo(0, vuaBam[1]);
  }

  // Thông báo nổi: thành công tự đóng, lỗi để lâu hơn cho kịp đọc
  function henDong(bao, giay) {
    const close = () => bao.remove();
    bao.querySelector('button').addEventListener('click', close);
    setTimeout(close, giay * 1000);
    window.addEventListener('pagehide', close, {once:true});
  }
  window.thongBao = (chu, loi) => {
    document.querySelectorAll('.bao').forEach(cu => cu.remove());
    const bao = document.createElement('div');
    bao.className = loi ? 'bao hong' : 'bao tot';
    bao.setAttribute('role', loi ? 'alert' : 'status');
    bao.innerHTML = `<svg class="ic" aria-hidden="true"><use href="#${loi ? 'i-alert' : 'i-ok-circle'}"/></svg><span></span>
      <button type="button" aria-label="Đóng thông báo"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button>`;
    bao.querySelector('span').textContent = chu;
    document.body.append(bao);
    henDong(bao, loi ? 9 : 5);
  };
  const popup = document.querySelector('[data-success]');
  if (popup) henDong(popup, 5);
})();
