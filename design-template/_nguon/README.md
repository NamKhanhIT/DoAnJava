# Bộ nguồn dựng canvas và thư mục mẫu

Đây là bộ nguồn đã dựng ra canvas "Bộ giao diện B+F" và thư mục `design-template` nằm ngay bên ngoài. Cần Python 3 có Pillow, Node để chạy lint, và Chrome để chụp ảnh.

## Các phần

| File | Việc |
|---|---|
| `src/*.html`, `src/*.css`, `src/wg/` | Nguồn của từng màn, có chỗ thay như `{{CSS}}`, `{{TOP:vb-di:who=ha}}`, `{{MENU:full:cur=...}}`, `{{SETNAV:...}}`, `{{INC:std.css}}`, `{{WG:kpis}}` |
| `gen.py` | Dựng một màn. Ghi ra `out/<tên>.html` để xem trên máy và `canvas/project/V_<tên>.dc.html` để đăng canvas. Trong file có menu (`NAV`), người xem (`WHO`, `BADGES`, `HIDE`), thanh trên cùng, thanh mục Cài đặt. |
| `mkstaff.py`, `mkperm.py`, `mkset.py`, `mklogin.py`, `mkwg.py` | Sinh nguồn cho các màn có nhiều phần lặp: danh bạ, phân quyền, cài đặt, đăng nhập, các khối của Tổng quan |
| `relayout.py` | Danh sách hàng và khung của canvas (`ROWS`), ghi chú giới thiệu (`INTRO`). Chạy để dựng lại mọi khung và ghi `canvas/project/canvas.json`. |
| `export.py` | Xuất ra thư mục mẫu: làm mới `../pages`, `../assets` và `../index.html` |
| `check.py` | Kiểm tra chữ bắt buộc và chữ cấm của từng màn (`CHECKS`) |
| `test_gen.py` | Kiểm tra người xem, menu, thanh mục Cài đặt |
| `measure.py`, `shot1.sh` | Đo chiều cao nội dung, chụp ảnh màn |

## Lệnh thường dùng

```
python test_gen.py
python gen.py "bf-out-list|Văn bản đi|1440|1240"
python check.py bf-out-list
python relayout.py
python export.py
sh shot1.sh bf-out-list 1440 1240
```

Lint dùng `sloplint.mjs` của skill hallmark: `node <đường dẫn>/sloplint.mjs out/*.html --scope app`.

## Lưu ý

- Ảnh quốc huy lấy từ `src/main/webapp/assets/img` của dự án. Trống đồng nằm ở `canvas/assets`.
- Khi đăng lên canvas, ảnh dùng mã `/_blob/...` của canvas, ghi sẵn trong `gen.py`.
- `out/`, `shots/` và các file `V_*.dc.html` là kết quả dựng, có thể tạo lại nên không đưa vào git.
- Chỉ sửa nguồn trong `src/` hoặc các file `mk*.py`. Không sửa trực tiếp file trong `pages/`, vì lần xuất sau sẽ ghi đè.
