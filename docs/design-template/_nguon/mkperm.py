# Sinh hai khung Phân quyền (Huy sửa quyền cho Ngọc Anh) và Mời cán bộ (bảng nổi trên trang Phân quyền).
import io, os
HERE = os.path.dirname(os.path.abspath(__file__))

MODS = ['Công việc', 'Văn bản', 'Lịch', 'Cán bộ']
ACTS = ['Xem', 'Tạo', 'Sửa', 'Xóa', 'Duyệt']
# Mẫu Chuyên viên
CV = {'Công việc': 'XTS', 'Văn bản': 'XT', 'Lịch': 'XTSO', 'Cán bộ': 'X'}
KEY = dict(zip(ACTS, 'XTSOD'))
# Huy (mẫu Trưởng phòng) không có các ô này nên không cấp được
LOCK = {('Văn bản', 'Xóa'), ('Văn bản', 'Duyệt'), ('Lịch', 'Duyệt'),
        ('Cán bộ', 'Tạo'), ('Cán bộ', 'Sửa'), ('Cán bộ', 'Xóa'), ('Cán bộ', 'Duyệt')}
EXTRA_ON = {('Văn bản', 'Sửa')}  # bật thêm ngoài mẫu
SPECIAL = [('Giao việc', False, False), ('Đổi hạn', False, False), ('Đổi người làm', False, False),
           ('Xuất báo cáo', False, False), ('Cấp tiếp quyền', False, False), ('Mời cán bộ', False, False),
           ('Quản lý mẫu văn bản', False, True), ('Quản lý tài khoản', False, True)]

CSS = """{{CSS}}
{{INC:std.css}}
.pq { display: grid; grid-template-columns: 264px minmax(0, 1fr) 320px; gap: 16px; align-items: start; }
.people { padding-bottom: 8px; }
.people ul { list-style: none; margin: 0; padding: 0 8px; }
.people a { display: flex; align-items: center; gap: 12px; padding: 8px 12px; border-radius: var(--r-1); color: var(--muc); text-decoration: none; }
.people a:hover { background: var(--lam-mist); }
.people a[aria-current="true"] { background: var(--lam-mist); box-shadow: inset 3px 0 0 var(--lam); }
.people b { display: block; font-weight: 600; font-size: 15px; }
.people small { display: block; color: var(--muc-2); font-size: 13px; }
.av { width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center; flex: none; background: var(--lam-soft); color: var(--lam-900); font-weight: 700; font-size: 12px; }
.ed { padding-bottom: 4px; }
.ed-h { display: flex; align-items: center; gap: 12px; padding: 20px 24px 16px; border-bottom: 1px solid var(--rule); }
.ed-h .av { width: 44px; height: 44px; font-size: 14px; }
.ed-h h2 { margin: 0; font-family: var(--serif); font-size: 19px; color: var(--lam); }
.ed-h p { margin: 2px 0 0; color: var(--muc-2); font-size: 14px; }
.ed-h .chip { margin-left: auto; }
.opts { display: flex; flex-wrap: wrap; gap: 16px 32px; padding: 16px 24px; }
.opts .field { min-width: 220px; }
.opts select.inp { appearance: auto; }
.diff { display: inline-flex; align-items: center; gap: 4px; margin-left: 8px; padding: 0 8px; height: 24px; border-radius: 12px; background: var(--viec-soft); color: var(--viec); font-size: 13px; font-weight: 600; }
.seg .off { color: var(--muc-2); opacity: .55; cursor: not-allowed; }
.mx { width: calc(100% - 48px); margin: 0 24px; border-collapse: collapse; }
.mx th, .mx td { padding: 8px; border-bottom: 1px solid var(--rule); text-align: center; }
.mx thead th { font-size: 13.5px; font-weight: 600; color: var(--muc-2); }
.mx th[scope="row"] { text-align: left; font-weight: 600; padding-left: 0; }
.ck { position: relative; display: inline-grid; place-items: center; width: 32px; height: 32px; border-radius: var(--r-1); border: 1.5px solid var(--lam-2); background: var(--men); color: var(--lam); cursor: pointer; }
.ck[aria-checked="true"] { background: var(--lam); border-color: var(--lam); color: var(--on-lam); }
.ck .ic { width: 18px; height: 18px; }
.ck[aria-disabled="true"] { border: 1.5px dashed var(--rule); background: var(--su); color: var(--muc-2); cursor: not-allowed; }
.ck.more::after { content: ""; position: absolute; top: -4px; right: -4px; width: 10px; height: 10px; border-radius: 50%; background: var(--viec-dot); box-shadow: 0 0 0 2px var(--men); }
.legend { display: flex; flex-wrap: wrap; gap: 16px; padding: 12px 24px 4px; font-size: 13.5px; color: var(--muc-2); }
.legend span { display: inline-flex; align-items: center; gap: 8px; }
.legend .ck { width: 20px; height: 20px; cursor: default; }
.legend .ck .ic { width: 12px; height: 12px; }
.sp-h { margin: 16px 24px 4px; font-size: 15px; font-weight: 600; }
.sp { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 4px 24px; margin: 0; padding: 0 24px 8px; list-style: none; }
.sp li { display: flex; align-items: center; gap: 12px; min-height: 44px; border-bottom: 1px solid var(--rule); }
.sp li .ck { width: 24px; height: 24px; flex: none; }
.sp li .ck .ic { width: 14px; height: 14px; }
.sp li.locked { color: var(--muc-2); }
.dele { display: flex; align-items: center; gap: 12px; margin: 16px 24px 0; padding: 12px 16px; border-radius: var(--r-1); background: var(--su); }
.dele p { margin: 0; flex: 1; font-size: 14.5px; }
.dele b { color: var(--muc); }
.ed-f { display: flex; align-items: center; gap: 12px; margin-top: 16px; padding: 16px 24px; border-top: 1px solid var(--rule); }
.ed-f p { margin: 0; flex: 1; color: var(--muc-2); font-size: 14px; }
.rule-l { margin: 0; padding: 0 20px 16px 40px; font-size: 14.5px; }
.rule-l li + li { margin-top: 8px; }
.facts { list-style: none; margin: 0; padding: 0 20px 12px; font-size: 14.5px; }
.facts li { padding: 8px 0; border-top: 1px solid var(--rule); }
.facts li:first-child { border-top: 0; }
.facts small { display: block; color: var(--muc-2); font-size: 13px; }
"""

