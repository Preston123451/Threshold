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


# ================================ v0.2: offices, containers, items ================================

def tex(base, amt):
    return solid(16, 16, base) + noise(16, 16, amt)


# Office carpet: blue-grey commercial carpet with a fleck pattern
oc = tex((92, 98, 112), 6)
for _ in range(30):
    y, x = rng.integers(0, 16, 2)
    oc[y, x] += rng.choice([-18, 14])
save(oc, "textures/block/office_carpet.png")

# Office chair: dark woven fabric + black frame
fab = tex((44, 48, 60), 5)
fab[(yy + xx) % 2 == 0] += 7
save(fab, "textures/block/office_chair_fabric.png")
save(tex((28, 28, 30), 4), "textures/block/office_chair_frame.png")

# Desk: light wood-grain laminate top, grey metal sides
dt = tex((176, 146, 104), 3)
for y in range(16):
    dt[y, :] += 8 * np.sin(y * 1.7 + np.arange(16) * 0.15)[..., None]
dt[0, :] -= 25; dt[15, :] -= 25; dt[:, 0] -= 25; dt[:, 15] -= 25
save(dt, "textures/block/desk_top.png")
ds = tex((120, 122, 124), 3)
ds[0, :] -= 20; ds[15, :] -= 20
save(ds, "textures/block/desk_side.png")

# CRT monitor: yellowed beige plastic; screen = dark glass with faint green glow and scanlines
cc = tex((196, 186, 156), 3)
cc[13:15, 12:14] = (60, 180, 60)  # power LED
save(cc, "textures/block/crt_case.png")
cs = solid(16, 16, (196, 186, 156)) + noise(16, 16, 3)
cs[2:11, 2:14] = (18, 34, 24)
for y in range(2, 11):
    if y % 2 == 0:
        cs[y, 2:14] += (6, 22, 10)
cs[5, 4:9] = (70, 200, 90)   # text-ish lines
cs[7, 4:11] = (60, 170, 80)
cs[9, 4:6] = (90, 230, 110)  # cursor
cs[12:14, 3:13] -= 15
cs[13, 12] = (60, 180, 60)
save(cs, "textures/block/crt_screen.png")

# Filing cabinet: grey steel with 3 drawers and handles
fs = tex((132, 136, 140), 3)
fs[0, :] -= 18; fs[15, :] -= 18; fs[:, 0] -= 18; fs[:, 15] -= 18
save(fs, "textures/block/filing_cabinet_side.png")
save(fs.copy(), "textures/block/filing_cabinet_top.png")
ff = fs.copy()
for top in (1, 6, 11):
    ff[top:top + 4, 1:15] += 10
    ff[top + 4, 1:15] = (70, 72, 76)       # drawer gap
    ff[top + 1, 6:10] = (210, 212, 214)    # handle
    ff[top + 2, 6:10] = (90, 92, 96)
    ff[top, 7:9] = (230, 226, 210)         # label slot
save(ff, "textures/block/filing_cabinet_front.png")

# Supply crate: wooden planks with a dark frame and a stenciled mark
cr = tex((150, 112, 68), 6)
for y in (4, 8, 12):
    cr[y, :] -= 30
cr[0:2, :] = cr[14:16, :] = (96, 70, 40)
cr[:, 0:2] = cr[:, 14:16] = (96, 70, 40)
for i in range(2, 14):
    cr[i, i] = (104, 78, 46)               # diagonal brace
cr[6:10, 6:10] = (58, 74, 52)              # green stencil block
cr[7:9, 7:9] = (150, 112, 68)
save(cr, "textures/block/supply_crate_side.png")
ct2 = tex((140, 104, 62), 6)
for x in (5, 10):
    ct2[:, x] -= 30
ct2[0:2, :] = ct2[14:16, :] = (96, 70, 40)
save(ct2, "textures/block/supply_crate_top.png")


def sprite(rows, palette):
    img = np.zeros((16, 16, 4), float)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img[y, x] = palette[ch]
    return img


