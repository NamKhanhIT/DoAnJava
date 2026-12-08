# Sinh hai khung Danh bạ và lịch cán bộ: bản người xem thường (Ngọc Anh) và bản người quản lý phòng (Huy).
import io, os
HERE = os.path.dirname(os.path.abspath(__file__))

CSS = """{{CSS}}
{{INC:std.css}}
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 16px; align-items: start; }
.col { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.org { display: grid; grid-template-columns: 1fr 1.6fr 1fr; gap: 12px; padding: 4px 20px 20px; }
.org .u { padding: 12px 16px; border-radius: var(--r-1); background: var(--su); }
.org .u b { display: block; font-family: var(--serif); font-size: 15px; color: var(--lam); }
.org .u span { display: block; font-size: 14px; color: var(--muc-2); }
.org .u.me { background: var(--lam-mist); box-shadow: inset 0 0 0 1px var(--lam-soft); }
.dbar { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; padding: 12px 20px; border-bottom: 1px solid var(--rule); }
.dbar .search { flex: 1; max-width: 320px; }
.dbar .search .inp { width: 100%; }
.dept-h { display: flex; align-items: baseline; gap: 12px; padding: 16px 20px 4px; }
.dept-h h3 { margin: 0; font-family: var(--serif); font-size: 16px; color: var(--lam); }
.dept-h p { margin: 0; color: var(--muc-2); font-size: 14px; }
.who { display: flex; gap: 12px; align-items: center; }
.av { width: 36px; height: 36px; border-radius: 50%; display: grid; place-items: center; background: var(--lam-soft); color: var(--lam-900); font-weight: 700; font-size: 13px; flex: none; }
.who b { display: block; font-weight: 600; }
.who span span { display: block; color: var(--muc-2); font-size: 14px; }
.tb td.st { min-width: 152px; }

.tb td.ct { font-size: 14.5px; }
.acts { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.tb { table-layout: fixed; }
.tb th:nth-child(1) { width: 32%; }
.tb th:nth-child(2) { width: 28%; }
.tb.lead th:nth-child(1) { width: 30%; }
.tb.lead th:nth-child(2) { width: 25%; }
.tb.lead th:nth-child(3) { width: 19%; }
.tb.lead th:nth-child(4) { width: 13%; }
.tb td { overflow-wrap: anywhere; }
.onsite { display: inline-flex; align-items: center; gap: 8px; font-size: 14px; font-weight: 600; color: var(--xong); }
.onsite::before { content: ""; width: 8px; height: 8px; border-radius: 50%; background: var(--lich-dot); }
.next { display: block; color: var(--muc-2); font-size: 13.5px; }
.load { font-variant-numeric: tabular-nums; font-weight: 600; }
.late { display: block; color: var(--sat); font-size: 13.5px; font-weight: 600; }
.zero { color: var(--muc-2); }
.lead-note { margin: 0; padding: 8px 20px; background: var(--lam-mist); color: var(--lam); font-size: 14px; }
.agenda { list-style: none; margin: 0; padding: 0 20px 8px; }
.agenda li { display: grid; grid-template-columns: 76px minmax(0, 1fr); gap: 12px; padding: 12px 0; border-top: 1px solid var(--rule); }
.agenda li:first-child { border-top: 0; }
.agenda time { font-weight: 600; font-size: 14px; font-variant-numeric: tabular-nums; }
.agenda time small { display: block; font-weight: 400; color: var(--muc-2); }
.agenda b { display: block; font-weight: 600; font-size: 15px; }
.agenda span { color: var(--muc-2); font-size: 14px; }
.agenda .busy b { color: var(--muc-2); font-weight: 500; }
.agenda .clash { color: var(--sat); font-weight: 600; }
.rail-p { margin: 0; padding: 12px 20px 16px; border-top: 1px solid var(--rule); color: var(--muc-2); font-size: 14px; }
.sumrow { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); padding: 4px 20px 16px; gap: 8px; }
.sumrow div { padding: 8px 12px; border-radius: var(--r-1); background: var(--su); }
.sumrow b { display: block; font-family: var(--serif); font-size: 22px; color: var(--lam); }
.sumrow b.l { color: var(--sat); }
.sumrow span { font-size: 13.5px; color: var(--muc-2); }
@media (max-width: 1280px) { .layout { grid-template-columns: minmax(0, 1fr); } }"""