PEOPLE = [('QH', 'Lê Quang Huy', 'Trưởng phòng, mẫu Trưởng phòng'), ('TH', 'Phạm Thị Thu Hà', 'Phó Trưởng phòng, mẫu Trưởng phòng'),
          ('MĐ', 'Hoàng Minh Đức', 'Chuyên viên, mẫu Chuyên viên'), ('NA', 'Đặng Thị Ngọc Anh', 'Chuyên viên, khác mẫu 1 ô'),
          ('TT', 'Ngô Thị Thanh Tâm', 'Văn thư, mẫu Văn thư')]


def cell(mod, act, compact=False):
    label = '%s, %s' % (mod, act)
    if (mod, act) in LOCK:
        return '<td><span class="ck" role="checkbox" aria-checked="false" aria-disabled="true" aria-label="%s, bạn không có quyền này" title="Bạn không có quyền này nên không cấp được"><svg class="ic" aria-hidden="true"><use href="#i-lock"/></svg></span></td>' % label
    on = KEY[act] in CV[mod] or (not compact and (mod, act) in EXTRA_ON)
    more = ' more' if (not compact and (mod, act) in EXTRA_ON) else ''
    ic = '<svg class="ic" aria-hidden="true"><use href="#i-check"/></svg>' if on else ''
    return '<td><span class="ck%s" role="checkbox" tabindex="0" aria-checked="%s" aria-label="%s">%s</span></td>' % (more, 'true' if on else 'false', label, ic)


def matrix(compact=False):
    head = '<thead><tr><th scope="col"><span class="sr-only">Phân hệ</span></th>' + ''.join('<th scope="col">%s</th>' % a for a in ACTS) + '</tr></thead>'
    rows = ''.join('<tr><th scope="row">%s</th>%s</tr>' % (m, ''.join(cell(m, a, compact) for a in ACTS)) for m in MODS)
    return '<table class="mx">%s<tbody>%s</tbody></table>' % (head, rows)


LEGEND = ('<div class="legend"><span><span class="ck" aria-checked="true"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg></span>Được làm</span>'
          '<span><span class="ck"></span>Chưa cấp</span>'
          '<span><span class="ck" aria-disabled="true"><svg class="ic" aria-hidden="true"><use href="#i-lock"/></svg></span>Bạn không có quyền này nên không cấp được</span>%s</div>')


def specials():
    out = []
    for name, on, locked in SPECIAL:
        if locked:
            out.append('<li class="locked"><span class="ck" role="checkbox" aria-checked="false" aria-disabled="true" aria-label="%s, bạn không có quyền này"><svg class="ic" aria-hidden="true"><use href="#i-lock"/></svg></span>%s</li>' % (name, name))
        else:
            out.append('<li><span class="ck" role="checkbox" tabindex="0" aria-checked="false" aria-label="%s"></span>%s</li>' % (name, name))
    return '<ul class="sp">%s</ul>' % ''.join(out)


HEAD = """<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%s</title>
<meta name="description" content="%s">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&amp;family=Source+Sans+3:wght@400;500;600;700&amp;display=swap">
<style>
%s
</style>
</head>
<body>
{{SPRITE}}
{{TOP:phan-quyen:who=huy}}
<main class="page">
"""


