# Sinh bốn khung Cài đặt cá nhân của Trần Thị Mai Lan: Hồ sơ, Đăng nhập và bảo mật, Thông báo, Hiển thị.
import io, os
HERE = os.path.dirname(os.path.abspath(__file__))

CSS = """{{CSS}}
:root { --charis: "Charis SIL", Cambria, Georgia, serif; }
.layout { display: grid; grid-template-columns: 240px minmax(0, 1fr); gap: 16px; align-items: start; }
.stack { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.sec { padding: 0 24px 20px; }
.sec > p { margin: 0 0 12px; color: var(--muc-2); max-width: 70ch; }
.save { display: flex; justify-content: flex-end; align-items: center; gap: 8px; padding: 16px 24px; border-top: 1px solid var(--rule); }
.save p { margin: 0 auto 0 0; color: var(--muc-2); font-size: 14px; }
.form2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px 20px; }
.form2 .inp { width: 100%; }
.form2 .inp[disabled] { background: var(--su); color: var(--muc-2); }
.tog { display: inline-flex; align-items: center; gap: 12px; cursor: pointer; }
.tog input { appearance: none; width: 40px; height: 24px; margin: 0; border-radius: 12px; background: var(--rule); position: relative; cursor: pointer; transition: background .15s; }
.tog input::after { content: ""; position: absolute; top: 3px; left: 3px; width: 18px; height: 18px; border-radius: 50%; background: var(--men); transition: transform .15s; }
.tog input:checked { background: var(--lam); }
.tog input:checked::after { transform: translateX(16px); }
.tog input:focus-visible { outline: 2px solid var(--focus); outline-offset: 2px; }
@media (prefers-reduced-motion: reduce) { .tog input, .tog input::after { transition: none; } }
"""

HEAD = """<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Cài đặt cá nhân: %s</title>
<meta name="description" content="%s">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&amp;family=Source+Sans+3:wght@400;500;600;700&amp;display=swap">
<style>
%s
%s
</style>
</head>
<body>
{{SPRITE}}
{{TOP:none}}
<main class="page">
  <div class="head"><div><h1>Cài đặt cá nhân</h1><p>Trần Thị Mai Lan, Phó Chủ tịch. Thay đổi ở đây chỉ áp dụng cho tài khoản của chị.</p></div></div>
  <div class="layout">
    {{SETNAV:%s}}
    <div class="stack">
%s
    </div>
  </div>
</main>
</body>
</html>
"""


def page(title, desc, key, css, body):
    return HEAD % (title, desc, CSS, css, key, body)


PROFILE_CSS = """.me2 { display: flex; align-items: center; gap: 20px; padding: 4px 24px 20px; }
.me2 .big { width: 88px; height: 88px; border-radius: 50%; display: grid; place-items: center; background: var(--lam); color: var(--on-lam); font: 700 28px var(--serif); }
.me2 p { margin: 4px 0 0; color: var(--muc-2); font-size: 14px; }
.sig { display: grid; grid-template-columns: 320px minmax(0, 1fr); gap: 20px; align-items: center; }
.sig .pad { height: 120px; border-radius: var(--r-1); border: 1.5px dashed var(--rule); background: var(--men); display: grid; place-items: center; }
.sig .pad svg { width: 200px; height: 64px; color: var(--lam-900); }
.sig p { margin: 0 0 12px; color: var(--muc-2); max-width: 56ch; }"""

