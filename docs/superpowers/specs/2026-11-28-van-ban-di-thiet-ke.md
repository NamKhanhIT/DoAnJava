# Văn bản đi: thiết kế (đợt vẽ thứ tư)

Ngày 28/11/2026. Đây là bản thiết kế ngắn, ghi lại những gì chủ dự án đã chốt qua 13 câu hỏi (tất cả chọn theo đề xuất). Phần vẽ dùng chung bộ công cụ, quy ước và ràng buộc của [đợt 3](2026-11-28-canvas-dot-3-thiet-ke.md).

## Mục đích

Văn bản đi phải bắt nguồn từ kết quả công việc. Cán bộ làm xong việc thì nạp kết quả; kết quả được duyệt sẽ được lưu lại, để khi cần soạn văn bản đi chỉ việc lấy ra, ghép vào mẫu có sẵn rồi gửi sang iOffice. Vẫn giữ cách soạn tự do từ mẫu trống. Văn bản đi là nơi có sẵn mẫu cho từng loại văn bản.

## Đã chốt

1. Chỉ kết quả **đã được duyệt** mới dùng để soạn. Một văn bản đi được ghép từ một hoặc nhiều kết quả. Mỗi đoạn trong bản nháp ghi rõ lấy từ kết quả nào.
2. **Mẫu:**
   - Có bộ mẫu chung theo Nghị định 30/2020: công văn, quyết định, kế hoạch, báo cáo, thông báo, giấy mời, tờ trình, biên bản.
   - Cộng thêm mẫu riêng của từng xã. Ai có quyền riêng mới "Quản lý mẫu văn bản" thì được sửa; mặc định Lãnh đạo và Văn thư có quyền này. Mỗi lần sửa mẫu đều ghi nhật ký và giữ bản cũ.
   - Phần thể thức bị khóa: quốc hiệu, tên cơ quan lấy từ cấu hình của xã, chỗ để số dạng "…/TB-UBND" để trống cho iOffice cấp, nơi nhận mặc định. Chỉ phần nội dung là sửa được.
3. **Soạn** trên web là cách chính. Nút "Mở bằng Word" là cách phụ: tải file .docx về, sửa xong thì nạp lại.
4. **Người soạn:** bất kỳ ai có quyền Văn bản, Tạo và xem được việc đó. Mặc định gợi ý người đã làm việc.
5. **Bắt đầu soạn** từ trang Văn bản đi (Soạn mới, rồi Lấy từ kết quả) hoặc ngay từ một việc vừa được duyệt (hệ thống hỏi "Soạn văn bản đi?").
6. **Nối với văn bản đến:** nếu việc sinh ra từ một văn bản đến, bản nháp tự ghi phần căn cứ hoặc phúc đáp văn bản đó. Khi phát hành, văn bản đến được đánh dấu "Đã trả lời bằng văn bản số …", và việc gốc được ghi "Đã ra văn bản số …".
7. **Duyệt nội dung** luôn có một lần trong hệ thống. Phần lấy từ kết quả đã duyệt được làm mờ, phần mới được làm nổi để người duyệt đọc.
8. **Đẩy sang iOffice:** người soạn làm, văn thư làm thay khi cần. Extension điền sẵn phiếu tạo văn bản đi trên iOffice và ghi một mã ngắn vào ô ghi chú; người dùng tự bấm gửi. Ký số, cấp số và phát hành làm trên iOffice.
9. **Kéo về:** extension của bất kỳ ai thấy bản đã phát hành sẽ nhận ra nó qua mã ngắn, rồi đưa vào sổ văn bản đi. Bản phát hành là bản chuẩn. Trợ lý ghi những chỗ khác với bản đã duyệt, không chặn.

## Khung vẽ (hàng mới "Văn bản đi")

| Khung | Người xem | Nội dung chính |
|---|---|---|
| `bf-out-list` Văn bản đi | Mai Lan | 5 tab theo chặng; sổ đã phát hành từ số 195 đến 214; cột nguồn: từ kết quả hay soạn tự do |
| `bf-out-start` Soạn mới | Thu Hà | Chọn mẫu (mẫu chung, mẫu của xã), Lấy từ kết quả (đã chọn CV-2610-012) |
| `bf-out-compose` Soạn văn bản đi | Thu Hà | Tờ trình đề nghị công nhận nhà văn hóa đạt chuẩn: thể thức khóa, đoạn có nguồn, căn cứ văn bản 0307, kiểm tra thể thức |
| `bf-out-review` Duyệt nội dung | Mai Lan | Phần mới nổi, phần cũ làm mờ, góp ý, Duyệt nội dung hoặc Trả lại |
| `bf-out-ioffice` Đẩy sang iOffice và kéo về | Thu Hà | Phiếu iOffice điền sẵn, có mã; bản phát hành số 215/TTr-UBND; "Khác bản duyệt"; văn bản 0307 đã trả lời |
| `bf-out-templates` Mẫu văn bản của xã | Thanh Tâm | Mẫu chung và mẫu của xã, phần bị khóa, lịch sử sửa |

Sửa thêm hai khung cũ:
- `bf-task`: có nút "Soạn văn bản đi từ kết quả này" sau khi duyệt.
- `bf-perm`: có thêm quyền riêng "Quản lý mẫu văn bản".

## Dữ liệu mẫu (người thiết kế tự quyết)

- **Mạch chính:** việc t13 CV-2610-012 "Hoàn thiện hồ sơ đề nghị công nhận nhà văn hóa đạt chuẩn". Thu Hà làm, Mai Lan giao; việc đã xong ngày 27/10.
  - Văn bản đi soạn từ việc này là "Tờ trình đề nghị công nhận Nhà văn hóa xóm 3 đạt chuẩn năm 2026", gửi Sở Văn hóa, Thể thao và Du lịch, phúc đáp văn bản đến 0307.
  - Số 215 là kết quả giả định sau khi văn bản được phát hành.
- **Kết quả đã duyệt khác** để minh họa ghép nhiều kết quả: t14 CV-2610-010 của Ngọc Anh.
- **Dự thảo có sẵn:**
  - d5 Giấy mời họp giao ban tháng 11: soạn tự do, đang soạn.
  - d6 Thông báo lịch tiếp công dân: chờ duyệt nội dung.

## Không làm

- Không viết code Java.
- Không ký số hay cấp số trong hệ thống.
- Không cho người soạn sửa phần thể thức trong từng văn bản.