def perm():
    people = ''.join('<li><a href="#"%s><span class="av" aria-hidden="true">%s</span><span><b>%s</b><small>%s</small></span></a></li>'
                     % (' aria-current="true"' if n == 'Đặng Thị Ngọc Anh' else '', i, n, t) for i, n, t in PEOPLE)
    return (HEAD % ('Phân quyền, UBND xã Nam Đàn', 'Trưởng phòng chia quyền cho người trong phòng theo mẫu, chỉnh từng ô, không cấp được quyền mình không có.', CSS) + """  <div class="head">
    <div><h1>Phân quyền</h1><p>Phòng Văn hóa và Xã hội. Bạn chỉ chia được những quyền chính bạn đang có, cho người trong phòng mình.</p></div>
    <div class="actions"><a class="btn btn-quiet" href="#">Đã hủy</a><a class="btn btn-quiet" href="#">Nhật ký phân quyền</a><a class="btn btn-primary" href="#"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Mời cán bộ</a></div>
  </div>
  <div class="pq">
    <nav class="panel people" aria-labelledby="pp-t">
      <div class="panel-head"><h2 id="pp-t">Người trong phòng</h2><p>5</p></div>
      <ul>""" + people + """</ul>
    </nav>

    <section class="panel ed" aria-labelledby="ed-t">
      <div class="ed-h"><span class="av" aria-hidden="true">NA</span><div><h2 id="ed-t">Đặng Thị Ngọc Anh</h2><p>Chuyên viên, Phòng Văn hóa và Xã hội, anh.dtn@namdan.example</p></div><span class="chip c-xong">Đang dùng</span></div>
      <div class="opts">
        <div class="field"><label for="tpl">Mẫu quyền</label><span><select class="inp" id="tpl" name="tpl"><option>Chuyên viên</option><option>Văn thư</option><option>Trưởng phòng</option></select><span class="diff">Khác mẫu 1 ô</span></span><span class="hint">Chọn mẫu khác thì bảng đổi theo mẫu; ô của mẫu vượt quyền bạn sẽ hiện khóa.</span></div>
        <div class="field"><span class="lb">Phạm vi</span><span class="seg" role="group" aria-label="Phạm vi"><a href="#" class="off" aria-disabled="true"><svg class="ic" aria-hidden="true" style="width:14px;height:14px;vertical-align:-2px"><use href="#i-lock"/></svg> Cả xã</a><a href="#">Phòng mình</a><a href="#" aria-current="true">Việc của mình</a></span><span class="hint">Việc của mình: chỉ thấy việc được giao hoặc phối hợp.</span></div>
      </div>
      """ + matrix() + LEGEND % '<span><span class="ck more" aria-checked="true"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg></span>Khác mẫu</span>' + """
      <p class="sp-h">Quyền riêng</p>
      """ + specials() + """
      <div class="dele"><svg class="ic" aria-hidden="true"><use href="#i-clock"/></svg><p><b>Không có ủy quyền đang hiệu lực.</b> Ủy quyền giao việc ngày 18/10 đã thu hồi ngày 25/10, chỉ còn trong nhật ký. Ủy quyền có thời hạn được hiện ở đây khi còn hiệu lực.</p><a class="tl" href="#">Mở màn Ủy quyền</a></div>
      <div class="ed-f"><p>Lần đổi gần nhất: 28/10 16:20, Lê Quang Huy bật Văn bản, Sửa.</p><button class="btn btn-quiet" type="button">Về theo mẫu</button><button class="btn btn-primary" type="button">Lưu thay đổi</button></div>
    </section>

    <aside class="col">
      <section class="panel" aria-labelledby="ru-t">
        <div class="panel-head"><h2 id="ru-t">Cách chia quyền</h2></div>
        <ol class="rule-l">
          <li>Không cấp được quyền mình không có. Ô có khóa là quyền bạn chưa có.</li>
          <li>Trưởng phòng chỉ mời người và chia quyền trong phòng mình.</li>
          <li>Xóa không mất hẳn: mục bị xóa nằm trong Đã hủy 30 ngày, kèm lý do.</li>
        </ol>
      </section>
      <section class="panel" aria-labelledby="fa-t">
        <div class="panel-head"><h2 id="fa-t">Tài khoản của xã</h2></div>
        <ul class="facts">
          <li>Xã đang có 2 người quản lý tài khoản<small>Nguyễn Văn Hòa, Trần Thị Mai Lan. Luôn cần ít nhất 2 người.</small></li>
          <li>Nhật ký ghi mọi lần mời người, đổi quyền<small>Ai đổi, lúc nào, đổi gì. Người quản lý tài khoản xem được toàn bộ.</small></li>
        </ul>
      </section>
    </aside>
  </div>
</main>
</body>
</html>
""").replace('<aside class="col">', '<aside class="col" style="display:flex;flex-direction:column;gap:16px">')


