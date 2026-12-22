// Trang duyệt: một ô nhận xét dùng cho cả hai nút. Trả lại thì ô này gửi đi là "lý do" và không được để trống.
(() => {
  const form = document.getElementById('form-duyet');
  if (!form) return;
  const nhanXet = document.getElementById('nhan-xet'), loi = document.getElementById('loi-duyet');
  form.addEventListener('submit', (event) => {
    const traLai = event.submitter?.value === 'returnTask';
    loi.textContent = '';
    if (traLai && !nhanXet.value.trim()) loi.textContent = 'Bạn cần ghi lý do trước khi trả lại.';
    if (!traLai && form.querySelector('[name=items]:checked')) loi.textContent = 'Đang có mục đánh dấu cần làm lại. Bỏ dấu rồi duyệt, hoặc trả lại để bổ sung.';
    if (loi.textContent) {
      event.preventDefault();
      event.stopPropagation();   // không hỏi xác nhận nữa
      nhanXet.focus();
      return;
    }
    nhanXet.name = traLai ? 'reason' : 'comment';
  });
})();
