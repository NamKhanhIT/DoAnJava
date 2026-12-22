// Đoạn cuối đi cùng phần ký, để chữ ký không nằm một mình ở trang sau
const doanCuoi = document.querySelector('.a4-than > p:last-child');
if (doanCuoi) {
  const khoi = document.createElement('div');
  khoi.className = 'a4-than doan-cuoi';
  khoi.append(doanCuoi);
  document.querySelector('[data-phan=cuoi]').prepend(khoi);
}
document.querySelector('[data-in]').addEventListener('click', () => window.print());
