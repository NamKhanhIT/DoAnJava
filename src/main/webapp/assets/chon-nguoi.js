// Hộp chọn nhiều người (tags/chonNguoi.tag): ghi tên người đã chọn lên ô, bấm ra ngoài thì đóng.
const hopChonNguoi = [...document.querySelectorAll('[data-chon-nguoi]')];
const ghiTenDaChon = (hop) => {
  const ten = [...hop.querySelectorAll('input:checked')].map((o) => o.closest('label').textContent.trim());
  hop.querySelector('[data-da-chon]').textContent = ten.join(', ') || 'Chọn người';
};
hopChonNguoi.forEach((hop) => hop.addEventListener('change', () => ghiTenDaChon(hop)));
document.addEventListener('click', (e) => hopChonNguoi.forEach((hop) => { if (!hop.contains(e.target)) hop.open = false; }));

// Biểu mẫu chuyển văn bản: mỗi người chỉ giữ một vai trò, chọn ở ô sau thì bỏ ở ô trước.
document.querySelectorAll('form[data-mot-vai]').forEach((form) => form.addEventListener('change', (e) => {
  const vua = e.target;
  if (!vua.value || (vua.type === 'checkbox' && !vua.checked)) return;
  form.querySelectorAll('input[type=checkbox]:checked').forEach((o) => {
    if (o !== vua && o.value === vua.value) { o.checked = false; ghiTenDaChon(o.closest('[data-chon-nguoi]')); }
  });
  const chuTri = form.querySelector('select');
  if (chuTri !== vua && chuTri.value === vua.value) chuTri.value = '';
}));