FLASH = [
    "................",
    "................",
    "..........kkk...",
    ".........kLLLk..",
    "........kLLLLk..",
    ".......kmLLLk...",
    "......kmmmkk....",
    ".....kmmmk......",
    "....kmmbk.......",
    "...kmmmk........",
    "..kmmmk.........",
    "..kmmk..........",
    "...kk...........",
    "................",
    "................",
    "................",
]
pal = {"k": (30, 30, 34, 255), "m": (70, 74, 84, 255), "b": (200, 60, 50, 255), "L": (190, 196, 200, 255)}
save(sprite(FLASH, pal), "textures/item/flashlight.png")
pal_on = dict(pal, L=(255, 246, 170, 255))
on = sprite(FLASH, pal_on)
for (y, x) in [(1, 12), (1, 14), (2, 15), (0, 13), (3, 15)]:
    on[y, x] = (255, 240, 150, 200)
save(on, "textures/item/flashlight_on.png")

BATT = [
    "................",
    "................",
    "......kkkk......",
    "......kwwk......",
    ".....kkkkkk.....",
    ".....kyyyyk.....",
    ".....kyyyyk.....",
    ".....kyyyyk.....",
    ".....kddddk.....",
    ".....kddddk.....",
    ".....kddddk.....",
    ".....kddddk.....",
    ".....kddddk.....",
    ".....kkkkkk.....",
    "................",
    "................",
]
save(sprite(BATT, {"k": (24, 24, 26, 255), "w": (200, 200, 200, 255), "y": (214, 170, 52, 255), "d": (46, 46, 50, 255)}),
     "textures/item/battery.png")

NOTE = [
    "................",
    "...pppppppp.....",
    "...pllllllpp....",
    "...pppppppppp...",
    "...plllllllpp...",
    "...pppppppppp...",
    "...pllllllppp...",
    "...ppppppppp....",
    "...plllllpppp...",
    "...pppppppppp...",
    "...pllllllppp...",
    "...pppppppp.p...",
    "...ppppp.pp.....",
    "....pp..........",
    "................",
    "................",
]
note = sprite(NOTE, {"p": (226, 216, 186, 255), "l": (120, 110, 96, 255)})
note[3:12, 3] = (200, 188, 156, 255)
save(note, "textures/item/torn_note.png")

# Insanity vignette (black, transparent centre -> opaque edges)
V = 256
vy, vx = np.mgrid[0:V, 0:V]
r = np.hypot((vx - V / 2) / (V / 2), (vy - V / 2) / (V / 2))
alpha = np.clip((r - 0.45) / 0.75, 0, 1) ** 1.6 * 255
vig = np.zeros((V, V, 4))
vig[..., 0] = 10; vig[..., 1] = 6; vig[..., 2] = 4
vig[..., 3] = alpha
save(vig, "textures/gui/insanity_vignette.png")


# ================================ v0.3: new levels ================================
rng = np.random.default_rng(2024)

# Level 1
dc = tex((112, 114, 116), 7)
for _ in range(6):                                   # damp dark patches
    y, x = rng.integers(0, 16, 2)
    dc[max(0, y - 1):y + 2, max(0, x - 1):x + 2] -= 16
dc[7, :] -= 8                                         # expansion joint
save(dc, "textures/block/damp_concrete.png")
cw = tex((138, 138, 136), 5)
for y in range(16):
    cw[y, :] += 3 * np.sin(y * 0.9)                   # form-board lines
cw[[3, 11], 3] = cw[[3, 11], 12] = (90, 90, 90)       # form-tie holes
cw[12:16, :] -= np.linspace(0, 18, 4)[:, None, None]  # water stain at the bottom
save(cw, "textures/block/concrete_wall.png")

# Level 2
pw = tex((70, 56, 44), 4)
for top, color in ((1, (122, 84, 52)), (6, (96, 98, 100)), (11, (132, 70, 40))):
    pw[top:top + 4, :] = color
    pw[top, :] += 25                                  # highlight
    pw[top + 3, :] -= 30                              # shadow
    pw[top:top + 4, rng.integers(2, 14)] -= 40        # joint / clamp
pw += noise(16, 16, 4)
pw[[9, 10], 4] = (40, 90, 60)                          # verdigris drip
save(pw, "textures/block/pipe_wall.png")
mg = tex((84, 86, 90), 3)
for i in range(16):
    if i % 3 == 0:
        mg[i, :] = (36, 36, 38)
        mg[:, i] = (36, 36, 38)
