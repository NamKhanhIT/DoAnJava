// Sửa lịch: đổi giờ thì ô lý do thành bắt buộc, báo ngay tại chỗ thay vì đợi máy chủ trả lỗi.
const lyDo = document.getElementById('edit-reason');
if (lyDo) {
  const gio = [document.getElementById('event-start'), document.getElementById('event-end')];
  gio.forEach((o) => o.addEventListener('change', () => { lyDo.required = gio.some((x) => x.value !== x.defaultValue); }));
}
