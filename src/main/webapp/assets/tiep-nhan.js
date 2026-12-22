// Tiếp nhận văn bản: đọc tệp vừa thả vào rồi điền sẵn số, ngày, cơ quan, trích yếu, hạn và nhiệm vụ
(() => {
  const form = document.querySelector('[data-tiep-nhan]');
  const tha = form.querySelector('[data-tha]');
  const oTep = form.elements.files;
  const tenTep = form.querySelector('[data-ten-tep]');
  const trangThai = form.querySelector('[data-trang-thai]');
  const khungNoiDung = document.querySelector('[data-tep-den]');
  const khungViec = document.querySelector('[data-viec-den]');
  const O = { so: 'no', ngay: 'issued', coQuan: 'issuer', trichYeu: 'title', tomTat: 'summary', han: 'due' };
  const LOAI_DOC = ['docx', 'pdf', 'txt'];
  let luot = 0;   // thả tệp khác khi tệp trước chưa đọc xong thì bỏ kết quả cũ

  function dien(vb) {
    let so = 0;
    Object.entries(O).forEach(([khoa, ten]) => {
      const o = form.elements[ten];
      o.classList.toggle('vua-dien', Boolean(vb[khoa]));
      if (vb[khoa]) { o.value = vb[khoa]; so++; }
      else if (khoa !== 'ngay') o.value = '';   // không giữ lại chữ của tệp trước
      o.dispatchEvent(new Event('change', { bubbles: true }));   // ô ngày vẽ lại theo giá trị mới
    });
    return so;
  }

  function hienViec(viec) {
    khungViec.hidden = !viec.length;
    khungViec.querySelector('ul').replaceChildren(...viec.map((v) => {
      const li = document.createElement('li'), chu = document.createElement('div'), phu = document.createElement('span');
      li.className = 'row'; chu.className = 'row-t'; phu.className = 'row-m';
      chu.append(v.ten, phu);
      phu.textContent = v.han ? 'Hạn ' + v.han.split('-').reverse().join('/') : 'Chưa ghi hạn';
      li.append(chu);
      return li;
    }));
  }

  async function doc(file) {
    const cua = ++luot;
    tenTep.textContent = file.name;
    tha.classList.add('co-tep');
    trangThai.textContent = 'Đang đọc tệp';
    hienViec([]);
    khungNoiDung.hidden = false;
    const than = khungNoiDung.querySelector('[data-noi-dung]');
    than.replaceChildren();
    khungNoiDung.querySelector('[data-xem-lon]').onclick = () => window.xemTep.xem(file.name, { file });
    try {
      if (!LOAI_DOC.includes(window.xemTep.duoi(file.name))) {
        if (file.type.startsWith('image/')) than.append(await window.xemTep.noiDung(file.name, { file }));
        trangThai.textContent = 'Chưa đọc được chữ trong loại tệp này. Bạn nhập các ô bên dưới, tệp vẫn được lưu cùng văn bản.';
        return;
      }
      const kq = await window.xemTep.docThu(file);
      if (cua !== luot) return;
      than.append(window.xemTep.trangGiay(kq.doan, kq.giay));
      if (!kq.doan.length) { trangThai.textContent = 'Tệp là bản quét từ giấy nên không có chữ để đọc. Bạn nhập các ô bên dưới, tệp vẫn được lưu.'; return; }
      const so = dien(kq.vb);
      hienViec(kq.vb.viec);
      trangThai.textContent = `Đã điền ${so} ô.` + (kq.vb.chuaThay.length ? ` Chưa thấy ${kq.vb.chuaThay.join(', ')}, bạn nhập thêm.` : ' Bạn kiểm tra lại rồi ghi sổ.');
    } catch (loi) {
      if (cua !== luot) return;
      trangThai.textContent = loi.message;
      window.thongBao(loi.message, true);
    }
  }

  oTep.addEventListener('change', () => { if (oTep.files[0]) doc(oTep.files[0]); });
  ['dragenter', 'dragover'].forEach((s) => tha.addEventListener(s, (e) => { e.preventDefault(); tha.classList.add('dang-tha'); }));
  ['dragleave', 'drop'].forEach((s) => tha.addEventListener(s, () => tha.classList.remove('dang-tha')));
  tha.addEventListener('drop', (e) => {
    e.preventDefault();
    if (!e.dataTransfer.files[0]) return;
    const dt = new DataTransfer();
    dt.items.add(e.dataTransfer.files[0]);
    oTep.files = dt.files;
    doc(oTep.files[0]);
  });
})();
