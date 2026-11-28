# Sinh hai trạng thái trang đăng nhập: lần đầu vào, và quay lại trên máy đã từng đăng nhập.
import io, os
HERE = os.path.dirname(os.path.abspath(__file__))

TPL = r'''<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Đăng nhập Hệ thống quản lý công vụ</title>
<meta name="description" content="Trang đăng nhập chung cho cán bộ xã, phường, nền ngà với trống đồng vàng nhạt và quốc huy.">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&amp;family=Source+Sans+3:wght@400;500;600;700&amp;display=swap">
<style>
{{CSS}}
/* Màu riêng của trang đăng nhập */
:root {
  --ngà: #FAFAF7;
  --đồng-trầm: #825331;
  --nâu-xám: #756D63;
  --lam-lg: #203B85;
  --lam-lg-2: #182E6B;
  --viền: #DFE5EF;
  --viền-2: #B9C4D8;
  --lỗi: #A6311E;
  --nền-tắt: #F2F4F8;
  --lỗi-nhạt: #F7E3DE;
}
body { background: var(--men); }
.wrap { min-height: 100vh; min-height: 100dvh; display: grid; grid-template-columns: minmax(0, 58fr) minmax(0, 42fr); }

/* Nửa trái: trống đồng vàng nhạt tràn nền, chữ ở giữa */
.art { position: relative; overflow: hidden; isolation: isolate; background: var(--ngà); display: grid; place-items: center; padding: 48px 32px; box-shadow: inset -1px 0 0 var(--viền); }
.drum-img { position: absolute; z-index: -1; left: 50%; top: 50%; width: max(160%, 150vh); max-width: none; height: auto; aspect-ratio: 1; margin: 0; translate: -50% -50%; opacity: .2; filter: blur(1.5px); animation: xoay 240s linear infinite; pointer-events: none; }
@keyframes xoay { from { rotate: 0deg; } to { rotate: 360deg; } }
.intro { text-align: center; max-width: 560px; }
.intro h1 { margin: 0; font-family: var(--serif); font-weight: 700; font-size: 40px; line-height: 1.2; color: var(--đồng-trầm); text-wrap: balance; }
.intro p { margin: 12px 0 0; color: var(--nâu-xám); font-size: 18px; }

/* Nửa phải: biểu mẫu */
.form-side { background: var(--men); display: flex; flex-direction: column; }
.form { margin: auto; width: 100%; max-width: 432px; padding: 40px 24px 32px; }
.lg-head { text-align: center; margin-bottom: 32px; }
.emblem { display: block; width: 88px; height: auto; aspect-ratio: 160 / 162; margin: 0 auto 16px; }
.sys { display: none; }
.form h2 { margin: 0; text-wrap: balance; font-family: var(--serif); font-weight: 700; font-size: 32px; line-height: 1.2; color: var(--lam-lg); }
.form .lede { margin: 8px 0 0; color: var(--muc-2); font-size: 16px; }
.form .lede.back { color: var(--lam-lg); font-weight: 600; }
.fields { display: flex; flex-direction: column; gap: 20px; }
.field { gap: 8px; }
.field label { font-size: 15px; }
.field .inp { height: 48px; padding: 0 16px; font-size: 16px; border: 1px solid var(--viền); border-radius: 8px; background: var(--men); transition: border-color .15s, box-shadow .15s; }
.field .inp::placeholder { color: var(--nâu-xám); opacity: .8; }
.field .inp:hover { border-color: var(--viền-2); }
.field .inp:focus { outline: none; border-color: var(--lam-lg); box-shadow: 0 0 0 3px var(--lam-soft); }
.field .inp:disabled { background: var(--nền-tắt); color: var(--muc-2); cursor: not-allowed; }
.field .inp[aria-invalid="true"] { border-color: var(--lỗi); }
.field .inp[aria-invalid="true"]:focus { box-shadow: 0 0 0 3px var(--lỗi-nhạt); }
.field .err { display: flex; gap: 8px; align-items: flex-start; margin: 0; color: var(--lỗi); font-size: 14px; }
.field .err svg.ic { width: 16px; height: 16px; margin-top: 2px; flex: none; }
.pw { position: relative; }
.pw .inp { padding-right: 64px; }
.pw .tl { position: absolute; right: 16px; top: 14px; font-size: 14px; color: var(--lam-lg); }
.who-saved { display: flex; align-items: center; gap: 12px; padding: 12px; border-radius: 8px; background: var(--lam-mist); }
.who-saved .av { width: 40px; height: 40px; border-radius: 50%; display: grid; place-items: center; background: var(--lam-lg); color: var(--on-lam); font-weight: 700; }
.who-saved b { display: block; font-weight: 600; }
.who-saved span { color: var(--muc-2); font-size: 14px; }
.who-saved .tl { margin-left: auto; font-size: 14px; color: var(--lam-lg); }
.row { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 16px; font-size: 15px; }
.row label { display: flex; gap: 8px; align-items: center; min-height: 44px; cursor: pointer; }
.row input { width: 18px; height: 18px; accent-color: var(--lam-lg); margin: 0; }
.row .tl { color: var(--lam-lg); min-height: 44px; display: inline-flex; align-items: center; }
.go { width: 100%; height: 52px; margin-top: 16px; font-size: 16px; border-radius: 8px; background: var(--lam-lg); border-color: var(--lam-lg); }
.go:hover { background: var(--lam-lg-2); }
.go:disabled { background: var(--lam-lg); }
.otp { margin: 12px 0 0; color: var(--muc-2); font-size: 14px; text-align: center; }
.help { margin: 32px 0 0; padding: 24px 0 0; border-top: 1px solid var(--viền); }
.help h3 { margin: 0 0 12px; font-size: 15px; font-weight: 600; color: var(--muc); }
.help ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 8px; font-size: 15px; }
.help li { display: grid; grid-template-columns: 20px 80px minmax(0, 1fr); gap: 8px; align-items: center; }
.help li svg.ic { color: var(--lam-lg); width: 18px; height: 18px; }
.help li span { color: var(--muc-2); }
.help a { color: var(--lam-lg); font-weight: 600; text-underline-offset: 3px; overflow-wrap: anywhere; }

/* Máy tính bảng: thu hẹp nửa trái, form vẫn đủ rộng */
@media (max-width: 1100px) {
  .wrap { grid-template-columns: minmax(0, 1fr) minmax(400px, 1fr); }
  .intro h1 { font-size: 32px; }
  .intro p { font-size: 16px; }
}
/* Điện thoại: trống đồng làm nền cả trang, vẫn xoay; tên hệ thống ở trên, form ngay dưới */
@media (max-width: 767px) {
  html, body { overflow-x: hidden; }
  body { background: var(--ngà); }
  .wrap { grid-template-columns: minmax(0, 1fr); grid-template-rows: auto 1fr; }
  .art { overflow: visible; isolation: auto; background: transparent; box-shadow: none; padding: 0; }
  .intro { display: none; }
  .sys { display: block; margin: 0 0 20px; }
  .sys b { display: block; font-family: var(--serif); font-weight: 700; font-size: 20px; line-height: 1.3; color: var(--đồng-trầm); text-wrap: balance; }
  .sys span { display: block; margin-top: 2px; color: var(--nâu-xám); font-size: 14px; }
  .form-side { background: transparent; }
  .drum-img { position: fixed; width: max(240vw, 120vh); opacity: .16; filter: blur(1px); }
  .form { margin: 0 auto; padding: 32px 20px 32px; }
  .lg-head { margin-bottom: 24px; }
  .emblem { width: 64px; margin-bottom: 12px; }
  .form h2 { font-size: 26px; }
  .help li { grid-template-columns: 20px 64px minmax(0, 1fr); }
}
@media (prefers-reduced-motion: reduce) { .drum-img { animation: none; } }
</style>
</head>
<body>
{{SPRITE}}
<div class="wrap">
  <section class="art" aria-label="Giới thiệu">
    <img class="drum-img" src="{{TD}}" alt="" width="1200" height="1200">
    <div class="intro">
      <h1>Hệ thống<br>quản lý công vụ</h1>
      <p>Dành cho chính quyền xã, phường</p>
    </div>
  </section>
  <section class="form-side" aria-labelledby="lg-title">
    {{SEN}}
    <form class="form" action="#" method="post">
      <div class="lg-head">
        <img class="emblem" src="{{QH}}" alt="Quốc huy nước Cộng hòa xã hội chủ nghĩa Việt Nam" width="88" height="89">
        <p class="sys"><b>Hệ thống quản lý công vụ</b><span>Dành cho chính quyền xã, phường</span></p>
        <h2 id="lg-title">Đăng nhập</h2>
        LEDE
      </div>
      <div class="fields">
        WHO
        <div class="field"><label for="pw">Mật khẩu</label><div class="pw"><input class="inp" id="pw" name="password" type="password" autocomplete="current-password"><button class="tl" type="button" aria-pressed="false">Hiện</button></div></div>
      </div>
      <div class="row"><label><input type="checkbox" name="remember" REMEMBER>Ghi nhớ trên máy này</label><a class="tl" href="#">Quên mật khẩu</a></div>
      <button class="btn btn-primary go" type="submit">Đăng nhập</button>
      <p class="otp">Sau đó, hệ thống gửi mã 6 số về email để xác nhận.</p>
      <div class="help">
        <h3>Cần hỗ trợ đăng nhập</h3>
        <ul>
          <li><svg class="ic" aria-hidden="true"><use href="#i-user"/></svg><span>Kỹ sư</span><b>Nguyễn Nam Khánh</b></li>
          <li><svg class="ic" aria-hidden="true"><use href="#i-chat"/></svg><span>Zalo</span><a href="https://zalo.me/0369769365">0369 769 365</a></li>
          <li><svg class="ic" aria-hidden="true"><use href="#i-send"/></svg><span>Email</span><a href="mailto:nguyennamkhanh2795@gmail.com">nguyennamkhanh2795@gmail.com</a></li>
        </ul>
      </div>
    </form>
  </section>
</div>
</body>
</html>
'''