mg += noise(16, 16, 3)
save(mg, "textures/block/metal_grate.png")
wl = tex((60, 40, 30), 3)
wl[3:13, 3:13] = (255, 150, 40)
wl[5:11, 5:11] = (255, 200, 90)
wl[3:13, [3, 12]] = wl[[3, 12], 3:13] = (40, 30, 26)
save(wl, "textures/block/warning_lamp.png")
sv = mg.copy()
sv[2:14, 2:14] = (30, 30, 32)
for i in range(3, 13, 3):
    sv[i, 3:13] = (110, 112, 116)
sv[2:14, [2, 13]] = sv[[2, 13], 2:14] = (150, 80, 40)  # rusty rim
save(sv, "textures/block/steam_vent.png")

# Poolrooms
pt = solid(16, 16, (236, 240, 238)) + noise(16, 16, 2)
for i in (0, 8):
    pt[i, :] = (196, 206, 206)
    pt[:, i] = (196, 206, 206)
pt[3, 4] = pt[12, 11] = (226, 232, 232)
save(pt, "textures/block/pool_tile.png")
pl = solid(16, 16, (252, 254, 250)) + noise(16, 16, 1)
pl[0, :] = pl[:, 0] = (214, 220, 220)
save(pl, "textures/block/pool_light.png")

# Level !
el = tex((70, 20, 20), 3)
el[4:12, 2:14] = (255, 60, 50)
el[6:10, 4:12] = (255, 140, 120)
save(el, "textures/block/emergency_light.png")

# Exit door (two halves): grey steel door, push bar, glowing EXIT sign on top
door = tex((96, 100, 104), 3)
door[:, [0, 15]] = (60, 62, 64)
door_bottom = door.copy()
door_bottom[0:2, :] = (60, 62, 64)
door_bottom[3:5, 2:14] = (170, 172, 176)               # push bar
door_bottom[3:5, 2] = door_bottom[3:5, 13] = (60, 62, 64)
door_bottom[14:16, :] -= 20                            # kick plate
save(door_bottom, "textures/block/exit_door_bottom.png")
door_top = door.copy()
door_top[2:7, 3:13] = (30, 20, 20)                     # sign
for x in (4, 7, 9, 11):                                # crude "EXIT"
    door_top[3:6, x] = (80, 255, 110)
door_top[3, 5] = door_top[5, 5] = door_top[4, 5] = (80, 255, 110)
door_top[9:14, 5:11] = (150, 170, 180)                 # wired glass window
door_top[11, 5:11] = (110, 120, 130)
door_top[9:14, 8] = (110, 120, 130)
save(door_top, "textures/block/exit_door_top.png")
icon = np.zeros((16, 16, 4), float)
icon[1:15, 4:12, :3] = door_bottom[1:15, 4:12] * 0 + (96, 100, 104)
icon[1:15, 4:12, 3] = 255
icon[2:4, 5:11, :3] = (80, 255, 110)
icon[9, 5:11, :3] = (170, 172, 176)
icon[1:15, [4, 11], :3] = (50, 52, 54)
icon[[1, 14], 4:12, :3] = (50, 52, 54)
save(icon, "textures/item/exit_door.png")

# Hollow: pale, chalky body, sunken red eyes
hk = np.zeros((64, 64, 4), float)
body = np.zeros((32, 64, 3)) + (206, 200, 190) + rng.normal(0, 6, (32, 64, 1))
hk[0:32, :, :3] = body
hk[0:32, :, 3] = 255
hk[0:16, 32:64, 3] = 0
hk[8:16, 8:16, :3] = (184, 176, 166)
hk[10:13, 9:11, :3] = (40, 10, 10)
hk[10:13, 13:15, :3] = (40, 10, 10)
hk[13:16, 9:15, :3] = (60, 20, 20)                     # gaping mouth
hk[16:32, 16:40, :3] -= 30                             # darker torso/arms (grime)
heyes = np.zeros((64, 64, 4), float)
heyes[11, 9:11] = heyes[11, 13:15] = (255, 40, 30, 255)
hk[11, 9:11, :3] = hk[11, 13:15, :3] = (255, 40, 30)
save(hk, "textures/entity/hollow.png")
save(heyes, "textures/entity/hollow_eyes.png")
