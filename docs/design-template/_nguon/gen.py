# Dựng các bản vẽ hướng giao diện: chèn sprite biểu tượng và họa tiết trống đồng tự vẽ,
# xuất bản xem riêng (out/*.html) và artboard canvas (V_*.dc.html).
import io, math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from drumbig import drum_big
REPO = os.path.abspath(os.path.join(HERE, '..', '..'))  # thư mục gốc dự án Doan
ICONS = os.path.join(REPO, 'src', 'main', 'webapp', 'WEB-INF', 'views', 'parts', 'icons.jspf')


def file_url(path):
    return 'file:///' + os.path.abspath(path).replace(os.sep, '/')
CANVAS = os.path.join(HERE, 'canvas', 'project')


def sprite():
    text = io.open(ICONS, encoding='utf-8').read()
    text = re.sub(r'<symbol id="i-spark".*?</symbol>\n?', '', text, flags=re.S)
    extra = ('<symbol id="i-chev-up" viewBox="0 0 24 24"><path d="m6 15 6-6 6 6"/></symbol>'
             '<symbol id="i-chev-down" viewBox="0 0 24 24"><path d="m6 9 6 6 6-6"/></symbol>'
             '<symbol id="i-sliders" viewBox="0 0 24 24"><path d="M4 7h10M18 7h2M4 17h4M12 17h8"/><circle cx="16" cy="7" r="2"/><circle cx="10" cy="17" r="2"/></symbol>'
             '<symbol id="i-info" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="M12 11v5M12 8h.01"/></symbol>'
             '<symbol id="i-x-circle" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="m9.2 9.2 5.6 5.6M14.8 9.2l-5.6 5.6"/></symbol>'
             '<symbol id="i-ok-circle" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="m8.5 12.2 2.4 2.4 4.6-4.8"/></symbol>'
             '<symbol id="i-filter" viewBox="0 0 24 24"><path d="M4 6h16M7 12h10M10 18h4"/></symbol>'
             '<symbol id="i-sort" viewBox="0 0 24 24"><path d="m8 10 4-4 4 4M8 14l4 4 4-4"/></symbol>'
             '<symbol id="i-panel" viewBox="0 0 24 24"><rect x="3.5" y="4.5" width="17" height="15" rx="2.5"/><path d="M9 4.5v15"/></symbol>'
             '<symbol id="i-lock" viewBox="0 0 24 24"><rect x="5" y="10.5" width="14" height="9.5" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/></symbol>'
             '<symbol id="i-external" viewBox="0 0 24 24"><path d="M14 4.5h5.5V10M19.5 4.5 11 13M17 13.5V18a1.5 1.5 0 0 1-1.5 1.5h-9A1.5 1.5 0 0 1 5 18V9a1.5 1.5 0 0 1 1.5-1.5H11"/></symbol>'
             '<symbol id="i-upload" viewBox="0 0 24 24"><path d="M12 15.5V4.5M7.5 9 12 4.5 16.5 9M5 15.5v2A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5v-2"/></symbol>'
             '<symbol id="i-phone" viewBox="0 0 24 24"><rect x="7" y="3" width="10" height="18" rx="2.5"/><path d="M11 17.5h2"/></symbol>'
             '<symbol id="i-mail" viewBox="0 0 24 24"><rect x="3.5" y="5.5" width="17" height="13" rx="2"/><path d="m4 7 8 6 8-6"/></symbol>'
             '<symbol id="i-shield" viewBox="0 0 24 24"><path d="M12 3.5 5 6v5.5c0 4.4 3 7.6 7 9 4-1.4 7-4.6 7-9V6z"/></symbol>'
             '<symbol id="i-sync" viewBox="0 0 24 24"><path d="M19 8.5A7.5 7.5 0 0 0 5.6 7M5 15.5A7.5 7.5 0 0 0 18.4 17M19 4v4.5h-4.5M5 20v-4.5h4.5"/></symbol>')
    return text.strip().replace('</svg>', extra + '</svg>')


def f(v):
    return ('%.2f' % v).rstrip('0').rstrip('.')


def pt(r, a):
    return f(r * math.cos(a)), f(r * math.sin(a))


