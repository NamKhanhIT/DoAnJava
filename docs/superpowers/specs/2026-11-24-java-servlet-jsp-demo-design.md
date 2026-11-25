# Thiết kế bản demo Văn phòng thông minh UBND cấp xã bằng Java Servlet/JSP

Ngày 24-11-2026. Cập nhật vị trí dự án ngày 25-11-2026. Đặc tả đề xuất để duyệt trước khi triển khai.

## Mục tiêu

Tạo ứng dụng Java độc lập trong `E:/University/Java/Doan`. Kiểm thử trong VS Code trước, sau đó triển khai WAR lên VPS để cả nhóm truy cập và kiểm thử chung qua tên miền HTTPS. Mốc bàn giao gồm bản chạy local, địa chỉ truy cập từ Internet, tài khoản thử riêng cho từng thành viên và hướng dẫn vận hành. Văn bản và kết quả phân tích tài liệu dùng dữ liệu dựng cho đồ án.

Bản demo phục vụ thao tác tại một UBND cấp xã. Cấp tỉnh xuất hiện với tư cách cơ quan ban hành công văn mẫu. Các vai trò nghiệp vụ trong buổi demo gồm văn thư, lãnh đạo và cán bộ xử lý. Sau học phần, Next.js và `backend-dotnet` tiếp quản tên miền. Bộ bàn giao gồm quy tắc, quy trình, ca nghiệm thu, mẫu dữ liệu và hướng dẫn. Giao diện Next.js hiện có được đối chiếu với các luồng đã nghiệm thu trên JSP để chỉnh lại khi cần.

## Phương án đã thống nhất

| Phương án | Đánh đổi |
| --- | --- |
| Servlet/JSP chạy độc lập trong học phần, sau đó chuyển sang Next.js + .NET | Trình diễn đầy đủ Servlet, Model và View JSP. Cần đối chiếu lại các thao tác khi chỉnh giao diện Next.js. |
| Next.js gọi API Java trong học phần rồi đổi sang .NET | Giữ giao diện xuyên suốt. Cần đồng bộ API và đăng nhập giữa hai backend ngay từ đầu, đồng thời đáp ứng quy định học phần về frontend tách riêng. |

Chọn phương án **Servlet/JSP độc lập**. `DoAn-main` làm mẫu cách tổ chức Servlet, filter, bean, DAO và JSP. Dự án UBND hiện tại làm căn cứ đối chiếu nghiệp vụ. `QuanLyDuAn` làm nguồn tham khảo màu nền, kiểu bảng, nút và màu trạng thái.

## Kiến trúc