FIRST = {
    'LEDE': '<p class="lede">Dùng email công vụ đã được cấp.</p>',
    'WHO': '<div class="field"><label for="email">Email công vụ</label><input class="inp" id="email" name="email" type="email" autocomplete="username" placeholder="ten@xa.example"></div>',
    'REMEMBER': '',
}
BACK = {
    'LEDE': '<p class="lede back">Chào mừng quay trở lại.</p>',
    'WHO': ('<div class="who-saved"><span class="av" aria-hidden="true">ML</span><div><b>Trần Thị Mai Lan</b><span>lan.ttm@namdan.example</span></div>'
            '<a class="tl" href="#">Tài khoản khác</a></div><input type="hidden" name="email" value="lan.ttm@namdan.example">'),
    'REMEMBER': 'checked',
}
ERR = {'LEDE': '<p class="lede">Dùng email công vụ đã được cấp.</p>', 'WHO': '<div class="field"><label for="email">Email công vụ</label><input class="inp" id="email" name="email" type="email" autocomplete="username" value="lan.ttm@namdan" aria-invalid="true" aria-describedby="email-err"><p class="err" id="email-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg>Email chưa đúng dạng, cần đủ tên miền, ví dụ lan.ttm@namdan.gov.vn.</p></div>', 'REMEMBER': ''}
for name, vals in [('bf-login', FIRST), ('bf-login-back', BACK), ('bf-login-err', ERR)]:
    s = TPL
    for k, v in vals.items():
        s = s.replace(k, v)
    io.open(os.path.join(HERE, 'src', name + '.html'), 'w', encoding='utf-8', newline='\n').write(s)
print('ok')