def drum(birds=10):
    """Mặt trống đồng vẽ lại theo bố cục chung của loại trống Đông Sơn: ngôi sao 14 cánh,
    các vành hoa văn hình học và vành chim bay. Nét vẽ dùng currentColor để token quyết định màu."""
    out = ['<svg class="drum" viewBox="-100 -100 200 200" aria-hidden="true" focusable="false">']
    # ngôi sao 14 cánh
    pts = []
    for i in range(28):
        a = -math.pi / 2 + i * math.pi / 14
        r = 15 if i % 2 == 0 else 5.2
        pts.append('%s,%s' % pt(r, a))
    out.append('<polygon class="d-fill" points="%s"/>' % ' '.join(pts))
    # tia lông công giữa các cánh
    for i in range(14):
        a = -math.pi / 2 + (i + .5) * math.pi * 2 / 14
        x1, y1 = pt(8, a); x2, y2 = pt(13.5, a)
        out.append('<path d="M%s %sL%s %s"/>' % (x1, y1, x2, y2))
    rings = [17, 22, 30, 34, 46, 50, 54, 76, 80, 86, 92, 96]
    for r in rings:
        out.append('<circle r="%s"/>' % r)
    # vành vòng tròn có chấm giữa
    n = 24
    for i in range(n):
        a = i * 2 * math.pi / n
        x, y = pt(26, a)
        out.append('<circle cx="%s" cy="%s" r="3"/><circle class="d-fill" cx="%s" cy="%s" r=".9"/>' % (x, y, x, y))
    # vành răng lược
    for i in range(72):
        a = i * 2 * math.pi / 72
        x1, y1 = pt(34, a); x2, y2 = pt(46, a + .035)
        out.append('<path d="M%s %sL%s %s"/>' % (x1, y1, x2, y2))
    # vành vòng tròn tiếp tuyến
    n = 32
    for i in range(n):
        a = i * 2 * math.pi / n
        x, y = pt(52, a)
        out.append('<circle cx="%s" cy="%s" r="1.6"/>' % (x, y))
    # vành chim bay (bay ngược chiều kim đồng hồ)
    for i in range(birds):
        a = i * 2 * math.pi / birds
        deg = math.degrees(a)
        x, y = pt(65, a)
        out.append(
            '<g transform="translate(%s %s) rotate(%s) scale(.62)">'
            '<path d="M-16 0C-8 -2 4 -2 10 -1L27 -3"/>'
            '<circle cx="10" cy="-1.6" r="2.4"/>'
            '<path d="M9 -3.6L3 -11M7 -3.8L0 -9"/>'
            '<path class="d-fill" d="M-4 -1L-12 -15L1 -2Z"/>'
            '<path class="d-fill" d="M-4 1L-12 13L1 1.6Z"/>'
            '<path d="M-16 0L-25 -6M-16 0L-25 4"/>'
            '</g>' % (x, y, f(deg - 90)))
    # vành chấm ngoài cùng
    for i in range(90):
        a = i * 2 * math.pi / 90
        x, y = pt(89, a)
        out.append('<circle class="d-fill" cx="%s" cy="%s" r=".8"/>' % (x, y))
    out.append('</svg>')
    return '\n'.join(out)


_sen = [0]


def sen(_m=None):
    """Dải cánh sen kiểu viền gốm lam, vẽ lại bằng nét SVG."""
    _sen[0] += 1
    pid = 'sen%d' % _sen[0]
    return ('<svg class="sen" aria-hidden="true" focusable="false" width="100%" height="26">'
            '<defs><pattern id="PID" width="28" height="26" patternUnits="userSpaceOnUse">'
            '<path d="M2 23C6 12 9 6 14 4C19 6 22 12 26 23Z" fill="none" stroke="currentColor" stroke-width="1"/>'
            '<path d="M14 8V21M9 21C10 16 12 12 14 10C16 12 18 16 19 21" fill="none" stroke="currentColor" stroke-width="1"/>'
            '<circle cx="0" cy="8" r="1.4" fill="currentColor"/><circle cx="28" cy="8" r="1.4" fill="currentColor"/>'
            '</pattern></defs>'
            '<rect y="1" width="100%" height="1" fill="currentColor"/><rect y="24" width="100%" height="1" fill="currentColor"/>'
            '<rect y="2" width="100%" height="22" fill="url(#PID)"/></svg>') .replace('PID', pid)


