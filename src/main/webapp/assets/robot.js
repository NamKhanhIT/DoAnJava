// Trợ lý nổi (parts/tro-ly-noi.jspf): kéo robot, mở khung, hỏi /tro-ly/hoi rồi in câu trả lời.
// Cuộc hỏi giữ trong sessionStorage theo tài khoản nên sang trang khác vẫn còn, đăng xuất là xóa.
(() => {
  const khung = document.getElementById('khung-tro-ly');
  if (!khung) return;
  const robot = document.getElementById('robot-nut');
  const oTin = khung.querySelector('.chat-tin');
  const oHoi = khung.querySelector('form input[type=text]');
  const goc = khung.dataset.base.replace(/\/$/, '');
  const khoa = 'troLy.' + khung.dataset.uid;
  const doc = () => { try { return JSON.parse(sessionStorage.getItem(khoa)) || {}; } catch { return {}; } };
  const luu = (moi) => { try { sessionStorage.setItem(khoa, JSON.stringify({ ...doc(), ...moi })); } catch { /* trình duyệt chặn lưu: bỏ qua */ } };

  // Thêm một tin nhắn vào khung
  function inTin(tin) {
    const hop = document.createElement('div');
    if (tin.toi) hop.className = 'toi';
    hop.append(tin.chu);
    if (tin.anh) hop.append(Object.assign(document.createElement('img'), { src: tin.anh, alt: tin.ten }));
    (tin.y || []).forEach(([dau, cac]) => {
      const ul = document.createElement('ul');
      cac.forEach((c) => ul.append(Object.assign(document.createElement('li'), { textContent: c })));
      hop.append(Object.assign(document.createElement('b'), { textContent: dau }), ul);
    });
    (tin.dong || []).forEach((d) => {
      const a = document.createElement('a');
      const phu = document.createElement('small');
      a.href = goc + d.link;
      phu.textContent = d.phu;
      a.append(d.ten, phu);
      hop.append(a);
    });
    if (tin.them) {
      const a = document.createElement('a');
      a.className = 'them';
      a.href = goc + tin.them.link;
      a.textContent = tin.them.ten;
      hop.append(a);
    }
    oTin.append(hop);
    oTin.scrollTop = oTin.scrollHeight;
    return hop;
  }
  // Ảnh chỉ sống trong trang đang mở nên không lưu
  function them(tin) { luu({ tin: [...(doc().tin || []), { ...tin, anh: undefined }].slice(-30) }); return inTin(tin); }

  function mo(hien, chuyenConTro) {
    document.documentElement.classList.toggle('chat-mo', hien);
    robot.setAttribute('aria-expanded', String(hien));
    luu({ mo: hien });
    if (hien) oTin.scrollTop = oTin.scrollHeight;
    if (chuyenConTro) (hien ? oHoi : robot).focus();
  }

  let dangHoi = false;
  async function hoi(cau, cauMau) {
    if (dangHoi) return;
    dangHoi = true;
    them({ toi: true, chu: cau });
    const cho = inTin({ chu: 'Đang tra...' });
    let tin;
    try {
      const thamSo = new URLSearchParams(cauMau ? { hoi: cauMau } : { q: cau });
      const tra = await fetch(goc + '/tro-ly/hoi?' + thamSo, { headers: { Accept: 'application/json' } });
      const dap = await tra.json();
      if (!tra.ok) tin = { chu: dap.error || 'Chưa tra được, bạn thử lại sau.' };
      else {
        const link = (l) => (l && l.startsWith('/') ? l : '/tro-ly');
        const dong = dap.items.slice(0, 5).map((m) => ({ ten: m.title || m.label, phu: [m.sub || m.meta, m.when].filter(Boolean).join(', '), link: link(m.href) }));
        tin = { chu: dap.summary, dong };
        if (dap.total > dong.length && dap.basis.length) tin.them = { ten: 'Xem tất cả ' + dap.total + ' mục', link: link(dap.basis[0].href) };
      }
    } catch {
      tin = { chu: 'Chưa tra được. Có thể mạng chập chờn hoặc phiên đăng nhập đã hết, bạn tải lại trang rồi hỏi lại.' };
    }
    cho.remove();
    them(tin);
    dangHoi = false;
  }

  // Tệp chờ gửi: chọn bằng nút kẹp giấy, thả vào khung hoặc dán ảnh
  const oTep = khung.querySelector('input[type=file]'), oCho = khung.querySelector('.chat-tep');
  let choGui = [];
  function veTep() {
    oCho.hidden = !choGui.length;
    oCho.replaceChildren(...choGui.map((f) => {
      const nut = Object.assign(document.createElement('button'), { type: 'button', textContent: f.name + ' ✕', title: 'Bỏ ' + f.name });
      nut.addEventListener('click', () => { choGui = choGui.filter((t) => t !== f); veTep(); });
      return nut;
    }));
  }
  function nhan(ds) {
    const vua = [...ds].filter((f) => f.size <= 5 * 1024 * 1024);
    if (vua.length < ds.length) window.thongBao('Mỗi tệp tối đa 5 MB.', true);
    if (choGui.length + vua.length > 5) window.thongBao('Mỗi lần gửi tối đa 5 tệp.', true);
    choGui = [...choGui, ...vua].slice(0, 5);
    veTep();
    oHoi.focus();
  }
  async function hoiTep(cau) {
    if (dangHoi) return;
    dangHoi = true;
    const tep = choGui;
    choGui = [];
    veTep();
    if (cau) them({ toi: true, chu: cau });
    for (const f of tep) {
      them({ toi: true, chu: f.name, ten: f.name, anh: f.type.startsWith('image/') ? URL.createObjectURL(f) : undefined });
      const cho = inTin({ chu: 'Đang đọc ' + f.name });
      let tin;
      try {
        const tl = await window.xemTep.traLoi(f, cau);
        tin = { chu: tl.chu, y: [['Đoạn khớp câu hỏi', tl.doan], ['Nhiệm vụ trong tệp', tl.viec.slice(0, 8)]].filter((m) => m[1].length) };
      } catch (loi) { tin = { chu: loi.message }; }
      cho.remove();
      them(tin);
    }
    dangHoi = false;
  }
  khung.querySelector('[data-them-tep]').addEventListener('click', () => oTep.click());
  oTep.addEventListener('change', () => { nhan(oTep.files); oTep.value = ''; });
  khung.addEventListener('dragover', (e) => { e.preventDefault(); khung.classList.add('dang-tha'); });
  khung.addEventListener('dragleave', (e) => { if (!khung.contains(e.relatedTarget)) khung.classList.remove('dang-tha'); });
  khung.addEventListener('drop', (e) => { e.preventDefault(); khung.classList.remove('dang-tha'); nhan(e.dataTransfer.files); });
  oHoi.addEventListener('paste', (e) => { if (e.clipboardData.files.length) { e.preventDefault(); nhan(e.clipboardData.files); } });

  // Kéo robot: dịch quá 6px mới tính là kéo, không thì là bấm mở khung.
  let keo = null, daKeo = false, x = 0, y = 0;
  const giu = (v, max) => Math.min(0, Math.max(-max, v));
  function datCho(nx, ny) {
    x = giu(nx, window.innerWidth - 116);
    y = giu(ny, window.innerHeight - 116);
    robot.style.translate = x + 'px ' + y + 'px';
  }
  robot.addEventListener('pointerdown', (e) => {
    keo = { sx: e.clientX, sy: e.clientY, x, y };
    daKeo = false;
    robot.setPointerCapture(e.pointerId);
  });
  robot.addEventListener('pointermove', (e) => {
    if (!keo) return;
    const dx = e.clientX - keo.sx, dy = e.clientY - keo.sy;
    if (Math.abs(dx) + Math.abs(dy) > 6) daKeo = true;
    if (daKeo) datCho(keo.x + dx, keo.y + dy);
  });
  ['pointerup', 'pointercancel'].forEach((ten) => robot.addEventListener(ten, () => { keo = null; if (daKeo) luu({ x, y }); }));
  robot.addEventListener('click', () => { if (daKeo) { daKeo = false; return; } mo(true, true); });
  window.addEventListener('resize', () => datCho(x, y));

  khung.querySelector('[data-dong-chat]').addEventListener('click', () => mo(false, true));
  khung.addEventListener('keydown', (e) => { if (e.key === 'Escape') mo(false, true); });
  khung.querySelectorAll('[data-hoi]').forEach((nut) => nut.addEventListener('click', () => hoi(nut.textContent, nut.dataset.hoi)));
  khung.querySelector('form').addEventListener('submit', (e) => {
    e.preventDefault();
    const cau = oHoi.value.trim();
    if (dangHoi || (cau.length < 2 && !choGui.length)) return;
    oHoi.value = '';
    if (choGui.length) hoiTep(cau); else hoi(cau);
  });
  document.querySelector('[data-dang-xuat]')?.addEventListener('submit', () => { try { sessionStorage.removeItem(khoa); } catch { /* bỏ qua */ } });

  const cu = doc();
  (cu.tin || []).forEach(inTin);
  if (cu.x || cu.y) datCho(cu.x, cu.y);
  // Trên màn hẹp khung che hết trang nên sang trang mới thì để đóng.
  if (cu.mo && window.matchMedia('(min-width: 1180px)').matches) mo(true, false);
})();
