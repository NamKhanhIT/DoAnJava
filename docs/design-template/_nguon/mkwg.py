# Sinh các khối (widget) của bảng điều khiển vào src/wg/
import io, os
HERE = os.path.dirname(os.path.abspath(__file__))
WG = os.path.join(HERE, 'src', 'wg')
os.makedirs(WG, exist_ok=True)


def ctl(name, folded=False):
    return ('<div class="wg-ctl"><button class="mini-btn" type="button" aria-label="{a} khối {n}" aria-expanded="{e}"><svg class="ic" aria-hidden="true"><use href="#{i}"/></svg></button>'
            '<button class="mini-btn" type="button" aria-label="Ẩn khối {n}"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button></div>').format(
        a='Mở' if folded else 'Thu gọn', n=name, e='false' if folded else 'true', i='i-chev-down' if folded else 'i-chev-up')


W = {}
W['kpis'] = '''<section class="s12" aria-label="Chỉ số nhanh"><div class="kpis">
<a class="panel kpi g-vb" href="#"><b>10</b><span>Văn bản đến chờ xử lý</span><small class="hot">6 văn bản đã quá hạn</small></a>
<a class="panel kpi g-vb" href="#"><b>1</b><span>Văn bản đi chờ duyệt</span><small>1 bản đang soạn</small></a>
<a class="panel kpi g-viec" href="#"><b>13</b><span>Việc đang mở</span><small>Văn hóa và Xã hội 12, Kinh tế 1</small></a>
<a class="panel kpi g-sat" href="#"><b>2</b><span>Việc quá hạn</span><small>Cần nhắc hoặc gia hạn</small></a>
<a class="panel kpi g-viec" href="#"><b>3</b><span>Việc chờ chị duyệt</span><small>Gấp nhất: 11:00 ngày mai</small></a>
<a class="panel kpi g-lich" href="#"><b>3</b><span>Lịch hôm nay</span><small>2 cuộc trùng giờ chiều nay</small></a>
</div></section>'''

W['vbden'] = '''<section class="panel wg g-vb s7" aria-labelledby="w-vbden">
<div class="wg-head"><h2 id="w-vbden">Văn bản đến</h2><p>Tổng 44 văn bản năm 2026</p><a class="more" href="#">Xem tất cả</a>CTL</div>
<div class="stbar" role="img" aria-label="Tình trạng 44 văn bản đến: chờ xử lý 10, đang xử lý 7, đã xử lý xong 7, đã giao việc 12, để biết 8">
<i class="st-cho" style="flex: 10" data-tip="Chờ xử lý: 10"></i><i class="st-dang" style="flex: 7" data-tip="Đang xử lý: 7"></i><i class="st-xong" style="flex: 7" data-tip="Đã xử lý xong: 7"></i><i class="st-giao" style="flex: 12" data-tip="Đã giao việc: 12"></i><i class="st-biet" style="flex: 8" data-tip="Để biết: 8"></i></div>
<ul class="key"><li><i class="st-cho"></i>Chờ xử lý <b>10</b></li><li><i class="st-dang"></i>Đang xử lý <b>7</b></li><li><i class="st-xong"></i>Đã xử lý xong <b>7</b></li><li><i class="st-giao"></i>Đã giao việc <b>12</b></li><li><i class="st-biet"></i>Để biết <b>8</b></li></ul>
<div class="split">
<div><p class="sub-h">Số văn bản nhận mỗi tuần</p>
<div class="weeks" role="img" aria-label="Số văn bản đến mỗi tuần từ 07/09: 5, 5, 6, 5, 5, 5, 8, và 4 trong tuần này tính đến 29/10">
<span style="height: 62.5%" data-tip="Tuần 07/09: 5"></span><span style="height: 62.5%" data-tip="Tuần 14/09: 5"></span><span style="height: 75%" data-tip="Tuần 21/09: 6"></span><span style="height: 62.5%" data-tip="Tuần 28/09: 5"></span><span style="height: 62.5%" data-tip="Tuần 05/10: 5"></span><span style="height: 62.5%" data-tip="Tuần 12/10: 5"></span><span style="height: 100%" data-tip="Tuần 19/10: 8"></span><span class="cur" style="height: 50%" data-tip="Tuần này, đến 29/10: 4"></span></div>
<div class="wlab" aria-hidden="true"><span><b>5</b>7/9</span><span><b>5</b>14/9</span><span><b>6</b>21/9</span><span><b>5</b>28/9</span><span><b>5</b>5/10</span><span><b>5</b>12/10</span><span><b>8</b>19/10</span><span><b>4</b>Nay</span></div></div>
<div><p class="sub-h">Mới nhận, chưa xử lý</p><ul class="rows">
<li><a class="t" href="#">Hướng dẫn tổ chức Tết Nguyên đán năm 2027</a><span class="m">Số đến 1046, Sở Văn hóa</span><span class="chip c-vb">10/11</span></li>
<li><a class="t" href="#">Rà soát thiết chế văn hóa, thể thao cơ sở</a><span class="m">Số đến 1045, Sở Văn hóa</span><span class="chip c-vb">09/11</span></li>
<li><a class="t" href="#">Đăng ký Hội thi văn nghệ quần chúng</a><span class="m">Số đến 1043, Sở Văn hóa</span><span class="chip c-vb">08/11</span></li>
</ul></div></div>
</section>'''.replace('CTL', ctl('Văn bản đến'))

