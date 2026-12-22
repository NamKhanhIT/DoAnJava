// Đồng hồ ở dải chào: trang đã in sẵn giờ máy chủ, tệp này chỉ cho giờ chạy tiếp.
// Tính theo khoảng lệch với máy người dùng nên máy sai giờ vẫn hiện đúng.
(() => {
  const the = document.querySelector('[data-dong-ho]');
  if (!the) return;
  const mayChu = new Date(the.dateTime);
  const lech = mayChu - Date.now();
  const hai = so => String(so).padStart(2, '0');
  setInterval(() => {
    const luc = new Date(Date.now() + lech);
    if (luc.getDate() !== mayChu.getDate()) return location.reload();   // sang ngày mới: lấy lại lịch và hạn
    the.querySelector('[data-gio]').textContent = hai(luc.getHours()) + ':' + hai(luc.getMinutes());
  }, 1000);
})();