# Menu trái: mục đơn và nhóm thả xuống. Số đếm theo dữ liệu mẫu của Trần Thị Mai Lan
# (Phó Chủ tịch, phụ trách Văn hóa – Xã hội).
NAV = [
    ('item', 'bang', 'i-home', 'Tổng quan', ''),
    ('group', 'ly', 'i-chat', 'Trợ lý', [('ai-brief', 'Bản tin hôm nay', ''), ('ai-ask', 'Hỏi trợ lý', ''), ('ai-digest', 'Tổng hợp tuần', '')]),
    ('group', 'viec', 'i-tasks', 'Công việc', [('viec-giao', 'Việc tôi giao', '8'), ('duyet', 'Chờ tôi duyệt', '3!'),
                                               ('viec-toi', 'Việc của tôi', ''), ('viec-phong', 'Việc của phòng ban', '')]),
    ('group', 'vb', 'i-inbox', 'Kho văn bản', [('vb-den', 'Văn bản đến', '10'), ('vb-moi', 'Mới kéo về', '4'), ('vb-di', 'Văn bản đi', '2'), ('vb-mau', 'Mẫu văn bản', ''), ('vb-so', 'Sổ và hồ sơ', '')]),
    ('item', 'lich', 'i-cal', 'Lịch công tác', ''),
    ('group', 'dh', 'i-chart', 'Điều hành', [('bao-cao', 'Báo cáo điều hành', ''), ('phan-quyen', 'Phân quyền', ''), ('can-bo', 'Danh bạ và lịch cán bộ', '')]),
]
FOOT = [('thong-bao', 'i-bell', 'Thông báo', '5'), ('cai-dat', 'i-gear', 'Cài đặt', '')]

# Người xem của từng khung: tên, chức vụ, chữ viết tắt; số trên menu ghi đè theo seed.json.
WHO = {'lan': ('Trần Thị Mai Lan', 'Phó Chủ tịch', 'ML'),
       'huy': ('Lê Quang Huy', 'Trưởng phòng', 'QH'),
       'anh': ('Đặng Thị Ngọc Anh', 'Chuyên viên', 'NA'),
       'ha': ('Phạm Thị Thu Hà', 'Phó Trưởng phòng', 'TH'),
       'tam': ('Ngô Thị Thanh Tâm', 'Chuyên viên, văn thư', 'TT')}
# Huy giao t3, t7, t9, t10 đang mở (t10 do Mai Lan duyệt theo phân công, như các khung cũ), 2 thông báo chưa đọc.
# Ngọc Anh làm t2 (quá hạn), t8, t11, chưa có thông báo mới.
HIDE = {'anh': {'phan-quyen'}, 'tam': {'phan-quyen'}}  # chuyên viên không có quyền mời hay cấp tiếp quyền
BADGES = {'lan': {},
          'huy': {'viec-giao': '4', 'duyet': '', 'vb-di': '', 'vb-moi': '', 'thong-bao': '2'},
          'anh': {'viec-giao': '', 'duyet': '', 'vb-di': '', 'viec-toi': '3!', 'vb-moi': '', 'thong-bao': ''},
          # Thu Hà làm t3 (quá hạn), t4, t6, t12; Thanh Tâm làm t5, t9, 1 thông báo chưa đọc.
          'ha': {'viec-giao': '', 'duyet': '', 'vb-di': '', 'viec-toi': '4!', 'vb-moi': '', 'thong-bao': ''},
          'tam': {'viec-giao': '', 'duyet': '', 'vb-di': '', 'viec-toi': '2', 'vb-moi': '', 'thong-bao': '1'}}


def badge(count):
    hot = count.endswith('!')
    c = count.rstrip('!')
    return '<span class="c%s" aria-label="%s mục">%s</span>' % (' hot' if hot else '', c, c) if c else ''