W['quyet'] = '''<section class="panel wg decide s5" aria-labelledby="w-quyet">
<div class="wg-head"><h2 id="w-quyet">Cần chị quyết</h2><p>3 chờ duyệt, 2 quá hạn</p>CTL</div>
<div class="dbody"><h3>Chờ duyệt</h3><ul class="dl">
<li><a class="t" href="#">Báo cáo phong trào quý III</a><span class="m">Phạm Thị Thu Hà, nộp lần 2 lúc 07:50</span><br><button class="tl" type="button">Xem và duyệt</button></li>
<li><a class="t" href="#">Dự thảo thông báo tiếp công dân</a><span class="m">Ngô Thị Thanh Tâm, hạn 30/10 11:00</span><br><button class="tl" type="button">Xem và duyệt</button></li>
<li><a class="t" href="#">Thống kê di tích xuống cấp</a><span class="m">Hoàng Minh Đức, hạn 30/10 17:00</span><br><button class="tl" type="button">Xem và duyệt</button></li></ul>
<h3>Quá hạn</h3><ul class="dl">
<li class="late"><a class="t" href="#">Rà soát hộ thuộc diện chính sách</a><span class="m">Đặng Thị Ngọc Anh, quá 2 ngày, xong 33%</span><br><button class="tl" type="button">Nhắc việc</button></li>
<li class="late"><a class="t" href="#">Danh sách trẻ em nhận quà Tết</a><span class="m">Phạm Thị Thu Hà, quá 1 ngày, chưa bắt đầu</span><br><button class="tl" type="button">Nhắc việc</button></li></ul></div>
</section>'''.replace('CTL', ctl('Cần chị quyết'))

W['dong'] = '''<section class="panel wg g-lich s7" aria-labelledby="w-dong">
<div class="wg-head"><h2 id="w-dong">Ba ngày tới</h2><p>Lịch họp và hạn việc của chị</p><a class="more" href="#">Xem lịch tuần</a>CTL</div>
<div class="days">
<div class="day"><h3>Hôm nay <small>Thứ Năm</small></h3><ol class="flow">
<li class="now"><span class="pin"></span><time>08:15</time><b>Bây giờ</b><span class="m">Lịch tiếp theo lúc 10:30</span></li>
<li class="ev"><span class="pin"></span><time>10:30</time><b>Nghe báo cáo tiến độ Ngày hội</b><span class="m">Lịch cá nhân, đến 11:00</span></li>
<li class="ev clash"><span class="pin"></span><time>14:00</time><b>Họp giao ban lãnh đạo tuần 44</b><span class="m">Phòng họp tầng 2, đến 15:30</span><span class="chip c-sat">Trùng giờ</span></li>
<li class="ev clash"><span class="pin"></span><time>15:00</time><b>Làm việc với đoàn của Sở</b><span class="m">Chị chủ trì, đến 16:00</span><span class="chip c-sat">Trùng giờ</span></li></ol></div>
<div class="day"><h3>Ngày mai <small>Thứ Sáu 30/10</small></h3><ol class="flow">
<li class="ev"><span class="pin"></span><time>08:30</time><b>Làm việc với Hội Liên hiệp Phụ nữ</b><span class="m">Chị chủ trì, đến 10:00</span></li>
<li class="due"><span class="pin"></span><time>11:00</time><b>Duyệt thông báo tiếp công dân</b><span class="m">Ngô Thị Thanh Tâm đã nộp</span><span class="chip c-viec">Chờ duyệt</span></li>
<li class="due"><span class="pin"></span><time>17:00</time><b>Nộp báo cáo an sinh xã hội tháng 10</b><span class="m">Hoàng Minh Đức, xong 50%</span></li>
<li class="due"><span class="pin"></span><time>17:00</time><b>Duyệt thống kê di tích</b><span class="m">Hoàng Minh Đức đã nộp</span><span class="chip c-viec">Chờ duyệt</span></li></ol></div>
<div class="day"><h3>Thứ Bảy <small>31/10</small></h3><ol class="flow">
<li class="due"><span class="pin"></span><time>11:00</time><b>Xong tài liệu họp giao ban tháng 11</b><span class="m">Phạm Thị Thu Hà, xong 33%</span></li>
<li class="due"><span class="pin"></span><time>17:00</time><b>Duyệt báo cáo phong trào quý III</b><span class="m">Phạm Thị Thu Hà, nộp lần 2</span><span class="chip c-viec">Chờ duyệt</span></li></ol></div>
</div></section>'''.replace('CTL', ctl('Ba ngày tới'))

