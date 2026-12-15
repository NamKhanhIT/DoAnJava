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

  // Trang Cấu hình, mục Giao diện: đánh dấu lựa chọn đang dùng, đổi là lưu và áp dụng ngay (xem giao-dien.js).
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

  // Nền trống đồng xoay: tự tạm dừng khi ẩn tab hoặc cuộn ra khỏi màn hình, và cho phép tự dừng/chạy lại (WCAG 2.2.2).
  const drum = document.querySelector('.drum-img');
  if (drum) {
    let userPaused = store.get('drumPaused', false) === true;
    let inView = true;
    const motionButtons = [...document.querySelectorAll('[data-toggle-motion]')];
    const applyDrumMotion = () => {
      document.documentElement.classList.toggle('motion-paused', userPaused || document.hidden || !inView);
      motionButtons.forEach((btn) => {
        btn.textContent = userPaused ? 'Chạy lại nền xoay' : 'Tạm dừng nền xoay';
      });
    };
    applyDrumMotion();
    document.addEventListener('visibilitychange', applyDrumMotion);
    if ('IntersectionObserver' in window) {
      const hero = drum.closest('section') || drum;
      new IntersectionObserver((entries) => {
        inView = entries.some((entry) => entry.isIntersecting);
        applyDrumMotion();
      }, { threshold: 0 }).observe(hero);
    }
    motionButtons.forEach((btn) => {
      btn.addEventListener('click', () => {
        userPaused = !userPaused;
        store.set('drumPaused', userPaused);
        applyDrumMotion();
      });
    });
  }

  // Xác thực sau tương tác cho biểu mẫu đăng nhập và kích hoạt: đồng bộ aria-invalid, aria-describedby và fallback :user-invalid.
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
        const error = el.dataset.error ? document.getElementById(el.dataset.error) : null;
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

  // Mục lục tự sáng theo cuộn ở trang Chính sách và Minh bạch: ưu tiên scroll-target-group, có fallback IntersectionObserver.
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
})();
