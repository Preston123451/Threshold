"""Generates the mod's pixel-art textures. Run: python3 tools/gen_textures.py"""
import os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "backrooms")
rng = np.random.default_rng(1337)


def save(img, rel):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(path)
    print("wrote", rel)


def noise(h, w, amount):
    return rng.normal(0, amount, (h, w, 1))


def solid(h, w, rgb):
    img = np.zeros((h, w, 3), float)
    img[:] = rgb
    return img


# --- Yellow wallpaper: mustard yellow, faint vertical stripes + tiny diamond motif ---------------
def wallpaper():
    img = solid(16, 16, (196, 180, 98)) + noise(16, 16, 4)
    for x in range(16):
        if x % 4 == 0:
            img[:, x] -= 14          # darker stripe line
        elif x % 4 == 2:
            img[:, x] += 5
    for y in range(16):
        for x in range(16):
            if x % 4 == 2 and y % 4 == 1:
                img[y, x] -= 22      # small motif dot
            if x % 4 == 2 and y % 4 == 3:
                img[y, x] += 8
    return img


wp = wallpaper()
save(wp, "textures/block/yellow_wallpaper.png")

# Water-stained version: brown damp blotch rising from the bottom edge.
st = wp.copy()
yy, xx = np.mgrid[0:16, 0:16]
blob = np.clip(1.0 - ((xx - 7.5) / 9.0) ** 2 - ((yy - 17.0) / 10.0) ** 2, 0, 1)
blob += rng.normal(0, 0.12, blob.shape) * (blob > 0)
blob = np.clip(blob, 0, 1)[..., None]
stain = np.array((112, 92, 48), float)
st = st * (1 - blob * 0.75) + stain * blob * 0.75
edge = (blob[..., 0] > 0.08) & (blob[..., 0] < 0.25)
st[edge] -= 18  # darker tide line
save(st, "textures/block/stained_wallpaper.png")

# --- Moist carpet: dull brownish-mustard, mottled, damp dark patches -----------------------------
cp = solid(16, 16, (146, 124, 70)) + noise(16, 16, 9)
for _ in range(9):
    y, x = rng.integers(0, 16, 2)
    cp[y, x] -= 30
    cp[(y + 1) % 16, x] -= 15
# woven texture: checker of tiny highlights
cp[(yy + xx) % 2 == 0] += 6
save(cp, "textures/block/moist_carpet.png")

# --- Ceiling tile: off-white acoustic tile with grid seam and pinholes ---------------------------
ct = solid(16, 16, (214, 208, 182)) + noise(16, 16, 3)
ct[0, :] = (168, 162, 140)
ct[:, 0] = (168, 162, 140)
ct[15, :] -= 10
ct[:, 15] -= 10
for _ in range(22):
    y, x = rng.integers(2, 14, 2)
    ct[y, x] -= 34
# faint water ring on a corner
ring = (np.abs(np.hypot(xx - 12, yy - 4) - 2.5) < 0.6)
ct[ring] -= np.array((10, 14, 30))
save(ct, "textures/block/ceiling_tile.png")


# --- Fluorescent light: metal frame + bright diffuser panel (off = grey) -------------------------
def light(on):
    frame = (176, 176, 170)
    panel = (252, 252, 238) if on else (140, 142, 138)
    grid = (232, 236, 222) if on else (122, 124, 120)
    img = solid(16, 16, frame) + noise(16, 16, 2)
    img[2:14, 2:14] = panel
    for i in range(2, 14):
        if i % 3 == 1:
            img[2:14, i] = grid
            img[i, 2:14] = grid
    img[1, 1:15] = img[14, 1:15] = (150, 150, 145)
    img[1:15, 1] = img[1:15, 14] = (150, 150, 145)
    if not on:
        img[2:14, 2:14] += noise(12, 12, 4)
        # dead bug silhouettes in the diffuser
        img[5, 9] = img[10, 4] = (70, 70, 66)
    return img