def invite():
    css = CSS + """
.ghost { filter: blur(2px); opacity: .5; pointer-events: none; }
.ghost .gb { height: 640px; border-radius: var(--r-2); background: var(--men); }
.scrim { position: absolute; inset: 0; background: color-mix(in srgb, var(--muc) 32%, transparent); display: grid; place-items: start center; padding-top: 112px; z-index: 5; }
.dlg { width: 680px; border-radius: var(--r-2); background: var(--men); box-shadow: 0 24px 64px color-mix(in srgb, var(--muc) 28%, transparent); }
.dlg-h { display: flex; align-items: flex-start; gap: 12px; padding: 20px 24px 12px; border-bottom: 1px solid var(--rule); }
.dlg-h h2 { margin: 0; font-family: var(--serif); font-size: 20px; color: var(--lam); }
.dlg-h p { margin: 4px 0 0; color: var(--muc-2); font-size: 14px; }
.dlg-h .icon-btn { margin-left: auto; }
.form2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; padding: 16px 24px 4px; }
.form2 select.inp { appearance: auto; }
.form2 .inp[disabled] { background: var(--su); color: var(--muc-2); }
.dlg .mx { margin-top: 8px; }
.dlg .mx th, .dlg .mx td { padding: 4px 8px; }
.dlg .ck { width: 28px; height: 28px; }
.dlg-f { display: flex; align-items: center; gap: 12px; margin-top: 12px; padding: 16px 24px; border-top: 1px solid var(--rule); }
.dlg-f p { margin: 0; flex: 1; color: var(--muc-2); font-size: 14px; }
.main { position: relative; }"""
    return (HEAD % ('Mời cán bộ, UBND xã Nam Đàn', 'Trưởng phòng mời người vào phòng mình, chọn mẫu quyền; người được mời nhận email dùng được trong 24 giờ.', css) + """  <div class="ghost" aria-hidden="true">
    <div class="head"><div><h1>Phân quyền</h1><p>Phòng Văn hóa và Xã hội.</p></div></div>
    <div class="gb"></div>
  </div>
  <div class="scrim">
    <section class="dlg" role="dialog" aria-modal="true" aria-labelledby="iv-t">
      <div class="dlg-h"><div><h2 id="iv-t">Mời cán bộ</h2><p>Người được mời nhận email để tự đặt mật khẩu. Liên kết dùng được trong 24 giờ.</p></div><button class="icon-btn" type="button" aria-label="Đóng"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button></div>
      <div class="form2">
        <div class="field"><label for="iv-name">Họ và tên</label><input class="inp" id="iv-name" name="name" value="Trần Văn Minh" autocomplete="off"></div>
        <div class="field"><label for="iv-mail">Email công vụ</label><input class="inp" id="iv-mail" name="email" type="email" value="minh.tv@namdan.example" autocomplete="off"></div>
        <div class="field"><label for="iv-title">Chức vụ</label><input class="inp" id="iv-title" name="title" value="Chuyên viên" autocomplete="off"></div>
        <div class="field"><label for="iv-dept">Phòng</label><input class="inp" id="iv-dept" name="dept" value="Phòng Văn hóa và Xã hội" disabled><span class="hint">Bạn chỉ mời được người vào phòng mình.</span></div>
        <div class="field"><label for="iv-tpl">Mẫu quyền</label><select class="inp" id="iv-tpl" name="tpl"><option>Chuyên viên</option><option>Văn thư</option><option>Trưởng phòng</option></select></div>
        <div class="field"><span class="lb">Phạm vi</span><span class="seg" role="group" aria-label="Phạm vi"><a href="#" class="off" aria-disabled="true"><svg class="ic" aria-hidden="true" style="width:14px;height:14px;vertical-align:-2px"><use href="#i-lock"/></svg> Cả xã</a><a href="#">Phòng mình</a><a href="#" aria-current="true">Việc của mình</a></span></div>
      </div>
      """ + matrix(compact=True) + LEGEND % '' + """
      <div class="dlg-f"><p>Sau khi mời, bạn vẫn chỉnh quyền được ở trang Phân quyền.</p><button class="btn btn-quiet" type="button">Hủy</button><button class="btn btn-primary" type="button">Gửi lời mời</button></div>
    </section>
  </div>
</main>
</body>
</html>
""")


if __name__ == '__main__':
    for name, fn in (('bf-perm', perm), ('bf-invite', invite)):
        io.open(os.path.join(HERE, 'src', name + '.html'), 'w', encoding='utf-8', newline='\n').write(fn())
        print('wrote', name)
