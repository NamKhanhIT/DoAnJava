# Bản Java Servlet/JSP Doan Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Chuyển nghiệp vụ Java hiện có sang ứng dụng Servlet/JSP độc lập, chạy và kiểm thử được trên Windows bằng VS Code.

**Architecture:** Dùng các quy tắc của `backend-java/src/Engine.java` trong service. Servlet và filter xử lý HTTP, model chuyển kết quả đã lọc thành dữ liệu JSP, repository giữ snapshot JSON trong một tiến trình Tomcat. Maven đóng gói WAR.

**Tech Stack:** Temurin 25 LTS đã vá, Java release 21, Maven Wrapper, Tomcat 11, Jakarta Servlet 6.1, JSP, JSTL, Gson và JUnit.

**Spec:** [Đặc tả Servlet/JSP](../specs/2026-11-24-java-servlet-jsp-demo-design.md)

## Global Constraints

- Dự án người dùng ở `E:/University/Java/Doan`. Gói WAR và hướng dẫn chạy chỉ dùng tài nguyên của dự án này.
- Temurin tối thiểu `25.0.5.1+2` theo nhánh 25 hoặc `21.0.13.1+2` theo nhánh 21. Maven đặt `maven.compiler.release=21`.
- Chỉ dùng dữ liệu mẫu. Lưu data, log và runtime bên ngoài web root. Kiểm thử HTTP local trên loopback.
- Căn cứ phân quyền và quy trình từ Java cũ. Văn thư ghi sổ và đề xuất. Người được giao quyền mới xác nhận giao việc.
- Repo Doan mới độc lập, chưa có Git. Bản mã trung gian nằm trong thư mục tạm được kiểm soát trước khi chuyển sang Doan.

## Review Focus

- Phiên hoặc token CSRF hết hạn phải ngăn thay đổi.
- Người nộp không tự duyệt và tài khoản khác xã không đọc hồ sơ.
- Hai lần ghi cùng phiên bản phải áp dụng kiểm tra xung đột của Engine.
- Hạn ghi rõ và đề xuất cần xác nhận phải xuất hiện riêng.
- Tải WAR và khởi động lại giữ hồ sơ, tệp theo quyền và lịch sử.

## Task 1. Chuẩn bị Windows và build

- [ ] Kiểm tra checksum khi tải JDK, Tomcat và Maven. Xác nhận số phiên bản thực tế bằng `java -version`, `catalina.bat version`, `mvn -v`.
- [ ] Viết `pom.xml` đóng gói WAR và tạo Maven Wrapper. Cấu hình build dùng Java 21 và chạy JUnit.
- [ ] Cấu hình biến môi trường dự án và tác vụ VS Code dùng chính các bản đã kiểm tra.

## Task 2. Chuyển service và repository

- [ ] Chuyển các bài kiểm thử AuthClock/UxClock từ backend-java sang JUnit. Chạy để kiểm tra chúng bắt được service chưa tồn tại.
- [ ] Chuyển Engine và JSON helper sang `src/main/java/vn/ubnd/doan/service/`. Tách khóa tiến trình và ghi snapshot sang `repository/SnapshotRepository.java`. Đưa seed mẫu vào tài nguyên của WAR.
- [ ] Giữ kết quả và điều kiện của luồng cũ, dùng đồng hồ hệ thống trong demo. Dùng đồng hồ cố định trong bài kiểm thử.
- [ ] Kiểm tra phiên, nhắc việc, quyền, lịch, nhập và duyệt văn bản bằng `mvn test`.

## Task 3. Chuyển các điểm vào JSP

- [ ] Viết ca nghiệm thu Tomcat cho đăng nhập OTP mẫu, hồ sơ văn bản đến, giao việc, checklist, nộp, trả và duyệt. Kiểm tra thao tác thiếu CSRF không được thực hiện.
- [ ] `controller/` chuyển form thành lệnh được hỗ trợ và chuyển sang JSP. `filter/` xác thực phiên và CSRF. Dữ liệu JSP đến từ workspace đã lọc và model báo cáo.
- [ ] `src/main/webapp/WEB-INF/views/` hiển thị trang cá nhân, công việc, văn bản, lịch, nhắc việc, báo cáo. Form tải tệp gọi service đã kiểm tra quyền. Mẫu phân tích văn bản ghi nguồn và không tự giao tác vụ.
- [ ] Build WAR, chạy Tomcat và kiểm tra đường dẫn thực tế, mẫu sai quyền, thiếu hạn và xung đột.

## Task 4. Bàn giao để nhóm chạy

- [ ] Viết hướng dẫn Windows từng bước, VS Code Run and Debug, tài khoản thử, kịch bản kiểm tra và cách dừng.
- [ ] Đóng gói hướng dẫn VPS và hồ sơ bàn giao nghiệp vụ sang Next.js + .NET trong tài liệu dự án.
- [ ] Chạy toàn bộ kiểm thử từ thư mục Doan. Kiểm tra URL local, thông số Tomcat đang chạy và tệp WAR. Chạy rà soát độc lập trước khi kết thúc.