PROFILE = """      <section class="panel" aria-labelledby="pf-t">
        <div class="panel-head"><h2 id="pf-t">Hồ sơ</h2></div>
        <div class="me2"><span class="big" aria-hidden="true">ML</span><div><button class="btn btn-quiet btn-sm" type="button"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Đổi ảnh</button><p>Ảnh vuông, tối đa 2 MB. Ảnh hiện cạnh tên chị ở danh bạ và trong việc.</p></div></div>
        <div class="sec">
          <div class="form2">
            <div class="field"><label for="p-name">Họ và tên</label><input class="inp" id="p-name" value="Trần Thị Mai Lan" disabled><span class="hint">Do người quản lý tài khoản của xã sửa.</span></div>
            <div class="field"><label for="p-title">Chức vụ</label><input class="inp" id="p-title" value="Phó Chủ tịch UBND xã" disabled><span class="hint">Do người quản lý tài khoản của xã sửa.</span></div>
            <div class="field"><label for="p-mail">Email công vụ</label><input class="inp" id="p-mail" value="lan.ttm@namdan.example" disabled><span class="hint">Dùng để đăng nhập, không tự đổi được.</span></div>
            <div class="field"><label for="p-phone">Số điện thoại</label><input class="inp" id="p-phone" name="phone" type="tel" value="0912 000 202" autocomplete="tel"><span class="hint">Hiện trong danh bạ cho cán bộ trong xã.</span></div>
          </div>
        </div>
        <div class="save"><button class="btn btn-quiet" type="button">Bỏ thay đổi</button><button class="btn btn-primary" type="button">Lưu hồ sơ</button></div>
      </section>
      <section class="panel" aria-labelledby="sg-t">
        <div class="panel-head"><h2 id="sg-t">Chữ ký</h2></div>
        <div class="sec sig">
          <div class="pad"><svg viewBox="0 0 200 64" aria-label="Chữ ký mẫu của Trần Thị Mai Lan" role="img"><path d="M8 44c14-20 26-30 32-26s-10 30-2 28 18-30 26-28-6 24 2 22 14-14 22-16 4 12 12 10 20-18 30-16 0 10 8 8 22-6 40-8" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/></svg></div>
          <div><p>Chữ ký này dùng khi chị ký nháy trên bản nháp văn bản và phiếu duyệt trong phần mềm. Không thay cho chữ ký số khi phát hành văn bản.</p><button class="btn btn-quiet btn-sm" type="button"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Tải chữ ký khác</button></div>
        </div>
      </section>"""

SEC_CSS = """.pw { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px 20px; }
.pw .inp { width: 100%; }
.rules { margin: 12px 0 0; padding-left: 20px; color: var(--muc-2); font-size: 14px; }
.dev { width: 100%; border-collapse: collapse; }
.dev th { text-align: left; font-size: 13.5px; font-weight: 600; color: var(--muc-2); padding: 8px 12px; border-bottom: 1px solid var(--rule); }
.dev td { padding: 12px; border-bottom: 1px solid var(--rule); vertical-align: middle; }
.dev th:first-child, .dev td:first-child { padding-left: 24px; }
.dev th:last-child, .dev td:last-child { padding-right: 24px; text-align: right; }
.dev .d { display: flex; align-items: center; gap: 12px; }
.dev .d .ic { color: var(--muc-2); }
.dev b { display: block; font-weight: 600; }
.dev small { display: block; color: var(--muc-2); font-size: 13.5px; }
.this { display: inline-block; margin-left: 8px; padding: 0 8px; border-radius: 4px; background: var(--xong-soft); color: var(--xong); font-size: 12.5px; font-weight: 600; }"""

SECURITY = """      <section class="panel" aria-labelledby="pw-t">
        <div class="panel-head"><h2 id="pw-t">Đổi mật khẩu</h2><p>Lần đổi gần nhất 01/10/2026</p></div>
        <div class="sec">
          <div class="pw">
            <div class="field"><label for="pw0">Mật khẩu đang dùng</label><input class="inp" id="pw0" type="password" autocomplete="current-password"></div>
            <div class="field"><label for="pw1">Mật khẩu mới</label><input class="inp" id="pw1" type="password" autocomplete="new-password"></div>
            <div class="field"><label for="pw2">Nhập lại mật khẩu mới</label><input class="inp" id="pw2" type="password" autocomplete="new-password"></div>
          </div>
          <ul class="rules"><li>Ít nhất 12 ký tự, nên là một câu dễ nhớ.</li><li>Đổi xong, các máy khác phải đăng nhập lại.</li></ul>
        </div>
        <div class="save"><button class="btn btn-primary" type="button">Đổi mật khẩu</button></div>
      </section>
      <section class="panel" aria-labelledby="dv-t">
        <div class="panel-head"><h2 id="dv-t">Máy đang đăng nhập</h2><p>3 máy</p></div>
        <table class="dev">
          <thead><tr><th>Máy</th><th>Lần dùng gần nhất</th><th><span class="sr-only">Thao tác</span></th></tr></thead>
          <tbody>
            <tr><td><span class="d"><svg class="ic" aria-hidden="true"><use href="#i-board"/></svg><span><b>Chrome trên Windows 11<span class="this">Máy này</span></b><small>Vinh, Nghệ An</small></span></span></td><td>Hôm nay 08:12</td><td></td></tr>
            <tr><td><span class="d"><svg class="ic" aria-hidden="true"><use href="#i-phone"/></svg><span><b>Safari trên iPhone</b><small>Vinh, Nghệ An; đang nhận thông báo</small></span></span></td><td>Thứ Tư 28/10, 19:40</td><td><button class="btn btn-quiet btn-sm" type="button">Đăng xuất</button></td></tr>
            <tr><td><span class="d"><svg class="ic" aria-hidden="true"><use href="#i-board"/></svg><span><b>Edge trên Windows 10</b><small>Nam Đàn, Nghệ An</small></span></span></td><td>Thứ Năm 22/10, 10:05</td><td><button class="btn btn-quiet btn-sm" type="button">Đăng xuất</button></td></tr>
          </tbody>
        </table>
        <div class="save"><p>Thấy máy lạ? Đăng xuất rồi đổi mật khẩu ngay.</p><button class="btn btn-sat" type="button">Đăng xuất khỏi mọi máy khác</button></div>
      </section>"""

