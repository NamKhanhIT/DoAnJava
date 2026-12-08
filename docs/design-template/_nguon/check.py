# Kiểm tra từng khung đã dựng (out/<tên>.html): chuỗi bắt buộc phải có, chuỗi cấm không được có.
import io, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__))

CHECKS = {
    'bf-board': {'need': ['Kho văn bản', 'aria-label="16 mục"', 'Trần Thị Mai Lan'], 'ban': ['Cán bộ và phòng ban']},
    'bf-ai-ask': {'need': ['Hỏi trợ lý', 'Tất cả trong quyền của tôi', 'Tạo việc từ câu trả lời', 'Đưa vào báo cáo', 'class="src"', 'Đính kèm'],
                  'ban': ['✨', 'AI']},
    'bf-ai-brief': {'need': ['4 việc cần quyết', '3 cuộc họp', '5 văn bản mới', 'Trùng giờ', 'Cần quyết', 'Lịch hôm nay', 'Văn bản mới'],
                    'ban': ['Hỏi nhanh', 'class="ly-drawer"']},
    'bf-staff': {'need': ['Đặng Thị Ngọc Anh', 'Bận', 'Đang họp', 'Lịch công tác lãnh đạo', 'Chuyên viên (được phân công văn thư)'],
                 'ban': ['Việc đang mở', 'Quá hạn', 'Giao việc', 'Trần Thị Mai Lan</b>Phó Chủ tịch</span>']},
    'bf-staff-lead': {'need': ['Lê Quang Huy</b>Trưởng phòng', 'Việc đang làm', 'Quá hạn', 'Giao việc', 'Bạn thấy số việc vì bạn quản lý phòng này'],
                      'ban': ['Trần Thị Mai Lan</b>Phó Chủ tịch</span>']},
    'bf-perm': {'need': ['Đặng Thị Ngọc Anh', 'Mẫu', 'Phạm vi', 'aria-disabled="true"', '#i-lock', 'Không có ủy quyền đang hiệu lực', 'Đã hủy</a>',
                         '2 người quản lý tài khoản', 'Nhật ký', 'Đã hủy', 'Khác mẫu', 'Quản lý mẫu văn bản'],
                'ban': ['Trần Thị Mai Lan</b>Phó Chủ tịch</span>']},
    'bf-invite': {'need': ['Mời cán bộ', '24 giờ', 'Phòng Văn hóa và Xã hội', 'Chuyên viên', 'không cấp được', 'Gửi lời mời', 'role="dialog"']},
    'ad-accounts': {'need': ['Gửi lại liên kết đặt mật khẩu', 'Khôi phục quyền quản lý tài khoản', 'Yêu cầu hỗ trợ', 'Nhật ký kỹ thuật', 'Khóa'],
                    'ban': ['Vai trò quyết định người này', '<option>Cán bộ</option>', 'Tạo tài khoản cán bộ']},
    'bf-cal': {'need': ['Từ ngày', 'Đến ngày', 'Hôm nay', 'Tuần này', 'Tuần sau', 'Tháng này', 'Hiển thị', 'Trùng giờ', 'value="26/10/2026"', '#i-external']},
    'bf-cal-show': {'need': ['lichcongtac.phanmemcongvu.com', 'Đang diễn ra', 'Tiếp theo', 'Cần bạn trả lời', 'Tham gia', 'Từ chối', 'Cử người đi thay',
                             'Nhận việc', 'Đã xem', 'Trùng giờ'],
                    'ban': ['class="menu"', '{{']},
    'bf-settings': {'need': ['Hồ sơ', 'Chữ ký', 'aria-current="page">Hồ sơ', 'Số điện thoại']},
    'bf-set-security': {'need': ['Đổi mật khẩu', 'Máy đang đăng nhập', 'Đăng xuất', 'aria-current="page">Đăng nhập và bảo mật']},
    'bf-set-notify': {'need': ['Trong hệ thống', 'Email', 'Zalo OA', 'Điện thoại', 'Liên kết Zalo', 'Bật thông báo trên máy này', 'iOS 16.4',
                               'Thêm vào MH chính', 'Giờ yên lặng', '7:30', 'Được giao việc', 'Sắp đến hạn', 'Văn bản mới', 'Lời mời họp',
                               'Kết quả được duyệt', 'aria-current="page">Thông báo'],
                      'ban': ['SMS', 'Tin nhắn']},
    'bf-set-display': {'need': ['Merriweather', 'Charis SIL', 'Cỡ chữ', 'aria-current="page">Hiển thị']},
    'bf-ext': {'need': ['Kéo 3 văn bản', 'Văn bản mật', 'Bỏ qua', 'Đăng nhập iOffice', 'Chưa có văn bản mới'], 'ban': ['<img']},
    'bf-docs-inbox': {'need': ['Mới kéo về', 'iOffice', 'Nạp tay', 'Có trong iOffice của 3 người', 'Gắn vào văn bản đã có', 'Cần kiểm tra', 'Đang đọc', 'Kéo thả']},
    'bf-docs-upload': {'need': ['Đưa vào kho', 'disabled', '1047', 'Cần kiểm tra', 'Số', 'Ký hiệu', 'Cơ quan ban hành', 'Trích yếu',
                                'Không phải văn bản mật', 'Không trùng']},
    'bf-out-list': {'need': ['Văn bản đi', 'Đang soạn', 'Chờ duyệt nội dung', 'Chờ đẩy sang iOffice', 'Chờ ký trên iOffice', 'Đã phát hành',
                             'Từ kết quả', 'Soạn tự do', '214/BC-UBND', 'Trần Thị Mai Lan</b>Phó Chủ tịch']},
    'bf-out-start': {'need': ['Mẫu chung', 'Mẫu của xã', 'Lấy từ kết quả', 'CV-2610-012', 'CV-2610-010', 'Soạn tự do', 'Bắt đầu soạn', 'Phạm Thị Thu Hà</b>Phó Trưởng phòng']},
    'bf-out-compose': {'need': ['…/TTr-UBND', '#i-lock', 'class="src"', 'CV-2610-012', '0307', 'Kiểm tra thể thức', 'Mở bằng Word', 'Trình duyệt', 'Trợ lý']},
    'bf-out-review': {'need': ['Phần mới', 'Từ kết quả đã duyệt', 'Duyệt nội dung', 'Trả lại', 'Chờ đẩy sang iOffice'], 'ban': ['Phạm Thị Thu Hà</b>Phó Trưởng phòng']},
    'bf-out-ioffice': {'need': ['Điền vào phiếu iOffice', '7K2M', 'Chờ ký trên iOffice', '215/TTr-UBND', 'Khác bản duyệt', 'Đã trả lời bằng văn bản số 215', 'Đã ra văn bản số 215'], 'ban': ['<img']},
    'bf-out-templates': {'need': ['Mẫu chung', 'Mẫu của xã', '#i-lock', 'Lịch sử sửa', 'Quản lý mẫu văn bản', 'Ngô Thị Thanh Tâm</b>Chuyên viên, văn thư']},
    'bf-task': {'need': ['Soạn văn bản đi từ kết quả này']},
}


def body(name):
    html = io.open(os.path.join(HERE, 'out', name + '.html'), encoding='utf-8').read()
    return re.sub(r'<style>.*?</style>', '', html, flags=re.S)


def check(name):
    text, c, bad = body(name), CHECKS[name], []
    bad += ["thiếu '%s'" % s for s in c.get('need', []) if s not in text]
    bad += ["có '%s'" % s for s in c.get('ban', []) if s in text]
    return bad


if __name__ == '__main__':
    fail = False
    for n in sys.argv[1:]:
        bad = check(n)
        print(('FAIL %s: ' % n + '; '.join(bad)) if bad else 'ok ' + n)
        fail = fail or bool(bad)
    sys.exit(1 if fail else 0)
