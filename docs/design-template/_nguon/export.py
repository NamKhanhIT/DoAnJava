# Xuất các khung trên canvas thành thư mục mẫu dùng lại được:
#   pages/*.html  mỗi màn một file, CSS dùng chung tách ra assets/css, ảnh trong assets/img
#   index.html    mục lục theo hàng của canvas
#   README.md     cách dùng
import io, os, re, shutil, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen, relayout

DEST = sys.argv[1] if len(sys.argv) > 1 else os.path.abspath(os.path.join(HERE, '..'))  # thư mục design-template
SRC = os.path.join(HERE, 'src')
CSS_FILES = ['bf.css', 'dash.css', 'board.css', 'std.css', 'ai.css', 'out.css', 'admin.css']
IMG = {'{{QH}}': ('quoc-huy.png', os.path.join(HERE, '..', '..', 'src', 'main', 'webapp', 'assets', 'img', 'quoc-huy-160.png')),
       '{{TD}}': ('trong-dong.png', os.path.join(HERE, 'canvas', 'assets', 'trong-dong-goc.png'))}


def read(p):
    return io.open(p, encoding='utf-8').read()


def export_page(name):
    src = read(os.path.join(SRC, name + '.html'))
    links = []

    def take(css):
        if css not in links:
            links.append(css)
        return ''
    if '{{CSS}}' in src:
        src = src.replace('{{CSS}}', take('bf.css'))
    if '{{BOARDCSS}}' in src:
        src = src.replace('{{BOARDCSS}}', take('board.css'))
    if '{{ADMINCSS}}' in src:
        src = src.replace('{{ADMINCSS}}', take('admin.css'))
    src = re.sub(r'[{][{]INC:([a-z0-9-]+\.css)[}][}]', lambda m: take(m.group(1)), src)
    top = '{{TOP:' in src
    if top:
        take('board.css')
    html = gen.render(src)
    if top:  # render() chèn board.css vào khối <style>; mẫu dùng file riêng nên bỏ ra
        html = html.replace(read(os.path.join(SRC, 'board.css')) + '\n</style>', '</style>', 1)
    for key, (fname, _) in IMG.items():
        html = html.replace(key, '../assets/img/' + fname)
    assert all(c in CSS_FILES for c in links), (name, links)
    order = [c for c in CSS_FILES if c in links]
    # Trên canvas, khung có thanh trên cùng nạp board.css sau CSS riêng của trang; giữ đúng thứ tự đó.
    before = [c for c in order if not (top and c == 'board.css')]
    tags = ''.join('<link rel="stylesheet" href="../assets/css/%s">\n' % c for c in before)
    html = html.replace('<style>', tags + '<style>', 1)
    if top:
        html = html.replace('</style>', '</style>\n<link rel="stylesheet" href="../assets/css/board.css">', 1)
    html = re.sub(r'<style>\s*</style>\n?', '', html)
    left = re.findall(r'[{][{][^}]*[}][}]', html)
    assert not left, (name, left[:3])
    assert 'file:///' not in html and '/_blob/' not in html, name
    io.open(os.path.join(DEST, 'pages', name + '.html'), 'w', encoding='utf-8', newline='\n').write(html)
    return order


INDEX_CSS = """.sheet { max-width: 1200px; margin: 0 auto; padding: 40px 40px 64px; }
.sheet > h1 { margin: 0; font-family: var(--serif); font-size: 30px; color: var(--lam); }
.sheet > p { margin: 8px 0 32px; color: var(--muc-2); max-width: 72ch; }
.row-sec { margin-bottom: 28px; }
.row-sec h2 { margin: 0 0 12px; font-family: var(--serif); font-size: 19px; color: var(--muc); }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 12px; list-style: none; margin: 0; padding: 0; }
.grid a { display: block; height: 100%; padding: 16px; border-radius: var(--r-2); background: var(--men); box-shadow: 0 0 0 1px var(--rule); color: var(--muc); text-decoration: none; }
.grid a:hover { box-shadow: 0 0 0 2px var(--lam); }
.grid b { display: block; font-weight: 600; }
.grid code { display: block; margin-top: 4px; color: var(--muc-2); font-size: 13px; }"""


def index():
    parts = []
    for rid, title, boards in relayout.ROWS:
        items = ''.join('<li><a href="pages/%s.html"><b>%s</b><code>%s.html</code></a></li>' % (n, t, n) for n, t, _ in boards)
        parts.append('<section class="row-sec"><h2>%s</h2><ul class="grid">%s</ul></section>' % (title, items))
    return ('<!doctype html>\n<html lang="vi">\n<head>\n<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1">\n'
            '<title>Hệ thống quản lý công vụ: bộ giao diện mẫu</title>\n'
            '<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&amp;family=Source+Sans+3:wght@400;500;600;700&amp;display=swap">\n'
            '<link rel="stylesheet" href="assets/css/bf.css">\n<style>\n%s\n</style>\n</head>\n<body>\n<main class="sheet">\n'
            '<h1>Hệ thống quản lý công vụ: bộ giao diện mẫu</h1>\n'
            '<p>%d màn, xếp theo các hàng trên canvas. Mỗi màn là một file HTML tĩnh dùng chung CSS trong assets/css. Số liệu lấy từ dữ liệu mẫu ngày 29/10/2026.</p>\n'
            '%s\n</main>\n</body>\n</html>\n') % (INDEX_CSS, sum(len(r[2]) for r in relayout.ROWS), '\n'.join(parts))


if __name__ == '__main__':
    # Chỉ làm mới pages/ và assets/; không đụng tới README.md và _nguon/ nằm cùng thư mục.
    for d in ('pages', 'assets'):
        if os.path.isdir(os.path.join(DEST, d)):
            shutil.rmtree(os.path.join(DEST, d))
    for d in ('pages', 'assets/css', 'assets/img'):
        os.makedirs(os.path.join(DEST, d))
    for c in CSS_FILES:
        shutil.copy(os.path.join(SRC, c), os.path.join(DEST, 'assets', 'css', c))
    for fname, path in IMG.values():
        shutil.copy(path, os.path.join(DEST, 'assets', 'img', fname))
    used = {}
    for rid, title, boards in relayout.ROWS:
        for n, t, h in boards:
            used[n] = export_page(n)
    io.open(os.path.join(DEST, 'index.html'), 'w', encoding='utf-8', newline='\n').write(index())
    print('pages', len(used))
