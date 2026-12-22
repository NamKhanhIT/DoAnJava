// Trình soạn văn bản đi: gõ thẳng trên tờ giấy A4.
// Nội dung lưu dạng chữ thường: mỗi dòng một đoạn, **đậm**, _nghiêng_, bảng là các dòng | ô | ô |
(() => {
  const form = document.querySelector('[data-soan]');
  if (!form) return;
  const o = form.elements, giay = form.querySelector('.a4'), than = giay.querySelector('[data-phan=than]');
  const thanh = form.querySelector('.soan-thanh'), nutTrong = thanh.querySelector('[data-cho-trong]');
  const mau = JSON.parse(form.dataset.cacMau);
  const the = (ten, chu, lop) => Object.assign(document.createElement(ten), { textContent: chu || '', className: lop || '' });

  /* Kiểu đoạn: cùng quy tắc với TheThuc.java */
  const DIEU = /^(Điều \d+[a-zđ]?\.)\s*(.*)$/, MUC = /^(Phần|PHẦN|Chương|CHƯƠNG|Mục|MỤC) ([IVXLC]+|\d+)\.?$/;
  function kieu(dong, dauVanBan, sauTieuDe) {
    if (dauVanBan && /^(Căn cứ|Theo đề nghị|Xét đề nghị) /.test(dong)) return 'cancu';
    if (DIEU.test(dong)) return 'dieu';
    const inHoa = dong === dong.toLocaleUpperCase('vi') && /\p{L}{2}/u.test(dong);
    if (MUC.test(dong) || (inHoa && (dong.endsWith(':') || sauTieuDe))) return 'giua';
    if (/^[IVXLC]+\. /.test(dong) && inHoa) return 'muc';
    if (/^\d+\. .{1,120}$/.test(dong) && !/[.;:,/…]$/.test(dong)) return 'khoan';
    return 'thuong';
  }

  function themChu(cha, chu) {
    let tu = 0;
    for (const k of chu.matchAll(/\*\*(.+?)\*\*|(?<![\p{L}\d_])_([^_]+)_(?![\p{L}\d_])/gu)) {
      if (k.index > tu) cha.append(chu.slice(tu, k.index));
      cha.append(k[1] ? the('b', k[1]) : the('i', k[2]));
      tu = k.index + k[0].length;
    }
    if (tu < chu.length) cha.append(chu.slice(tu));
  }

  function veDoan(p, dong) {
    p.replaceChildren();
    const d = dong.match(DIEU);
    if (d) {
      const dau = the('b', d[1] + (d[2] ? ' ' : ''));
      dau.dataset.tu = '';      // phần đậm do máy tự thêm, không ghi vào nội dung
      p.append(dau);
      themChu(p, d[2]);
    } else themChu(p, dong);
    if (!p.firstChild) p.append(document.createElement('br'));
  }

  function veBang(hang) {
    const bang = the('table');
    hang.forEach((h, i) => {
      const tr = bang.insertRow();
      h.forEach((chu) => { const c = document.createElement(i ? 'td' : 'th'); themChu(c, chu); tr.append(c); });
    });
    return bang;
  }

  const tachO = (dong) => dong.replace(/^\|/, '').replace(/\|$/, '').split('|').map((c) => c.trim());

  function taoKhoi(chu) {
    const ra = [];
    let bang = null;
    chu.split('\n').forEach((goc) => {
      const dong = goc.trim();
      if (dong.startsWith('|') && dong.length > 1) {
        if (!bang) { bang = []; ra.push(bang); }
        bang.push(tachO(dong));
        return;
      }
      bang = null;
      if (dong) ra.push(dong);
    });
    return ra.map((k) => {
      if (Array.isArray(k)) return veBang(k);
      const p = the('p');
      veDoan(p, k);
      return p;
    });
  }

  function ve(chu) {
    than.replaceChildren(...taoKhoi(chu));
    if (!than.firstChild) than.append(doanRong());
    if (than.lastChild.nodeName === 'TABLE') than.append(doanRong());
    xepKieu(null);
  }

  function doanRong() { const p = the('p'); p.append(document.createElement('br')); return p; }

  /* Đọc tờ giấy thành chữ để lưu */
  function docChu(nut, dam, nghieng) {
    if (nut.nodeType === 3) {
      const chu = nut.data.replace(/[\u00a0\n\t]/g, ' ').replace(/\u200b/g, '');
      if (!chu.trim() || (!dam && !nghieng)) return chu;
      const [, truoc, giua, sau] = chu.match(/^(\s*)(.*?)(\s*)$/);
      return truoc + (dam ? `**${giua}**` : `_${giua}_`) + sau;
    }
    if (nut.nodeName === 'BR') return '\n';
    const cuaMay = nut.dataset && 'tu' in nut.dataset;
    const d = dam || (!cuaMay && /^(B|STRONG)$/.test(nut.nodeName)), n = nghieng || /^(I|EM)$/.test(nut.nodeName);
    return [...nut.childNodes].map((c) => docChu(c, d, n)).join('');
  }
  const chuDoan = (p) => docChu(p, false, false).replace(/\*\*\*\*/g, '').replace(/ {2,}/g, ' ').trim();

  function doc() {
    const dong = [];
    than.childNodes.forEach((k) => {
      if (k.nodeName === 'TABLE') [...k.rows].forEach((h) => dong.push('| ' + [...h.cells].map((c) => chuDoan(c).replace(/[\n|]+/g, ' ')).join(' | ') + ' |'));
      else dong.push(k.nodeType === 1 ? chuDoan(k) : docChu(k, false, false).trim());
    });
    return dong.join('\n').replace(/\n{2,}/g, '\n').trim();
  }

  function xepKieu(dangGo) {
    let dau = o.type.value !== 'Công văn', sau = false;
    than.querySelectorAll('td').forEach((c) => c.classList.toggle('so', /^[0-9.,%]+$/.test(c.textContent.trim())));
    [...than.children].forEach((p) => {
      if (p.nodeName !== 'P') { dau = false; sau = false; return; }
      const dong = chuDoan(p);
      if (!dong) { p.className = ''; return; }
      const k = kieu(dong, dau, sau);
      if (k !== 'cancu') dau = false;
      sau = MUC.test(dong);
      p.className = 'd-' + k;
      const dauMay = p.querySelector('b[data-tu]');
      if (p !== dangGo && (k === 'dieu' ? !dauMay || dauMay.textContent.trim() !== dong.match(DIEU)[1] : dauMay)) veDoan(p, dong);
    });
  }

  /* Hoàn tác, làm lại theo từng lần dừng gõ */
  let lichSu = [], viTri = -1, cho, choGiay, daSua = false;
  function ghi() {
    clearTimeout(cho);
    const chu = doc();
    o.body.value = chu;
    if (chu !== lichSu[viTri]) {
      lichSu = lichSu.slice(0, viTri + 1).concat(chu).slice(-200);
      viTri = lichSu.length - 1;
    }
    nutLichSu();
    toCho();
  }
  function nutLichSu() {
    thanh.querySelector('[data-lui]').disabled = viTri < 1;
    thanh.querySelector('[data-toi]').disabled = viTri >= lichSu.length - 1;
  }
  function luiToi(buoc) {
    ghi();
    if (lichSu[viTri + buoc] === undefined) return;
    const cu = lichSu[viTri].split('\n');
    viTri += buoc;
    const moi = lichSu[viTri];
    ve(moi);
    o.body.value = moi;
    const khac = moi.split('\n').findIndex((d, i) => d !== cu[i]);
    datCon(than.children[Math.min(Math.max(khac, 0), than.children.length - 1)]);
    nutLichSu();
    toCho();
    lamMoi();
  }
  function datCon(nut, dauDong) {
    const r = document.createRange();
    r.selectNodeContents(nut);
    r.collapse(!!dauDong);
    getSelection().removeAllRanges();
    getSelection().addRange(r);
    than.focus({ preventScroll: true });
    nut.scrollIntoView({ block: 'nearest' });
  }
  const khoiDangGo = () => {
    let n = getSelection().anchorNode;
    if (!n || !than.contains(n) || n === than) return null;
    while (n.parentNode !== than) n = n.parentNode;
    return n;
  };
  const oDangGo = () => {
    const n = getSelection().anchorNode, c = n && (n.nodeType === 1 ? n : n.parentElement).closest('td, th');
    return c && than.contains(c) ? c : null;
  };

  /* Tô các dấu … còn phải điền và nút nhảy tới từng chỗ */
  let trong = [];
  function toCho() {
    trong = [];
    const di = document.createTreeWalker(than, NodeFilter.SHOW_TEXT);
    while (di.nextNode()) {
      for (const k of di.currentNode.data.matchAll(/…/g)) {
        const r = document.createRange();
        r.setStart(di.currentNode, k.index);
        r.setEnd(di.currentNode, k.index + 1);
        trong.push(r);
      }
    }
    if (window.CSS && CSS.highlights) CSS.highlights.set('cho-trong', new Highlight(...trong));
    nutTrong.hidden = !trong.length;
    nutTrong.textContent = `Còn ${trong.length} chỗ trống, đến chỗ tiếp theo`;
  }
  nutTrong.addEventListener('click', () => {
    const s = getSelection(), dang = s.rangeCount && than.contains(s.anchorNode) ? s.getRangeAt(0) : null;
    const r = (dang && trong.find((t) => t.compareBoundaryPoints(Range.START_TO_START, dang) > 0)) || trong[0];
    than.focus({ preventScroll: true });
    s.removeAllRanges();
    s.addRange(r.cloneRange());
    r.startContainer.parentElement.scrollIntoView({ block: 'center' });
  });

  /* Phần đầu, phần ký và danh sách soát thể thức do máy chủ dựng, để giống hệt bản in */
  let lan = 0;
  async function lamMoi() {
    const so = ++lan;
    o.body.value = doc();
    const du = new URLSearchParams(new FormData(form));
    try {
      const tl = await fetch(form.dataset.giay, { method: 'POST', body: du });
      if (!tl.ok || tl.redirected || so !== lan) return;
      const trang = new DOMParser().parseFromString(await tl.text(), 'text/html');
      ['dau', 'cuoi'].forEach((p) => giay.querySelector(`[data-phan=${p}]`).replaceChildren(...trang.querySelector(`[data-phan=${p}]`).childNodes));
      form.querySelector('[data-soat]').replaceWith(trang.querySelector('[data-soat]'));
    } catch { /* mất mạng thì giữ phần đang hiện, lần sửa sau thử lại */ }
  }
  const henMoi = (ms) => { clearTimeout(choGiay); choGiay = setTimeout(lamMoi, ms); };

  than.addEventListener('input', () => {
    daSua = true;
    if (!than.firstElementChild) { than.replaceChildren(doanRong()); datCon(than.firstChild); }
    xepKieu(khoiDangGo());
    clearTimeout(cho);
    cho = setTimeout(ghi, 350);
    henMoi(900);
  });
  than.addEventListener('blur', () => { xepKieu(null); ghi(); });
  than.addEventListener('keydown', (e) => {
    const phim = e.key.toLowerCase();
    if ((e.ctrlKey || e.metaKey) && (phim === 'z' || phim === 'y')) { e.preventDefault(); luiToi(phim === 'y' || e.shiftKey ? 1 : -1); return; }
    const c = oDangGo();
    if (c && e.key === 'Enter') { e.preventDefault(); return; }
    if (c && e.key === 'Tab') {
      const cac = [...c.closest('table').querySelectorAll('td, th')], ke = cac[cac.indexOf(c) + (e.shiftKey ? -1 : 1)];
      if (ke) { e.preventDefault(); datCon(ke); }
    }
  });
  // Dán từ Word hay trang khác: chỉ lấy chữ, dòng có dấu tab thành bảng
  than.addEventListener('paste', (e) => {
    e.preventDefault();
    const chu = e.clipboardData.getData('text/plain').replace(/\r/g, '').trimEnd();
    if (!chu.includes('\n') || oDangGo()) { document.execCommand('insertText', false, chu.replace(/\s*\n\s*/g, ' ')); return; }
    chenKhoi(taoKhoi(chu.split('\n').map((d) => (d.includes('\t') ? '| ' + d.split('\t').join(' | ') + ' |' : d)).join('\n')));
  });
  function chenKhoi(khoi) {
    const dang = khoiDangGo() || than.lastElementChild;
    dang.after(...khoi);
    if (dang.nodeName === 'P' && !chuDoan(dang)) dang.remove();
    const cuoi = khoi[khoi.length - 1];
    if (cuoi.nodeName === 'TABLE' && !cuoi.nextSibling) cuoi.after(doanRong());
    datCon(khoi[0].nodeName === 'TABLE' ? khoi[0].rows[0].cells[0] : cuoi);
    than.dispatchEvent(new Event('input'));
  }

  /* Thanh công cụ */
  thanh.addEventListener('mousedown', (e) => { if (e.target.closest('button')) e.preventDefault(); }); // giữ con trỏ trên giấy
  thanh.addEventListener('click', (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    if (b.dataset.lenh) { than.focus(); document.execCommand(b.dataset.lenh); }
    else if ('lui' in b.dataset) luiToi(-1);
    else if ('toi' in b.dataset) luiToi(1);
    else if (b.dataset.chen === 'cancu') {
      const p = the('p', 'Căn cứ …;'), cc = [...than.querySelectorAll('.d-cancu')].filter((x) => x.textContent.startsWith('Căn cứ')).pop();
      if (cc) cc.after(p); else than.prepend(p);
      datCon(p);
      than.dispatchEvent(new Event('input'));
    } else if (b.dataset.chen === 'dieu') {
      const so = than.querySelectorAll('.d-dieu').length + 1;
      chenKhoi([the('p', `Điều ${so}. …`)]);
    } else if (b.dataset.chen === 'bang') chenKhoi([veBang([['TT', 'Nội dung', 'Đơn vị thực hiện', 'Thời hạn'], ['1', '…', '…', '…'], ['2', '…', '…', '…']])]);
    else if (b.dataset.bang) suaBang(b.dataset.bang);
  });
  function suaBang(viec) {
    const c = oDangGo();
    if (!c) return;
    const bang = c.closest('table'), hang = c.parentElement, cot = c.cellIndex;
    let den = c;
    if (viec === 'them-hang') {
      const tr = document.createElement('tr');
      [...hang.cells].forEach(() => { const td = the('td'); td.append(document.createElement('br')); tr.append(td); });
      hang.after(tr);
      den = tr.cells[0];
    } else if (viec === 'them-cot') [...bang.rows].forEach((h) => { const moi = the(h.rowIndex ? 'td' : 'th'); moi.append(document.createElement('br')); h.cells[cot].after(moi); if (h === hang) den = moi; });
    else if (viec === 'xoa-hang') {
      if (bang.rows.length === 1) { const p = doanRong(); bang.replaceWith(p); den = p; } else if (hang.rowIndex) { den = (hang.nextElementSibling || hang.previousElementSibling).cells[0]; hang.remove(); }
    } else if (hang.cells.length > 1) { den = hang.cells[cot + 1] || hang.cells[cot - 1]; [...bang.rows].forEach((h) => h.cells[cot] && h.cells[cot].remove()); }
    datCon(den);
    than.dispatchEvent(new Event('input'));
  }
  document.addEventListener('selectionchange', () => {
    if (!than.contains(getSelection().anchorNode)) return;
    thanh.querySelector('.trong-bang').hidden = !oDangGo();
    thanh.querySelectorAll('[data-lenh]').forEach((b) => b.setAttribute('aria-pressed', document.queryCommandState(b.dataset.lenh)));
  });

  /* Thông tin bên phải */
  const kinhGui = form.querySelector('[data-kinh-gui]');
  const CAN_KINH_GUI = ['Công văn', 'Tờ trình', 'Báo cáo'];
  const hienKinhGui = () => { kinhGui.hidden = !CAN_KINH_GUI.includes(o.type.value) && !o.kinhGui.value; };
  form.addEventListener('input', (e) => { if (e.target.name && e.target !== o.body) { daSua = true; henMoi(350); } });
  o.type.addEventListener('change', () => {
    hienKinhGui();
    const dau = mau.find((m) => m.loai === o.type.value);
    if (dau && !doc()) dungMau(dau); else { xepKieu(null); ghi(); }
  });

  function dungMau(m) {
    o.type.value = m.loai;
    o.title.value = m.title;
    o.kinhGui.value = m.kinhGui;
    o.to.value = m.to;
    o.thamQuyen.value = m.thamQuyen;
    ve(m.body.replace('{VANBAN}', 'Văn bản số … ngày … tháng … năm … của … về …'));
    hienKinhGui();
    ghi();
    lamMoi();
  }
  document.querySelectorAll('[data-mau]').forEach((a) => a.addEventListener('click', (e) => {
    e.preventDefault();
    if (daSua && doc() && !confirm('Dùng mẫu này thay cho nội dung đang soạn?')) return;
    dungMau(mau.find((m) => m.ma === a.dataset.mau));
    daSua = false;
    document.querySelector('#chon-mau').close();
  }));

  form.addEventListener('submit', () => { o.body.value = doc(); daSua = false; }, true);
  window.addEventListener('beforeunload', (e) => { if (daSua) e.preventDefault(); });

  /* Khởi động */
  document.execCommand('defaultParagraphSeparator', false, 'p');
  document.execCommand('styleWithCSS', false, false);
  form.classList.add('co-giay');
  o.body.required = false; // ô chữ thường đã ẩn, máy chủ vẫn kiểm tra
  thanh.hidden = false;
  than.contentEditable = 'true';
  than.setAttribute('role', 'textbox');
  than.setAttribute('aria-multiline', 'true');
  than.setAttribute('aria-label', 'Nội dung văn bản');
  than.spellcheck = false;
  ve(o.body.value);
  hienKinhGui();
  ghi();
  if (form.dataset.moi === 'true') window.addEventListener('load', () => document.querySelector('a[href="#chon-mau"]').click());
})();