save(light(True), "textures/block/fluorescent_light.png")
save(light(False), "textures/block/fluorescent_light_off.png")

# --- Almond Water item: small bottle, creamy liquid, label --------------------------------------
aw = np.zeros((16, 16, 4), float)
GLASS = (200, 222, 230, 200)
WATER = (236, 226, 196, 255)
WATER_DK = (214, 200, 164, 255)
CAP = (120, 96, 64, 255)
LABEL = (90, 140, 96, 255)
OUT = (60, 70, 78, 255)
rows = {  # y: (x0, x1) body extents
    1: (6, 9), 2: (6, 9), 3: (7, 8), 4: (7, 8), 5: (5, 10), 6: (4, 11),
    7: (4, 11), 8: (4, 11), 9: (4, 11), 10: (4, 11), 11: (4, 11), 12: (4, 11), 13: (4, 11), 14: (5, 10),
}
for y, (x0, x1) in rows.items():
    for x in range(x0, x1 + 1):
        edge = x in (x0, x1) or y in (14,)
        if y <= 2:
            aw[y, x] = CAP
        elif edge:
            aw[y, x] = OUT
        elif y <= 6:
            aw[y, x] = GLASS
        else:
            aw[y, x] = WATER if x < 8 else WATER_DK
for x in range(5, 11):
    aw[10, x] = LABEL
    aw[11, x] = LABEL
aw[11, 7] = aw[11, 8] = (236, 226, 196, 255)  # label mark
aw[7, 5] = aw[8, 5] = (255, 255, 255, 255)  # glint
save(aw, "textures/item/almond_water.png")


# --- Stalker skin (64x64, classic biped layout) + glowing eyes layer -----------------------------
sk = np.zeros((64, 64, 4), float)
body = np.zeros((32, 64, 3)) + (14, 13, 15) + rng.normal(0, 5, (32, 64, 1))
sk[0:32, :, :3] = body
sk[0:32, :, 3] = 255
sk[0:16, 32:64, 3] = 0  # hat layer transparent
# long hollow face: slightly lighter grey patch with dark sockets
sk[8:16, 8:16, :3] = (28, 26, 30)
sk[10:13, 9:11, :3] = (4, 4, 5)
sk[10:13, 13:15, :3] = (4, 4, 5)
sk[14, 10:14, :3] = (6, 6, 6)  # thin mouth line
eyes = np.zeros((64, 64, 4), float)
eyes[11, 9:11] = (245, 240, 220, 255)
eyes[11, 13:15] = (245, 240, 220, 255)
sk[11, 9:11, :3] = (245, 240, 220)
sk[11, 13:15, :3] = (245, 240, 220)
save(sk, "textures/entity/stalker.png")
save(eyes, "textures/entity/stalker_eyes.png")

# --- Mod icon (128x128): looking down a Level 0 hallway -----------------------------------------
W = 128
ic = np.zeros((W, W, 3), float)
for y in range(W):
    for x in range(W):
        # one-point perspective: distance to centre picks ceiling / walls / floor
        cx, cy = x - 64, y - 60
        d = max(abs(cx), abs(cy) * 1.3)
        if d < 10:
            ic[y, x] = (40, 34, 16)  # dark far end
            continue
        shade = min(1.0, d / 64)
        if cy < -abs(cx) / 1.3:
            base = np.array((214, 208, 182))  # ceiling
            if abs(cx) < 6 and int(d) % 18 < 5:
                base = np.array((255, 255, 240))  # lights
        elif cy > abs(cx) / 1.3:
            base = np.array((146, 124, 70))  # carpet
        else:
            base = np.array((196, 180, 98))  # wallpaper
            if (int(cy * 64 / max(d, 1)) % 8) == 0:
                base = base - 14
        ic[y, x] = base * (0.35 + 0.65 * shade)
ic += rng.normal(0, 3, ic.shape)
save(ic, "icon.png")
