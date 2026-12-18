"""Draws the launcher icon (an orange alarm clock) at every density."""
import math, os, sys
from PIL import Image, ImageDraw

res = sys.argv[1]
sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
S = 768  # draw large, then downscale for smooth edges
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
orange, dark, white = (255, 152, 0), (33, 33, 33), (255, 255, 255)
c = S / 2
# bells
for sx in (-1, 1):
    bx, by = c + sx * 215, 190
    d.ellipse([bx - 105, by - 105, bx + 105, by + 105], fill=orange)
# legs
for sx in (-1, 1):
    d.line([(c + sx * 170, c + 230), (c + sx * 240, c + 330)], fill=orange, width=48)
# body
r = 290
d.ellipse([c - r, c + 20 - r, c + r, c + 20 + r], fill=orange)
r2 = 235
d.ellipse([c - r2, c + 20 - r2, c + r2, c + 20 + r2], fill=white)
cy = c + 20
# ticks
for i in range(12):
    a = math.radians(i * 30)
    r_out, r_in = 205, (170 if i % 3 == 0 else 185)
    d.line([(c + r_out * math.sin(a), cy - r_out * math.cos(a)),
            (c + r_in * math.sin(a), cy - r_in * math.cos(a))], fill=dark, width=16)
# hands (10:10)
d.line([(c, cy), (c - 95, cy - 70)], fill=dark, width=30)
d.line([(c, cy), (c + 120, cy - 105)], fill=dark, width=22)
d.ellipse([c - 26, cy - 26, c + 26, cy + 26], fill=orange)
for name, px in sizes.items():
    out = os.path.join(res, f"mipmap-{name}")
    os.makedirs(out, exist_ok=True)
    img.resize((px, px), Image.LANCZOS).save(os.path.join(out, "ic_launcher.png"))
img.resize((512, 512), Image.LANCZOS).save(os.path.join(os.path.dirname(res), "icon-512.png"))
