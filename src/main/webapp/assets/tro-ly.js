// Trợ lý hỏi nhanh, ba cột: lịch sử | hỏi đáp dạng trò chuyện | đã tra cứu (assistant.jsp, assets/css/tro-ly.css).
// Cuộc hỏi mở đầu bằng lời chào theo tên tài khoản; câu hỏi nằm bên phải, trợ lý trả lời bên trái.
// Câu trả lời lấy từ /tro-ly/hoi (dữ liệu đã lọc quyền, model/Assistant.java). Giờ hỏi là giờ thật trên máy
// người dùng tại lúc bấm Hỏi; lịch sử lưu trong localStorage của trình duyệt, theo từng tài khoản, 90 ngày.
(() => {
  const root = document.getElementById('tl');
  if (!root) return;

  /* ===================== Tiện ích ===================== */
  const $ = (s, r = document) => r.querySelector(s);
  const pad = (n) => String(n).padStart(2, '0');
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const icon = (id) => `<svg class="ic" aria-hidden="true"><use href="#${id}"/></svg>`;
  const lc = (s) => s.charAt(0).toLowerCase() + s.slice(1);
  const joinVi = (a) => (a.length < 2 ? a[0] || '' : a.slice(0, -1).join(', ') + ' và ' + a[a.length - 1]);
  const norm = (s) => String(s).normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase();
  const fmtSize = (b) => (b < 1024 ? b + ' B' : b < 1048576 ? Math.round(b / 1024) + ' KB' : (b / 1048576).toFixed(1).replace('.', ',') + ' MB');
  const uniq = (a) => [...new Set(a)];
  const wide = () => matchMedia('(min-width:1500px)').matches;
  const histDocked = () => matchMedia('(min-width:1200px)').matches;
  const narrow = () => matchMedia('(max-width:760px)').matches;
  const base = (root.dataset.base || '/').replace(/\/$/, '');
  const link = (href) => (href && href.startsWith('/') ? base + href : '#');

  // Ngày giờ thật, theo đồng hồ máy người dùng.
  const WEEKDAYS = ['Chủ nhật', 'Thứ Hai', 'Thứ Ba', 'Thứ Tư', 'Thứ Năm', 'Thứ Sáu', 'Thứ Bảy'];
  const hm = (ms) => { const d = new Date(ms); return pad(d.getHours()) + ':' + pad(d.getMinutes()); };
  const dmy = (ms) => { const d = new Date(ms); return pad(d.getDate()) + '/' + pad(d.getMonth() + 1) + '/' + d.getFullYear(); };
  const dm = (ms) => { const d = new Date(ms); return pad(d.getDate()) + '/' + pad(d.getMonth() + 1); };
  const weekday = (ms) => WEEKDAYS[new Date(ms).getDay()];
  const dayStart = (ms) => { const d = new Date(ms); d.setHours(0, 0, 0, 0); return d.getTime(); };
  const sameDay = (a, b) => dayStart(a) === dayStart(b);
  const weekStart = (ms) => { const d = new Date(dayStart(ms)); d.setDate(d.getDate() - ((d.getDay() + 6) % 7)); return d.getTime(); };
  function whenLabel(ms) {
    const now = Date.now();
    if (sameDay(ms, now)) return hm(ms);
    if (sameDay(ms, now - 86400000)) return 'Hôm qua, ' + hm(ms);
    if (ms >= weekStart(now)) return weekday(ms) + ', ' + hm(ms);
    return dm(ms) + (new Date(ms).getFullYear() === new Date(now).getFullYear() ? '' : '/' + new Date(ms).getFullYear()) + ', ' + hm(ms);
  }
  function histGroup(ms) {
    const now = Date.now();
    if (sameDay(ms, now)) return 'today';
    if (sameDay(ms, now - 86400000)) return 'yesterday';
    if (ms >= weekStart(now)) return 'week';
    return 'older';
  }

  /* ===================== Dữ liệu trang ===================== */
  const GROUPS = { '': 'Tất cả' };
  document.querySelectorAll('#scopeSel option').forEach((o) => { GROUPS[o.value] = o.textContent.trim(); });
  const SCOPE_TXT = (g) => (g ? lc(GROUPS[g] || 'tất cả dữ liệu') : 'tất cả dữ liệu');
  const QUESTIONS = {};
  document.querySelectorAll('#suggest [data-ask]').forEach((a) => { QUESTIONS[a.dataset.ask] = { q: a.querySelector('.sg-t').textContent.trim(), scope: a.dataset.scope }; });
  const KIND = { 'Việc': 'task', 'Văn bản': 'doc', 'Lịch': 'event', 'Cán bộ': 'person', 'Chờ duyệt': 'approval', 'Tệp': 'file', 'Thư mục': 'folder' };

  // Câu hỏi gõ tay mang ý của một câu gợi ý thì trả lời như câu gợi ý (giống bản demo).
  function route(t) {
    t = t.toLowerCase();
    if (/hôm nay/.test(t) && /việc|lịch/.test(t)) return 'hom-nay';
    if (/quá hạn|đôn đốc|chậm tiến độ/.test(t)) return 'tre-han';
    if (/tiếp (công )?dân/.test(t)) return 'tiep-dan';
    if (/lịch họp|lịch công tác|cuộc họp/.test(t)) return 'tuan-nay';
    if (/chờ.*duyệt|phê duyệt/.test(t)) return 'cho-duyet';
    if (/trễ hạn|cần nhắc/.test(t)) return 'can-bo-tre';
    if (/nhiều việc|phân công|ai đang giữ/.test(t)) return 'nhieu-viec';
    if (/văn bản.*chưa đọc|chưa đọc/.test(t)) return 'van-ban';
    return null;
  }

  /* ===================== Lưu trữ ===================== */
  const KEEP_MS = 90 * 86400000;
  const STORE = 'tl-so-hoi-dap:' + (root.dataset.uid || 'khach');
  const TAB = 'tl-cuoc-hoi:' + (root.dataset.uid || 'khach');
  function load() {
    try {
      const raw = JSON.parse(localStorage.getItem(STORE) || 'null');
      if (raw && Array.isArray(raw.convs)) {
        const cutoff = Date.now() - KEEP_MS;
        raw.convs = raw.convs.filter((c) => c.pinned || (c.updatedAt || 0) >= cutoff);
        raw.sent = raw.sent || {};
        return raw;
      }
    } catch (e) { /* dữ liệu hỏng: bắt đầu sổ mới */ }
    return { v: 1, convs: [], sent: {} };
  }
  const db = load();
  function save() {
    // Giữ tối đa 60 cuộc hỏi; khi đầy bộ nhớ thì bỏ dần cuộc cũ nhất (trừ cuộc đã ghim).
    db.convs.sort((a, b) => b.updatedAt - a.updatedAt);
    if (db.convs.length > 60) db.convs = db.convs.filter((c, i) => c.pinned || i < 60);
    for (let tries = 0; tries < 20; tries++) {
      try { localStorage.setItem(STORE, JSON.stringify(db)); return; }
      catch (e) {
        const i = db.convs.map((c) => !c.pinned).lastIndexOf(true);
        if (i < 0) return;
        db.convs.splice(i, 1);
      }
    }
  }

  /* ===================== Trạng thái ===================== */
  const files = {};           // tệp chọn trong lần mở trang này (File thật để xem trước)
  let uid = 0;
  const state = {
    cur: null, draft: null, scope: root.dataset.group || '', busy: false, drafting: null,
    pending: [], histQ: '', histOpen: histDocked(),
    panel: { open: false, pref: true, view: 'list', item: null, exp: {} }
  };
  const conv = () => db.convs.find((c) => c.id === state.cur) || state.draft;
  const lastN = (c) => (c.entries.length ? c.entries[c.entries.length - 1].n : 0);
  function syncPanelToConv() { state.panel.open = wide() && state.panel.pref && conv().entries.some((e) => e.done); }

  /* ===================== Câu trả lời ===================== */
  function fileAnswer(e) {
    const recs = e.files;
    const fileCount = recs.reduce((s, r) => s + (r.kind === 'folder' ? r.count : 1), 0);
    const folders = recs.filter((r) => r.kind === 'folder').length;
    const bytes = recs.reduce((s, r) => s + (r.bytes || 0), 0);
    return {
      summary: `Đã nhận ${fileCount} tệp${folders ? `, trong đó có ${folders} thư mục` : ''}, tổng ${fmtSize(bytes)}. Bấm từng tệp để xem ở khung Đã tra cứu.`,
      sources: [['Tệp đính kèm', `${fileCount} tệp${folders ? `, ${folders} thư mục` : ''}`], ['Kiểm tra định dạng', `${recs.filter((r) => previewKind(r) !== 'none').length} tệp xem trước được`]],
      items: recs.map(fileItem), total: recs.length, basis: [],
      aside: 'Trợ lý mới liệt kê và xem trước tệp (ảnh, PDF, văn bản thuần) ngay trên máy bạn, chưa đọc nội dung tệp để đối chiếu với sổ sách. Tệp không được gửi lên máy chủ.',
      stamp: { kind: 'check', note: 'Tệp ngoài hệ thống' }
    };
  }
  function fileItem(r) {
    return r.kind === 'folder'
      ? { id: r.id, type: 'Thư mục', title: r.name, sub: `Thư mục, ${r.count} tệp, ${fmtSize(r.bytes)}`, when: '', flag: '', tone: '', action: 'Xem', file: r }
      : { id: r.id, type: 'Tệp', title: r.name, sub: `Tệp ${(r.ext || '?').toUpperCase()}, ${fmtSize(r.bytes)}${r.path ? `, trong ${r.path.split('/').slice(0, -1).join('/')}` : ''}`, when: '', flag: '', tone: '', action: 'Xem', file: r };
  }
  function leadHTML(text) {
    let n = 0;
    return esc(text).replace(/(^|\s)(\d+ (?:việc|mục|văn bản|buổi tiếp công dân|lịch công tác|cán bộ|kết quả công việc|tệp)(?: (?:quá hạn|trễ hạn|đang mở|chưa mở))?)/g,
      (m, sp, phrase) => (n++ < 3 ? `${sp}<b>${phrase}</b>` : m));
  }

  /* ===================== Cột trái: lịch sử ===================== */
  function renderHistory() {
    const words = norm(state.histQ).split(/\s+/).filter(Boolean);
    const hit = (c) => { const hay = norm([c.title, ...c.entries.map((e) => e.q)].join(' ')); return words.every((w) => hay.includes(w)); };
    const list = db.convs.slice().sort((a, b) => b.updatedAt - a.updatedAt).filter((c) => !words.length || hit(c));
    const groups = [['pinned', 'Đã ghim'], ['today', 'Hôm nay'], ['yesterday', 'Hôm qua'], ['week', 'Tuần này'], ['older', 'Trước đó']];
    const html = groups.map(([g, label]) => {
      const items = list.filter((c) => (g === 'pinned' ? c.pinned : !c.pinned && histGroup(c.updatedAt) === g));
      if (!items.length) return '';
      return `<section class="h-group"><h3>${g === 'pinned' ? icon('i-pushpin') : ''}${label}</h3><ul>${items.map(histItem).join('')}</ul></section>`;
    }).join('');
    $('#histList').innerHTML = html || (words.length
      ? `<p class="h-empty">Không có cuộc hỏi nào khớp “${esc(state.histQ)}”.</p>`
      : '<p class="h-empty">Chưa có cuộc hỏi nào. Câu bạn hỏi sẽ được lưu ở đây.</p>');
  }
  function histItem(c) {
    const active = c.id === state.cur;
    const hasFile = c.entries.some((e) => e.files && e.files.length);
    return `<li class="h-item${active ? ' is-active' : ''}">
      <button type="button" class="h-open" data-conv="${esc(c.id)}"${active ? ' aria-current="true"' : ''}><span class="h-title">${esc(c.title)}</span><span class="h-meta">${esc(whenLabel(c.updatedAt))}, ${c.entries.length} câu hỏi${hasFile ? icon('i-clip') : ''}</span></button>
      <button type="button" class="h-more" data-more="${esc(c.id)}" aria-label="Tùy chọn cho ${esc(c.title)}" aria-haspopup="menu" aria-expanded="false">${icon('i-more')}</button></li>`;
  }

  /* ===================== Cột giữa ===================== */
  const composer = $('#composer');
  const q = $('#q');
  function convMeta(c) { return `${c.entries.length} câu hỏi, bắt đầu lúc ${hm(c.createdAt)}, ${weekday(c.createdAt)} ${dmy(c.createdAt)}`; }
  // Câu chúc theo giờ trên máy người dùng.
  function greetLine(ms) {
    const h = new Date(ms).getHours();
    return `Chúc ${h < 11 ? 'buổi sáng' : h < 13 ? 'buổi trưa' : h < 18 ? 'buổi chiều' : 'buổi tối'} làm việc hiệu quả.`;
  }
  const userName = (root.dataset.name || '').trim() || 'bạn';
  function renderCenter() {
    const c = conv();
    const blank = !c.entries.length;
    root.classList.toggle('is-blank', blank);
    $('#convTitle').textContent = blank ? 'Cuộc hỏi mới' : c.title;
    $('#convMeta').textContent = blank ? '' : convMeta(c);
    closeMenus(); renderScopeBtn();
    if (blank) {
      if (composer.parentElement !== $('#heroSlot')) $('#heroSlot').appendChild(composer);
      composer.classList.add('hero-mode');
      $('#greetLine').textContent = greetLine(Date.now());
      q.placeholder = narrow() ? 'Hỏi trợ lý… ví dụ: tiếp dân' : 'Hỏi về văn bản, công việc, lịch trình, cán bộ… ví dụ: tiếp dân';
      renderChips(); renderSuggest();
    } else {
      if (composer.parentElement !== $('#chatFoot')) $('#chatFoot').appendChild(composer);
      composer.classList.remove('hero-mode');
      q.placeholder = narrow() ? 'Hỏi tiếp…' : 'Ghi câu hỏi tiếp theo, hoặc kéo thả tệp vào đây';
      renderEntries();
    }
    renderPending(); updateAsk();
  }
  function renderChips() {
    document.querySelectorAll('#chips [data-scope]').forEach((b) => b.setAttribute('aria-checked', String(b.dataset.scope === state.scope)));
  }
  function renderSuggest() {
    const cards = [...document.querySelectorAll('#suggest .sg')];
    let shown = 0;
    cards.forEach((s) => { const on = !state.scope || s.dataset.group === state.scope; s.hidden = !on; if (on) shown++; });
    $('#suggest').classList.toggle('single', shown === 1);
  }
  function setScope(s) {
    state.scope = s in GROUPS ? s : '';
    $('#scopeSel').value = state.scope;
    renderScopeBtn();
    if (root.classList.contains('is-blank')) { renderChips(); renderSuggest(); }
  }

  function renderScopeBtn() {
    $('#scopeName').textContent = GROUPS[state.scope] || 'Tất cả';
    $('#scopeBtn').classList.toggle('on', !!state.scope);
    document.querySelectorAll('#scopeMenu [data-pick-scope]').forEach((b) => b.setAttribute('aria-checked', String(b.dataset.pickScope === state.scope)));
  }

  /* Menu của thanh hỏi: nút + (đính kèm) và Tra trong (phạm vi). */
  const MENUS = { plusBtn: 'plusMenu', scopeBtn: 'scopeMenu' };
  function closeMenus() {
    Object.entries(MENUS).forEach(([b, m]) => { $('#' + m).hidden = true; $('#' + b).setAttribute('aria-expanded', 'false'); });
  }
  function toggleMenu(btnId) {
    const m = $('#' + MENUS[btnId]);
    const open = m.hidden;
    closeMenus();
    if (!open) return;
    m.hidden = false;
    $('#' + btnId).setAttribute('aria-expanded', 'true');
    (m.querySelector('[aria-checked="true"]') || m.querySelector('button')).focus();
  }

  function remindHTML(it, n) {
    const r = it.remind;
    const fid = `rm-${n}-${it.id.replace(/[^a-z0-9]/gi, '')}`;
    return `<div class="remind" role="group" aria-label="Soạn nội dung đôn đốc">
      <p class="to">Gửi tới <b>${esc(r.to)}</b> thành ý kiến trong phiếu giao việc</p>
      <label for="${fid}">Nội dung đôn đốc</label>
      <textarea id="${fid}" maxlength="2000">${esc(r.text)}</textarea>
      <div class="r-foot"><button type="button" class="tl-btn tl-btn-lam" data-send="${esc(it.id)}" data-n="${n}">Gửi đôn đốc</button><button type="button" class="tl-btn" data-cancel="${n}">Hủy</button><span class="hint">Người xử lý thấy nội dung này trong mục Trao đổi của việc.</span></div>
    </div>`;
  }
  function rowHTML(it, n) {
    let acts = '';
    if (it.remind) {
      const sent = db.sent[it.remind.taskId];
      acts += sent ? `<span class="act sent">Đã đôn đốc ${hm(sent)}</span>` : `<button type="button" class="act warn" data-remind="${esc(it.id)}" data-n="${n}">Đôn đốc</button>`;
    }
    acts += `<button type="button" class="act" data-open="${esc(it.id)}" data-n="${n}">${esc(it.action || 'Xem')}</button>`;
    const on = state.panel.open && state.panel.view === 'detail' && state.panel.item === it.id;
    return `<li class="a-row${on ? ' is-open' : ''}" data-row="${esc(it.id)}" data-n="${n}">
      <div class="r-main"><div class="r-title">${esc(it.title)}</div><div class="r-sub">${esc(it.sub)}</div></div>
      <div class="r-when">${it.flag ? `<span class="flag ${esc(it.tone)}">${esc(it.flag)}</span>` : ''}${esc(it.when)}</div>
      <div class="r-acts">${acts}</div>${state.drafting === it.id + '@' + n ? remindHTML(it, n) : ''}</li>`;
  }
  function stampHTML(a, e) {
    const s = a.stamp;
    if (!s) return '';
    const word = s.kind === 'ok' ? 'ĐÃ ĐỐI CHIẾU' : 'CẦN KIỂM TRA';
    const label = s.kind === 'ok' ? `Đã đối chiếu với dữ liệu hệ thống, ${s.note}, lúc ${hm(e.at)} ngày ${dmy(e.at)}` : `Cần kiểm tra lại: ${s.note}`;
    return `<div class="stamp ${esc(s.kind)}${e.land && !reduce ? ' landing' : ''}" role="img" aria-label="${esc(label)}"><b>${word}</b><span>${esc(s.note)}</span><span>${hm(e.at)} ${dmy(e.at)}</span></div>`;
  }
  function fileChips(list) {
    return `<div class="e-files">${list.map((r) => `<button type="button" class="fchip" data-ref="${esc(r.id)}">${icon(fileIcon(r))}<span class="fn">${esc(r.name)}</span><span class="fs">${r.kind === 'folder' ? r.count + ' tệp' : fmtSize(r.bytes)}</span></button>`).join('')}</div>`;
  }
  const BOT_AV = `<span class="av" aria-hidden="true">${icon('i-spark')}</span>`;
  function dayLabel(ms) {
    if (sameDay(ms, Date.now())) return `Hôm nay, ${lc(weekday(ms))} ${dmy(ms)}`;
    if (sameDay(ms, Date.now() - 86400000)) return `Hôm qua, ${lc(weekday(ms))} ${dmy(ms)}`;
    return `${weekday(ms)}, ${dmy(ms)}`;
  }
  const dayHTML = (ms) => `<div class="day" role="separator"><span>${dayLabel(ms)}</span></div>`;
  const timeHTML = (ms) => `<time datetime="${new Date(ms).toISOString()}">${hm(ms)}</time>`;
  // Lời chào mở đầu mỗi cuộc hỏi (giờ là lúc bắt đầu cuộc hỏi).
  function greetHTML(c) {
    return `<li class="msg bot greet-row">${BOT_AV}<div class="m-col"><div class="who"><b>Trợ lý</b></div>
      <div class="bubble"><p class="g-hi">Xin chào, ${esc(userName)}!</p><p>${greetLine(c.createdAt)} Tôi có thể giúp tra cứu văn bản, công việc, lịch công tác và cán bộ trong phạm vi bạn được xem.</p></div>
      <div class="m-meta">${timeHTML(c.createdAt)}</div></div></li>`;
  }
  function entryHTML(e) {
    const c = conv();
    const a = e.answer;
    const i = c.entries.indexOf(e);
    const prevAt = i > 0 ? c.entries[i - 1].at : c.createdAt;
    const fl = e.files && e.files.length ? fileChips(e.files) : '';
    // Câu người dùng hỏi: bên phải, kèm giờ thật lúc bấm gửi.
    const me = `<div class="msg me"><div class="m-col">${fl}<div class="bubble">${esc(e.q)}</div>
      <div class="m-meta">${timeHTML(e.at)}${e.scope ? ` · tra trong ${esc(SCOPE_TXT(e.scope))}` : ''}</div></div></div>`;
    let who = '<b>Trợ lý</b>';
    let body;
    let meta = '';
    let wide = false;
    if (!e.done) {
      who += '<span>đang tra cứu…</span>';
      body = `<div class="typing" aria-hidden="true"><i></i><i></i><i></i></div>
        <ul class="trail">${(e.trail || []).map((t) => `<li class="${t.cls}">${esc(t.text)}</li>`).join('')}</ul>`;
    } else if (e.error) {
      body = `<p class="lead">Trợ lý chưa tra được dữ liệu cho câu hỏi này.</p>
        <p class="aside">${esc(e.error)}</p>
        <div class="basis"><button type="button" class="ref" data-retry="${e.n}">${icon('i-sync')}Hỏi lại</button></div>`;
    } else {
      const src = (a.sources || []).map((s) => s[0]);
      const items = a.items || [];
      wide = items.length > 0;
      if (src.length) who += `<span>đã tra ${esc(joinVi(src))}</span>`;
      body = `<p class="lead">${leadHTML(a.summary)}</p>
        ${items.length ? `<ul class="a-rows">${items.map((it) => rowHTML(it, e.n)).join('')}</ul>` : ''}
        ${a.total > items.length ? `<p class="a-more">Đang hiện ${items.length} trên ${a.total} mục. Hỏi cụ thể hơn để thu hẹp kết quả.</p>` : ''}
        ${a.aside ? `<p class="aside">${esc(a.aside)}</p>` : ''}
        <div class="basis-row"><div class="basis"><span class="basis-k">Căn cứ</span>${(a.basis || []).length
          ? a.basis.map((b) => `<a class="ref" href="${esc(link(b.href))}">${icon('i-doc')}${esc(b.label)}</a>`).join('')
          : (e.files && e.files.length ? e.files.slice(0, 3).map((r) => `<button type="button" class="ref" data-ref="${esc(r.id)}">${icon(fileIcon(r))}${esc(r.name)}</button>`).join('') : '<span>Không có căn cứ phù hợp</span>')}</div>${stampHTML(a, e)}</div>`;
    }
    if (e.done && e.doneAt) meta = `<div class="m-meta">Trả lời lúc ${timeHTML(e.doneAt)}</div>`;
    const bot = `<div class="msg bot${wide ? ' wide' : ''}">${BOT_AV}<div class="m-col"><div class="who">${who}</div><div class="bubble">${body}</div>${meta}</div></div>`;
    return `<li class="entry" id="e${e.n}">${sameDay(e.at, prevAt) ? '' : dayHTML(e.at)}${me}${bot}</li>`;
  }
  function renderEntries(keepScroll) {
    const ol = $('#entries');
    const st = ol.scrollTop;
    const c = conv();
    ol.innerHTML = `<li class="day-row">${dayHTML(c.createdAt)}</li>` + greetHTML(c) + c.entries.map(entryHTML).join('');
    if (keepScroll) ol.scrollTop = st;
  }
  function rerender(e) { const li = document.getElementById('e' + e.n); if (li) li.outerHTML = entryHTML(e); }
  function scrollToEntry(n, instant) {
    const li = document.getElementById('e' + n);
    const ol = $('#entries');
    if (!li) return;
    const top = li.offsetTop;
    const target = li.offsetHeight > ol.clientHeight ? top : Math.max(0, top + li.offsetHeight - ol.clientHeight);
    ol.scrollTo({ top: target, behavior: reduce || instant ? 'auto' : 'smooth' });
  }
  function markOpenRows() {
    const id = state.panel.open && state.panel.view === 'detail' ? state.panel.item : null;
    document.querySelectorAll('#entries [data-row]').forEach((li) => li.classList.toggle('is-open', li.dataset.row === id));
  }

  /* ===================== Tệp đính kèm (chỉ trên máy người dùng) ===================== */
  const MAX = 25 * 1024 * 1024;
  function fileRec(file, path) {
    const id = 'f' + Date.now().toString(36) + (++uid);
    const ext = (file.name.includes('.') ? file.name.split('.').pop() : '').toLowerCase();
    files[id] = file;
    return { id, kind: 'file', name: file.name, ext, bytes: file.size, mime: file.type, path: path || '' };
  }
  function addFiles(list, folderName) {
    const skipped = list.filter((x) => x.file.size > MAX).map((x) => x.file.name);
    let ok = list.filter((x) => x.file.size <= MAX);
    if (folderName && ok.length > 200) { toast(`Thư mục có ${ok.length} tệp, chỉ lấy 200 tệp đầu.`); ok = ok.slice(0, 200); }
    if (folderName) {
      if (ok.length) {
        const kids = ok.map(({ file, path }) => fileRec(file, path));
        const bytes = kids.reduce((s, k) => s + k.bytes, 0);
        state.pending.push({ id: 'd' + Date.now().toString(36) + (++uid), kind: 'folder', name: folderName, files: kids, count: kids.length, bytes });
      }
    } else ok.forEach(({ file }) => state.pending.push(fileRec(file)));
    if (skipped.length) toast(`Bỏ qua ${skipped.length} tệp lớn hơn 25 MB: ${skipped.slice(0, 2).join(', ')}${skipped.length > 2 ? '…' : ''}`);
    renderPending(); updateAsk();
  }
  function renderPending() {
    const box = $('#cFiles');
    box.hidden = !state.pending.length;
    box.innerHTML = state.pending.map((r) => `<span class="fchip">${icon(fileIcon(r))}<span class="fn" title="${esc(r.name)}">${esc(r.name)}</span><span class="fs">${r.kind === 'folder' ? r.count + ' tệp' : fmtSize(r.bytes)}</span><button type="button" data-unpend="${esc(r.id)}" aria-label="Bỏ ${esc(r.name)}">${icon('i-close')}</button></span>`).join('');
  }
  function fileIcon(r) { return r.kind === 'folder' ? 'i-folder' : /^(png|jpe?g|gif|webp|bmp|svg)$/.test(r.ext || '') ? 'i-image' : 'i-doc'; }
  function previewKind(r) {
    if (r.kind !== 'file') return 'none';
    if (/^image\//.test(r.mime || '') && r.ext !== 'svg') return 'image';
    if (r.mime === 'application/pdf' || r.ext === 'pdf') return 'pdf';
    if (/^text\//.test(r.mime || '') || /^(txt|md|csv|json|log|xml|tsv)$/.test(r.ext || '')) return 'text';
    return 'none';
  }
  const urls = {};
  const urlOf = (id) => urls[id] || (urls[id] = URL.createObjectURL(files[id]));
  async function filesFromDrop(dt) {
    const entries = [...dt.items].filter((i) => i.kind === 'file').map((i) => i.webkitGetAsEntry && i.webkitGetAsEntry()).filter(Boolean);
    if (!entries.length) { addFiles([...dt.files].map((f) => ({ file: f }))); return; }
    const loose = [];
    for (const en of entries) {
      if (en.isDirectory) addFiles(await walk(en, en.name), en.name);
      else loose.push({ file: await new Promise((res, rej) => en.file(res, rej)) });
    }
    if (loose.length) addFiles(loose);
  }
  async function walk(dir, prefix) {
    const out = [];
    const reader = dir.createReader();
    let batch;
    do {
      batch = await new Promise((res, rej) => reader.readEntries(res, rej));
      for (const en of batch) {
        if (en.isDirectory) out.push(...(await walk(en, prefix + '/' + en.name)));
        else out.push({ file: await new Promise((res, rej) => en.file(res, rej)), path: prefix + '/' + en.name });
      }
    } while (batch.length);
    return out;
  }

  /* ===================== Cột phải: đã tra cứu ===================== */
  function results() {
    return conv().entries.filter((e) => e.done && !e.error).slice().reverse().map((e) => {
      const seen = new Set();
      const items = (e.answer.items || []).filter((it) => !seen.has(it.id) && seen.add(it.id));
      return { e, items };
    });
  }
  function findItem(id) {
    for (const g of results()) { const it = g.items.find((x) => x.id === id); if (it) return it; }
    for (const e of conv().entries) for (const r of e.files || []) {
      if (r.id === id) return fileItem(r);
      for (const k of r.files || []) if (k.id === id) return fileItem(k);
    }
    return null;
  }
  const flatResults = () => uniq(results().flatMap((g) => g.items.map((i) => i.id)));
  function renderPanel() {
    const groups = results();
    const flat = flatResults();
    const c = conv();
    $('#panelCount').textContent = flat.length;
    $('#panelBtnCount').textContent = flat.length;
    const body = $('#pBody');
    const cur = state.panel.view === 'detail' && state.panel.item ? findItem(state.panel.item) : null;
    if (cur) {
      const i = flat.indexOf(cur.id);
      body.innerHTML = `<div class="p-bar"><button type="button" class="p-back" data-back>${icon('i-arrow')}Tất cả kết quả</button>
        ${i >= 0 ? `<span class="p-pos">${i + 1}/${flat.length}</span>` : ''}
        <button type="button" class="tl-ib" data-step="-1" aria-label="Kết quả trước" ${i <= 0 ? 'disabled' : ''}>${icon('i-left')}</button>
        <button type="button" class="tl-ib" data-step="1" aria-label="Kết quả sau" ${i < 0 || i >= flat.length - 1 ? 'disabled' : ''}>${icon('i-right')}</button></div>
        <div class="p-detail">${detailBody(cur)}</div>`;
      hydratePreview(cur);
    } else if (!groups.length) {
      body.innerHTML = '<p class="p-empty">Chưa tra cứu gì. Văn bản, việc, lịch, cán bộ và tệp bạn gửi mà trợ lý tìm thấy sẽ hiện ở đây.</p>';
    } else {
      body.innerHTML = groups.map((g, gi) => {
        const key = c.id + ':' + g.e.n;
        const open = key in state.panel.exp ? state.panel.exp[key] : gi === 0;
        const src = (g.e.answer.sources || []).map(([s, r]) => `${s} (${r})`);
        return `<section class="p-group">
          <button type="button" class="p-ghead" data-toggle="${esc(key)}" aria-expanded="${open}"><span class="p-no">Số ${pad(g.e.n)}, ${hm(g.e.at)}</span><span class="p-q">${esc(lc(g.e.q))}</span><span class="count">${g.items.length}</span>${icon('i-chev-down')}</button>
          ${open ? `<p class="p-trail">${src.length ? `Đã tra ${esc(joinVi(src))}.` : 'Không có nguồn tra cứu.'}</p>${g.items.length ? `<ul class="p-items">${g.items.map((it) => `<li><button type="button" data-item="${esc(it.id)}"><span class="k k-${KIND[it.type] || 'register'}">${esc(it.type)}</span><span class="p-t">${esc(it.title)}</span><span class="p-s">${esc(it.sub)}</span></button></li>`).join('')}</ul>` : '<p class="p-trail">Không có mục nào.</p>'}` : ''}
        </section>`;
      }).join('');
    }
  }
  function factsHTML(it, extra) {
    const rows = (it.facts || []).map(([k, v]) => `<dt>${esc(k)}</dt><dd>${esc(v)}${extra && extra[k] ? extra[k] : ''}</dd>`).join('');
    return rows ? `<dl class="facts">${rows}</dl>` : '';
  }
  function detailBody(it) {
    const kind = KIND[it.type] || 'register';
    const go = (label, primary) => `<a class="tl-btn${primary ? ' tl-btn-lam' : ''}" href="${esc(link(it.href))}">${esc(label)}</a>`;
    switch (kind) {
      case 'task': {
        const flag = it.flag ? `<span class="flag ${esc(it.tone)} inline">${esc(lc(it.flag))}</span>` : '';
        const progress = it.progress != null ? `<dt>Tiến độ</dt><dd>${it.progress}%<progress class="progress" max="100" value="${Number(it.progress) || 0}" aria-label="Tiến độ ${it.progress}%"></progress></dd>` : '';
        const facts = (it.facts || []).map(([k, v]) => `<dt>${esc(k)}</dt><dd>${esc(v)}${k === 'Hạn' ? flag : ''}</dd>`).join('');
        const canRemind = it.remind && !db.sent[it.remind.taskId];
        return `<div class="slip"><p class="kind">Phiếu giao việc</p><h3>${esc(it.title)}</h3>
          <dl class="facts">${facts}${progress}</dl>
          ${it.note ? `<p class="slip-note">${esc(it.note)}</p>` : ''}</div>
          <div class="d-acts">${canRemind ? `<button type="button" class="tl-btn tl-btn-son" data-remind-panel="${esc(it.id)}">Đôn đốc</button>` : ''}${go('Mở trong Công việc')}</div>`;
      }
      case 'doc':
        return `<div class="slip"><p class="kind">${esc((it.facts || []).find((f) => f[0] === 'Loại')?.[1] || 'Văn bản')}</p><h3>${esc(it.title)}</h3>
          <p class="who">${esc(it.sub)}</p>${factsHTML(it)}
          ${it.note ? `<p class="slip-note"><span class="basis-k">Trích yếu</span> ${esc(it.note)}</p>` : ''}</div>
          <div class="d-acts">${go('Mở trong Kho văn bản')}</div>`;
      case 'approval':
        return `<div class="slip"><p class="kind">${esc(it.when || 'Mục')}, chờ bạn duyệt</p><h3>${esc(it.title)}</h3>
          <p class="who">${esc(it.sub)}</p>${factsHTML(it)}
          ${it.note ? `<p class="slip-note">${esc(it.note)}</p>` : ''}</div>
          <div class="d-acts">${go('Mở để duyệt', true)}</div>`;
      case 'event': {
        const t = (it.facts || []).find((f) => f[0] === 'Thời gian');
        const parts = t ? t[1].split(', ') : [];
        return `<div class="slip"><p class="kind">${/tiếp (công )?dân/i.test(it.title) ? 'Lịch tiếp công dân' : 'Lịch công tác'}</p><h3>${esc(it.title)}</h3>
          <div class="date-big"><span class="d">${esc(pad(it.day || ''))}</span><span class="t"><b>${esc(parts.slice(0, 2).join(', '))}</b>${esc(parts.slice(2).join(', '))}</span></div>
          ${factsHTML({ facts: (it.facts || []).filter((f) => f[0] !== 'Thời gian') })}
          ${it.flag ? `<p class="slip-basis"><span class="flag ${esc(it.tone)}">${esc(it.flag)}</span></p>` : ''}</div>
          ${it.note ? `<h4 class="d-sub">Nội dung</h4><p class="d-text">${esc(it.note)}</p>` : ''}
          <div class="d-acts">${go('Mở trong Lịch công tác')}</div>`;
      }
      case 'person':
        return `<div class="slip"><p class="kind">Cán bộ</p><h3>${esc(it.title)}</h3><p class="who">${esc(it.sub)}</p>${factsHTML(it)}</div>
          <h4 class="d-sub">Việc đang giữ</h4>
          ${(it.tasks || []).length ? `<ul class="mini-rows">${it.tasks.map((t) => `<li><a href="${esc(link(t.href))}"><span>${esc(t.title)}</span>${t.flag ? `<span class="flag ${esc(t.tone)}">${esc(t.flag)}</span>` : ''}</a></li>`).join('')}</ul>` : '<p class="d-text">Cán bộ này không có việc đang mở.</p>'}
          <div class="d-acts">${go('Mở danh bạ cán bộ')}</div>`;
      case 'file': return fileBody(it.file);
      case 'folder': return folderBody(it.file);
      default: return `<div class="slip"><h3>${esc(it.title)}</h3><p class="who">${esc(it.sub)}</p></div>`;
    }
  }
  function fileBody(r) {
    const pk = previewKind(r);
    const dir = r.path ? r.path.split('/').slice(0, -1).join('/') : '';
    const head = `<div class="slip"><p class="kind">Tệp từ máy của bạn</p><h3>${esc(r.name)}</h3>
      <dl class="facts"><dt>Loại</dt><dd>${r.ext ? esc(r.ext.toUpperCase()) : 'Không rõ'}</dd><dt>Dung lượng</dt><dd>${fmtSize(r.bytes)}</dd>${dir ? `<dt>Trong thư mục</dt><dd>${esc(dir)}</dd>` : ''}</dl></div>`;
    if (!files[r.id]) return head + '<div class="unreg"><h3>Tệp không còn trong trình duyệt</h3><p>Tệp chỉ xem trước được trong lần mở trang đã gửi tệp. Hãy đính kèm lại nếu cần xem.</p></div>';
    let pv;
    if (pk === 'image') pv = `<figure class="pv-img"><img src="${urlOf(r.id)}" alt="Ảnh ${esc(r.name)}"></figure>`;
    else if (pk === 'pdf') pv = `<iframe class="pv-pdf" src="${urlOf(r.id)}" title="Xem trước ${esc(r.name)}"></iframe>`;
    else if (pk === 'text') pv = `<pre class="pv-text" id="pv-${esc(r.id)}">Đang đọc tệp…</pre>`;
    else pv = `<div class="unreg"><h3>Chưa xem trước được tệp ${r.ext ? '.' + esc(r.ext) : 'này'}</h3><p>Xem trước được ảnh, PDF và văn bản thuần. Tệp Word, Excel cần mở bằng phần mềm trên máy.</p></div>`;
    return head + pv;
  }
  function hydratePreview(it) {
    const r = it.file;
    if (!r || r.kind !== 'file' || previewKind(r) !== 'text' || !files[r.id]) return;
    files[r.id].text().then((t) => { const el = document.getElementById('pv-' + r.id); if (el) el.textContent = t.length > 8000 ? t.slice(0, 8000) + '\n…' : t || '(Tệp trống)'; })
      .catch(() => { const el = document.getElementById('pv-' + r.id); if (el) el.textContent = 'Không đọc được tệp này.'; });
  }
  function folderBody(r) {
    const list = (r.files || []).map((f) => `<li><button type="button" data-item="${esc(f.id)}"><span class="fn">${icon(fileIcon(f))}${esc(f.path || f.name)}</span><small>${fmtSize(f.bytes)}</small></button></li>`).join('');
    return `<div class="slip"><p class="kind">Thư mục từ máy của bạn</p><h3>${esc(r.name)}</h3>
      <dl class="facts"><dt>Số tệp</dt><dd>${r.count}</dd><dt>Dung lượng</dt><dd>${fmtSize(r.bytes)}</dd></dl></div>
      <h4 class="d-sub">Các tệp trong thư mục</h4><ul class="mini-rows">${list}</ul>`;
  }
  function openItem(id, focus) {
    if (!findItem(id)) return;
    state.panel.view = 'detail'; state.panel.item = id; state.panel.open = true;
    applyLayout(); renderPanel(); markOpenRows();
    $('#pBody').scrollTop = 0;
    if (!wide() && focus !== false) $('#panelTitle').focus();
  }
  function showList() { state.panel.view = 'list'; state.panel.item = null; renderPanel(); markOpenRows(); }

  /* ===================== Bố cục ===================== */
  function applyLayout() {
    root.classList.toggle('hist-on', state.histOpen);
    root.classList.toggle('panel-on', state.panel.open);
    $('#histToggle').setAttribute('aria-expanded', String(state.histOpen));
    $('#panelToggle').setAttribute('aria-expanded', String(state.panel.open));
  }
  let lastWide = wide();
  let lastHist = histDocked();
  addEventListener('resize', () => {
    if (wide() !== lastWide) { lastWide = wide(); syncPanelToConv(); }
    if (histDocked() !== lastHist) { lastHist = histDocked(); state.histOpen = lastHist; }
    applyLayout();
  });
  function closeOverlays() {
    if (!wide()) state.panel.open = false;
    if (!histDocked()) state.histOpen = false;
    applyLayout();
  }

  /* ===================== Hỏi ===================== */
  async function fetchAnswer(key, text, scope) {
    const params = new URLSearchParams();
    if (key) params.set('hoi', key); else params.set('q', text);
    if (scope) params.set('nhom', scope);
    const res = await fetch(root.dataset.api + '?' + params, { headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store' });
    const type = res.headers.get('Content-Type') || '';
    if (!type.includes('application/json')) throw new Error('Phiên đăng nhập có thể đã hết hạn. Tải lại trang rồi hỏi lại.');
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || 'Máy chủ chưa trả lời được câu hỏi này.');
    return data;
  }
  async function ask(text, keyHint) {
    let qText = (text || '').trim().slice(0, 200);
    const attached = keyHint ? [] : state.pending.slice();
    if (state.busy || (!qText && !attached.length)) return;
    if (!qText) qText = 'Xem giúp tôi các tệp đính kèm';
    if (!attached.length && !keyHint && qText.length < 2) { toast('Câu hỏi cần ít nhất 2 ký tự.'); return; }
    state.busy = true; updateAsk();
    q.value = ''; grow();
    if (attached.length) { state.pending = []; renderPending(); }
    const at = Date.now();                       // giờ thật lúc người dùng bấm Hỏi
    let c = conv();
    if (c.draft) {
      const t = qText.charAt(0).toUpperCase() + qText.slice(1);
      delete c.draft;
      c.title = t.length > 56 ? t.slice(0, 54).trim() + '…' : t;
      c.createdAt = at; c.updatedAt = at;
      db.convs.unshift(c); state.draft = null; state.cur = c.id;
      sessionStorage.setItem(TAB, c.id);
    }
    const key = keyHint || (attached.length ? null : route(qText));
    const scope = key ? QUESTIONS[key]?.scope || state.scope : state.scope;
    const e = { n: lastN(c) + 1, at, key, q: qText, scope, files: attached, done: false, trail: [] };
    const wasBlank = !c.entries.length;
    c.entries.push(e);
    c.updatedAt = at;
    if (wasBlank) renderCenter(); else $('#entries').insertAdjacentHTML('beforeend', entryHTML(e));
    scrollToEntry(e.n);
    renderHistory();

    e.trail.push({ cls: 'doing', text: attached.length ? 'Đang đọc danh sách tệp…' : 'Đang tra dữ liệu trong phạm vi bạn được xem…' }); rerender(e);
    let answer;
    try {
      answer = attached.length ? fileAnswer(e) : await fetchAnswer(key, qText, scope);
    } catch (err) {
      e.error = err.message || 'Không kết nối được máy chủ.';
    }
    if (answer) {
      e.trail = [];
      for (const [src, res] of answer.sources || []) {
        e.trail.push({ cls: 'doing', text: `Đang tra ${src}…` }); rerender(e);
        await wait(reduce ? 0 : 380);
        e.trail[e.trail.length - 1] = { cls: 'done', text: `${src}: ${res}` }; rerender(e);
      }
      await wait(reduce ? 0 : 200);
      e.answer = answer;
    }
    e.done = true; e.land = true; e.doneAt = Date.now();
    delete e.trail;
    if (state.cur === c.id) { rerender(e); scrollToEntry(e.n); $('#convMeta').textContent = convMeta(c); }
    e.land = false;
    save(); renderHistory();
    state.busy = false; updateAsk();
    $('#tlLive').textContent = e.error ? `Câu hỏi số ${pad(e.n)} chưa có trả lời.` : `Trợ lý đã trả lời câu hỏi số ${pad(e.n)}. Kết quả nằm trong khung Đã tra cứu.`;
    if (e.error || state.cur !== c.id) return;
    state.panel.view = 'list'; state.panel.item = null; state.panel.exp[c.id + ':' + e.n] = true;
    if (wide() && state.panel.pref) state.panel.open = true;
    else if (!state.panel.open) { const b = $('#panelToggle'); b.classList.add('has-new'); setTimeout(() => b.classList.remove('has-new'), 4000); }
    applyLayout(); renderPanel();
  }
  function updateAsk() { $('#askBtn').disabled = state.busy || (!q.value.trim() && !state.pending.length); }
  function grow() {
    if (CSS.supports('field-sizing', 'content')) return;
    q.style.height = 'auto';
    q.style.height = Math.min(q.scrollHeight, 168) + 'px';
    q.classList.toggle('tall', q.scrollHeight > 168);
  }

  function switchConv(id) {
    if (state.busy || id === state.cur) { if (!histDocked()) { state.histOpen = false; applyLayout(); } return; }
    state.cur = id; state.draft = null; state.drafting = null;
    sessionStorage.setItem(TAB, id);
    state.panel.view = 'list'; state.panel.item = null;
    syncPanelToConv();
    renderAll();
    const c = conv();
    if (c.entries.length) scrollToEntry(lastN(c), true);
    if (!histDocked()) { state.histOpen = false; applyLayout(); }
  }
  function newChat(focus) {
    if (state.busy) return;
    state.draft = { id: 'c' + Date.now().toString(36) + (++uid), title: '', entries: [], draft: true, createdAt: Date.now(), updatedAt: Date.now() };
    state.cur = state.draft.id; state.drafting = null;
    sessionStorage.removeItem(TAB);
    state.panel.view = 'list'; state.panel.item = null;
    syncPanelToConv();
    renderAll();
    if (!histDocked()) { state.histOpen = false; applyLayout(); }
    if (focus !== false) q.focus();
  }
  function renderAll() { renderHistory(); renderCenter(); renderPanel(); applyLayout(); }

  let toastTimer;
  function toast(msg, actionLabel, action) {
    const t = $('#toast');
    t.innerHTML = `<span>${esc(msg)}</span>${actionLabel ? `<button type="button">${esc(actionLabel)}</button>` : ''}`;
    t.hidden = false;
    if (actionLabel) t.querySelector('button').onclick = () => { action(); t.hidden = true; };
    clearTimeout(toastTimer); toastTimer = setTimeout(() => { t.hidden = true; }, 6000);
  }

  /* ===================== Sự kiện ===================== */
  q.addEventListener('input', () => { grow(); updateAsk(); });
  q.addEventListener('keydown', (ev) => { if (ev.key === 'Enter' && !ev.shiftKey && !ev.isComposing) { ev.preventDefault(); ask(q.value); } });
  composer.addEventListener('submit', (ev) => { ev.preventDefault(); ask(q.value); });
  $('#scopeSel').addEventListener('change', (ev) => setScope(ev.target.value));
  $('#chips').addEventListener('click', (ev) => { const b = ev.target.closest('[data-scope]'); if (b) setScope(b.dataset.scope); });
  $('#hero').addEventListener('click', (ev) => {
    const a = ev.target.closest('[data-ask]');
    if (!a) return;
    ev.preventDefault();
    ask(QUESTIONS[a.dataset.ask].q, a.dataset.ask);
  });

  $('#plusBtn').addEventListener('click', () => toggleMenu('plusBtn'));
  $('#scopeBtn').addEventListener('click', () => toggleMenu('scopeBtn'));
  $('#attachBtn').addEventListener('click', () => { closeMenus(); $('#fileIn').click(); });
  $('#folderBtn').addEventListener('click', () => { closeMenus(); $('#dirIn').click(); });
  $('#scopeMenu').addEventListener('click', (ev) => { const b = ev.target.closest('[data-pick-scope]'); if (b) { setScope(b.dataset.pickScope); closeMenus(); q.focus(); } });
  composer.addEventListener('keydown', (ev) => {
    if (ev.key === 'Escape' && ($('#plusBtn').getAttribute('aria-expanded') === 'true' || $('#scopeBtn').getAttribute('aria-expanded') === 'true')) {
      ev.stopPropagation(); closeMenus(); q.focus();
    }
  });
  document.addEventListener('click', (ev) => { if (!composer.contains(ev.target)) closeMenus(); });
  $('#fileIn').addEventListener('change', (ev) => { addFiles([...ev.target.files].map((f) => ({ file: f }))); ev.target.value = ''; q.focus(); });
  $('#dirIn').addEventListener('change', (ev) => {
    const byTop = new Map();
    [...ev.target.files].forEach((f) => { const p = f.webkitRelativePath || f.name; const top = p.split('/')[0]; if (!byTop.has(top)) byTop.set(top, []); byTop.get(top).push({ file: f, path: p }); });
    byTop.forEach((list, top) => addFiles(list, top));
    ev.target.value = ''; q.focus();
  });
  $('#cFiles').addEventListener('click', (ev) => { const b = ev.target.closest('[data-unpend]'); if (b) { state.pending = state.pending.filter((x) => x.id !== b.dataset.unpend); renderPending(); updateAsk(); q.focus(); } });

  const center = $('#tlCenter');
  let dragDepth = 0;
  const hasFiles = (ev) => [...(ev.dataTransfer?.types || [])].includes('Files');
  center.addEventListener('dragenter', (ev) => { if (!hasFiles(ev)) return; ev.preventDefault(); dragDepth++; center.classList.add('dragging'); });
  center.addEventListener('dragover', (ev) => { if (hasFiles(ev)) { ev.preventDefault(); ev.dataTransfer.dropEffect = 'copy'; } });
  center.addEventListener('dragleave', () => { if (--dragDepth <= 0) { dragDepth = 0; center.classList.remove('dragging'); } });
  center.addEventListener('drop', (ev) => { if (!hasFiles(ev)) return; ev.preventDefault(); dragDepth = 0; center.classList.remove('dragging'); filesFromDrop(ev.dataTransfer); });

  const entryOf = (n) => conv().entries.find((x) => x.n === n);
  const itemOf = (e, id) => (e && e.answer ? (e.answer.items || []).find((i) => i.id === id) : null);
  $('#entries').addEventListener('click', (ev) => {
    const t = ev.target;
    const retry = t.closest('[data-retry]');
    if (retry) { const e = entryOf(+retry.dataset.retry); if (e) ask(e.q, e.key); return; }
    const ref = t.closest('[data-ref]'); if (ref) { openItem(ref.dataset.ref); return; }
    const rem = t.closest('[data-remind]');
    if (rem) {
      const n = +rem.dataset.n;
      state.drafting = rem.dataset.remind + '@' + n; rerender(entryOf(n));
      const ta = $(`#e${n} .remind textarea`); if (ta) { ta.focus(); ta.setSelectionRange(ta.value.length, ta.value.length); }
      return;
    }
    const cancel = t.closest('[data-cancel]');
    if (cancel) {
      const n = +cancel.dataset.cancel;
      const id = state.drafting.split('@')[0];
      state.drafting = null; rerender(entryOf(n));
      $(`#e${n} [data-remind="${CSS.escape(id)}"]`)?.focus();
      return;
    }
    const send = t.closest('[data-send]');
    if (send) {
      const n = +send.dataset.n;
      const it = itemOf(entryOf(n), send.dataset.send);
      const text = $(`#e${n} .remind textarea`).value.trim();
      if (!it || !text) return;
      // Gửi thành ý kiến trong phiếu việc qua biểu mẫu thường (có CSRF); máy chủ đưa về lại sổ hỏi đáp.
      db.sent[it.remind.taskId] = Date.now();
      save();
      sessionStorage.setItem(TAB, state.cur);
      const f = document.getElementById('remindForm');
      f.querySelector('[name=id]').value = it.remind.taskId;
      f.querySelector('[name=comment]').value = text;
      send.disabled = true; send.textContent = 'Đang gửi…';
      f.submit();
      return;
    }
    const open = t.closest('[data-open]'); if (open) { openItem(open.dataset.open); return; }
    if (t.closest('.remind, button, a, textarea')) return;
    const row = t.closest('[data-row]'); if (row) openItem(row.dataset.row, false);
  });

  $('#pBody').addEventListener('click', (ev) => {
    const t = ev.target;
    const tg = t.closest('[data-toggle]');
    if (tg) { const k = tg.dataset.toggle; state.panel.exp[k] = tg.getAttribute('aria-expanded') !== 'true'; renderPanel(); $(`[data-toggle="${CSS.escape(k)}"]`)?.focus(); return; }
    const it = t.closest('[data-item]'); if (it) { openItem(it.dataset.item, false); return; }
    if (t.closest('[data-back]')) { showList(); return; }
    const st = t.closest('[data-step]');
    if (st) { const flat = flatResults(); const i = flat.indexOf(state.panel.item) + +st.dataset.step; if (flat[i]) openItem(flat[i], false); return; }
    const rp = t.closest('[data-remind-panel]');
    if (rp) {
      const b = [...document.querySelectorAll(`#entries [data-row="${CSS.escape(rp.dataset.remindPanel)}"] [data-remind]`)].pop();
      if (b) { if (!wide()) { state.panel.open = false; applyLayout(); } b.click(); $(`#entries [data-row="${CSS.escape(rp.dataset.remindPanel)}"] .remind`)?.scrollIntoView({ block: 'center', behavior: reduce ? 'auto' : 'smooth' }); }
    }
  });

  $('#histList').addEventListener('click', (ev) => {
    const o = ev.target.closest('[data-conv]'); if (o) { switchConv(o.dataset.conv); return; }
    const m = ev.target.closest('[data-more]'); if (m) { ev.stopPropagation(); openHistMenu(m); }
  });
  $('#histSearch').addEventListener('input', (ev) => { state.histQ = ev.target.value; renderHistory(); });
  $('#newChat').addEventListener('click', () => newChat());
  $('#histToggle').addEventListener('click', () => { state.histOpen = !state.histOpen; applyLayout(); if (state.histOpen && !histDocked()) $('#histSearch').focus(); });
  $('#histClose').addEventListener('click', () => { state.histOpen = false; applyLayout(); $('#histToggle').focus(); });
  $('#panelToggle').addEventListener('click', () => { state.panel.open = !state.panel.open; if (wide()) state.panel.pref = state.panel.open; applyLayout(); renderPanel(); markOpenRows(); if (state.panel.open && !wide()) $('#panelTitle').focus(); });
  $('#panelClose').addEventListener('click', () => { state.panel.open = false; if (wide()) state.panel.pref = false; applyLayout(); markOpenRows(); $('#panelToggle').focus(); });
  $('#tlScrim').addEventListener('click', closeOverlays);

  // Menu tùy chọn của một cuộc hỏi: ghim, xóa (có hoàn tác).
  const menu = $('#histMenu');
  let menuFor = null;
  let menuBtn = null;
  function openHistMenu(btn) {
    const c = db.convs.find((x) => x.id === btn.dataset.more);
    if (!c) return;
    closeHistMenu();
    menuFor = c.id; menuBtn = btn; btn.setAttribute('aria-expanded', 'true');
    menu.innerHTML = `<button type="button" role="menuitem" data-act="pin">${icon('i-pushpin')}${c.pinned ? 'Bỏ ghim' : 'Ghim lên đầu'}</button><button type="button" role="menuitem" class="danger" data-act="del">${icon('i-trash')}Xóa cuộc hỏi</button>`;
    menu.hidden = false;
    const r = btn.getBoundingClientRect();
    menu.style.top = Math.min(r.bottom + 4, innerHeight - menu.offsetHeight - 8) + 'px';
    menu.style.left = Math.max(8, Math.min(r.left, innerWidth - menu.offsetWidth - 8)) + 'px';
    menu.querySelector('button').focus();
  }
  function closeHistMenu() { menu.hidden = true; if (menuBtn) menuBtn.setAttribute('aria-expanded', 'false'); menuFor = null; menuBtn = null; }
  menu.addEventListener('click', (ev) => {
    const b = ev.target.closest('[data-act]');
    if (!b) return;
    const id = menuFor;
    const i = db.convs.findIndex((x) => x.id === id);
    const c = db.convs[i];
    closeHistMenu();
    if (!c) return;
    if (b.dataset.act === 'pin') { c.pinned = !c.pinned; save(); renderHistory(); return; }
    if (state.busy && state.cur === id) return;
    db.convs.splice(i, 1); save();
    if (state.cur === id) newChat(false); else renderHistory();
    toast(`Đã xóa “${c.title}”.`, 'Hoàn tác', () => { db.convs.splice(i, 0, c); save(); renderHistory(); });
  });
  document.addEventListener('click', (ev) => { if (!menu.hidden && !menu.contains(ev.target)) closeHistMenu(); });
  document.addEventListener('keydown', (ev) => {
    if (ev.key !== 'Escape') return;
    if (!menu.hidden) { const b = menuBtn; closeHistMenu(); b?.focus(); return; }
    if (!wide() && state.panel.open) { state.panel.open = false; applyLayout(); $('#panelToggle').focus(); return; }
    if (!histDocked() && state.histOpen) { state.histOpen = false; applyLayout(); $('#histToggle').focus(); }
  });
  // Nhãn "Hôm nay / Hôm qua" trong lịch sử đổi theo giờ thật, kể cả khi để trang mở qua nửa đêm.
  setInterval(() => { if (!$('#histSearch').matches(':focus')) renderHistory(); }, 60000);

  // Bề rộng thanh cuộn mỗi bên của khung hỏi đáp, để tiêu đề và thanh hỏi thẳng hàng với bong bóng.
  const entriesEl = $('#entries');
  const syncGutter = () => root.style.setProperty('--sbw', ((entriesEl.offsetWidth - entriesEl.clientWidth) / 2) + 'px');
  if ('ResizeObserver' in window) new ResizeObserver(syncGutter).observe(entriesEl);

  /* ===================== Khởi tạo ===================== */
  const resume = sessionStorage.getItem(TAB);
  if (resume && db.convs.some((c) => c.id === resume)) {
    state.cur = resume;
    syncPanelToConv();
    renderAll();
    const c = conv();
    requestAnimationFrame(() => scrollToEntry(lastN(c), true));
  } else {
    newChat(false);
  }
  // Mở từ đường dẫn có câu hỏi (?hoi=… hoặc ?q=…): hỏi ngay trong một cuộc hỏi mới, rồi bỏ tham số khỏi địa chỉ.
  const asked = root.dataset.asked;
  const typed = root.dataset.q;
  if ((asked && QUESTIONS[asked]) || (typed && typed.trim().length >= 2)) {
    if (state.cur !== state.draft?.id) newChat(false);
    if (asked && QUESTIONS[asked]) ask(QUESTIONS[asked].q, asked); else ask(typed);
    history.replaceState(null, '', location.pathname);
  }
})();