# (viết tắt, tên, chức vụ, email, điện thoại, hôm nay tiếp theo, việc đang làm, quá hạn)
LD = [('VH', 'Nguyễn Văn Hòa', 'Chủ tịch UBND xã', 'hoa.nv@namdan.example', '0912 ••• 101', 'Họp 14:00', None, None),
      ('ML', 'Trần Thị Mai Lan', 'Phó Chủ tịch UBND xã', 'lan.ttm@namdan.example', '0912 ••• 202', 'Bận 10:30, họp 14:00', None, None)]
VH = [('QH', 'Lê Quang Huy', 'Trưởng phòng', 'huy.lq@namdan.example', '0913 ••• 303', 'Họp 14:00', 0, 0),
      ('TH', 'Phạm Thị Thu Hà', 'Phó Trưởng phòng', 'ha.ptt@namdan.example', '0914 ••• 404', 'Họp 15:00', 4, 1),
      ('MĐ', 'Hoàng Minh Đức', 'Chuyên viên', 'duc.hm@namdan.example', '0915 ••• 505', 'Họp 15:00', 3, 0),
      ('NA', 'Đặng Thị Ngọc Anh', 'Chuyên viên', 'anh.dtn@namdan.example', '0916 ••• 606', 'Không có lịch', 3, 1),
      ('TT', 'Ngô Thị Thanh Tâm', 'Chuyên viên (được phân công văn thư)', 'tam.ntt@namdan.example', '0917 ••• 707', 'Không có lịch', 2, 0)]
KT = [('ĐK', 'Vũ Đình Khang', 'Trưởng phòng Kinh tế', 'khang.vd@namdan.example', '0918 ••• 808', 'Họp 14:00', None, None)]


def row(p, lead):
    ini, name, title, mail, phone, nxt, load, late = p
    cells = ['<td class="pp"><div class="who"><span class="av" aria-hidden="true">%s</span><span><b>%s</b><span>%s</span></span></div></td>' % (ini, name, title),
             '<td class="ct">%s<br><span class="m">%s</span></td>' % (mail, phone),
             '<td class="st"><span class="onsite">Ở cơ quan</span><span class="next">%s</span></td>' % nxt]
    if lead:
        cells.append('<td><span class="load">%d</span>%s</td>' % (load, '<span class="late">Quá hạn %d</span>' % late if late else ''))
    give = '<a class="btn btn-sm btn-quiet" href="#">Giao việc</a>' if lead and name != 'Lê Quang Huy' else ''
    cells.append('<td><span class="acts">%s<a class="tl" href="#">Xem lịch</a></span></td>' % give)
    return '<tr>' + ''.join(cells) + '</tr>'


def table(title, note, people, lead, did):
    head = '<th>Cán bộ</th><th>Liên hệ</th><th>Hôm nay</th>'
    if lead:
        head += '<th>Việc đang làm</th>'
    head += '<th><span class="sr-only">Thao tác</span></th>'
    extra = '<p class="lead-note">Bạn thấy số việc vì bạn quản lý phòng này.</p>' if lead else ''
    return ('<div class="dept-h"><h3 id="%s">%s</h3><p>%s</p></div>%s<table class="tb%s" aria-labelledby="%s"><thead><tr>%s</tr></thead><tbody>%s</tbody></table>'
            % (did, title, note, extra, ' lead' if lead else '', did, head, ''.join(row(p, lead) for p in people)))


