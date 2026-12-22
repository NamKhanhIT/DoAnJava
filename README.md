# Đồ án Văn phòng thông minh UBND cấp xã

Ứng dụng Java Servlet/JSP độc lập cho học phần. Bản chạy sẵn dùng dữ liệu minh họa lấy bối cảnh xã Nam Đàn (xem [Dữ liệu có sẵn](#dữ-liệu-có-sẵn)), chạy trong VS Code để kiểm thử tại chỗ và có thể đóng gói WAR để nhóm thử qua tên miền HTTPS.

## Chạy trên máy Windows đã chuẩn bị

Trên máy đang làm đồ án, mở **File → Open Folder** và chọn `E:\University\Java\Doan`. Bộ công cụ riêng nằm trong `.tools/` của dự án.

| Công cụ | Bản cài | Vị trí trong Doan |
| --- | --- | --- |
| Temurin JDK | 25.0.5.1+2, đã vá Java4Shell | `.tools/jdk-25.0.5.1+2` |
| Tomcat | 11.0.29 | `.tools/apache-tomcat-11.0.29` |
| Maven | 3.10.2 | `.tools/apache-maven-3.10.2` |
| VS Code | Extension Pack for Java | **Extensions** trong VS Code |

1. Mở terminal PowerShell trong thư mục gốc và chạy lệnh sau. Script xác nhận JDK, kiểm thử nghiệp vụ, đóng gói WAR và mở Tomcat trên loopback.

   ```powershell
   .\scripts\Start-Doan.ps1
   ```

2. Khi log hiện **Server startup in**, mở [bản demo local](http://127.0.0.1:8080). Cổng HTTP mặc định là **8080**. Nếu cổng đã được dùng, chạy `.\scripts\Start-Doan.ps1 -Port 8082` và dùng địa chỉ mà script in ra.
3. Trong VS Code có thể dùng **Tasks: Run Task → Doan: Chạy Tomcat**. Để đặt breakpoint, mở **Run and Debug → Java demo (Tomcat)** rồi nhấn **F5**. Trình gỡ lỗi gắn vào `127.0.0.1:8000`.
4. Dừng bằng **Ctrl+C** ở terminal đã chạy Tomcat hoặc **Tasks: Terminate Task** trong VS Code. Hồ sơ mẫu đã chỉnh được giữ trong `data/`.

## Cài trên máy Windows của thành viên

1. Cài **VS Code** và **Extension Pack for Java**. Trong VS Code, nhấn `Ctrl+Shift+X` và tìm extension của Microsoft. [Tài liệu VS Code Java](https://code.visualstudio.com/docs/java/java-tutorial)
2. Tải **Temurin JDK 25 LTS đã vá** bản JDK đúng kiến trúc máy. Giải nén vào thư mục chứa `bin\java.exe` và `bin\javac.exe`. Mốc vá xác nhận là **25.0.5.1+2**. Nếu học phần yêu cầu JVM 21, dùng Temurin **21.0.13.1+2** hoặc bản cập nhật bảo mật mới hơn trong nhánh đó. Maven biên dịch đích Java 21. [Tải Temurin 25 đã vá](https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.5.1%2B2) · [Thông báo bản vá của Adoptium](https://adoptium.net/news/2026/11/temurin-november-2026-cspu-java4shell/)
3. Tải **Tomcat 11 Core ZIP** bản cập nhật ổn định của nhánh 11.0.x. Đối chiếu SHA-512 theo trang Apache rồi giải nén vào thư mục có `bin\catalina.bat`. [Tải Tomcat 11](https://tomcat.apache.org/download-11.cgi)
4. Mở **Edit environment variables for your account** trong Windows. Tạo hai biến người dùng `UBND_JAVA_HOME` và `UBND_TOMCAT_HOME` trỏ vào hai thư mục vừa giải nén. Đóng hẳn rồi mở lại VS Code. Chọn thư mục Doan và mở terminal mới.
5. Xác nhận phiên bản trước khi chạy mã.

   ```powershell
   $env:JAVA_HOME = $env:UBND_JAVA_HOME
   $env:JRE_HOME = $env:JAVA_HOME
   $env:CATALINA_HOME = $env:UBND_TOMCAT_HOME
   & (Join-Path $env:JAVA_HOME 'bin\java.exe') -version
   & (Join-Path $env:JAVA_HOME 'bin\javac.exe') -version
   & (Join-Path $env:CATALINA_HOME 'bin\catalina.bat') version
   ```

   Dòng JVM của Tomcat cần khớp bản JDK vừa kiểm tra. Nếu VS Code chưa nhận JDK, mở **Java: Configure Java Runtime** để đối chiếu đường dẫn. [Tài liệu runtime của VS Code](https://code.visualstudio.com/docs/java/java-project#_configure-runtime-for-projects)
6. Chạy `.\scripts\Start-Doan.ps1`. Script dùng Maven cài sẵn trong `.tools/` nếu có, hoặc Maven Wrapper đi kèm dự án. Lần đầu Wrapper và Maven cần tải các gói từ Maven Central. [Maven Wrapper](https://maven.apache.org/wrapper/)

## Dữ liệu thử trên máy cá nhân

| Vai trò | Tài khoản demo |
| --- | --- |
| Văn thư | `tam.ntt@namdan.example` |
| Lãnh đạo | `lan.ttm@namdan.example` |
| Cán bộ phụ trách | `duc.hm@namdan.example` |
| Quản trị | `bao.tq@dev.example` |

Cấu hình **local** dùng mật khẩu mẫu `DemoNamDan!2026`. Sử dụng mã OTP hiển thị trên màn hình đăng nhập local. Có thể mở cửa sổ riêng tư hoặc ba hồ sơ trình duyệt để thao tác bằng ba vai trò.

1. Văn thư vào **Kho văn bản → Tiếp nhận văn bản**, chọn văn bản có hạn hoặc văn bản cần xác nhận hạn, kiểm tra và ghi sổ.
2. Lãnh đạo mở văn bản, chọn **Giao việc từ văn bản này**, chọn phòng và người phụ trách, đặt hạn và nhập checklist.
3. Cán bộ làm checklist, đặt nhắc việc, mở tệp Word có sẵn, đính kèm tệp và nộp kết quả. Lãnh đạo có thể trả bổ sung rồi duyệt lần nộp lại.
4. Kiểm tra **Lịch công tác**, **Thông báo**, **Thống kê, báo cáo** và luồng văn bản đi: duyệt, ký duyệt, cấp số.

### Gửi mã đăng nhập qua email

Mặc định bản local hiện mã ngay trên màn hình. Muốn gửi mã về email thật:

1. Chép `mail.local.example.properties` thành `mail.local.properties` ở thư mục gốc. Tệp này đã nằm trong `.gitignore`.
2. Điền `mail.key` (khóa API của dịch vụ gửi thư) và `mail.from` (địa chỉ gửi đã được dịch vụ xác nhận), rồi chạy lại `Start-Doan.ps1`.
3. Trong phần mềm, bấm vào tên mình, chọn **Email và bảo mật** để xác minh địa chỉ nhận mã.

Trên máy chủ có thể dùng biến môi trường `UBND_MAIL_KEY`, `UBND_MAIL_FROM` thay cho tệp.

## Chức năng và giao diện

Phần mềm mang tên **Hành chính số**. Giao diện dùng chữ Radio Canada (tự lưu trong `assets/fonts`, không tải từ mạng), nền sáng, menu trái xanh có họa tiết trống đồng, nhãn trạng thái luôn có chữ đi kèm màu, có nền tối. Menu xếp theo năm nhóm: Tổng quan, Công việc, Kho văn bản, Lịch công tác, Điều hành. Chạy được trên màn hình điện thoại.

| Màn hình | Chức năng |
| --- | --- |
| Tổng quan | Lời chào kèm ngày giờ và câu tóm tắt, biểu đồ hạn của việc đang mở, trạng thái công việc, giao mới và hoàn thành theo tuần, lịch hôm nay, văn bản đến chưa giao. |
| Việc cần xử lý | Gom kết quả chờ duyệt, việc trễ hạn và văn bản chưa giao vào một trang, xử lý từng dòng. |
| Công việc | Tab Tất cả/Việc của tôi/Tôi giao/Chờ tôi duyệt/Quá hạn, lọc theo trạng thái và ưu tiên, sắp xếp theo hạn/ưu tiên/mới giao, chế độ **Danh sách** và **Kanban**. Hạn hiển thị tương đối (“Trễ 17 giờ”, “Còn 2 ngày”). |
| Chi tiết việc | Checklist dạng ô đánh dấu có thanh tiến độ, phần phối hợp, nộp/duyệt/trả bổ sung, **trao đổi (bình luận)**, dòng thời gian các lần nộp, lịch sử đổi hạn, nhắc việc cá nhân. |
| Kho văn bản | Tab đến, đi, chưa đọc; tìm theo số ký hiệu, trích yếu, cơ quan; chuyển xử lý cho người chủ trì, phối hợp và nhận để biết; giao việc hoặc tách nội dung chỉ đạo thành nhiều việc; kết thúc văn bản; tiến trình trình duyệt, ký, phát hành văn bản đi. |
| Lịch công tác | Bốn kiểu xem **Ngày, Tuần, Tháng, Danh sách**; **Lịch của tôi** hoặc **Lịch chung**; bật tắt sự kiện và hạn công việc trên lịch; lưới giờ 15 phút có vạch giờ hiện tại; cảnh báo trùng giờ; lời mời chờ phản hồi trả lời ngay tại chỗ; lịch nhỏ; xem nhanh chi tiết bên cạnh. |
| Kết luận cuộc họp | Dán nội dung kết luận vào lịch họp, phần mềm tách từng dòng thành việc nháp và gợi ý phòng, người, hạn theo quy tắc (không dùng AI); người chủ trì kiểm tra rồi giao tất cả một lần. |
| Thống kê, báo cáo | Chọn kỳ tháng, quý, năm hoặc tự chọn ngày; biểu đồ; điểm KPI 0–100 = 50% đúng hạn + 30% hoàn thành + 20% chất lượng (lần nộp không bị trả), xếp loại tham khảo bốn mức theo Nghị định 335/2025/NĐ-CP (từ 90 / 70 / 50), theo cán bộ và phòng ban, **xuất Excel (.xlsx)** cho tài khoản có quyền `export`. |
| Duyệt kết quả | Danh sách bên trái, nội dung đã nộp bên phải; duyệt hoặc trả lại kèm nhận xét, đánh dấu đầu việc cần làm lại. |
| Cán bộ và phòng ban | Thành viên từng phòng, khối lượng việc (mở, trễ, chờ duyệt, xong), mời cán bộ mới bằng liên kết kích hoạt, khôi phục tài khoản tạm ngưng. |
| Bàn giao khi tạm ngưng | Lãnh đạo chọn cán bộ, chọn người nhận cùng phòng cho từng việc đang mở, xác nhận để chuyển việc và tạm ngưng tài khoản. |
| Ủy quyền | Cấp quyền trong phạm vi mình có, thu hồi có lý do. Ngoài quyền xử lý công việc còn có Cài đặt đơn vị; Bàn giao, khóa tài khoản; Cho quản trị xem dữ liệu. |
| Trang cá nhân | Mở từ menu tên người dùng: hồ sơ, xác minh email nhận mã đăng nhập, thiết bị đang đăng nhập, bật tắt thông báo theo nhóm, giao diện, quyền đang có. |
| Cài đặt đơn vị | Giờ làm việc, nhắc hạn cho cả xã, bật tắt trợ lý. Cần quyền Cài đặt đơn vị. |
| Hỗ trợ và góp ý | Cán bộ gửi yêu cầu theo loại và mức độ, kèm một ảnh; trao đổi qua lại với quản trị, chấm điểm khi xong. Quản trị muốn xem số liệu phải xin, người có quyền ở xã cho xem trong số giờ nhất định. Góp ý, phản ánh chỉ người gửi và quản trị đọc được. |
| Hướng dẫn | Trang hướng dẫn theo vai trò. |
| Trợ lý hỏi nhanh | Nút robot ở góc phải mọi trang, kéo được; trả lời câu hỏi thường gặp (hôm nay làm gì, việc trễ, chờ duyệt, văn bản chưa đọc, lịch tuần) và tìm theo từ khóa, chỉ trên dữ liệu được xem, không gọi AI bên ngoài. |
| Khu quản trị | Tổng quan, Đơn vị, Tài khoản, Hỗ trợ, Góp ý, Cấp quyền, Nhật ký. Mỗi trang cần một quyền riêng, chưa được cấp thì không thấy trong menu và mở đường dẫn sẽ báo 403. |
| Đăng nhập, kích hoạt | Đăng nhập bằng mật khẩu và mã xác minh; trang `/kich-hoat` để cán bộ được mời đặt mật khẩu. |
| Tìm kiếm | Tìm chung trong công việc, văn bản và lịch trong phạm vi quyền của người đăng nhập. |

Bản VPS dùng tài khoản nhóm được cấp riêng. Thành viên chỉ kiểm thử bản VPS cần trình duyệt và tài khoản thử. [Hướng dẫn VPS](docs/huong-dan-vps.md)

Mặc định bản local lưu vào tệp JSON trong `data/`. Để lưu vào PostgreSQL, chạy `.\scripts\Setup-MemberDb.ps1` một lần rồi `.\scripts\Start-Doan.ps1 -Postgres`. [Hướng dẫn PostgreSQL](docs/huong-dan-postgresql.md)

## Dữ liệu có sẵn

- `src/main/resources/demo/seed.json`: 24 cán bộ ở 6 phòng, đơn vị; 70 văn bản; 46 công việc; 15 lịch. Ngày tháng tự dời theo ngày khởi tạo kho.
- `src/main/resources/demo/files/`: 33 tệp Word soạn theo thể thức Nghị định 30/2020/NĐ-CP, để dạng dự thảo, chưa ký, chưa đóng dấu.
- Cùng thư mục có 3 tệp nguyên bản tải từ `datafiles.chinhphu.vn`: Phụ lục II Thông tư 25/2026/TT-BNNMT, Văn bản hợp nhất 15/2026 về trợ cấp hưu trí xã hội, và dự thảo tờ trình năm 2023 về sửa Nghị định 20/2021 (chỉ để tham khảo, Nghị định 20 đã hết hiệu lực từ 05/10/2026).
- **Tên cán bộ, số hiệu văn bản và tình tiết công việc là hư cấu.** Địa danh, số liệu nền và căn cứ pháp lý lấy từ văn bản công khai của UBND xã Nam Đàn và Chính phủ; đây không phải hồ sơ của xã.
- Kho đã tạo trước đây giữ nguyên dữ liệu cũ. Để xem bộ mới, chạy với một thư mục trống: `.\scripts\Start-Doan.ps1 -Port 8080 -DataDirectory .\data\nam-dan`.

## Build và kiểm thử riêng

Trong PowerShell tại thư mục gốc, chọn JDK đã cài rồi chạy Maven Wrapper.

```powershell
$env:JAVA_HOME = $env:UBND_JAVA_HOME
$env:MAVEN_USER_HOME = Join-Path (Get-Location) '.tools\maven-home'
$repository = Join-Path (Get-Location) '.tools\maven-repository'
.\mvnw.cmd -v
.\mvnw.cmd -B -ntp "-Dmaven.repo.local=$repository" clean verify
```

WAR nằm ở `target/doan.war`. Khi Tomcat local đang chạy, `.\scripts\Smoke-Doan.ps1` chạy kịch bản HTTP ba vai trò. Kịch bản tạo hồ sơ mẫu trong kho đang chạy để kiểm chứng các bước ghi sổ, giao, nộp, trả và duyệt.

## Cấu trúc mã

- `src/main/java/vn/ubnd/doan/controller/` nhận yêu cầu và chuyển kết quả sang JSP.
- `service/` cùng `repository/` giữ các quy tắc từ backend Java cũ và lưu snapshot có khóa.
- `model/` chuyển dữ liệu đã lọc quyền thành dữ liệu hiển thị: `TaskBoard` (lọc, sắp xếp, Kanban, trạng thái hạn), `Dashboard` (tổng quan), `Agenda` (lịch ngày/tuần/tháng/danh sách, trùng giờ, lời mời), `People` (cán bộ, bàn giao), `Access` (ủy quyền), `Assistant` (hỏi nhanh), `Reports` (báo cáo, KPI, tệp Excel), `Views` (định dạng ngày giờ, hàm EL `ui:*`). `filter/` kiểm tra phiên và CSRF.
- `src/main/webapp/WEB-INF/views/` chứa JSP, `WEB-INF/tags/` chứa tag dùng chung (nhãn trạng thái, hạn, ưu tiên, avatar, thanh tiến độ), `WEB-INF/ui.tld` khai báo hàm EL. `src/main/webapp/assets/` chứa CSS, JS và font.
- `src/test/java/` có các ca kiểm thử nghiệp vụ Java. `src/main/resources/demo/` chứa dữ liệu mẫu trong WAR.

[Đặc tả](docs/superpowers/specs/2026-11-24-java-servlet-jsp-demo-design.md) · [Bàn giao nghiệp vụ](docs/ban-giao-nghiep-vu.md)
