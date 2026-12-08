# Kiểm tra các placeholder của gen.py: người xem, menu mới, thanh mục Cài đặt.
import os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen


def test_viewer():
    huy = gen.render('{{TOP:can-bo:who=huy}}')
    assert 'Lê Quang Huy' in huy and 'Trưởng phòng' in huy, 'thiếu tên Huy'
    assert 'Trần Thị Mai Lan' not in huy, 'còn tên Mai Lan'
    assert 'Đặng Thị Ngọc Anh' in gen.render('{{TOP:can-bo:who=anh}}')
    assert 'Trần Thị Mai Lan' in gen.render('{{TOP:can-bo}}')


def test_nav():
    html = gen.render('{{MENU:full:cur=phan-quyen}}')
    assert re.search(r'aria-current="page"><span class="lbl">Phân quyền<', html), 'Phân quyền chưa được chọn'
    assert 'Danh bạ và lịch cán bộ' in html and 'Cán bộ và phòng ban' not in html
    vb = gen.render('{{MENU:full:cur=vb-moi}}')
    assert re.search(r'Mới kéo về</span><span class="c"[^>]*>4<', vb), 'thiếu Mới kéo về 4'


def test_out():
    vb = gen.render('{{MENU:full:cur=vb-mau}}')
    assert re.search(r'aria-current="page"><span class="lbl">Mẫu văn bản<', vb), 'thiếu Mẫu văn bản'
    ha = gen.render('{{TOP:vb-di:who=ha}}')
    assert 'Phạm Thị Thu Hà' in ha and 'Trần Thị Mai Lan' not in ha
    tam = gen.render('{{TOP:vb-mau:who=tam}}')
    assert 'Ngô Thị Thanh Tâm' in tam and 'Phân quyền' not in tam


def test_setnav():
    html = gen.render('{{SETNAV:thong-bao}}')
    for label in ('Hồ sơ', 'Đăng nhập và bảo mật', 'Thông báo', 'Hiển thị'):
        assert '>%s</a>' % label in html, label
    assert html.count('aria-current="page"') == 1
    assert 'aria-current="page">Thông báo</a>' in html


if __name__ == '__main__':
    n = 0
    for name, fn in list(globals().items()):
        if name.startswith('test_'):
            try:
                fn(); n += 1
            except Exception as e:
                print('FAIL', name, type(e).__name__, e); sys.exit(1)
    print('%d passed' % n)
