# Tách nền trắng của ảnh trống đồng gốc, giữ nguyên màu nét (không đổi màu).
import sys
import numpy as np
from PIL import Image

src, dst = sys.argv[1], sys.argv[2]
im = Image.open(src).convert('RGB')
a = np.asarray(im).astype(np.float32)
# Ảnh gốc 1330x1183 bị dẹt; kéo về hình vuông để mặt trống tròn khi xoay.
im = im.resize((1200, 1200), Image.LANCZOS)
a = np.asarray(im).astype(np.float32)
# Độ phủ = khoảng cách tới trắng, lấy theo kênh xa nhất (kênh xanh lam với màu cam).
dist = (255.0 - a).max(axis=2)
ink = np.percentile(dist[dist > 40], 90)
alpha = np.clip(dist / ink, 0, 1)
# Bỏ phần trắng pha vào để màu nét giữ đúng như ảnh gốc.
safe = np.maximum(alpha, 1e-3)[..., None]
rgb = np.clip((a - (1 - safe) * 255.0) / safe, 0, 255)
out = np.dstack([rgb, alpha * 255]).astype(np.uint8)
img = Image.fromarray(out, 'RGBA')
img = img.quantize(colors=64, method=Image.FASTOCTREE, dither=Image.NONE)
img.save(dst, optimize=True)
print(dst, img.size)
