// Trang Thống kê, báo cáo: nút in và kiểm tra khoảng ngày trước khi gửi. Tắt JavaScript thì máy chủ vẫn kiểm tra.
(() => {
  const print = document.querySelector('[data-in]');
  if (print) {
    print.hidden = false;
    print.addEventListener('click', () => window.print());
  }

  const form = document.querySelector('[data-loc-bao-cao]');
  if (!form) return;
  const { ky, tu, den, phong, nguoi } = form.elements;
  phong.addEventListener('change', () => { nguoi.value = ''; });
  form.addEventListener('submit', (event) => {
    const custom = ky.value === 'tuy-chon';
    const wrong = custom && tu.value && den.value && tu.value > den.value;
    form.querySelector('.loi').hidden = !wrong;
    if (wrong) event.preventDefault();
    else if (!custom) { tu.disabled = true; den.disabled = true; } // không gửi ngày thừa lên địa chỉ
  });
  window.addEventListener('pageshow', () => { tu.disabled = false; den.disabled = false; });
})();