def menu(m, cur='bang', opened=None, fly=None, who='lan'):
    """mini: chỉ còn cột biểu tượng; fly: nhóm đang mở bảng nổi khi menu thu gọn."""
    mini = m.group(1) == 'mini'
    bd = BADGES[who]
    hide = HIDE.get(who, set())
    nav = [g if g[0] == 'item' else g[:4] + ([(k, l, bd.get(k, c)) for k, l, c in g[4] if k not in hide],) for g in NAV]
    foot = [(k, i, l, bd.get(k, c)) for k, i, l, c in FOOT]
    owner = {k: g[1] for g in NAV if g[0] == 'group' for k, _, _ in g[4]}
    opened = set(opened or ()) | ({owner[cur]} if cur in owner else set())
    out = ['<nav class="menu" aria-label="Phân hệ">',
           '<a class="unit" href="#" aria-label="UBND xã Nam Đàn, về trang Tổng quan"><img src="{{QH}}" alt="" width="36" height="36">'
           '<span><b>UBND xã Nam Đàn</b><small>Nghệ An, dữ liệu mẫu</small></span></a><ul class="nav">']
    for g in nav:
        if g[0] == 'item':
            _, key, icon, label, count = g
            out.append('<li><a class="top-a" href="#"%s><svg class="ic" aria-hidden="true"><use href="#%s"/></svg><span class="lbl">%s</span>%s</a></li>'
                       % (' aria-current="page"' if key == cur else '', icon, label, badge(count)))
            continue
        _, gid, icon, label, subs = g
        isopen = gid in opened and not mini
        here = cur in [k for k, _, _ in subs]
        total = sum(int(c.rstrip('!')) for _, _, c in subs if c)
        hot = any(c.endswith('!') for _, _, c in subs)
        sumb = '' if isopen or not total else badge(str(total) + ('!' if hot else ''))
        flying = mini and fly == gid
        out.append('<li class="grp%s%s%s"><button class="gbtn" type="button" aria-expanded="%s" aria-controls="m-%s">'
                   '<svg class="ic" aria-hidden="true"><use href="#%s"/></svg><span class="lbl">%s</span>%s'
                   '<svg class="ic chev" aria-hidden="true"><use href="#i-chev-down"/></svg></button>'
                   % (' open' if isopen else '', ' here' if here else '', ' flying' if flying else '',
                      'true' if (isopen or flying) else 'false', gid, icon, label, sumb))
        if isopen:
            out.append('<ul class="sub" id="m-%s">' % gid)
            for key, sl, count in subs:
                out.append('<li><a href="#"%s><span class="lbl">%s</span>%s</a></li>'
                           % (' aria-current="page"' if key == cur else '', sl, badge(count)))
            out.append('</ul>')
        if flying:
            out.append('<div class="fly" id="m-%s" role="group" aria-label="%s"><b>%s</b><ul>' % (gid, label, label))
            for key, sl, count in subs:
                out.append('<li><a href="#"%s>%s%s</a></li>' % (' aria-current="page"' if key == cur else '', sl, badge(count)))
            out.append('</ul></div>')
        out.append('</li>')
    out.append('</ul><ul class="nav mfoot">')
    for key, icon, label, count in foot:
        out.append('<li><a class="top-a" href="#"%s><svg class="ic" aria-hidden="true"><use href="#%s"/></svg><span class="lbl">%s</span>%s</a></li>'
                   % (' aria-current="page"' if key == cur else '', icon, label, badge(count)))
    out.append('</ul><button class="fold" type="button" aria-expanded="%s"><svg class="ic" aria-hidden="true"><use href="#%s"/></svg><span class="lbl">%s</span></button>'
               % ('false' if mini else 'true', 'i-right' if mini else 'i-left', 'Mở rộng menu' if mini else 'Thu gọn menu'))
    out.append('</nav>')
    return ''.join(out)


def menu_opts(m):
    opts = dict(o.split('=') for o in m.group(2).split(':') if o)
    return menu(m, opts.get('cur', 'bang'), opts.get('open', '').split(',') if opts.get('open') else None, opts.get('fly'))


TOPKEY = {'tong-quan': 'bang', 'cong-viec': 'viec-giao', 'cho-duyet': 'duyet', 'van-ban': 'vb-den', 'lich': 'lich',
          'bao-cao': 'bao-cao', 'can-bo': 'can-bo', 'none': 'cai-dat', 'thong-bao': 'thong-bao', 'van-ban-den': 'vb-den',
          'ai-brief': 'ai-brief', 'ai-ask': 'ai-ask', 'ai-digest': 'ai-digest', 'vb-di': 'vb-di', 'giao-viec': 'viec-giao',
          'phan-quyen': 'phan-quyen', 'vb-moi': 'vb-moi', 'cai-dat': 'cai-dat', 'vb-mau': 'vb-mau'}


def topbar(m):
    cur = TOPKEY[m.group(1)]
    who = m.group(2) or 'lan'
    name, title, ini = WHO[who]
    fake = re.match(r'(full)', 'full')
    return ('<div class="shell">' + menu(fake, cur, who=who) + '<div class="main">'
            '<header class="topline"><label class="find"><span class="sr-only">Tìm trong phần mềm</span>'
            '<input class="inp" type="search" name="q" placeholder="Tìm văn bản, công việc, lịch, cán bộ"></label>'
            '<div class="tools"><button class="ask" type="button" aria-haspopup="dialog"><svg class="ic" aria-hidden="true"><use href="#i-chat"/></svg>Hỏi trợ lý</button>'
            '<button class="icon-btn" type="button" aria-label="Thông báo, %s chưa đọc">' % (BADGES[who].get('thong-bao', '5') or '0') + '<svg class="ic" aria-hidden="true"><use href="#i-bell"/></svg></button>'
            '<span class="me"><b>%s</b>%s</span><a class="avatar" href="#" aria-label="Hồ sơ và cài đặt">%s</a></div></header>{{SEN}}' % (name, title, ini))


