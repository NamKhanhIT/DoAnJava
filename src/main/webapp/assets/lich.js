// Biểu mẫu lịch: lọc nhanh danh sách văn bản kèm theo. Văn bản đã chọn luôn hiện.
document.querySelectorAll('[data-chon-vb]').forEach((box) => {
  const input = box.querySelector('[data-loc]');
  input.hidden = false;
  input.addEventListener('input', () => {
    const word = input.value.trim().toLocaleLowerCase('vi');
    box.querySelectorAll('.check').forEach((row) => {
      row.hidden = !row.querySelector('input').checked && !row.textContent.toLocaleLowerCase('vi').includes(word);
    });
  });
  // Enter trong ô lọc không gửi cả biểu mẫu.
  input.addEventListener('keydown', (event) => { if (event.key === 'Enter') event.preventDefault(); });
});

// Sửa lịch: đổi giờ thì ô lý do thành bắt buộc, báo ngay tại chỗ thay vì đợi máy chủ trả lỗi.
const lyDo = document.getElementById('edit-reason');
if (lyDo) {
  const gio = [document.getElementById('event-start'), document.getElementById('event-end')];
  gio.forEach((o) => o.addEventListener('change', () => { lyDo.required = gio.some((x) => x.value !== x.defaultValue); }));
}