W['lanhdao'] = '''<section class="panel wg g-lich s5" aria-labelledby="w-ld">
<div class="wg-head"><h2 id="w-ld">Lịch lãnh đạo tuần này</h2><a class="more" href="#">Lịch chung</a>CTL</div>
<table class="tb ld"><thead><tr><th>Ngày</th><th>Chủ tịch</th><th>Phó Chủ tịch</th></tr></thead><tbody>
<tr><td class="num">T2 đến T4</td><td class="m">Trống</td><td class="m">Trống</td></tr>
<tr class="sel"><td class="num"><b>Hôm nay</b></td><td>14:00 Chủ trì giao ban</td><td>14:00 Họp giao ban<br>15:00 Tiếp đoàn của Sở</td></tr>
<tr><td class="num">T6 30/10</td><td class="m">Trống</td><td>08:30 Làm việc với Hội Phụ nữ</td></tr>
<tr><td class="num">T7, CN</td><td class="m">Trống</td><td class="m">Trống</td></tr>
</tbody></table></section>'''.replace('CTL', ctl('Lịch lãnh đạo'))

W['vbdi'] = '''<section class="panel wg g-vb s4" aria-labelledby="w-vbdi">
<div class="wg-head"><h2 id="w-vbdi">Văn bản đi</h2>CTL</div>
<p class="big2"><b>20</b>văn bản đã gửi đi trong tháng 10</p>
<ul class="rows">
<li><a class="t" href="#">Thông báo lịch tiếp công dân tháng 11/2026</a><span class="m">Chờ duyệt từ 28/10</span><span class="chip c-viec">Chờ duyệt</span></li>
<li><a class="t" href="#">Giấy mời họp giao ban tháng 11/2026</a><span class="m">Tạo sáng nay</span><span class="chip c-off">Đang soạn</span></li>
<li><a class="t" href="#">Báo cáo công tác văn hóa, xã hội tháng 10</a><span class="m">Số 214, gửi ngày 27/10</span><span class="chip c-xong">Đã gửi</span></li>
</ul></section>'''.replace('CTL', ctl('Văn bản đi'))

W['thongbao'] = '''<section class="panel wg s5" aria-labelledby="w-tb">
<div class="wg-head"><h2 id="w-tb">Thông báo chưa đọc</h2><p>5 mục</p><a class="more" href="#">Tất cả</a>CTL</div>
<ul class="rows">
<li><span class="t">Chờ duyệt: Báo cáo quý III, nộp lần 2</span><span class="m">Hôm nay 07:50</span></li>
<li><span class="t">Quá hạn 2 ngày: Rà soát hộ chính sách</span><span class="m">Hôm nay 07:00</span></li>
<li><span class="t">Chờ duyệt: Dự thảo thông báo tiếp công dân</span><span class="m">Hôm qua 16:20</span></li>
<li><span class="t">Yêu cầu hỗ trợ từ bộ phận phần mềm</span><span class="m">Hôm qua 14:20</span></li>
<li><span class="t">Lời mời: Hội nghị tổng kết công tác văn hóa cơ sở</span><span class="m">27/10 08:00</span></li>
</ul></section>'''.replace('CTL', ctl('Thông báo'))

W['baocao'] = '''<section class="panel wg folded s7" aria-labelledby="w-bc">
<div class="wg-head"><h2 id="w-bc">Báo cáo tuần</h2><p class="wg-sum">Đang thu gọn</p>CTL</div>
</section>'''.replace('CTL', ctl('Báo cáo tuần', True))

src = io.open(os.path.join(HERE, 'src', 'bf-dash.html'), encoding='utf-8').read()
a = src.index('<table class="matrix">'); b = src.index('</table>', a) + len('</table>')
legend = ('<div class="legend" aria-hidden="true"><span><i class="mk k-late"></i>Quá hạn</span><span><i class="mk k-doing"></i>Đang làm</span>'
          '<span><i class="mk k-review"></i>Chờ duyệt</span><span><i class="mk k-todo"></i>Chưa làm</span></div>')
W['tai'] = ('<section class="panel wg s8" aria-labelledby="w-tai"><div class="wg-head"><h2 id="w-tai">Việc của từng người</h2>'
            '<p>Mỗi ô là một việc, đặt ở ngày hạn</p>' + ctl('Việc của từng người') + '</div>' + legend + src[a:b] + '</section>')

for k, v in W.items():
    io.open(os.path.join(WG, k + '.html'), 'w', encoding='utf-8', newline='\n').write(v)
print(sorted(os.listdir(WG)))
