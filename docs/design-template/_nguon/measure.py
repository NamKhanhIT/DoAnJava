# Đo chiều cao nội dung thật của từng trang: chụp cửa sổ cao 3200px rồi tìm dòng cuối khác màu nền.
import subprocess, sys, os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
SHOTS = os.path.join(HERE, 'shots', 'measure')
os.makedirs(SHOTS, exist_ok=True)
CHROME = r'C:\Program Files\Google\Chrome\Application\chrome.exe'
for name in sys.argv[1:]:
    out = os.path.join(SHOTS, name + '.png')
    url = 'file:///' + os.path.join(HERE, 'out', name + '.html').replace('\\', '/')
    subprocess.run([CHROME, '--headless=new', '--allow-file-access-from-files', '--hide-scrollbars',
                    '--screenshot=' + out, '--window-size=1440,3200', '--virtual-time-budget=3000', url],
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    im = Image.open(out).convert('RGB')
    w, h = im.size
    # bỏ cột menu trái (248px) vì menu luôn cao hết cửa sổ
    x0 = 260
    bg = im.getpixel((w - 4, h - 4))
    last = 0
    px = im.load()
    for y in range(h - 1, 0, -1):
        if any(px[x, y] != bg for x in range(x0, w - 8, 6)):
            last = y
            break
    print(name, last + 1)
