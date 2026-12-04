"""Cover art for THRESHOLD: a Level 0 hallway seen through a TRC bodycam.
Run: python3 tools/gen_cover.py  -> THRESHOLD.png (+ THRESHHOLD.IMG copy) in the project root."""
import os
import shutil

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
ICON = os.environ.get("MODE") == "icon"   # square project icon instead of the 16:9 cover
W, H = (1024, 1024) if ICON else (1920, 1080)
VX, VY = W / 2, H * (0.42 if ICON else 0.47)          # vanishing point
rng = np.random.default_rng(7)
FONT_BOLD = "/usr/share/fonts/TTF/DejaVuSansCondensed-Bold.ttf"
FONT_MONO = "/usr/share/fonts/TTF/DejaVuSansMono-Bold.ttf"

img = Image.new("RGB", (W, H), (0, 0, 0))
d = ImageDraw.Draw(img)

# Corridor cross-section at depth z (1 = nearest). Half width/height in screen space.
HALF_W, HALF_H = (700, 900) if ICON else (1150, 760)


def rect(z):
    return VX - HALF_W / z, VY - HALF_H * 0.62 / z, VX + HALF_W / z, VY + HALF_H / z


def fog(color, z):
    """Fade toward a murky yellow-brown haze with distance."""
    t = min(1.0, (z - 1) / 14)
    haze = np.array((70, 62, 30))
    c = np.array(color) * (1 - t) + haze * t
    return tuple(int(v) for v in c * (1 - 0.55 * t))


# Paint slices from far to near.
depths = np.geomspace(18, 0.82, 140)
for i in range(len(depths) - 1):
    zf, zn = depths[i], depths[i + 1]
    fx0, fy0, fx1, fy1 = rect(zf)
    nx0, ny0, nx1, ny1 = rect(zn)
    zm = (zf + zn) / 2
    stripe = int(zm * 9) % 2
    wall = (196, 178, 96) if stripe else (186, 168, 88)
    carpet = (134, 112, 62) if int(zm * 5) % 2 else (128, 106, 58)
    ceiling = (214, 206, 176)
    d.polygon([(nx0, ny1), (nx1, ny1), (fx1, fy1), (fx0, fy1)], fill=fog(carpet, zm))      # floor
    d.polygon([(nx0, ny0), (nx1, ny0), (fx1, fy0), (fx0, fy0)], fill=fog(ceiling, zm))     # ceiling
    d.polygon([(nx0, ny0), (fx0, fy0), (fx0, fy1), (nx0, ny1)], fill=fog(wall, zm))        # left wall
    d.polygon([(nx1, ny0), (fx1, fy0), (fx1, fy1), (nx1, ny1)], fill=fog(wall, zm))        # right wall

# Doorways into side rooms (dark openings on the walls).
for z, side in ((2.4, -1), (4.2, 1), (6.5, -1), (9.5, 1)):
    x0, y0, x1, y1 = rect(z)
    x0b, y0b, x1b, y1b = rect(z * 1.18)
    top = lambda r: r[1] + (r[3] - r[1]) * 0.18
    if side < 0:
        d.polygon([(x0, top(rect(z))), (x0b, top(rect(z * 1.18))), (x0b, y1b), (x0, y1)], fill=fog((34, 28, 14), z))
    else:
        d.polygon([(x1, top(rect(z))), (x1b, top(rect(z * 1.18))), (x1b, y1b), (x1, y1)], fill=fog((34, 28, 14), z))

# Fluorescent ceiling panels with glow.
glow = Image.new("RGB", (W, H), (0, 0, 0))
g = ImageDraw.Draw(glow)
for z in (1.3, 1.9, 2.8, 4.0, 5.8, 8.5, 12.5):
    x0, y0, x1, y1 = rect(z)
    x0b, y0b, x1b, y1b = rect(z * 1.12)
    pw = (x1 - x0) * 0.13
    if z == 5.8:   # one dead light
        color = fog((120, 118, 108), z)
    else:
        color = fog((255, 252, 230), z * 0.6)
        g.polygon([(VX - pw, y0), (VX + pw, y0), (VX + pw * 0.9, y0b), (VX - pw * 0.9, y0b)], fill=(255, 240, 170))
    d.polygon([(VX - pw, y0), (VX + pw, y0), (VX + pw * 0.9, y0b), (VX - pw * 0.9, y0b)], fill=color)
glow = glow.filter(ImageFilter.GaussianBlur(40))
img = Image.fromarray(np.clip(np.array(img, float) + np.array(glow, float) * 0.55, 0, 255).astype(np.uint8))
d = ImageDraw.Draw(img)