Đề xuất **Temurin 25 LTS đã vá, Maven Wrapper, Tomcat 11, Jakarta Servlet 6.1 và JSP 4.0**. Chọn `maven.compiler.release=21` để giữ đích Java 21 và chạy thêm ca nghiệm thu trên Temurin 21 LTS đã vá nếu dùng môi trường này để chấm hoặc kiểm thử. `DoAn-main` dùng Eclipse, Tomcat 9 và namespace `javax.servlet`. Bản mới dùng `jakarta.servlet` với cấu trúc MVC tương đương. Giả định học phần chấp nhận Jakarta Servlet. Nếu đề bài bắt buộc `javax.servlet`, chốt lại cặp Tomcat 9 và Servlet 4 trước khi dựng dự án. [Phiên bản Tomcat](https://tomcat.apache.org/whichversion.html) · [Đích biên dịch Java](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html)

Mốc vá Java4Shell **CVE-2026-114938** của Temurin là **25.0.5.1+2** hoặc **21.0.13.1+2**, theo nhánh. Cập nhật bản vá bảo mật mới nhất trong nhánh được dùng trước khi kiểm thử trên VPS. Kiểm tra JVM được Maven, VS Code và tiến trình Tomcat thực sự sử dụng. [Thông báo Temurin](https://adoptium.net/news/2026/11/temurin-november-2026-cspu-java4shell/)

- **Controller và filter.** Servlet đọc tham số, gọi service và chuyển dữ liệu hiển thị sang JSP. Filter xác thực phiên và kiểm tra CSRF đối với thao tác ghi. Yêu cầu thành công chuyển hướng về trang kết quả để việc tải lại trang có hành vi nhất quán.
- **Model và service.** Định nghĩa công việc, lần nộp, văn bản, lịch, nhắc việc, tài khoản và quyền. Service xác định người thao tác từ phiên và kiểm tra phạm vi đơn vị, quyền, trạng thái, thời hạn và phiên bản kho đã đọc. Báo cáo và hạn dùng cùng quy tắc máy chủ trên mọi màn hình.
- **Repository.** Tận dụng cách lưu snapshot JSON của Java hiện có cho một tiến trình demo. Mỗi bản cài đặt có thư mục dữ liệu riêng đặt ngoài WAR và web root. Khóa kho theo tiến trình, tuần tự hóa thay đổi và thay tệp nguyên tử. Chỉ nạp dữ liệu mẫu khi khởi tạo kho trống. Giữ mã yêu cầu để một thao tác được gửi lại có thể trả kết quả cũ.
- **View.** JSP dưới `WEB-INF/views/`, dùng EL/JSTL để hiển thị. Dữ liệu đưa ra HTML được escape. Giao diện gồm đăng nhập, bảng công việc, chi tiết việc, văn bản đến và đi, lịch, thông báo và báo cáo. Dùng màu cùng nhãn chữ cho trạng thái. Ưu tiên bảng dễ đọc, form có lỗi theo trường và thao tác được trên màn hình hẹp.
- **Cấu hình.** `pom.xml` và Maven Wrapper nằm trong dự án Java. `.vscode/extensions.json` đề xuất bộ extension Java. `.vscode/tasks.json` lấy `UBND_JAVA_HOME` và `UBND_TOMCAT_HOME` của từng máy để cấu hình tiến trình build và Tomcat local. Cấu hình **Java demo (Tomcat)** trong `.vscode/launch.json` đính kèm debugger vào `127.0.0.1:8000`. Script local in địa chỉ ứng dụng và hỗ trợ dừng Tomcat. Debugger chỉ bật ở môi trường phát triển. [VS Code Java Debugger](https://code.visualstudio.com/docs/java/java-debugging)

Mã nghiệp vụ có thể được chuyển từ `backend-java/src/Engine.java` theo từng luồng đã đối chiếu. Các phần chuyển sang dự án mới do dự án Java tự biên dịch. Hợp đồng API hiện có là chuẩn tham chiếu cho dữ liệu và kết quả lỗi. Bản JSP dùng các tuyến HTML và một tuyến kiểm tra trạng thái dịch vụ. Các ca nghiệm thu tương đương được chạy qua service và Servlet Java. Bộ kiểm thử API của hai backend hiện có vẫn dùng hợp đồng chung. Các nguồn đối chiếu trong dự án `ApplicationForWorkspaceUBND` gồm `contracts/api.md` và `contracts/acceptance.mjs`.

## Chuẩn bị môi trường và dọn cấu trúc repo

1. **Kiểm tra môi trường trước khi chạy ứng dụng.** Từng thành viên cài hoặc chọn Temurin 25 LTS đã vá, hoặc Temurin 21 LTS đã vá nếu học phần yêu cầu, cùng Tomcat 11 và Extension Pack for Java theo README. Kiểm tra `java`, `javac` và JVM của Tomcat. Khi dự án Java có Maven Wrapper, kiểm tra thêm phiên bản Maven và Java mà Wrapper nhận. [Cấu hình máy thành viên](../../../README.md#cấu-hình-máy-thành-viên-cho-java-servletjsp)
2. **Kiểm kê mã nguồn và tệp sinh tự động.** Xem Git status, xác định nguồn đã theo dõi, mã đang làm và dữ liệu mẫu trước khi di chuyển hoặc dọn. Dùng thư mục gốc của dự án này cho Servlet/JSP và cấu hình VS Code của bản học phần. Trong `ApplicationForWorkspaceUBND`, `backend-java/` là bản đối chiếu, còn `frontend/` và `backend-dotnet/` phục vụ hướng phát triển chính thức. README của mỗi dự án chỉ rõ cách chạy từng bản.
3. **Tổ chức mã mới theo trách nhiệm.** Tách controller HTTP, service nghiệp vụ, model, repository và JSP. Tách dữ liệu dựng cho đồ án và ca kiểm thử khỏi kho chạy của từng người. Tận dụng quy tắc có sẵn và đối chiếu các ca nghiệm thu trước khi gộp logic trùng.
4. **Dọn bản build và cấu hình riêng theo phạm vi đã kiểm kê.** Lưu trong Git các cấu hình VS Code dùng chung, Maven Wrapper, mã nguồn và mẫu cần cho nhóm. Dùng quy tắc bỏ qua hiện có cho `target/`, kho `data/`, cache, log và tệp biến môi trường cá nhân. Thực hiện các thay đổi cấu trúc theo từng phần có thể kiểm tra bằng Git diff và ca nghiệm thu.

## Phạm vi bản chạy để kiểm thử

Lượt nghiệm thu đầu tiên bao trọn một văn bản mẫu, một nhiệm vụ có lần trả bổ sung, một nhắc việc, một lịch công tác và một văn bản đi mô phỏng. Dữ liệu nhiều xã dùng trong kiểm thử phân quyền. Các màn hình quản trị nền tảng, chuyển giao hàng loạt, nhập lịch CSV/XLSX và tích hợp thực tế thuộc đợt sau. Người kiểm thử có thể thao tác bằng tài khoản từng vai trò ngay trên JSP.

| Luồng | Hành vi cần có |
| --- | --- |
| Đăng nhập và quyền | Văn thư tiếp nhận văn bản, lãnh đạo giao và duyệt việc trong phạm vi được cấp, cán bộ cập nhật phần việc của mình. Dữ liệu mẫu cấp sẵn quyền theo đơn vị, hành động và thời hạn. Người được ủy nhiệm có thể duyệt đúng phạm vi khi quyền còn hiệu lực. Màn hình cấp, cấp lại và thu hồi quyền thuộc đợt sau. |
| Văn bản đến | Mở công văn mẫu, xem số/ký hiệu, cơ quan gửi, ngày ban hành, ngày nhận, trích yếu, hạn và tệp minh họa. Văn thư rà soát, ghi sổ đến demo và lưu đề xuất chờ xác nhận trong cùng giao dịch. Chặn trùng theo mã hồ sơ ở hệ thống nguồn hoặc tổ hợp số/ký hiệu, cơ quan và ngày văn bản. |
| Giao và xử lý việc | Lãnh đạo xác nhận tên việc, người phụ trách chính, phối hợp, hạn và checklist. Lưu công việc cùng liên kết về văn bản trong giao dịch giao việc. Cán bộ cập nhật tiến độ, hoàn thành checklist và nộp ghi chú hoặc tệp mẫu. Việc chuyển sang chờ duyệt khi nộp đúng điều kiện. Người có quyền duyệt khác người phụ trách. Khi trả bổ sung, hệ thống ghi lý do, mở lại mục checklist được chỉ ra và giữ lịch sử các lần nộp. |
| Đổi hạn và nhắc việc | Đổi hạn cần quyền và lý do, kèm hạn cũ, hạn mới, người sửa và thời điểm. Nhắc việc cá nhân bắt đầu trước hạn, lặp theo chu kỳ 15–10.080 phút, tối đa một lần mỗi khoảng. Bộ lập lịch lưu mốc đã nhắc qua khởi động lại và dừng khi hết hạn, việc hoàn thành hoặc người dùng mất quyền xem. |
| Lịch công tác | Người có quyền xác nhận lịch đề xuất từ văn bản mẫu hoặc tạo trực tiếp. Kiểm tra giờ kết thúc sau giờ bắt đầu, phạm vi người tham dự, quyền chủ trì và xác nhận tham dự. |
| Văn bản đi | Soạn, trình duyệt, trả sửa hoặc duyệt nội dung. Người soạn khác người duyệt có thẩm quyền. Bước ký và cấp số phát hành mang nhãn mô phỏng, đồng thời ghi lịch sử. |
| Báo cáo | Hiển thị số việc được giao, đang mở, chờ duyệt, hoàn thành, đúng/trễ hạn và số lần trả. Khi chờ duyệt, so thời điểm nộp gần nhất với hạn. Khi đã hoàn thành, so thời điểm duyệt cuối với hạn. Hiển thị ngày giờ Việt Nam. |

Luồng JSP tách ghi sổ và giao việc thành hai thao tác theo vai trò để dễ trình diễn. Bản nhập hiện tại có thể tạo việc hoặc lịch cùng lúc nếu người duyệt có quyền. Bản demo tái sử dụng các điều kiện giao việc và tạo lịch khi người có quyền xác nhận đề xuất. Tệp công văn được cấp sẵn trong dữ liệu mẫu. Ở bước nộp, cán bộ có thể tải tệp mẫu từ máy lên với giới hạn 5 MB. Tệp nằm ngoài web root và được cấp tải xuống theo quyền trên công việc.

Local và VPS dùng giờ thực theo `Asia/Ho_Chi_Minh`. Chọn hạn của dữ liệu mẫu theo ngày khởi tạo lần đầu. Các mốc đã lưu và lịch sử nhắc được giữ qua khởi động lại. Bộ kiểm thử thời hạn dùng đồng hồ cố định. Buổi trình diễn có thể đặt lần nhắc đầu ngay sau thời điểm cấu hình và trước hạn công việc.

Quy tắc báo cáo trên bám mã giao diện hiện tại. Cấu hình báo cáo phía .NET có trường `lateBy` là `submission-time`, trong khi trường hợp đã hoàn thành trong giao diện dùng thời điểm duyệt. Bộ nghiệm thu ghi rõ ca nộp trước hạn nhưng duyệt sau hạn. Bản chính thức chốt chính sách KPI với người phụ trách trước khi thay cách tính. Nguồn trong dự án `ApplicationForWorkspaceUBND` gồm `frontend/lib/reference-data.mjs` và `backend-dotnet/SupportSettings.cs`.

Vai trò cấp xã và cách trình chuyển, theo dõi văn bản dùng làm căn cứ xây dựng kịch bản demo. Kịch bản tham chiếu Luật Tổ chức chính quyền địa phương, quy chế làm việc mẫu của UBND cấp xã và quy định công tác văn thư. Điều 14 Luật 72/2025/QH15 quy định giới hạn ủy quyền hành chính. Quyền cấp lại trong ứng dụng hiện tại được ghi riêng trong hồ sơ đối chiếu nghiệp vụ. [Luật 72/2025/QH15](https://vanban.chinhphu.vn/?classid=1&docid=214553&pageid=27160) · [Nghị định 315/2025/NĐ-CP](https://vanban.chinhphu.vn/?classid=1&docid=216133&pageid=27160&typegroupid=4) · [Nghị định 30/2020/NĐ-CP](https://vanban.chinhphu.vn/?docid=199378&pageid=27160)

## Mô phỏng iOffice và AI

Bản Java cung cấp một công văn nguồn dựng riêng và tập kết quả mẫu có nhãn **Mô phỏng**. Màn hình cho xem nguồn, sửa dữ liệu đề xuất và lưu xác nhận của người có quyền. Bản mẫu có một hạn ghi rõ và một yêu cầu thiếu mốc tính hạn để người dùng kiểm thử cả hai tình huống.

| Phần dữ liệu | Thông tin |
| --- | --- |
| Văn bản nguồn | Mã hồ sơ mẫu, số/ký hiệu, cơ quan ban hành, ngày ban hành, ngày nhận, nội dung hoặc tệp mẫu và vị trí đoạn nguồn. |
| Bản phân tích | Tóm tắt, trường trích xuất, dẫn chứng theo trang hoặc đoạn, trạng thái cần xác nhận. |
| Nhiệm vụ nháp | Tên việc, nội dung, kết quả phải nộp, đơn vị chủ trì/phối hợp được đề xuất, căn cứ và câu gốc về hạn. Hạn chuẩn hóa chỉ được đưa vào việc được giao khi người duyệt đã xác nhận. |

Giai đoạn .NET dùng cùng cấu trúc bản nháp làm đầu vào thiết kế hợp đồng phiên bản đầu. Extension Chrome lấy những trường được duyệt trên hồ sơ mà người dùng được phép truy cập. Python chuẩn hóa nội dung, thực hiện OCR khi có tệp được phép và giữ vị trí trích dẫn. .NET kiểm tra quyền, chọn nhà cung cấp được phép nhận bản dữ liệu đó, kiểm tra cấu trúc và căn cứ của kết quả, rồi mới mở bước xác nhận cho cán bộ.

Khi có nguồn dữ liệu đã được phép sử dụng, người phụ trách nghiệp vụ gán nhãn loại văn bản, trường trích xuất, đoạn dẫn chứng, nhiệm vụ, đơn vị và hạn theo kết quả đã kiểm chứng. Tách tập huấn luyện, xác thực và kiểm thử theo nhóm phiên bản văn bản và thời gian. ML dùng cho phân loại, DL dùng cho trích trường, RAG dùng để truy xuất quy chế và chức năng đơn vị theo phạm vi người dùng. Google Gemini, OpenAI và Anthropic Claude được so sánh trên cùng bộ kiểm thử về trường trích xuất, hạn, căn cứ và tỷ lệ đề xuất được chấp nhận. Tệp, OCR và nội dung RAG được xử lý như dữ liệu không tin cậy. Trình tạo bản nháp có quyền đọc tối thiểu. Quyền ghi nhiệm vụ thuộc thao tác xác nhận của người được cấp quyền. [OWASP về prompt injection](https://cheatsheetseries.owasp.org/cheatsheets/LLM_Prompt_Injection_Prevention_Cheat_Sheet.html)

## Nghiệm thu trong VS Code

Khi dự án được triển khai, `.\mvnw.cmd clean verify` tạo WAR và chạy kiểm thử. Nút **Run and Debug** dùng cấu hình Tomcat của dự án. Môi trường chạy Servlet/JSP phải cho phép kết nối loopback. Chốt bằng lượt kiểm thử giao diện trình duyệt với ba tài khoản vai trò và bộ dữ liệu mẫu có thể khởi tạo lại.

| Ca nghiệm thu | Kết quả mong đợi |
| --- | --- |
| Đọc và ghi theo vai trò | Kiểm tra truy cập hồ sơ của xã khác, thao tác thiếu CSRF và quyền duyệt hết hạn hoặc sai phạm vi. Máy chủ từ chối và kho nghiệp vụ giữ nguyên. |
| Nhận văn bản và giao việc | Bản nháp ghi được căn cứ nguồn. Nhập lại cùng văn bản hoặc gửi lại cùng yêu cầu chỉ tạo một hồ sơ. Yêu cầu chưa rõ hạn hiển thị **Cần xác nhận** và giữ việc ở dạng nháp. |
| Nộp, trả và duyệt | Nộp khi checklist thiếu bị từ chối. Người phụ trách tự duyệt bị từ chối. Người có quyền trả kèm lý do. Nộp bổ sung và duyệt thành công giữ đủ các lần nộp. |
| Đổi hạn và nhắc | Đổi hạn có lịch sử. Nhắc có mặt đúng khoảng, ghi đúng người nhận và giữ mốc qua khởi động lại. Công việc hoàn thành dừng nhắc. |
| Báo cáo và xung đột | Giờ nộp và giờ duyệt được áp dụng theo đúng trạng thái. Khi phiên bản kho thay đổi, yêu cầu gửi từ phiên bản cũ nhận thông báo tải lại. |
| Lịch và văn bản đi | Giờ kết thúc sai bị từ chối. Người dự hợp lệ xác nhận lịch thành công. Dự thảo được duyệt bởi người khác tác giả và được đánh dấu mô phỏng sau bước ký/cấp số. |
| Đóng gói và khởi động lại | WAR có đích Java 21, chạy trên Tomcat 11 với JDK 25 LTS đã vá. Kiểm thử trên JDK 21 LTS đã vá nếu đó là môi trường của giảng viên hoặc thành viên. Mở lại trình duyệt sau khi khởi động lại thấy hồ sơ đã lưu. Tệp người kiểm thử tải lên giữ nguyên nội dung và chỉ tài khoản có quyền tải xuống được. |

## Triển khai Java và kiểm thử nhóm trên VPS

Cả nhóm dùng trình duyệt để truy cập cùng một không gian làm việc demo trên VPS. Mỗi thành viên có tài khoản và mật khẩu riêng, được gán quyền văn thư, lãnh đạo hoặc cán bộ theo kịch bản kiểm thử. Thông tin khởi tạo tài khoản được cấp ngoài gói WAR. Local dùng luồng OTP mô phỏng với đầu ra OTP chỉ có trong cấu hình kiểm thử local. Cấu hình nguồn văn bản mô phỏng hoạt động độc lập với cấu hình đăng nhập. Máy chủ kiểm tra quyền với mọi yêu cầu ghi, giới hạn thử đăng nhập và dùng cookie `Secure`, `HttpOnly`, `SameSite=Lax` qua HTTPS. Tên cookie riêng của bản Java giúp tách phiên khi tên miền chuyển sang .NET.

1. Chuẩn bị WAR, cấu hình và thư mục dữ liệu riêng. Hướng dẫn mẫu giả định VPS chạy Linux với Nginx hoặc reverse proxy tương đương. Đối chiếu hệ điều hành, proxy, DNS, HTTPS và dịch vụ đang phục vụ tên miền trước khi cài. Dùng JDK LTS và Tomcat 11 đã cập nhật bản vá. Xem log khởi động Tomcat để xác nhận phiên bản JVM trước khi mở truy cập nhóm.
2. Cấu hình tên miền trỏ tới VPS và kiểm tra phân giải DNS từ Internet. Reverse proxy nhận HTTPS và chuyển đến ứng dụng Java ở đường dẫn gốc. Tomcat lắng nghe trên loopback. Proxy ghi đè các header chuyển tiếp dùng cho Tomcat. Kiểm tra cookie bảo mật và trình chuyển hướng từ URL thật. [Nginx proxy](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_pass) · [Tomcat Remote IP Valve](https://tomcat.apache.org/tomcat-11.0-doc/config/valve.html#Remote_IP_Valve)
3. Cấp tài khoản cho nhóm và bàn giao địa chỉ vào bản demo cùng kịch bản thử theo vai trò. Lưu WAR và cấu hình proxy của phiên bản trước để có thể quay lại nếu kiểm tra thất bại.

### Tiêu chí nghiệm thu qua tên miền

- Mở tên miền HTTPS từ thiết bị có Internet bên ngoài VPS. Trình duyệt vào được trang đăng nhập với chứng chỉ hợp lệ. Tài khoản được cấp vào đúng workspace và đúng vai trò.
- Dùng các phiên đăng nhập độc lập để chạy cùng một hồ sơ. Văn thư ghi sổ công văn mẫu, lãnh đạo thấy hồ sơ và giao việc, cán bộ thấy việc được giao và nộp kết quả, người có quyền duyệt xác nhận hoặc trả bổ sung. Làm mới trang để kiểm tra các phiên thấy cùng trạng thái và lịch sử ghi đúng người thao tác.
- Hai thành viên lưu thay đổi trên cùng một hồ sơ. Yêu cầu dùng phiên bản cũ nhận thông báo tải lại. Kiểm tra hồ sơ lưu đúng sau khi khởi động lại và tài khoản ngoài phạm vi bị từ chối.

## Chuyển sang bản chính thức

Sau học phần, nghiệm thu Next.js + .NET ở địa chỉ kiểm thử với cùng các kịch bản nghiệp vụ. Đổi đích proxy sau khi kiểm tra đăng nhập, phân quyền, tải tệp và các luồng chính. Bản chính thức khởi tạo kho dữ liệu vận hành riêng. Tên miền tiếp tục trỏ về VPS.

## Tài liệu sẽ bàn giao cùng bản chạy

- `README.md` ghi yêu cầu môi trường, cách build và chạy trong VS Code, tài khoản thử theo vai trò và kịch bản trình diễn.
- Hướng dẫn VPS ghi cách cài WAR, lưu kho dữ liệu mẫu, cấu hình tên miền, kiểm tra HTTPS, cấp và thu hồi tài khoản thử, chạy ca kiểm thử nhóm và quay về phiên bản trước.
- Hướng dẫn bàn giao sang .NET ghi quyền theo vai trò, quy tắc chuyển trạng thái và tính hạn, các ca nghiệm thu dùng chung, cùng ánh xạ từ màn hình JSP sang Next.js. Đi kèm hợp đồng bản nháp phân tích văn bản và tập mẫu tổng hợp.

## Tình trạng kiểm chứng ở thời điểm thiết kế

Đã đối chiếu Servlet, filter, DAO và JSP của `DoAn-main` với hợp đồng, quy tắc nghiệp vụ và giao diện của dự án UBND. Đã kiểm tra biên dịch mã Java hiện có với đích Java 21. Các bài kiểm tra trực tiếp về phiên và nhắc việc trên Java, 16 ca nhắc việc/ngày giờ trên .NET và 13 ca frontend về lịch/ngày giờ đã đạt trong khảo sát trước. Bộ HTTP chưa chạy được trong môi trường khảo sát vì kết nối loopback trả về `EACCES`. Bản WAR, cấu hình VS Code, địa chỉ HTTPS và nghiệm thu qua tên miền là đầu ra của bước triển khai sau khi duyệt đặc tả.