NOTIFY_CSS = """.chans { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; padding: 0 24px 20px; }
.chan { display: flex; flex-direction: column; gap: 4px; padding: 16px; border-radius: var(--r-1); background: var(--su); }
.chan .h { display: flex; align-items: center; gap: 8px; font-weight: 600; }
.chan .h .ic { color: var(--lam); }
.chan small { color: var(--muc-2); font-size: 13.5px; }
.chan .ok { color: var(--xong); font-weight: 600; font-size: 13.5px; }
.chan .no { color: var(--viec); font-weight: 600; font-size: 13.5px; }
.chan .btn { margin-top: 8px; align-self: flex-start; height: auto; min-height: 32px; padding: 4px 12px; white-space: normal; text-align: left; }
.prefs { width: 100%; border-collapse: collapse; }
.prefs th { text-align: center; font-size: 13.5px; font-weight: 600; color: var(--muc-2); padding: 8px 12px; border-bottom: 1px solid var(--rule); }
.prefs th:first-child { text-align: left; }
.prefs td { padding: 12px; border-bottom: 1px solid var(--rule); text-align: center; }
.prefs td:first-child { text-align: left; }
.prefs th:first-child, .prefs td:first-child { padding-left: 24px; }
.prefs td small { display: block; color: var(--muc-2); font-size: 13.5px; }
.prefs input[type="checkbox"] { width: 18px; height: 18px; accent-color: var(--lam); }
.prefs .na { color: var(--muc-2); font-size: 13.5px; }
.prefs th .zl { margin-top: 4px; height: 28px; padding: 0 12px; font-size: 13px; }
.how { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; padding: 0 24px 16px; }
.how div { padding: 16px; border-radius: var(--r-1); box-shadow: inset 0 0 0 1px var(--rule); }
.how h3 { margin: 0 0 8px; font-size: 15.5px; font-weight: 600; }
.how ol { margin: 0; padding-left: 20px; font-size: 14.5px; }
.how li + li { margin-top: 4px; }
.how p { margin: 8px 0 0; font-size: 13.5px; color: var(--viec); font-weight: 600; }
.devs { list-style: none; margin: 0; padding: 0 24px 8px; }
.devs li { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-top: 1px solid var(--rule); }
.devs li span { flex: 1; }
.devs small { display: block; color: var(--muc-2); font-size: 13.5px; }
.rows2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; padding: 20px 24px; }
.rows2 p { margin: 8px 0 0; color: var(--muc-2); font-size: 14px; }
.hours2 { display: flex; align-items: center; gap: 8px; margin-top: 8px; }
.hours2 .inp { width: 96px; text-align: center; font-variant-numeric: tabular-nums; }"""

ROWS = [('Được giao việc', 'hoặc được mời phối hợp', [1, 1, 'z', 1]),
        ('Sắp đến hạn', 'trước hạn 1 ngày và khi quá hạn', [1, 0, 'z', 1]),
        ('Văn bản mới', 'văn bản đến chị được xem', [1, 1, 'z', 0]),
        ('Lời mời họp', 'mời, đổi giờ, hủy lịch', [1, 0, 'z', 1]),
        ('Kết quả được duyệt', 'hoặc bị trả lại', [1, 1, 'z', 0])]
CH = ['Trong hệ thống', 'Email', 'Zalo OA', 'Điện thoại']


def notify_rows():
    out = []
    for name, sub, vals in ROWS:
        cells = []
        for i, v in enumerate(vals):
            if i == 0:
                cells.append('<td><input type="checkbox" checked disabled aria-label="%s, %s, luôn bật"></td>' % (name, CH[i]))
            elif v == 'z':
                cells.append('<td><span class="na">Chưa liên kết</span></td>')
            else:
                cells.append('<td><input type="checkbox"%s aria-label="%s, %s"></td>' % (' checked' if v else '', name, CH[i]))
        out.append('<tr><td>%s<small>%s</small></td>%s</tr>' % (name, sub, ''.join(cells)))
    return ''.join(out)