SETNAV = [('ho-so', 'Hồ sơ'), ('bao-mat', 'Đăng nhập và bảo mật'), ('thong-bao', 'Thông báo'), ('hien-thi', 'Hiển thị')]


def setnav(m):
    return ('<nav class="setnav" aria-label="Mục cài đặt">' + ''.join(
        '<a href="#"%s>%s</a>' % (' aria-current="page"' if k == m.group(1) else '', l) for k, l in SETNAV) + '</nav>')


def wg(m):
    return io.open(os.path.join(HERE, 'src', 'wg', m.group(1) + '.html'), encoding='utf-8').read()


def render(src):
    src = src.replace('{{SPRITE}}', sprite()).replace('{{DRUM}}', drum()).replace('{{DRUM_SMALL}}', drum(8)).replace('{{DRUM_BIG}}', drum_big())
    src = src.replace('{{CSS}}', io.open(os.path.join(HERE, 'src', 'bf.css'), encoding='utf-8').read())
    src = src.replace('{{BOARDCSS}}', io.open(os.path.join(HERE, 'src', 'board.css'), encoding='utf-8').read()) if '{{BOARDCSS}}' in src else src
    src = src.replace('{{ADMINCSS}}', io.open(os.path.join(HERE, 'src', 'admin.css'), encoding='utf-8').read())
    src = re.sub(r'[{][{]INC:([a-z0-9.-]+)[}][}]', lambda m: io.open(os.path.join(HERE, 'src', m.group(1)), encoding='utf-8').read(), src)
    src = re.sub(r'[{][{]WG:([a-z0-9-]+)[}][}]', wg, src)
    src = re.sub(r'[{][{]MENU:([a-z]+)((?::[a-z]+=[a-z,-]+)*)[}][}]', menu_opts, src)
    if '{{TOP:' in src:
        src = re.sub(r'[{][{]TOP:([a-z-]+)(?::who=([a-z]+))?[}][}]', topbar, src)
        src = src.replace('</main>\n</body>', '</main></div></div>\n</body>')
        src = src.replace('</style>', io.open(os.path.join(HERE, 'src', 'board.css'), encoding='utf-8').read() + '\n</style>', 1)
    src = re.sub(r'[{][{]SETNAV:([a-z-]+)[}][}]', setnav, src)
    src = re.sub(r'[{][{]SEN[}][}]', sen, src)
    return src


def build(name, title, width, height):
    src = render(io.open(os.path.join(HERE, 'src', name + '.html'), encoding='utf-8').read())
    os.makedirs(os.path.join(HERE, 'out'), exist_ok=True)
    local = src.replace('{{TD}}', file_url(os.path.join(HERE, 'canvas', 'assets', 'trong-dong-goc.png'))).replace('{{QH}}', file_url(os.path.join(REPO, 'src', 'main', 'webapp', 'assets', 'img', 'quoc-huy-160.png')))
    io.open(os.path.join(HERE, 'out', name + '.html'), 'w', encoding='utf-8', newline='\n').write(local)
    src = src.replace('{{QH}}', '/_blob/541955c7529c31b2b6eb8276f5be8783').replace('{{TD}}', '/_blob/0f8bb5faa12894029b7b1dc75309f55c')
    links = '\n'.join(re.findall(r'<link [^>]*fonts[^>]*>', src))
    style = re.search(r'<style>(.*?)</style>', src, re.S).group(1)
    body = re.search(r'<body[^>]*>(.*?)</body>', src, re.S).group(1)
    dc = ('<!doctype html>\n<html lang="vi">\n<head>\n<meta charset="utf-8">\n<title>%s</title>\n'
          '<script src="./support.js"></script>\n</head>\n<body>\n<x-dc>\n<helmet>\n%s\n<style>%s</style>\n</helmet>\n'
          '%s\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{"$preview":{"width":%d,"height":%d}}\'>\n'
          'class Component extends DCLogic { renderVals() { return {}; } }\n</script>\n</body>\n</html>\n') % (
        title, links, style, body, width, height)
    io.open(os.path.join(CANVAS, 'V_' + name + '.dc.html'), 'w', encoding='utf-8', newline='\n').write(dc)
    print('built', name)


if __name__ == '__main__':
    for spec in sys.argv[1:]:
        n, t, w, h = spec.split('|')
        build(n, t, int(w), int(h))