# The Stalker, far down the hall: tall, thin, two pinprick eyes.
sx0, sy0, sx1, sy1 = rect(10.5)
fh = (sy1 - sy0) * 0.92
fw = fh * 0.17
fx, fy = VX + 18, sy1
d.rounded_rectangle((fx - fw / 2, fy - fh, fx + fw / 2, fy), radius=fw / 3, fill=(14, 12, 10))
d.ellipse((fx - fw * 0.42, fy - fh * 1.06, fx + fw * 0.42, fy - fh * 0.88), fill=(14, 12, 10))
d.line((fx - fw * 0.5, fy - fh * 0.82, fx - fw * 0.75, fy - fh * 0.35), fill=(14, 12, 10), width=max(2, int(fw * 0.22)))
d.line((fx + fw * 0.5, fy - fh * 0.82, fx + fw * 0.75, fy - fh * 0.35), fill=(14, 12, 10), width=max(2, int(fw * 0.22)))
for ex in (-0.15, 0.15):
    d.ellipse((fx + fw * ex - 2, fy - fh * 0.99 - 2, fx + fw * ex + 2, fy - fh * 0.99 + 2), fill=(250, 245, 225))

arr = np.array(img, float)

# Camera: vignette, chromatic fringe, grain, scanlines.
yy, xx = np.mgrid[0:H, 0:W]
r = np.hypot((xx - W / 2) / (W / 2), (yy - H / 2) / (H / 2))
arr *= (1 - np.clip((r - 0.55) / 0.9, 0, 1) ** 1.5 * 0.9)[..., None]
arr[..., 0] = np.roll(arr[..., 0], 3, axis=1)
arr[..., 2] = np.roll(arr[..., 2], -3, axis=1)
arr += rng.normal(0, 4 if ICON else 9, (H, W, 1))
arr[::3] *= 0.86
for _ in range(2):  # tracking-error bands
    y, h = rng.integers(0, H - 20), rng.integers(4, 14)
    arr[y:y + h] = np.roll(arr[y:y + h], rng.integers(-40, 40), axis=1) + 25
img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
d = ImageDraw.Draw(img)

# Bodycam HUD.
mono = ImageFont.truetype(FONT_MONO, 44 if ICON else 34)
mono_s = ImageFont.truetype(FONT_MONO, 24)
white = (235, 235, 230)
m, L = 60, 70
for (x, y, dx, dy) in ((m, m, 1, 1), (W - m, m, -1, 1), (m, H - m, 1, -1), (W - m, H - m, -1, -1)):
    d.line((x, y, x + dx * L, y), fill=white, width=4)
    d.line((x, y, x, y + dy * L), fill=white, width=4)
d.ellipse((W - m - 250, m + 30, W - m - 222, m + 58), fill=(225, 30, 30))
d.text((W - m - 210, m + 24), "REC", font=mono, fill=white)
if not ICON:
    d.text((W - m - 395, m + 72), "TRC BODYCAM  UNIT-07", font=mono_s, fill=(190, 190, 185))
    d.text((m + 30, H - m - 60), "DEC 04 2026  03:14:07", font=mono, fill=white)
    d.text((W - m - 330, H - m - 60), "LIGHT ON 63%", font=mono, fill=white)
    d.text((m + 30, m + 30), "LEVEL 0", font=mono, fill=(245, 220, 110))

# Title with a soft glow.
title_font = ImageFont.truetype(FONT_BOLD, 150 if ICON else 230)
title = "THRESHOLD"
tw = d.textlength(title, font=title_font)
tx, ty = (W - tw) / 2, H * (0.62 if ICON else 0.55)
glow = Image.new("L", (W, H), 0)
ImageDraw.Draw(glow).text((tx, ty), title, font=title_font, fill=255)
glow = glow.filter(ImageFilter.GaussianBlur(18))
arr = np.array(img, float)
arr += (np.array(glow, float) / 255.0)[..., None] * np.array((150, 120, 30))
img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
d = ImageDraw.Draw(img)
d.text((tx + 6, ty + 8), title, font=title_font, fill=(20, 16, 6))
d.text((tx, ty), title, font=title_font, fill=(248, 232, 150))
sub_font = ImageFont.truetype(FONT_MONO, 38 if ICON else 40)
sub = "A BACKROOMS MOD" if ICON else "THRESHOLD RECOVERY CORP.  //  A BACKROOMS MOD"
sw = d.textlength(sub, font=sub_font)
d.text(((W - sw) / 2 + 3, ty + (180 if ICON else 262) + 3), sub, font=sub_font, fill=(10, 8, 4))
d.text(((W - sw) / 2, ty + (180 if ICON else 262)), sub, font=sub_font, fill=(230, 225, 210))

if ICON:
    for size in (512, 256):
        out = os.path.join(ROOT, f"THRESHOLD-icon-{size}.png")
        img.resize((size, size), Image.LANCZOS).quantize(colors=128, method=Image.Quantize.MEDIANCUT).save(out, optimize=True)
        print("wrote", out)
else:
    out = os.path.join(ROOT, "THRESHOLD.png")
    img.save(out)
    shutil.copyfile(out, os.path.join(ROOT, "THRESHHOLD.IMG"))
    small = img.resize((960, 540), Image.LANCZOS)
    small.save(os.path.join(ROOT, "THRESHOLD-small.jpg"), quality=85, optimize=True)
    print("wrote", out, ", THRESHHOLD.IMG and THRESHOLD-small.jpg")