NOTIFY = """      <section class="panel" aria-labelledby="ch-t">
        <div class="panel-head"><h2 id="ch-t">Kênh nhận</h2></div>
        <div class="chans">
          <div class="chan"><span class="h"><svg class="ic" aria-hidden="true"><use href="#i-bell"/></svg>Trong hệ thống</span><small>Chuông trên thanh trên cùng.</small><span class="ok">Luôn bật</span></div>
          <div class="chan"><span class="h"><svg class="ic" aria-hidden="true"><use href="#i-mail"/></svg>Email</span><small>lan.ttm@namdan.example</small><span class="ok">Đã xác minh</span></div>
          <div class="chan"><span class="h"><svg class="ic" aria-hidden="true"><use href="#i-chat"/></svg>Zalo OA</span><small>Quan tâm trang Zalo OA của Hệ thống quản lý công vụ rồi liên kết.</small><span class="no">Chưa liên kết</span><button class="btn btn-primary btn-sm" type="button">Liên kết Zalo</button></div>
          <div class="chan"><span class="h"><svg class="ic" aria-hidden="true"><use href="#i-phone"/></svg>Điện thoại</span><small>Thông báo đẩy khi web đã thêm ra màn hình chính.</small><span class="ok">Đã bật trên 1 máy</span><button class="btn btn-quiet btn-sm" type="button">Bật thông báo trên máy này</button></div>
        </div>
      </section>
      <section class="panel" aria-labelledby="pr-t">
        <div class="panel-head"><h2 id="pr-t">Báo khi nào, qua kênh nào</h2></div>
        <table class="prefs">
          <thead><tr><th>Báo khi</th>""" + ''.join('<th>%s</th>' % (c + '<br><button class="btn btn-primary btn-sm zl" type="button">Liên kết Zalo</button>' if c == 'Zalo OA' else c) for c in CH) + """</tr></thead>
          <tbody>""" + notify_rows() + """<tr><td>Bảo mật tài khoản<small>đăng nhập lạ, đổi mật khẩu; luôn bật</small></td><td><input type="checkbox" checked disabled aria-label="Bảo mật, trong hệ thống"></td><td><input type="checkbox" checked disabled aria-label="Bảo mật, email"></td><td><span class="na">Chưa liên kết</span></td><td><input type="checkbox" checked disabled aria-label="Bảo mật, điện thoại"></td></tr></tbody>
        </table>
        <div class="rows2">
          <div><label class="tog"><input type="checkbox" checked>Giờ yên lặng</label><div class="hours2"><input class="inp" value="21:00" aria-label="Từ giờ"><span>đến</span><input class="inp" value="06:30" aria-label="Đến giờ"></div><p>Không báo qua Zalo và điện thoại trong giờ này, trừ việc quá hạn và bảo mật.</p></div>
          <div><label class="tog"><input type="checkbox" checked>Email tóm tắt lúc 7:30</label><p>Mỗi sáng gửi Bản tin hôm nay qua email: việc cần quyết, lịch, văn bản mới.</p></div>
        </div>
        <div class="save"><button class="btn btn-quiet" type="button">Bỏ thay đổi</button><button class="btn btn-primary" type="button">Lưu</button></div>
      </section>
      <section class="panel" aria-labelledby="ph-t">
        <div class="panel-head"><h2 id="ph-t">Nhận thông báo trên điện thoại</h2></div>
        <div class="how">
          <div><h3>iPhone</h3><ol><li>Mở phần mềm bằng Safari.</li><li>Bấm Chia sẻ, chọn Thêm vào MH chính.</li><li>Mở từ biểu tượng ngoài màn hình chính, bấm Bật thông báo trên máy này.</li></ol><p>Cần iOS 16.4 trở lên.</p></div>
          <div><h3>Android</h3><ol><li>Mở phần mềm bằng Chrome.</li><li>Bấm menu ba chấm, chọn Thêm vào màn hình chính.</li><li>Mở từ biểu tượng mới, bấm Bật thông báo trên máy này.</li></ol></div>
        </div>
        <ul class="devs"><li><svg class="ic" aria-hidden="true"><use href="#i-phone"/></svg><span>iPhone của chị<small>Bật từ 27/10/2026</small></span><button class="btn btn-quiet btn-sm" type="button">Gỡ máy này</button></li></ul>
      </section>"""

