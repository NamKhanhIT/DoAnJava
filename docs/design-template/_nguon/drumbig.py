# Mặt trống lớn cho trang đăng nhập: nhiều vành hoa văn hơn, 18 chim bay như bố cục trống Đông Sơn.
import math
def f(v): return ('%.2f' % v).rstrip('0').rstrip('.')
def pt(r, a): return f(r * math.cos(a)), f(r * math.sin(a))
def ring(out, r, cls=''):
    out.append('<circle r="%s"%s/>' % (f(r), ' class="%s"' % cls if cls else ''))
def zigzag(out, r1, r2, n):
    pts = []
    for i in range(n * 2 + 1):
        a = i * math.pi / n
        pts.append('%s %s' % pt(r2 if i % 2 else r1, a))
    out.append('<path d="M%s"/>' % ' L'.join(pts))
def hatch(out, r1, r2, n, skew=.02):
    d = []
    for i in range(n):
        a = i * 2 * math.pi / n
        x1, y1 = pt(r1, a); x2, y2 = pt(r2, a + skew)
        d.append('M%s %sL%s %s' % (x1, y1, x2, y2))
    out.append('<path d="%s"/>' % ''.join(d))
def dots_circles(out, r, n, cr):
    for i in range(n):
        a = i * 2 * math.pi / n
        x, y = pt(r, a)
        out.append('<circle cx="%s" cy="%s" r="%s"/><circle class="d-fill" cx="%s" cy="%s" r="%s"/>' % (x, y, f(cr), x, y, f(cr * .32)))
def tangent(out, r, n, cr):
    d = []
    for i in range(n):
        a = i * 2 * math.pi / n
        x, y = pt(r, a)
        out.append('<circle cx="%s" cy="%s" r="%s"/>' % (x, y, f(cr)))
        b = a + math.pi / n
        x1, y1 = pt(r + cr, a); x2, y2 = pt(r - cr, a + 2 * math.pi / n)
        d.append('M%s %sL%s %s' % (x1, y1, x2, y2))
    out.append('<path d="%s"/>' % ''.join(d))
def birds(out, r, n, scale):
    for i in range(n):
        a = i * 2 * math.pi / n
        x, y = pt(r, a)
        out.append('<g transform="translate(%s %s) rotate(%s) scale(%s)">'
                   '<path d="M-16 0C-8 -2 4 -2 10 -1L30 -3"/><circle cx="10" cy="-1.6" r="2.4"/>'
                   '<path d="M9 -3.6L2 -12M7 -3.8L-1 -10M5 -4L-3 -8"/>'
                   '<path class="d-fill" d="M-4 -1L-13 -17L1 -2Z"/><path class="d-fill" d="M-4 1L-13 15L1 1.6Z"/>'
                   '<path d="M-16 0L-27 -7M-16 0L-27 5M-16 0L-28 -1"/></g>' % (x, y, f(math.degrees(a) - 90), f(scale)))
def drum_big():
    out = ['<svg class="drum-big" viewBox="-100 -100 200 200" aria-hidden="true" focusable="false">']
    pts = []
    for i in range(28):
        a = -math.pi / 2 + i * math.pi / 14
        pts.append('%s,%s' % pt(15.5 if i % 2 == 0 else 5, a))
    out.append('<polygon class="d-fill" points="%s"/>' % ' '.join(pts))
    ring(out, 17); zigzag(out, 17.6, 22.4, 42); ring(out, 23); ring(out, 23.8)
    dots_circles(out, 28, 30, 3.2); ring(out, 32.2)
    hatch(out, 32.8, 36.6, 110); ring(out, 37.2); ring(out, 38)
    tangent(out, 42.6, 40, 3.4); ring(out, 47.2); ring(out, 48)
    hatch(out, 48.6, 52, 140, .015); ring(out, 52.6)
    birds(out, 64.5, 18, .62); ring(out, 76.6); ring(out, 77.4)
    zigzag(out, 78, 81.6, 96); ring(out, 82.2)
    dots_circles(out, 85.4, 72, 2.2); ring(out, 88.6); ring(out, 89.4)
    hatch(out, 90, 95.4, 200, .012); ring(out, 96); ring(out, 98.2)
    out.append('</svg>')
    return '\n'.join(out)
