// Ô chọn văn bản trong kho và tệp trên máy
document.querySelectorAll('[data-chon-tep]').forEach((khoi) => {
  const oTep = khoi.querySelector('input[type=file]');
  const daChon = khoi.querySelector('[data-da-chon]');
  const kho = khoi.querySelector('[data-kho]');
  const the = (ten, chu, lop) => Object.assign(document.createElement(ten), { textContent: chu || '', className: lop || '' });
  let tep = [];

  function hinh(ten) {
    const d = window.xemTep.duoi(ten);
    return the('span', { docx: 'DOC', doc: 'DOC', pdf: 'PDF', xlsx: 'XLS', xls: 'XLS', csv: 'XLS', pptx: 'PPT', ppt: 'PPT', txt: 'TXT' }[d] || 'ẢNH', 'hinh-tep');
  }
  function nut(chu, lam) {
    const b = Object.assign(the('button', chu, 'link'), { type: 'button' });
    b.addEventListener('click', lam);
    return b;
  }
  function muc(hinhTep, ten, phu, xem, bo) {
    const li = the('li'), chu = the('span', '', 'chu');
    chu.append(the('b', ten), the('span', phu, 'phu'));
    li.append(hinhTep, chu, nut('Xem trước', xem), nut('Bỏ', bo));
    return li;
  }
  function luuTep() {
    const dt = new DataTransfer();
    tep.forEach((f) => dt.items.add(f));
    oTep.files = dt.files;
    ve();
  }
  function ve() {
    const vb = kho ? [...kho.querySelectorAll('input[name=doc]:checked')] : [];
    daChon.replaceChildren(
      ...vb.map((o) => {
        const nhan = o.closest('label');
        return muc(nhan.querySelector('.hinh-tep').cloneNode(true), nhan.querySelector('.ten').textContent, nhan.querySelector('b').textContent,
          () => o.closest('.o-tep').querySelector('[data-xem-vb]').click(), () => { o.checked = false; ve(); });
      }),
      ...tep.map((f, i) => muc(hinh(f.name), f.name, `${Math.max(1, Math.round(f.size / 1024))} KB`,
        () => window.xemTep.xem(f.name, { file: f }), () => { tep.splice(i, 1); luuTep(); })));
    daChon.hidden = !daChon.children.length;
    if (kho) kho.querySelector('[data-dem]').textContent = vb.length ? `Đã chọn ${vb.length} văn bản` : 'Chưa chọn văn bản nào';
  }
  function them(ds) {
    for (const f of ds) {
      if (f.size > 5 * 1024 * 1024) window.thongBao(`Tệp ${f.name} lớn hơn 5 MB nên chưa thêm được.`, true);
      else if (tep.length >= 10) { window.thongBao('Mỗi lần gửi kèm tối đa 10 tệp.', true); break; }
      else if (!tep.some((t) => t.name === f.name && t.size === f.size)) tep.push(f);
    }
    luuTep();
  }
  oTep.addEventListener('change', () => them([...oTep.files]));
  const tha = khoi.querySelector('[data-tha]');
  ['dragenter', 'dragover'].forEach((s) => tha.addEventListener(s, (e) => { e.preventDefault(); tha.classList.add('dang-tha'); }));
  ['dragleave', 'drop'].forEach((s) => tha.addEventListener(s, () => tha.classList.remove('dang-tha')));
  tha.addEventListener('drop', (e) => { e.preventDefault(); them([...e.dataTransfer.files]); });

  if (kho) {
    const tim = kho.querySelector('[data-tim]');
    khoi.querySelector('[data-mo-kho]').addEventListener('click', () => { kho.showModal(); tim.focus(); });
    kho.addEventListener('click', (e) => { if (e.target === kho || e.target.closest('[data-dong]')) kho.close(); });
    kho.addEventListener('change', (e) => { if (e.target.name === 'doc') ve(); });
    // Esc hoặc đóng hộp này không đóng luôn khung trượt bên ngoài
    ['close', 'cancel'].forEach((s) => kho.addEventListener(s, (e) => e.stopPropagation()));
    tim.addEventListener('input', () => {
      const tu = tim.value.trim().toLocaleLowerCase('vi');
      let con = 0;
      kho.querySelectorAll('.o-tep').forEach((o) => { o.hidden = !o.textContent.toLocaleLowerCase('vi').includes(tu); if (!o.hidden) con++; });
      kho.querySelector('[data-rong]').hidden = con > 0;
    });
    tim.addEventListener('keydown', (e) => { if (e.key === 'Enter') e.preventDefault(); });
  }
  ve();
});