DISPLAY_CSS = """.fonts { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; border: 0; margin: 0; padding: 0; }
.fonts legend { font-weight: 600; margin-bottom: 8px; padding: 0; }
.opt { position: relative; display: block; padding: 16px; border-radius: var(--r-2); background: var(--men); box-shadow: inset 0 0 0 1px var(--rule); cursor: pointer; }
.opt:hover { box-shadow: inset 0 0 0 1px var(--lam-2); }
.opt input { position: absolute; top: 16px; right: 16px; width: 18px; height: 18px; accent-color: var(--lam); }
.opt:has(input:checked) { box-shadow: inset 0 0 0 2px var(--lam); background: var(--lam-mist); }
.opt:has(input:focus-visible) { outline: 2px solid var(--focus); outline-offset: 2px; }
.opt b { display: block; font-family: var(--sans); font-size: 15px; }
.opt small { display: block; color: var(--muc-2); font-family: var(--sans); font-size: 13.5px; margin-bottom: 12px; }
.opt .pv { display: block; font-size: 17px; line-height: 1.55; color: var(--muc); }
.opt .pv strong { display: block; font-size: 19px; margin-bottom: 4px; }
.f-sans .pv { font-family: var(--sans); }
.f-charis .pv { font-family: var(--charis); }
.f-merri .pv { font-family: var(--serif); font-size: 16px; }
.sizes { display: flex; align-items: center; gap: 12px; }
.sizes .lb { font-weight: 600; }
.sizes .seg a { padding: 8px 16px; }
.sizes .s1 { font-size: 15px; } .sizes .s2 { font-size: 17px; } .sizes .s3 { font-size: 19px; }"""

DISPLAY = """      <section class="panel" aria-labelledby="ft-t">
        <div class="panel-head"><h2 id="ft-t">Kiểu chữ</h2></div>
        <div class="sec">
          <p>Chọn kiểu chữ cho nội dung việc, văn bản và lịch. Nút bấm và menu giữ nguyên.</p>
          <fieldset class="fonts">
            <legend class="sr-only">Kiểu chữ</legend>
            <label class="opt f-sans"><input type="radio" name="font" value="source-sans"><b>Mặc định</b><small>Chữ không chân, gọn</small><span class="pv"><strong>Báo cáo an sinh xã hội</strong>Tổng hợp số liệu trên địa bàn xã theo mẫu của Sở.</span></label>
            <label class="opt f-charis"><input type="radio" name="font" value="charis-sil" checked><b>Charis SIL</b><small>Chữ có chân, giống văn bản in</small><span class="pv"><strong>Báo cáo an sinh xã hội</strong>Tổng hợp số liệu trên địa bàn xã theo mẫu của Sở.</span></label>
            <label class="opt f-merri"><input type="radio" name="font" value="merriweather"><b>Merriweather</b><small>Chữ có chân, nét dày, rõ trên màn hình</small><span class="pv"><strong>Báo cáo an sinh xã hội</strong>Tổng hợp số liệu trên địa bàn xã theo mẫu của Sở.</span></label>
          </fieldset>
        </div>
      </section>
      <section class="panel" aria-labelledby="sz-t">
        <div class="panel-head"><h2 id="sz-t">Cỡ chữ</h2></div>
        <div class="sec">
          <p>Cỡ chữ lớn hơn giúp đọc lâu đỡ mỏi mắt. Áp dụng cho mọi trang trên máy và điện thoại của chị.</p>
          <div class="sizes"><span class="seg" role="group" aria-label="Cỡ chữ"><a href="#" class="s1">Vừa</a><a href="#" class="s2" aria-current="true">Lớn</a><a href="#" class="s3">Rất lớn</a></span></div>
        </div>
        <div class="save"><button class="btn btn-quiet" type="button">Về mặc định</button><button class="btn btn-primary" type="button">Lưu</button></div>
      </section>"""

PAGES = [('bf-settings', 'Hồ sơ', 'Hồ sơ cá nhân: ảnh, số điện thoại, chữ ký dùng trong phần mềm.', 'ho-so', PROFILE_CSS, PROFILE),
         ('bf-set-security', 'Đăng nhập và bảo mật', 'Đổi mật khẩu, xem các máy đang đăng nhập và đăng xuất từ xa.', 'bao-mat', SEC_CSS, SECURITY),
         ('bf-set-notify', 'Thông báo', 'Chọn kênh nhận thông báo: trong hệ thống, email, Zalo OA, điện thoại; giờ yên lặng và email tóm tắt.', 'thong-bao', NOTIFY_CSS, NOTIFY),
         ('bf-set-display', 'Hiển thị', 'Chọn kiểu chữ và cỡ chữ cho nội dung.', 'hien-thi', DISPLAY_CSS, DISPLAY)]

if __name__ == '__main__':
    for name, title, desc, key, css, body in PAGES:
        io.open(os.path.join(HERE, 'src', name + '.html'), 'w', encoding='utf-8', newline='\n').write(page(title, desc, key, css, body))
        print('wrote', name)
