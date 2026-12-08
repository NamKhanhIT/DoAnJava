# Dựng lại mọi khung của trang B+F (menu mới) và xếp lại hàng trên canvas.
import io, json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen

ROWS = [
    ('bf_r0', 'Tổng quan, menu trái và cách sắp xếp trang', [
        ('bf-board', 'Tổng quan (mọi phân hệ)', 1860),
        ('bf-board-edit', 'Sắp xếp trang Tổng quan: kéo, ẩn, hiện lại', 1180),
        ('bf-nav', 'Menu trái chia nhóm: mở rộng và thu gọn', 1060)]),
    ('bf_r1', 'Tiêu chuẩn chung cho toàn hệ thống', [
        ('std-list', 'Tiêu chuẩn danh sách: tìm, lọc, sắp xếp, phân trang', 1900),
        ('std-popup', 'Tiêu chuẩn thông báo bật lên', 1500),
        ('std-ai', 'Tiêu chuẩn Trợ lý: nhãn, nguồn, bản nháp, việc ở từng phân hệ', 1780)]),
    ('bf_rai', 'Trợ lý ở mọi phân hệ', [
        ('bf-ai-brief', 'Bản tin hôm nay: mỗi mục một dòng', 1200),
        ('bf-ai-ask', 'Hỏi trợ lý: trang riêng', 1040),
        ('bf-ai-doc', 'Văn bản đến: trợ lý tóm tắt, rút việc, gợi ý người xử lý', 1240),
        ('bf-ai-assign', 'Giao việc: trợ lý điền phiếu và gợi ý người làm', 1100),
        ('bf-ai-digest', 'Tổng hợp tuần: nhiệm vụ và văn bản', 1200)]),
    ('bf_r2', 'Các phân hệ, cùng khung menu trái', [
        ('bf-tasks', 'Công việc theo phạm vi của từng người', 1520),
        ('bf-notifs', 'Thông báo (theo tiêu chuẩn danh sách)', 1080),
        ('bf-task', 'Chi tiết và duyệt', 1180),
        ('bf-docs', 'Văn bản đến', 1000)]),
    ('bf_rvb', 'Kho văn bản và iOffice: kéo về, trợ lý đọc, kiểm tra rồi mới vào kho', [
        ('bf-ext', 'Extension kéo văn bản từ iOffice', 900),
        ('bf-docs-inbox', 'Hàng chờ Mới kéo về và nạp file', 1000),
        ('bf-docs-upload', 'Phiếu đưa vào kho do trợ lý điền', 1060)]),
    ('bf_rout', 'Văn bản đi: soạn từ kết quả việc và mẫu, duyệt nội dung, ký số trên iOffice', [
        ('bf-out-list', 'Văn bản đi theo chặng và sổ văn bản đi', 1240),
        ('bf-out-start', 'Soạn mới: chọn mẫu, lấy từ kết quả', 820),
        ('bf-out-compose', 'Soạn văn bản đi: thể thức khóa, đoạn có nguồn', 1120),
        ('bf-out-review', 'Duyệt nội dung: chỉ đọc phần mới', 1120),
        ('bf-out-ioffice', 'Đẩy sang iOffice và kéo bản phát hành về', 900),
        ('bf-out-templates', 'Mẫu văn bản của xã', 1000)]),
    ('bf_rpq', 'Phân quyền và cán bộ', [
        ('bf-perm', 'Phân quyền: trưởng phòng chia quyền cho chuyên viên', 1340),
        ('bf-invite', 'Mời cán bộ vào phòng', 1000),
        ('bf-staff', 'Danh bạ và lịch cán bộ: người xem thường', 1340),
        ('bf-staff-lead', 'Danh bạ và lịch cán bộ: người quản lý phòng', 1420)]),
    ('bf_r3', 'Lịch công tác', [
        ('bf-cal', 'Lịch công tác tuần, chọn ngày xem', 1360),
        ('bf-cal-show', 'Trang Hiển thị lịch riêng', 960)]),
    ('bf_rset', 'Cài đặt cá nhân', [
        ('bf-settings', 'Hồ sơ', 880),
        ('bf-set-security', 'Đăng nhập và bảo mật', 880),
        ('bf-set-notify', 'Thông báo: trong hệ thống, email, Zalo OA, điện thoại', 1580),
        ('bf-set-display', 'Hiển thị: kiểu chữ, cỡ chữ', 780)]),
    ('bf_r4', 'Đăng nhập và kích hoạt', [
        ('bf-login', 'Đăng nhập lần đầu', 900),
        ('bf-login-back', 'Đăng nhập khi quay lại: Chào mừng quay trở lại', 900),
        ('bf-expired', 'Liên kết kích hoạt quá 24 giờ', 760),
        ('bf-login-err', 'Đăng nhập khi nhập sai email', 900)]),
    ('bf_r5', 'Khu quản trị: phân vùng theo xã, phường', [
        ('ad-units', 'Tất cả xã', 900),
        ('ad-accounts', 'Tài khoản cán bộ của một xã: chỉ phần kỹ thuật', 1040)]),
]

