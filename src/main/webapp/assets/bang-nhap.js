// Bảng nháp kết luận: chọn phòng nào thì chỉ hiện người của phòng đó. Tắt JavaScript bảng vẫn dùng được.
document.querySelectorAll('[data-bang-nhap] .bn-bang tbody tr').forEach((dong) => {
  const phong = dong.querySelector('[data-phong]');
  const nguoi = dong.querySelector('[data-nguoi]');

  // Chọn phòng rồi thì chỉ còn người của phòng đó.
  const locNguoi = () => {
    nguoi.querySelectorAll('optgroup').forEach((nhom) => {
      nhom.hidden = nhom.disabled = phong.value !== '' && nhom.dataset.ma !== phong.value;
    });
  };
  phong.addEventListener('change', () => {
    const nhom = nguoi.selectedOptions[0]?.closest('optgroup');
    if (phong.value && nhom && nhom.dataset.ma !== phong.value) nguoi.value = '';
    locNguoi();
  });
  nguoi.addEventListener('change', () => {
    const nhom = nguoi.selectedOptions[0]?.closest('optgroup');
    if (nhom && !phong.value) { phong.value = nhom.dataset.ma; locNguoi(); }
  });
  // Nháp cũ có thể để người khác phòng: giữ nguyên, chỉ lọc khi khớp.
  if (!nguoi.value || nguoi.selectedOptions[0].closest('optgroup').dataset.ma === phong.value) locNguoi();
});