def page(lead):
    who = 'huy' if lead else 'anh'
    me = 'vh' if lead else 'vh'
    rail_top = ('<section class="panel g-viec" aria-labelledby="r0"><div class="panel-head"><h2 id="r0">Phòng Văn hóa và Xã hội</h2><p>hôm nay</p></div>'
                '<div class="sumrow"><div><b>12</b><span>Việc đang làm</span></div><div><b class="l">2</b><span>Quá hạn</span></div><div><b>3</b><span>Chờ duyệt</span></div></div></section>') if lead else ''
    return """<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Danh bạ và lịch cán bộ, UBND xã Nam Đàn%s</title>
<meta name="description" content="Danh bạ cán bộ theo phòng ban, tình trạng hôm nay lấy từ lịch và lịch công tác chung của lãnh đạo.%s">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&amp;family=Source+Sans+3:wght@400;500;600;700&amp;display=swap">
<style>
%s
</style>
</head>
<body>
{{SPRITE}}
{{TOP:can-bo:who=%s}}
<main class="page">
  <div class="head">
    <div><h1>Danh bạ và lịch cán bộ</h1><p>8 người ở 3 bộ phận. Tình trạng hôm nay lấy từ lịch; lịch riêng của người khác chỉ hiện là Bận.</p></div>
  </div>
  <div class="layout">
    <div class="col">
      <section class="panel" aria-labelledby="o-t">
        <div class="panel-head"><h2 id="o-t">Sơ đồ</h2></div>
        <div class="org">
          <div class="u"><b>Lãnh đạo UBND xã</b><span>Chủ tịch Nguyễn Văn Hòa</span><span>Phó Chủ tịch Trần Thị Mai Lan</span></div>
          <div class="u me"><b>Phòng Văn hóa và Xã hội</b><span>Trưởng phòng Lê Quang Huy</span><span>Phó Trưởng phòng Phạm Thị Thu Hà, 3 chuyên viên</span></div>
          <div class="u"><b>Phòng Kinh tế</b><span>Trưởng phòng Vũ Đình Khang</span></div>
        </div>
      </section>
      <section class="panel" aria-labelledby="d-t">
        <div class="panel-head"><h2 id="d-t">Danh bạ</h2><p>Thứ Năm 29/10, lúc 08:15</p></div>
        <div class="dbar">
          <label class="search"><span class="sr-only">Tìm cán bộ</span><input class="inp" type="search" name="q" placeholder="Tìm theo tên, chức vụ, số điện thoại"></label>
          <span class="seg" role="group" aria-label="Tình trạng hôm nay"><a href="#" aria-current="true">Tất cả 8</a><a href="#">Ở cơ quan 8</a><a href="#">Đang họp 0</a><a href="#">Vắng 0</a></span>
        </div>
        %s
        %s
        %s
      </section>
    </div>
    <aside class="col">
      %s
      <section class="panel g-lich" aria-labelledby="l-t">
        <div class="panel-head"><h2 id="l-t">Lịch công tác lãnh đạo</h2><p>tuần 44</p></div>
        <ul class="agenda">
          <li class="busy"><time>10:30<small>Thứ Năm 29/10</small></time><span><b>Bận</b>Trần Thị Mai Lan, lịch riêng</span></li>
          <li><time>14:00<small>Thứ Năm 29/10</small></time><span><b>Họp giao ban lãnh đạo UBND tuần 44</b>Nguyễn Văn Hòa chủ trì, phòng họp tầng 2</span></li>
          <li><time>15:00<small>Thứ Năm 29/10</small></time><span><b>Làm việc với đoàn công tác của Sở về thiết chế văn hóa</b>Trần Thị Mai Lan, phòng tiếp khách. <span class="clash">Trùng 30 phút với lịch trên.</span></span></li>
          <li><time>08:30<small>Thứ Sáu 30/10</small></time><span><b>Làm việc với Hội Liên hiệp Phụ nữ về chương trình văn nghệ</b>Trần Thị Mai Lan, phòng họp tầng 2</span></li>
        </ul>
        <p class="rail-p">Lịch này cũng được đăng trên cổng thông tin của xã. Muốn hẹn lãnh đạo, gửi lời mời từ trang Lịch công tác.</p>
      </section>
    </aside>
  </div>
</main>
</body>
</html>
""" % (', bản người quản lý phòng' if lead else '', ' Người quản lý phòng thấy thêm số việc của từng người.' if lead else '', CSS, who,
       table('Lãnh đạo UBND xã', '2 người', LD, False, 'g1'),
       table('Phòng Văn hóa và Xã hội', '5 người', VH, lead, 'g2'),
       table('Phòng Kinh tế', '1 người', KT, False, 'g3'), rail_top)


if __name__ == '__main__':
    for name, lead in (('bf-staff', False), ('bf-staff-lead', True)):
        io.open(os.path.join(HERE, 'src', name + '.html'), 'w', encoding='utf-8', newline='\n').write(page(lead))
        print('wrote', name)