INTRO = ('Hệ thống quản lý công vụ: bộ giao diện ghép B và F, dạng bảng điều khiển\n\n'
         'Menu trái chia nhóm thả xuống: Trợ lý, Công việc, Kho văn bản, Điều hành. Nhóm đóng vẫn hiện tổng số cần xem.\n\n'
         'Trợ lý chỉ soạn nháp và gợi ý, luôn kèm nguồn, chỉ đọc dữ liệu trong quyền của người hỏi. Có trang Hỏi trợ lý riêng; Bản tin hôm nay mỗi mục một dòng.\n\n'
         'Tài khoản: bộ phận phần mềm chỉ tạo tài khoản đầu tiên của xã. Trong xã, người có quyền mời đồng nghiệp và chia quyền theo mẫu, không cấp được quyền mình không có.\n\n'
         'Danh bạ: ai cũng xem liên hệ, tình trạng hôm nay và lịch chung của lãnh đạo; số việc từng người chỉ người quản lý phòng thấy.\n\n'
         'Văn bản: mỗi cán bộ kéo văn bản từ hộp iOffice của mình hoặc nạp file; trợ lý đọc trước, qua đủ 5 bước kiểm tra mới vào kho, số đến tự cấp.\n\n'
         'Văn bản đi: soạn từ kết quả việc đã duyệt hoặc soạn tự do, theo mẫu chung và mẫu của xã; duyệt nội dung trong hệ thống, ký số và cấp số trên iOffice, bản phát hành được kéo về sổ.\n\n'
         'Thông báo qua 4 kênh: trong hệ thống, email, Zalo OA, điện thoại khi web được thêm ra màn hình chính.\n\n'
         'Số liệu lấy từ dữ liệu mẫu ngày 29/10/2026.')

if __name__ == '__main__':
    build = '--no-build' not in sys.argv
    p = os.path.join(HERE, 'canvas', 'project', 'canvas.json')
    M = json.load(io.open(p, encoding='utf-8'))
    for k in [k for k, v in M['boards'].items() if v.get('page') == 'bf']:
        del M['boards'][k]
    for k in [k for k, v in M['notes'].items() if v.get('page') == 'bf' and v.get('kind') == 'title1']:
        del M['notes'][k]
    bf_order = []
    y = 0
    for nid, title, boards in ROWS:
        M['notes'][nid] = {'x': 0, 'y': y, 'text': title, 'kind': 'title1', 'page': 'bf', 'maxW': 6000}
        top = y + 260
        for i, (name, btitle, h) in enumerate(boards):
            if build:
                gen.build(name, btitle, 1440, h)
            key = 'V_%s.dc.html' % name
            M['boards'][key] = {'x': i * 1520, 'y': top, 'w': 1440, 'h': h, 'page': 'bf', 'title': btitle}
            bf_order.append(key)
        y = top + max(b[2] for b in boards) + 160
    M['notes']['bf_intro']['text'] = INTRO
    rest = [k for k in M['order'] if k not in bf_order]
    first = next((i for i, k in enumerate(M['order']) if k.startswith('V_bf') or k.startswith('V_std') or k.startswith('V_ad')), len(rest))
    first = min(first, len(rest))
    M['order'] = rest[:first] + bf_order + rest[first:]
    io.open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(M, ensure_ascii=False, indent=1))
    print('boards', len(bf_order), 'rows end at', y)
