// Trang giao việc và ô "người phụ trách" ở form sửa việc. Tắt JavaScript thì các form vẫn gửi được.
(() => {
  // Form sửa việc: ô người phụ trách chỉ hiện cán bộ của phòng đang chọn; đổi hạn thì phải ghi lý do.
  const sua = document.getElementById('form-sua');
  if (sua) {
    const { dept, owner, due, reason } = sua.elements;
    const locPhong = () => {
      owner.querySelectorAll('optgroup').forEach((nhom) => { nhom.hidden = nhom.disabled = nhom.dataset.phong !== dept.value; });
      if (owner.selectedOptions[0]?.parentElement.disabled) owner.value = '';
    };
    if (dept && owner) { dept.addEventListener('change', locPhong); locPhong(); }
    if (due) {
      const cu = due.value;
      const xetHan = () => { reason.required = Boolean(cu) && due.value !== cu; };
      due.addEventListener('input', xetHan);
      due.addEventListener('change', xetHan);
    }
  }

  const form = document.getElementById('giao-viec');
  if (!form) return;
  const { dept, due, checklist, title } = form.elements;
  const tim = (id) => document.getElementById(id);
  const taoThe = (ten, chu, lop) => Object.assign(document.createElement(ten), { textContent: chu || '', className: lop || '' });
  const bieuTuong = (id) => {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'ic');
    svg.setAttribute('aria-hidden', 'true');
    svg.append(document.createElementNS('http://www.w3.org/2000/svg', 'use'));
    svg.firstChild.setAttribute('href', '#' + id);
    return svg;
  };

  /* Đầu việc: danh sách thêm, xóa; nội dung thật vẫn nằm ở ô checklist, mỗi dòng một đầu việc. */
  const dong = () => checklist.value.split('\n').map((d) => d.trim()).filter(Boolean);
  const ds = taoThe('ul', '', 'dau-viec');
  const moi = Object.assign(taoThe('input'), { type: 'text', maxLength: 300, placeholder: 'Viết đầu việc rồi bấm Thêm' });
  const nutThem = Object.assign(taoThe('button', 'Thêm', 'btn'), { type: 'button' });
  nutThem.prepend(bieuTuong('i-plus'));
  moi.setAttribute('aria-label', 'Đầu việc mới');
  function veDauViec() {
    const them = taoThe('li', '', 'them');
    them.append(moi, nutThem);
    ds.replaceChildren(...dong().map((chu, i) => {
      const li = taoThe('li'), xoa = Object.assign(taoThe('button', '', 'btn btn-g btn-ic'), { type: 'button' });
      xoa.setAttribute('aria-label', 'Xóa đầu việc: ' + chu);
      xoa.append(bieuTuong('i-close'));
      xoa.addEventListener('click', () => { checklist.value = dong().filter((_, j) => j !== i).join('\n'); veDauViec(); moi.focus(); });
      li.append(taoThe('span', i + 1, 'so'), taoThe('span', chu), xoa);
      return li;
    }), them);
  }
  function themDauViec() {
    const chu = moi.value.trim();
    if (chu && !dong().includes(chu)) checklist.value = [...dong(), chu].join('\n');
    moi.value = '';
    veDauViec();
  }
  nutThem.addEventListener('click', () => { themDauViec(); moi.focus(); });
  moi.addEventListener('keydown', (e) => { if (e.key === 'Enter' && !e.isComposing) { e.preventDefault(); themDauViec(); moi.focus(); } });
  checklist.hidden = true;
  const nhan = document.querySelector('#dau-viec label');
  nhan.removeAttribute('for');
  nhan.querySelector('.hint').textContent = 'Làm đủ mới nộp được kết quả';
  tim('dau-viec').append(ds);
  veDauViec();

  /* Hạn: bấm mốc gợi ý là điền; báo khi rơi vào thứ Bảy, Chủ nhật hoặc ngày lễ. */
  const THU = ['Chủ nhật', 'thứ Hai', 'thứ Ba', 'thứ Tư', 'thứ Năm', 'thứ Sáu', 'thứ Bảy'];
  const moc = [...document.querySelectorAll('[data-han]')];
  const canhBao = tim('ngay-nghi'), ngayLe = canhBao.dataset.nghi.split(' ');
  const thu = () => new Date(due.value.slice(0, 10) + 'T00:00').getDay();
  function xetHan() {
    moc.forEach((nut) => nut.setAttribute('aria-pressed', String(nut.dataset.han === due.value)));
    const cuoiTuan = due.value && [0, 6].includes(thu());
    canhBao.hidden = !cuoiTuan && !(due.value && ngayLe.includes(due.value.slice(0, 10)));
    canhBao.lastElementChild.textContent = `Hạn rơi vào ${cuoiTuan ? 'cuối tuần' : 'ngày nghỉ lễ'}, bạn kiểm tra lại giúp.`;
    tomTat();
  }
  tim('moc-han').hidden = false;
  moc.forEach((nut) => nut.addEventListener('click', () => {
    due.value = nut.dataset.han;
    due.dispatchEvent(new Event('change', { bubbles: true }));
  }));
  due.addEventListener('input', xetHan);
  due.addEventListener('change', xetHan);

  /* Người làm: phòng đang chọn nằm trên, các phòng còn lại chỉ để chọn người phối hợp. */
  const nhom = [...document.querySelectorAll('.nhom')];
  function chonPhong() {
    nhom.forEach((n) => {
      const dung = n.dataset.phong === dept.value;
      tim(dung ? 'phong-chon' : 'phong-khac').append(n);
      n.querySelectorAll('[type=radio]').forEach((o) => { o.disabled = !dung; if (!dung) o.checked = false; });
    });
    xetNguoi();
  }
  function xetNguoi() {
    form.querySelectorAll('.hang [type=checkbox]').forEach((o) => {
      const hang = o.closest('.hang'), phuTrach = Boolean(hang.querySelector('[type=radio]')?.checked);
      hang.classList.toggle('dang-chon', phuTrach);
      o.disabled = phuTrach;
      if (phuTrach) o.checked = false;
    });
    tomTat();
  }
  dept.options[0].remove();
  if ([...dept.options].some((o) => o.value === dept.dataset.san)) dept.value = dept.dataset.san;
  dept.addEventListener('change', chonPhong);
  form.addEventListener('change', (e) => { if (e.target.closest('.hang')) xetNguoi(); });

  /* Dòng tóm tắt cạnh nút Giao việc. */
  function tomTat() {
    const ten = (o) => o.closest('.hang').querySelector('b').textContent;
    const phuTrach = form.querySelector('[name=owner]:checked'), phoiHop = [...form.querySelectorAll('[name=collab]:checked')].map(ten);
    const cau = [];
    if (phuTrach) cau.push('Giao cho ', taoThe('b', ten(phuTrach))); else cau.push('Chưa chọn người phụ trách');
    if (phoiHop.length) cau.push(', phối hợp ' + phoiHop.join(', '));
    if (due.value) {
      const [nam, thang, ngay] = due.value.slice(0, 10).split('-');
      cau.push('. Hạn ', taoThe('b', `${due.value.slice(11, 16)} ${THU[thu()]}, ${ngay}/${thang}/${nam}`));
    } else cau.push('. Chưa chọn hạn');
    tim('tom-tat').replaceChildren(...cau, '. Bạn là người duyệt.');
  }
  chonPhong();
  xetHan();

  tim('bo-nguon')?.addEventListener('click', (e) => {
    e.preventDefault();
    form.elements.doc.value = '';
    tim('nguon').remove();
    title.focus();
  });
  form.addEventListener('submit', themDauViec);
})();
