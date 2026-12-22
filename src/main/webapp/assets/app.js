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

  let closeActivePicker = () => {};

  // Phím "/" đưa con trỏ vào ô tìm kiếm; Esc đóng điều hướng trên màn hẹp và hộp chọn ngày giờ.
  document.addEventListener('keydown', (event) => {
    const typing = event.target.closest('input, textarea, select, [contenteditable]');
    if (event.key === '/' && !typing) {
      const box = document.querySelector('[data-hotkey="/"]');
      if (box) { event.preventDefault(); box.focus(); }
    }
    if (event.key === 'Escape') { setDrawer(false); closeActivePicker(true); }
  });

  // Khung trượt: mở theo phần #ten trong địa chỉ, đóng thì bỏ phần đó đi
  function moKhungTruot() {
    const khung = location.hash.length > 1 && document.getElementById(location.hash.slice(1));
    if (khung?.matches?.('dialog.truot') && !khung.open) khung.showModal();
  }
  document.querySelectorAll('dialog.truot').forEach((khung) => {
    khung.addEventListener('close', () => { if (location.hash === '#' + khung.id) history.replaceState(null, '', location.pathname + location.search); });
    khung.addEventListener('click', (event) => {
      if (event.target === khung || event.target.closest('[data-dong-truot]')) { event.preventDefault(); khung.close(); }
    });
  });
  // Bấm lại đúng liên kết vừa đóng thì địa chỉ không đổi nên phải tự mở
  document.addEventListener('click', (event) => {
    const link = event.target.closest('a[href^="#"]');
    if (link && document.getElementById(link.hash.slice(1))?.matches('dialog.truot')) setTimeout(moKhungTruot, 0);
  });
  window.addEventListener('hashchange', moKhungTruot);
  moKhungTruot();

  // Hỏi lại trước thao tác khó hoàn tác và kiểm tra tối thiểu khi lưu bản nháp.
  document.addEventListener('submit', (event) => {
    const submitter = event.submitter;
    if (submitter?.name === 'save' && submitter.value === 'draft') {
      const titleInput = event.target.querySelector('#title');
      if (titleInput && !titleInput.value.trim()) {
        event.preventDefault();
        titleInput.focus();
        titleInput.reportValidity?.();
        return;
      }
    }
    const message = submitter?.dataset.confirm || event.target.dataset.confirm;
    if (message && !window.confirm(message)) { event.preventDefault(); return; }
    if (event.target.method !== 'post' || event.defaultPrevented) return;
    // Chặn gửi hai lần cùng một commandId.
    const nut = [...event.target.querySelectorAll('button[type=submit]')].filter((button) => !button.disabled);
    setTimeout(() => nut.forEach((button) => { button.disabled = true; button.dataset.dangGui = ''; }), 0);
    // Form nghiệp vụ gửi ngầm: có lỗi thì báo ngay trên trang, không mất chữ đã nhập
    if (!event.target.elements.commandId || event.target.dataset.guiThuong !== undefined) return;
    const duLieu = new FormData(event.target, submitter);
    if (/^(re)?invite/.test(duLieu.get('action'))) return;   // trang kết quả mời hiện liên kết một lần
    event.preventDefault();
    guiNgam(event.target, duLieu).catch((loi) => {
      nut.forEach((button) => { button.disabled = false; });
      window.thongBao(loi.message, true);
    });
  });

  async function guiNgam(form, duLieu) {
    // Chỉ gửi kiểu có tệp khi thật sự có tệp
    const coTep = [...duLieu.values()].some((o) => o instanceof File && o.size > 0);
    if (!coTep) [...duLieu.keys()].forEach((ten) => { if (duLieu.get(ten) instanceof File) duLieu.delete(ten); });
    let traLoi;
    try {
      traLoi = await fetch(form.getAttribute('action'), {method: 'POST', headers: {'X-Gui-Ngam': '1'}, body: coTep ? duLieu : new URLSearchParams(duLieu)});
    } catch { throw new Error('Chưa gửi được. Hãy kiểm tra kết nối mạng rồi thử lại.'); }
    if (traLoi.redirected) { location.assign(traLoi.url); return; }   // hết phiên, về trang đăng nhập
    const den = traLoi.headers.get('X-Den');
    if (!den) throw new Error(traLoi.headers.get('X-Loi') ? decodeURIComponent(traLoi.headers.get('X-Loi')) : 'Chưa lưu được thay đổi.');
    const url = new URL(den, location.href);
    // Cùng trang, chỉ khác phần sau dấu # thì phải tự tải lại
    if (url.pathname + url.search === location.pathname + location.search) { history.replaceState(null, '', url); location.reload(); } else location.assign(url);
  }

  // Khi quay lại bằng nút Back/Forward (bfcache), bật lại các nút submit.
  window.addEventListener('pageshow', () => {
    document.querySelectorAll('button[data-dang-gui]').forEach((button) => {
      button.disabled = false;
    });
  });

  // Lịch mở ở quanh giờ hiện tại
  document.querySelectorAll('.tg-body[data-scroll-row]').forEach((body) => {
    const row = Math.max(1, Number(body.dataset.scrollRow) || 1);
    body.scrollTop = (row - 1) * 12;
  });

  // Đổi giao diện là lưu và áp dụng ngay
  const display = document.querySelector('[data-display]');
  if (display && window.giaoDien) {
    const defaults = { theme: 'sang', co: 'vua', font: 'mac-dinh' };
    Object.keys(defaults).forEach((name) => { display.elements[name].value = window.giaoDien.get(name, defaults[name]); });
    display.addEventListener('change', (event) => {
      try { localStorage.setItem('ui.' + event.target.name, event.target.value); } catch { /* trình duyệt chặn lưu: bỏ qua */ }
      window.giaoDien.apply();
    });
  }

  // Bộ lọc tự áp dụng khi đổi lựa chọn.
  document.querySelectorAll('[data-autosubmit] select').forEach((select) => {
    select.addEventListener('change', () => select.form.requestSubmit());
  });
  // Menu chia nhóm. Nhóm là <details> nên vẫn mở được khi tắt JavaScript.
  // Nhớ menu đang thu gọn và nhóm đang mở
  const store = {
    get(key, fallback) { try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; } },
    set(key, value) { try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* chế độ riêng tư */ } },
  };
  const root = document.documentElement;
  const fold = document.querySelector('[data-fold]');
  const isMini = () => root.classList.contains('mini') && window.matchMedia('(min-width: 761px)').matches;
  function setMini(mini) {
    const label = mini ? 'Mở rộng menu' : 'Thu gọn menu';
    root.classList.toggle('mini', mini);
    store.set('menuMini', mini);
    fold.setAttribute('aria-expanded', String(!mini));
    fold.setAttribute('aria-label', label);
    fold.title = label;
  }
  if (fold) {
    const opened = new Set(store.get('menuOpen', []));
    document.querySelectorAll('.menu .grp').forEach((group) => {
      const details = group.querySelector('details');
      if (opened.has(group.dataset.group)) details.open = true;
      details.querySelector('summary').addEventListener('click', (event) => {
        if (!isMini()) return;
        event.preventDefault();
        setMini(false);
        details.open = true;
      });
      details.addEventListener('toggle', () => {
        const keys = new Set(store.get('menuOpen', []));
        if (details.open) keys.add(group.dataset.group); else keys.delete(group.dataset.group);
        store.set('menuOpen', [...keys]);
      });
    });
    if (isMini()) setMini(true);
    fold.addEventListener('click', () => setMini(!isMini()));
  }

  // Báo lỗi ô nhập sau khi người dùng đã gõ
  const validatedForms = [...document.querySelectorAll('form[data-validate-after]')];
  if (validatedForms.length) {
    const nativeUserInvalid = CSS.supports('selector(:user-invalid)');
    const dirtyState = new WeakMap();
    const flagged = new WeakSet();
    const announced = new WeakSet();
    const announcer = document.createElement('div');
    announcer.setAttribute('aria-live', 'polite');
    announcer.className = 'sr-only';
    document.body.append(announcer);
    let announceTimer;
    let announcedField;

    const linkError = (el, shown) => {
      const errorId = el.dataset.error;
      if (!errorId) return;
      const ids = (el.getAttribute('aria-describedby') || '').split(/\s+/).filter((id) => id && id !== errorId);
      if (shown) ids.push(errorId);
      if (ids.length) el.setAttribute('aria-describedby', ids.join(' '));
      else el.removeAttribute('aria-describedby');
    };

    const announceError = (el) => {
      const error = el.dataset.error ? document.getElementById(el.dataset.error) : null;
      if (!error) return;
      const label = el.labels?.[0] ? `${el.labels[0].textContent.trim()}: ` : '';
      clearTimeout(announceTimer);
      announcer.textContent = '';
      announcedField = el;
      announceTimer = setTimeout(() => {
        announcer.textContent = label + error.textContent.replace(/\s+/g, ' ').trim();
      }, 500);
    };

    const checkPasswordMatch = (form) => {
      const pw1 = form.querySelector('#pw1');
      const pw2 = form.querySelector('#pw2');
      if (!pw1 || !pw2) return;
      if (pw2.value && pw2.value !== pw1.value) pw2.setCustomValidity('Hai mật khẩu chưa trùng nhau.');
      else pw2.setCustomValidity('');
    };

    const syncField = (el, announce = false, forceInvalid = null) => {
      if (!el?.matches?.('input, select, textarea')) return;
      const invalid = forceInvalid !== null ? forceInvalid : (nativeUserInvalid ? el.matches(':user-invalid') : el.classList.contains('user-invalid-fallback'));
      if (invalid) {
        if (announce && !announced.has(el)) {
          announceError(el);
          announced.add(el);
        }
        el.setAttribute('aria-invalid', 'true');
        linkError(el, true);
        flagged.add(el);
      } else if (flagged.has(el) || el.getAttribute('aria-invalid') !== 'true') {
        el.setAttribute('aria-invalid', 'false');
        linkError(el, false);
        flagged.delete(el);
        announced.delete(el);
        if (announcedField === el) {
          clearTimeout(announceTimer);
          announcer.textContent = '';
        }
      }
    };

    validatedForms.forEach((form) => {
      form.querySelectorAll('input, select, textarea').forEach((el) => {
        if (el.getAttribute('aria-invalid') !== 'true') el.setAttribute('aria-invalid', 'false');
      });

      const updateFallback = (el, announce) => {
        const isInvalid = !el.validity.valid;
        el.classList.toggle('user-invalid-fallback', isInvalid);
        syncField(el, announce, isInvalid);
      };

      const syncServerError = (el) => {
        const error = el?.dataset?.error ? document.getElementById(el.dataset.error) : null;
        if (!error?.hasAttribute('data-server-err')) return;
        const ok = el.validity.valid;
        error.hidden = ok;
        if (ok) {
          flagged.add(el);
          syncField(el, false, false);
        }
      };

      const syncPartner = (target) => {
        if (target?.id !== 'pw1') return;
        const pw2 = form.querySelector('#pw2');
        if (!pw2 || (!pw2.value && pw2.getAttribute('aria-invalid') !== 'true')) return;
        if (nativeUserInvalid) syncField(pw2, false);
        else if (dirtyState.get(pw2)?.blurred) updateFallback(pw2, false);
      };

      form.addEventListener('blur', (e) => {
        checkPasswordMatch(form);
        syncPartner(e.target);
        if (nativeUserInvalid) {
          syncField(e.target, true);
          return;
        }
        if (!e.target.checkValidity) return;
        const st = dirtyState.get(e.target) || { interacted: false, blurred: false };
        st.blurred = true;
        dirtyState.set(e.target, st);
        if (st.interacted) updateFallback(e.target, true);
      }, true);

      form.addEventListener('input', (e) => {
        checkPasswordMatch(form);
        syncServerError(e.target);
        syncPartner(e.target);
        if (nativeUserInvalid) {
          if (e.target.hasAttribute('aria-invalid')) syncField(e.target);
          return;
        }
        if (!e.target.checkValidity) return;
        const st = dirtyState.get(e.target) || { interacted: false, blurred: false };
        st.interacted = true;
        dirtyState.set(e.target, st);
        if (st.blurred) updateFallback(e.target, false);
      });

      form.addEventListener('invalid', (e) => {
        announced.add(e.target);
        if (nativeUserInvalid) {
          syncField(e.target, false);
        } else {
          dirtyState.set(e.target, { interacted: true, blurred: true });
          updateFallback(e.target, false);
        }
      }, true);

      form.addEventListener('reset', () => {
        setTimeout(() => {
          form.querySelectorAll('input, select, textarea').forEach((el) => {
            dirtyState.delete(el);
            el.classList.remove('user-invalid-fallback');
            syncField(el, false, false);
          });
        });
      });
    });
  }

  // Mục lục tự sáng theo mục đang đọc
  document.querySelectorAll('nav[data-scrollspy]').forEach((toc) => {
    const links = [...toc.querySelectorAll('a[href^="#"]')];
    if (!links.length) return;
    if (CSS.supports('scroll-target-group: auto')) {
      const syncAriaCurrent = () => {
        const current = toc.querySelector('a:target-current');
        links.forEach((link) => link.setAttribute('aria-current', link === current ? 'true' : 'false'));
      };
      syncAriaCurrent();
      document.addEventListener('scrollend', syncAriaCurrent);
      window.addEventListener('hashchange', syncAriaCurrent);
      return;
    }
    const targets = links
      .map((link) => ({ link, el: document.getElementById(link.getAttribute('href').slice(1)) }))
      .filter((item) => item.el);
    if (!targets.length) return;
    const setActive = (activeLink) => {
      links.forEach((link) => {
        const active = link === activeLink;
        link.classList.toggle('target-current', active);
        link.setAttribute('aria-current', active ? 'true' : 'false');
      });
    };
    setActive(targets[0].link);
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          const hit = targets.find((t) => t.el === entry.target);
          if (hit) setActive(hit.link);
        }
      });
    }, { rootMargin: '-20% 0px -65% 0px', threshold: 0 });
    targets.forEach((item) => observer.observe(item.el));
  });

  // Hộp chọn ngày và giờ
  const dateTimeInputs = [...document.querySelectorAll('input[type="date"], input[type="datetime-local"], input[type="time"]')];
  if (dateTimeInputs.length) {
    const SVG_NS = 'http://www.w3.org/2000/svg';
    const DOW_LABELS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];
    const pad2 = (n) => String(n).padStart(2, '0');
    const makeEl = (tag, cls, text) => {
      const el = document.createElement(tag);
      if (cls) el.className = cls;
      if (text !== undefined) el.textContent = text;
      return el;
    };
    const makeBtn = (cls, text, label) => {
      const btn = makeEl('button', cls, text);
      btn.type = 'button';
      if (label) btn.setAttribute('aria-label', label);
      return btn;
    };
    const makeIcon = (id) => {
      const svg = document.createElementNS(SVG_NS, 'svg');
      svg.setAttribute('class', 'ic ic-sm');
      svg.setAttribute('aria-hidden', 'true');
      const use = document.createElementNS(SVG_NS, 'use');
      use.setAttribute('href', `#${id}`);
      svg.append(use);
      return svg;
    };
    const parseDatePart = (raw) => {
      const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(raw || '');
      if (!m) return null;
      const y = Number(m[1]), mo = Number(m[2]), d = Number(m[3]);
      if (mo < 1 || mo > 12 || d < 1 || d > 31) return null;
      return { y, m: mo, d, dateIso: `${m[1]}-${m[2]}-${m[3]}` };
    };
    const parseTimePart = (raw) => {
      const m = /^(\d{2}):(\d{2})(?::\d{2})?$/.exec(raw || '');
      if (!m) return null;
      const h = Number(m[1]), min = Number(m[2]);
      if (h > 23 || min > 59) return null;
      return { h, min, timeIso: `${m[1]}:${m[2]}` };
    };
    const parseVal = (kind, raw) => {
      if (!raw) return null;
      if (kind === 'date') return parseDatePart(raw);
      if (kind === 'time') return parseTimePart(raw);
      const parts = raw.split('T');
      const dp = parseDatePart(parts[0]);
      if (!dp) return null;
      const tp = parseTimePart(parts[1] || '00:00') || { h: 0, min: 0, timeIso: '00:00' };
      return { ...dp, ...tp };
    };
    const formatDateIso = (y, m, d) => `${y}-${pad2(m)}-${pad2(d)}`;
    const formatDisplay = (kind, parsed) => {
      if (!parsed) {
        if (kind === 'time') return 'Chọn giờ';
        return kind === 'datetime-local' ? 'Chọn ngày và giờ' : 'Chọn ngày';
      }
      if (kind === 'time') return `${pad2(parsed.h)}:${pad2(parsed.min)}`;
      const dmy = `${pad2(parsed.d)}/${pad2(parsed.m)}/${parsed.y}`;
      return kind === 'datetime-local' ? `${dmy} · ${pad2(parsed.h)}:${pad2(parsed.min)}` : dmy;
    };
    const getToday = () => {
      try {
        const vn = new Intl.DateTimeFormat('en-CA', {
          timeZone: 'Asia/Ho_Chi_Minh',
          year: 'numeric',
          month: '2-digit',
          day: '2-digit',
        }).format(new Date());
        const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(vn);
        if (m) return { y: Number(m[1]), m: Number(m[2]), d: Number(m[3]), dateIso: vn };
      } catch { /* fallback local Date */ }
      const now = new Date();
      return {
        y: now.getFullYear(),
        m: now.getMonth() + 1,
        d: now.getDate(),
        dateIso: formatDateIso(now.getFullYear(), now.getMonth() + 1, now.getDate()),
      };
    };

    let activePicker = null;
    let suppressDocClose = false;
    closeActivePicker = (restoreFocus = false) => {
      if (!activePicker) return;
      const current = activePicker;
      activePicker = null;
      current.pop.hidden = true;
      current.pop.classList.remove('dp-above', 'dp-align-right');
      current.trigger.setAttribute('aria-expanded', 'false');
      if (restoreFocus) current.trigger.focus();
    };

    document.addEventListener('click', (event) => {
      if (suppressDocClose) {
        suppressDocClose = false;
        return;
      }
      if (activePicker && !activePicker.wrap.contains(event.target)) {
        closeActivePicker(false);
      }
    });

    dateTimeInputs.forEach((input) => {
      if (input.disabled || input.dataset.dpEnhanced) return;
      input.dataset.dpEnhanced = '1';
      const kind = input.type;

      const wrap = makeEl('div', 'dp-wrap');
      input.parentNode.insertBefore(wrap, input);
      wrap.append(input);
      input.classList.add('dp-native');
      input.tabIndex = -1;
      input.setAttribute('aria-hidden', 'true');

      const trigger = makeBtn('dp-trigger');
      trigger.setAttribute('aria-haspopup', 'dialog');
      trigger.setAttribute('aria-expanded', 'false');
      const labelEl = input.labels?.[0];
      const fieldTitle = labelEl ? labelEl.textContent.trim() : (kind === 'time' ? 'Chọn giờ' : 'Chọn ngày');
      trigger.setAttribute('aria-label', fieldTitle);

      const valSpan = makeEl('span', 'dp-val');
      const icSpan = makeEl('span', 'dp-ic');
      icSpan.append(makeIcon(kind === 'time' ? 'i-clock' : 'i-cal'));
      trigger.append(valSpan, icSpan);
      wrap.append(trigger);

      const pop = makeEl('div', kind === 'time' ? 'dp-pop dp-time-only' : 'dp-pop');
      pop.setAttribute('role', 'dialog');
      pop.setAttribute('aria-label', fieldTitle);
      pop.hidden = true;
      pop.addEventListener('click', () => { suppressDocClose = true; }, true);
      wrap.append(pop);

      const todayInfo = getToday();
      let viewYear = todayInfo.y;
      let viewMonth = todayInfo.m;
      let monthSel, yearSel, gridEl, hourSel, minSel, todayBtn, clearBtn;

      const getBounds = () => ({
        min: parseVal(kind, input.getAttribute('min')),
        max: parseVal(kind, input.getAttribute('max')),
      });

      const syncTrigger = () => {
        const parsed = parseVal(kind, input.value);
        valSpan.textContent = formatDisplay(kind, parsed);
        valSpan.classList.toggle('is-empty', !parsed);
        trigger.setAttribute('aria-label', parsed ? `${fieldTitle}: ${valSpan.textContent}` : fieldTitle);
      };

      const commitValue = (nextVal) => {
        if (input.value === nextVal) return;
        input.value = nextVal;
        input.dispatchEvent(new Event('input', { bubbles: true }));
        input.dispatchEvent(new Event('change', { bubbles: true }));
        syncTrigger();
      };

      const clampDateTime = (dateIso, h, min) => {
        const { min: lo, max: hi } = getBounds();
        let nextDate = dateIso, nextH = h, nextMin = min;
        let full = `${nextDate}T${pad2(nextH)}:${pad2(nextMin)}`;
        if (lo) {
          const loFull = `${lo.dateIso}T${pad2(lo.h)}:${pad2(lo.min)}`;
          if (full < loFull) { nextDate = lo.dateIso; nextH = lo.h; nextMin = lo.min; full = loFull; }
        }
        if (hi) {
          const hiFull = `${hi.dateIso}T${pad2(hi.h)}:${pad2(hi.min)}`;
          if (full > hiFull) { nextDate = hi.dateIso; nextH = hi.h; nextMin = hi.min; }
        }
        return { dateIso: nextDate, h: nextH, min: nextMin };
      };

      const clampTime = (h, min) => {
        const { min: lo, max: hi } = getBounds();
        let nextH = h, nextMin = min;
        let t = `${pad2(nextH)}:${pad2(nextMin)}`;
        if (lo && t < lo.timeIso) { nextH = lo.h; nextMin = lo.min; t = lo.timeIso; }
        if (hi && t > hi.timeIso) { nextH = hi.h; nextMin = hi.min; }
        return { h: nextH, min: nextMin };
      };

      const renderCalendar = () => {
        if (kind === 'time') return;
        const parsed = parseVal(kind, input.value);
        // Chưa chọn ngày thì giờ đang hiện chỉ là gợi ý, nên khóa nút Xong để không tưởng là đã lưu.
        doneBtn.disabled = kind === 'datetime-local' && !parsed;
        const selIso = parsed?.dateIso || '';
        const { min: lo, max: hi } = getBounds();
        const minDateIso = lo?.dateIso || '';
        const maxDateIso = hi?.dateIso || '';

        const minY = Math.min(todayInfo.y - 10, viewYear - 2, parsed ? parsed.y - 2 : todayInfo.y, lo ? lo.y : todayInfo.y);
        const maxY = Math.max(todayInfo.y + 10, viewYear + 2, parsed ? parsed.y + 2 : todayInfo.y, hi ? hi.y : todayInfo.y);
        yearSel.textContent = '';
        for (let y = minY; y <= maxY; y++) {
          const opt = makeEl('option', '', String(y));
          opt.value = String(y);
          if (y === viewYear) opt.selected = true;
          yearSel.append(opt);
        }
        monthSel.value = String(viewMonth);

        gridEl.textContent = '';
        DOW_LABELS.forEach((d) => gridEl.append(makeEl('span', 'dp-dow', d)));

        const firstDow = (new Date(viewYear, viewMonth - 1, 1).getDay() + 6) % 7;
        const startDate = new Date(viewYear, viewMonth - 1, 1 - firstDow);
        const nowToday = getToday().dateIso;
        for (let i = 0; i < 42; i++) {
          const dt = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate() + i);
          const cellIso = formatDateIso(dt.getFullYear(), dt.getMonth() + 1, dt.getDate());
          const cellBtn = makeBtn('dp-day', String(dt.getDate()), `${pad2(dt.getDate())}/${pad2(dt.getMonth() + 1)}/${dt.getFullYear()}`);
          cellBtn.dataset.date = cellIso;
          if (dt.getMonth() !== viewMonth - 1) cellBtn.classList.add('is-out');
          if (cellIso === nowToday) cellBtn.classList.add('is-today');
          if (cellIso === selIso) {
            cellBtn.classList.add('is-sel');
            cellBtn.setAttribute('aria-pressed', 'true');
          }
          if ((minDateIso && cellIso < minDateIso) || (maxDateIso && cellIso > maxDateIso)) {
            cellBtn.disabled = true;
          }
          gridEl.append(cellBtn);
        }

        if (todayBtn) {
          todayBtn.disabled = Boolean((minDateIso && nowToday < minDateIso) || (maxDateIso && nowToday > maxDateIso));
        }
      };

      const renderTime = () => {
        if (kind === 'date') return;
        const parsed = parseVal(kind, input.value);
        const h = parsed ? parsed.h : 8;
        const m = parsed ? parsed.min : 0;
        hourSel.value = pad2(h);
        minSel.value = pad2(m);
      };

      const syncPopupState = () => {
        const parsed = parseVal(kind, input.value);
        const nowInfo = getToday();
        if (parsed && parsed.y) {
          viewYear = parsed.y;
          viewMonth = parsed.m;
        } else {
          viewYear = nowInfo.y;
          viewMonth = nowInfo.m;
        }
        renderCalendar();
        renderTime();
      };

      // Dựng phần đầu chọn tháng/năm và lưới ngày cho date / datetime-local
      if (kind !== 'time') {
        const head = makeEl('div', 'dp-head');
        const prevBtn = makeBtn('dp-nav', '', 'Tháng trước');
        prevBtn.append(makeIcon('i-left'));
        const nextBtn = makeBtn('dp-nav', '', 'Tháng sau');
        nextBtn.append(makeIcon('i-right'));

        const selRow = makeEl('div', 'dp-sel-row');
        monthSel = makeEl('select');
        monthSel.setAttribute('aria-label', 'Chọn tháng');
        for (let m = 1; m <= 12; m++) {
          const opt = makeEl('option', '', `Tháng ${m}`);
          opt.value = String(m);
          monthSel.append(opt);
        }
        yearSel = makeEl('select');
        yearSel.setAttribute('aria-label', 'Chọn năm');
        selRow.append(monthSel, yearSel);
        head.append(prevBtn, selRow, nextBtn);

        gridEl = makeEl('div', 'dp-grid');
        pop.append(head, gridEl);

        const shiftMonth = (delta) => {
          const moved = new Date(viewYear, viewMonth - 1 + delta, 1);
          viewYear = moved.getFullYear();
          viewMonth = moved.getMonth() + 1;
          renderCalendar();
        };
        prevBtn.addEventListener('click', () => shiftMonth(-1));
        nextBtn.addEventListener('click', () => shiftMonth(1));
        monthSel.addEventListener('change', () => { viewMonth = Number(monthSel.value); renderCalendar(); });
        yearSel.addEventListener('change', () => { viewYear = Number(yearSel.value); renderCalendar(); });

        gridEl.addEventListener('click', (event) => {
          const dayBtn = event.target.closest('.dp-day');
          if (!dayBtn || dayBtn.disabled) return;
          const dateIso = dayBtn.dataset.date;
          if (kind === 'date') {
            commitValue(dateIso);
            closeActivePicker(true);
            return;
          }
          const h = Number(hourSel.value || 8);
          const m = Number(minSel.value || 0);
          const clamped = clampDateTime(dateIso, h, m);
          const dp = parseDatePart(clamped.dateIso);
          viewYear = dp.y;
          viewMonth = dp.m;
          commitValue(`${clamped.dateIso}T${pad2(clamped.h)}:${pad2(clamped.min)}`);
          renderCalendar();
          renderTime();
        });

        gridEl.addEventListener('keydown', (event) => {
          const dayBtn = event.target.closest('.dp-day');
          if (!dayBtn) return;
          const offsets = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 };
          const step = offsets[event.key];
          if (!step) return;
          event.preventDefault();
          const cur = parseDatePart(dayBtn.dataset.date);
          if (!cur) return;
          const next = new Date(cur.y, cur.m - 1, cur.d + step);
          const nextIso = formatDateIso(next.getFullYear(), next.getMonth() + 1, next.getDate());
          viewYear = next.getFullYear();
          viewMonth = next.getMonth() + 1;
          renderCalendar();
          const targetBtn = gridEl.querySelector(`.dp-day[data-date="${nextIso}"]`);
          if (targetBtn && !targetBtn.disabled) targetBtn.focus();
          else {
            const fallback = gridEl.querySelector('.dp-day.is-sel:not(:disabled)')
              || gridEl.querySelector('.dp-day.is-today:not(:disabled)')
              || gridEl.querySelector('.dp-day:not(:disabled)');
            fallback?.focus();
          }
        });
      }

      // Dựng thanh chọn giờ/phút cho datetime-local và time
      if (kind !== 'date') {
        const timeBar = makeEl('div', 'dp-time');
        const timeLbl = makeEl('span', 'dp-time-lbl');
        timeLbl.append(makeIcon('i-clock'), document.createTextNode('Giờ'));
        const ctrls = makeEl('div', 'dp-time-ctrls');
        hourSel = makeEl('select');
        hourSel.setAttribute('aria-label', 'Chọn giờ');
        for (let h = 0; h < 24; h++) {
          const opt = makeEl('option', '', pad2(h));
          opt.value = pad2(h);
          hourSel.append(opt);
        }
        minSel = makeEl('select');
        minSel.setAttribute('aria-label', 'Chọn phút');
        for (let m = 0; m < 60; m++) {
          const opt = makeEl('option', '', pad2(m));
          opt.value = pad2(m);
          minSel.append(opt);
        }
        ctrls.append(hourSel, makeEl('span', 'dp-time-sep', ':'), minSel);
        timeBar.append(timeLbl, ctrls);
        pop.append(timeBar);

        const onTimeChange = () => {
          const h = Number(hourSel.value || 0);
          const m = Number(minSel.value || 0);
          if (kind === 'time') {
            const clamped = clampTime(h, m);
            commitValue(`${pad2(clamped.h)}:${pad2(clamped.min)}`);
            renderTime();
            return;
          }
          const parsed = parseVal(kind, input.value);
          const { min: lo } = getBounds();
          let baseDate = parsed?.dateIso || getToday().dateIso;
          if (!parsed && lo && baseDate < lo.dateIso) baseDate = lo.dateIso;
          const clamped = clampDateTime(baseDate, h, m);
          const dp = parseDatePart(clamped.dateIso);
          viewYear = dp.y;
          viewMonth = dp.m;
          commitValue(`${clamped.dateIso}T${pad2(clamped.h)}:${pad2(clamped.min)}`);
          renderCalendar();
          renderTime();
        };
        hourSel.addEventListener('change', onTimeChange);
        minSel.addEventListener('change', onTimeChange);
      }

      // Chân hộp chọn: Hôm nay / Xóa / Xong
      const foot = makeEl('div', 'dp-foot');
      const footL = makeEl('div', 'dp-foot-l');
      if (kind !== 'time') {
        todayBtn = makeBtn('dp-act', 'Hôm nay');
        todayBtn.addEventListener('click', () => {
          const nowIso = getToday().dateIso;
          if (kind === 'date') {
            commitValue(nowIso);
            closeActivePicker(true);
            return;
          }
          const h = Number(hourSel.value || 8);
          const m = Number(minSel.value || 0);
          const clamped = clampDateTime(nowIso, h, m);
          const dp = parseDatePart(clamped.dateIso);
          viewYear = dp.y;
          viewMonth = dp.m;
          commitValue(`${clamped.dateIso}T${pad2(clamped.h)}:${pad2(clamped.min)}`);
          renderCalendar();
          renderTime();
        });
        footL.append(todayBtn);
      }
      if (!input.required) {
        clearBtn = makeBtn('dp-act', 'Xóa');
        clearBtn.addEventListener('click', () => {
          commitValue('');
          closeActivePicker(true);
        });
        footL.append(clearBtn);
      }
      const doneBtn = makeBtn('dp-act dp-act-ok', kind === 'date' ? 'Đóng' : 'Xong');
      doneBtn.addEventListener('click', () => {
        if (kind === 'time' && !input.value) {
          const clamped = clampTime(Number(hourSel.value || 8), Number(minSel.value || 0));
          commitValue(`${pad2(clamped.h)}:${pad2(clamped.min)}`);
        }
        closeActivePicker(true);
      });
      foot.append(footL, doneBtn);
      pop.append(foot);

      const openPicker = () => {
        if (activePicker && activePicker.pop === pop) {
          closeActivePicker(false);
          return;
        }
        closeActivePicker(false);
        syncPopupState();
        pop.classList.remove('dp-above', 'dp-align-right');
        pop.hidden = false;
        trigger.setAttribute('aria-expanded', 'true');
        const wrapRect = wrap.getBoundingClientRect();
        const popRect = pop.getBoundingClientRect();
        if (popRect.right > window.innerWidth - 12 && wrapRect.right - popRect.width >= 12) {
          pop.classList.add('dp-align-right');
        }
        if (popRect.bottom > window.innerHeight - 12 && wrapRect.top - popRect.height - 6 >= 12) {
          pop.classList.add('dp-above');
        }
        activePicker = { wrap, pop, trigger };
        if (kind === 'time') {
          hourSel.focus();
        } else {
          const focusTarget = gridEl.querySelector('.dp-day.is-sel:not(:disabled)')
            || gridEl.querySelector('.dp-day.is-today:not(:disabled)')
            || gridEl.querySelector('.dp-day:not(:disabled)');
          focusTarget?.focus();
        }
      };

      trigger.addEventListener('click', openPicker);
      labelEl?.addEventListener('click', (event) => {
        event.preventDefault();
        suppressDocClose = true;
        openPicker();
      });
      input.addEventListener('click', (event) => {
        event.preventDefault();
        openPicker();
      });
      input.addEventListener('invalid', () => {
        setTimeout(() => trigger.focus(), 0);
      });
      input.addEventListener('focus', () => {
        if (input.validity.valid && (!activePicker || activePicker.pop !== pop)) trigger.focus();
      });
      input.addEventListener('change', syncTrigger);
      input.addEventListener('input', syncTrigger);
      input.form?.addEventListener('reset', () => {
        setTimeout(syncTrigger, 0);
      });

      syncTrigger();
    });
  }
})();
