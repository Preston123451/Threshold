"""Generates the mod's pixel-art textures. Run: python3 tools/gen_textures.py"""
import os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "threshold")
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


# ================================ v0.4: THRESHOLD ================================
from PIL import ImageDraw

rng = np.random.default_rng(777)


def biped_skin(base, face, noise_amt=6):
    """64x64 skin in the classic biped layout, filled with one cloth/skin color + face patch."""
    img = np.zeros((64, 64, 4), float)
    img[0:32, :, :3] = np.array(base) + rng.normal(0, noise_amt, (32, 64, 1))
    img[0:32, :, 3] = 255
    img[0:16, 32:64, 3] = 0  # hat layer transparent
    img[8:16, 8:16, :3] = face
    return img


# Lurker: tall grey, faceless (just a smooth blank face with faint hollows)
lk = biped_skin((92, 92, 98), (128, 126, 128))
lk[10:12, 9:11, :3] -= 30
lk[10:12, 13:15, :3] -= 30
lke = np.zeros((64, 64, 4))
lke[11, 9] = lke[11, 14] = (120, 120, 130, 255)  # barely-there glint
save(lk, "textures/entity/lurker.png"); save(lke, "textures/entity/lurker_eyes.png")

# Party Guest: bright yellow body, painted black smile and dot eyes
pg = biped_skin((236, 204, 40), (246, 216, 52), 4)
pg[10, 10, :3] = pg[10, 13, :3] = (20, 20, 20)
pg[13, 9:15, :3] = (20, 20, 20)
pg[12, 9, :3] = pg[12, 14, :3] = (20, 20, 20)
pg[16:32, 16:40, :3] -= 15
pge = np.zeros((64, 64, 4))
save(pg, "textures/entity/party_guest.png"); save(pge, "textures/entity/party_guest_eyes.png")

# Nightmare: smoky black-violet, violet eyes and a wide mouth
nm = biped_skin((18, 12, 26), (24, 16, 34), 9)
nm[13:15, 9:15, :3] = (60, 10, 80)
nme = np.zeros((64, 64, 4))
nme[11, 9:11] = nme[11, 13:15] = (190, 90, 255, 255)
nme[14, 10:14] = (120, 40, 180, 255)
save(nm, "textures/entity/nightmare.png"); save(nme, "textures/entity/nightmare_eyes.png")

# Hound (quadruped layout, 64x32): mangy dark fur all over, red eyes, teeth
hd = np.zeros((32, 64, 4), float)
hd[..., :3] = np.array((44, 38, 34)) + rng.normal(0, 10, (32, 64, 1))
hd[..., 3] = 255
hd[11, 9:11, :3] = hd[11, 13:15, :3] = (200, 20, 20)
hd[14, 9:15, :3] = (220, 214, 200)
hd[14, 10, :3] = hd[14, 12, :3] = (40, 10, 10)
hde = np.zeros((32, 64, 4))
hde[11, 9:11] = hde[11, 13:15] = (255, 30, 30, 255)
save(hd, "textures/entity/hound.png"); save(hde, "textures/entity/hound_eyes.png")

# Wanderer (villager layout, 64x64): hooded dark-brown cloak, pale tired face
wd = np.zeros((64, 64, 4), float)
wd[..., :3] = np.array((78, 60, 44)) + rng.normal(0, 7, (64, 64, 1))
wd[..., 3] = 255
wd[0:18, 32:64, 3] = 0             # hat layer off
wd[47:64, 30:62, 3] = 0            # hat rim off
wd[8:18, 8:16, :3] = (196, 170, 140)   # face
wd[11, 9:11, :3] = wd[11, 13:15, :3] = (40, 30, 30)
wd[14:16, 9:15, :3] = (120, 96, 80)    # stubble
wd[0:8, 8:16, :3] = (60, 46, 34)       # hood top
wd[0:4, 24:32, :3] = (180, 150, 120)   # nose
save(wd, "textures/entity/wanderer.png")

# Smiler (32x32, additive: black = invisible)
sm = Image.new("RGBA", (32, 32), (0, 0, 0, 255))
d = ImageDraw.Draw(sm)
d.ellipse((7, 7, 12, 11), fill=(255, 255, 240, 255)); d.ellipse((20, 7, 25, 11), fill=(255, 255, 240, 255))
d.chord((3, 6, 29, 28), 15, 165, fill=(255, 255, 235, 255))
for x in range(5, 28, 3):
    d.line((x, 17, x, 27), fill=(0, 0, 0, 255))
d.line((4, 21, 28, 21), fill=(0, 0, 0, 255))
sm.save(os.path.join(ROOT, "textures/entity/smiler.png")); print("wrote textures/entity/smiler.png")


# Jumpscare faces (256x256)
def jumpscare(name, bg, draw_fn):
    im = Image.new("RGBA", (256, 256), bg)
    draw_fn(ImageDraw.Draw(im))
    arr = np.array(im).astype(float)
    arr[..., :3] += rng.normal(0, 18, (256, 256, 1))
    save(arr, f"textures/gui/jumpscare_{name}.png")


def smiler_face(d):
    d.ellipse((50, 60, 100, 100), fill=(255, 255, 230)); d.ellipse((156, 60, 206, 100), fill=(255, 255, 230))
    d.ellipse((68, 72, 82, 90), fill=(0, 0, 0)); d.ellipse((174, 72, 188, 90), fill=(0, 0, 0))
    d.chord((20, 50, 236, 240), 15, 165, fill=(255, 255, 230))
    for x in range(30, 230, 18):
        d.line((x, 150, x, 236), fill=(10, 0, 0), width=4)
    d.line((26, 190, 230, 190), fill=(10, 0, 0), width=4)


def lurker_face(d):
    d.ellipse((40, 10, 216, 250), fill=(150, 148, 150))
    d.ellipse((70, 80, 115, 130), fill=(20, 20, 22)); d.ellipse((141, 80, 186, 130), fill=(20, 20, 22))
    d.ellipse((100, 170, 156, 230), fill=(10, 10, 12))


def nightmare_face(d):
    for _ in range(40):
        x, y = rng.integers(0, 256, 2)
        r = rng.integers(20, 70)
        d.ellipse((x - r, y - r, x + r, y + r), fill=(30, 10, 44))
    d.polygon([(50, 70), (115, 110), (55, 120)], fill=(200, 110, 255))
    d.polygon([(206, 70), (141, 110), (201, 120)], fill=(200, 110, 255))
    d.ellipse((70, 150, 186, 250), fill=(0, 0, 0))
    d.ellipse((90, 165, 166, 235), fill=(90, 20, 120))


jumpscare("smiler", (0, 0, 0, 255), smiler_face)
jumpscare("lurker", (30, 30, 32, 255), lurker_face)
jumpscare("nightmare", (8, 2, 12, 255), nightmare_face)

# Camera static frames (alpha comes from the shader)
for i in range(4):
    v = rng.integers(0, 256, (128, 128)).astype(float)
    v[rng.integers(0, 128, 6), :] = 255                      # bright streak lines
    fr = np.zeros((128, 128, 4))
    fr[..., 0] = fr[..., 1] = fr[..., 2] = v
    fr[..., 3] = 255
    save(fr, f"textures/gui/static_{i}.png")

# Parking Deep blocks
asp = tex((46, 46, 48), 7)
for _ in range(20):
    y, x = rng.integers(0, 16, 2)
    asp[y, x] += 25
save(asp, "textures/block/asphalt.png")
pa = tex((222, 210, 150), 8)
for _ in range(25):
    y, x = rng.integers(0, 16, 2)
    pa[y, x] = (60, 60, 60)  # worn paint
save(pa, "textures/block/painted_asphalt.png")
sl = tex((80, 50, 20), 3)
sl[2:14, 2:14] = (255, 170, 60); sl[4:12, 4:12] = (255, 205, 120)
save(sl, "textures/block/sodium_lamp.png")

# Hotel Vacancy blocks
hc = tex((120, 22, 28), 5)
for y in range(16):
    for x in range(16):
        if (x + y) % 8 == 0 or (x - y) % 8 == 0:
            hc[y, x] = (178, 140, 60)     # gold diamond lattice
save(hc, "textures/block/hotel_carpet.png")
hw = tex((96, 24, 32), 4)
for x in (3, 4, 11, 12):
    hw[:, x] = (150, 110, 50)
hw[11:16, :] = np.array((70, 44, 28)) + rng.normal(0, 4, (5, 16, 1))   # wood wainscot
hw[11, :] = (110, 76, 44)
save(hw, "textures/block/hotel_wallpaper.png")
wl2 = tex((110, 80, 30), 3)
wl2[3:13, 3:13] = (255, 214, 140); wl2[5:11, 5:11] = (255, 236, 190)
save(wl2, "textures/block/warm_lamp.png")

# TRC Supply Terminal
ts = tex((70, 74, 80), 3)
ts[0, :] = ts[15, :] = ts[:, 0] = ts[:, 15] = (40, 42, 46)
save(ts, "textures/block/terminal_side.png")
save(ts.copy(), "textures/block/terminal_top.png")
tf = ts.copy()
tf[2:9, 2:14] = (14, 30, 18)
tf[3, 3:7] = tf[5, 3:10] = tf[7, 3:8] = (90, 240, 120)    # text lines
tf[3, 9:13] = (255, 190, 60)                              # "TRC" label
tf[10:14, 3:13] = (40, 42, 46)                            # keypad
for x in range(4, 13, 2):
    tf[11, x] = tf[13, x] = (150, 150, 150)
save(tf, "textures/block/terminal_front.png")

# Items
pager = sprite([
    "................", "................", "....kkkkkkkk....", "...kmmmmmmmmk...", "...kgggggggmk...",
    "...kgGGgGgGmk...", "...kgggggggmk...", "...kmmmmmmmmk...", "...kmrmmmbmmk...", "...kmmmmmmmmk...",
    "...kmmmmmmmmk...", "....kkkkkkkk....", "................", "................", "................", "................"],
    {"k": (20, 20, 22, 255), "m": (50, 52, 56, 255), "g": (30, 70, 40, 255), "G": (110, 255, 140, 255),
     "r": (220, 50, 50, 255), "b": (180, 180, 190, 255)})
save(pager, "textures/item/deployment_pager.png")
folder = sprite([
    "................", "................", "..yyyy..........", "..yyyyyyyyyyyy..", "..ywwwwwwwwwwy..",
    "..ywllllllllwy..", "..ywwwwwwwwwwy..", "..ywllllllwwwy..", "..ywwwwwwwwwwy..", "..ywlllllllwwy..",
    "..ywwwwwwrrrwy..", "..ywwwwwwrRrwy..", "..yyyyyyyyyyyy..", "................", "................", "................"],
    {"y": (196, 160, 90, 255), "w": (236, 230, 214, 255), "l": (110, 110, 120, 255), "r": (180, 40, 40, 255), "R": (230, 80, 70, 255)})
save(folder, "textures/item/mission_briefing.png")
chit = sprite([
    "................", "................", "................", "................", ".oooooooooooooo.",
    ".oyyyyyyyyyyyyo.", ".oyykkykkykkyyo.", ".oyyyyyyyyyyyyo.", ".oyykkkkkkkyyyo.", ".oyyyyyyyyyyyyo.",
    ".oooooooooooooo.", "................", "................", "................", "................", "................"],
    {"o": (150, 110, 30, 255), "y": (240, 200, 80, 255), "k": (90, 60, 20, 255)})
save(chit, "textures/item/pay_chit.png")
dc_ = sprite([
    "................", ".....bbbbbb.....", "...bb.w..w.bb...", "..b..w.ww.w..b..", "..b.w..ww..w.b..",
    ".b..wwwwwwww..b.", ".b.w...ww...w.b.", ".b.w..wpww..w.b.", ".b..wwwwwwww..b.", "..b.w..ww..w.b..",
    "..b..w.ww.w..b..", "...bb.w..w.bb...", ".....bbbbbb.....", "....f..f..f.....", "....F..F..F.....", "....F.....F....."],
    {"b": (130, 90, 50, 255), "w": (220, 220, 230, 255), "p": (120, 200, 255, 255), "f": (90, 60, 40, 255), "F": (180, 180, 200, 255)})
save(dc_, "textures/item/dreamcatcher.png")
pills = sprite([
    "................", "................", ".....wwwwww.....", ".....wwwwww.....", "....kkkkkkkk....",
    "....koooooook...", "....owwwwwwo....", "....owllllwo....", "....owwwwwwo....", "....owllllwo....",
    "....owwwwwwo....", "....oooooooo....", "....oooooooo....", "....kkkkkkkk....", "................", "................"],
    {"w": (240, 240, 240, 255), "k": (150, 70, 20, 255), "o": (230, 120, 30, 255), "l": (120, 120, 130, 255)})
save(pills, "textures/item/calm_pills.png")


# ================================ v0.5: contracts & ranks gear ================================
PRO = [
    "................",
    "...........kkk..",
    "..........kLLLk.",
    ".........kLLLLk.",
    "........kLLLLk..",
    ".......kyLLLk...",
    "......kyyykk....",
    ".....kyyyk......",
    "....kyybk.......",
    "...kyyyk........",
    "..kyyyk.........",
    ".kyyyk..........",
    ".kyyk...........",
    "..kk............",
    "................",
    "................",
]
ppal = {"k": (20, 20, 22, 255), "y": (210, 160, 30, 255), "b": (40, 200, 90, 255), "L": (200, 206, 210, 255)}
save(sprite(PRO, ppal), "textures/item/pro_flashlight.png")
pon = sprite(PRO, dict(ppal, L=(255, 250, 200, 255)))
for (y, x) in [(0, 13), (0, 15), (1, 15), (2, 15), (0, 11)]:
    pon[y, x] = (255, 245, 170, 210)
save(pon, "textures/item/pro_flashlight_on.png")

save(sprite([
    "................", "......kkkk......", ".....kpppPk.....", "....kpPPpppk....", "...kppPkkPppk...",
    "...kpPk..kPpk...", "...kpk.pp.kpk...", "...kpk.pp.kpk...", "...kpPk..kPpk...", "...kppPkkPppk...",
    "....kpppPPpk....", ".....kPpppk.....", "......kkkk......", "................", "................", "................"],
    {"k": (30, 10, 50, 255), "p": (150, 70, 230, 255), "P": (220, 170, 255, 255)}),
    "textures/item/noclip_charge.png")
save(sprite([
    "................", ".......rr.......", "......rRRr......", ".......rr.......", "......kkkk......",
    ".....kmmmmk.....", ".....kmggmk.....", ".....kmggmk.....", ".....kmmmmk.....", ".....kmbbmk.....",
    ".....kmmmmk.....", ".....kmmmmk.....", "....kkkkkkkk....", "....kyyyyyyk....", "....kkkkkkkk....", "................"],
    {"k": (20, 20, 22, 255), "m": (70, 74, 80, 255), "g": (110, 255, 140, 255), "b": (200, 200, 200, 255),
     "r": (220, 40, 40, 255), "R": (255, 140, 120, 255), "y": (230, 180, 40, 255)}),
    "textures/item/extraction_beacon.png")
gaw = np.array(Image.open(os.path.join(ROOT, "textures/item/almond_water.png")).convert("RGBA"), float)
liquid = (gaw[..., 0] > 200) & (gaw[..., 1] > 180) & (gaw[..., 3] > 0)
gaw[liquid, :3] = (250, 205, 70)
gaw[(gaw[..., 0] > 190) & (gaw[..., 1] < 180) & (gaw[..., 3] > 0) & ~liquid, :3] *= 1.0
save(gaw, "textures/item/golden_almond_water.png")


# ================================ v0.6: mimics ================================
# Crate Mimic: the supply crate, but the stencil is a little wrong and a seam of teeth shows
cm = np.array(Image.open(os.path.join(ROOT, "textures/block/supply_crate_side.png")).convert("RGB"), float)
cm[6:10, 6:10] = (58, 74, 52)
cm[7, 7] = (150, 112, 68)              # stencil hole shifted: one pixel instead of a 2x2 square
cm[2, 3:13:2] = (226, 220, 200)        # tiny teeth along the lid seam
save(cm, "textures/block/mimic_crate_side.png")
# Door Mimic: the exit door, but the EXIT sign glows orange
dm = np.array(Image.open(os.path.join(ROOT, "textures/block/exit_door_top.png")).convert("RGB"), float)
green = (dm[..., 1] > 200) & (dm[..., 0] < 120)
dm[green] = (255, 150, 60)
save(dm, "textures/block/mimic_door_top.png")
# Wanderer Mimic: same cloak, but the eyes are pale and too wide
wm = np.array(Image.open(os.path.join(ROOT, "textures/entity/wanderer.png")).convert("RGBA"), float)
wm[10:13, 9:11, :3] = (235, 235, 225)
wm[10:13, 13:15, :3] = (235, 235, 225)
wm[11, 10, :3] = wm[11, 13, :3] = (10, 10, 10)
wm[15, 9:15, :3] = (70, 20, 20)
save(wm, "textures/entity/wanderer_mimic.png")


def crate_face(d):
    d.rectangle((20, 40, 236, 230), fill=(120, 86, 48))
    d.rectangle((20, 40, 236, 80), fill=(80, 56, 30))
    d.polygon([(20, 120), (236, 120), (236, 170), (20, 170)], fill=(30, 5, 5))
    for x in range(24, 236, 16):
        d.polygon([(x, 120), (x + 14, 120), (x + 7, 150)], fill=(240, 235, 215))
        d.polygon([(x, 170), (x + 14, 170), (x + 7, 142)], fill=(240, 235, 215))
    d.ellipse((60, 90, 90, 112), fill=(255, 200, 40)); d.ellipse((166, 90, 196, 112), fill=(255, 200, 40))


def door_face(d):
    d.rectangle((50, 10, 206, 256), fill=(80, 84, 88))
    d.rectangle((80, 30, 176, 70), fill=(40, 20, 10))
    d.text((92, 38), "EXIT", fill=(255, 150, 60))
    d.ellipse((60, 120, 196, 240), fill=(20, 0, 0))
    for x in range(66, 190, 14):
        d.polygon([(x, 130), (x + 12, 130), (x + 6, 160)], fill=(230, 225, 205))


def mimic_face(d):
    d.ellipse((50, 20, 206, 240), fill=(190, 160, 130))
    d.ellipse((75, 85, 120, 120), fill=(250, 250, 240)); d.ellipse((136, 85, 181, 120), fill=(250, 250, 240))
    d.ellipse((92, 96, 104, 110), fill=(0, 0, 0)); d.ellipse((152, 96, 164, 110), fill=(0, 0, 0))
    d.arc((70, 120, 186, 230), 10, 170, fill=(60, 0, 0), width=10)
    d.line((70, 170, 186, 170), fill=(60, 0, 0), width=6)


jumpscare("crate", (10, 6, 2, 255), crate_face)
jumpscare("door", (5, 5, 6, 255), door_face)
jumpscare("mimic", (8, 4, 4, 255), mimic_face)


# ================================ v0.7: new levels ================================
lk2 = tex((52, 96, 168), 4)
lk2[:, 0] = lk2[:, 15] = (30, 56, 110)
lk2[0, :] = lk2[15, :] = (30, 56, 110)
for y in (2, 4, 6):
    lk2[y, 4:12] = (26, 44, 90)          # vents
lk2[9:12, 12] = (200, 200, 205)          # handle
lk2[8, 6:10] = (210, 210, 215)           # number plate
save(lk2, "textures/block/locker.png")
cb = tex((34, 52, 40), 4)
cb[0:2, :] = cb[14:16, :] = cb[:, 0:2] = cb[:, 14:16] = (120, 84, 50)   # wooden frame
for (y0, x0, x1) in ((4, 3, 11), (6, 3, 9), (8, 4, 12), (10, 3, 7)):
    cb[y0, x0:x1] = (200, 205, 195)      # chalk writing
cb[11, 9:12] = (220, 220, 210)
save(cb, "textures/block/chalkboard.png")
pt2 = np.zeros((16, 16, 4))
pt2[..., :3] = np.array((255, 248, 236)) + rng.normal(0, 4, (16, 16, 1))
pt2[..., 3] = 170 + rng.integers(0, 50, (16, 16))
save(pt2, "textures/block/threshold_portal.png")


# ================================ v0.8: roadmap entities & items ================================
cw = biped_skin((40, 36, 34), (60, 54, 50), 7)       # Ceiling Watcher: soot-dark, long-limbed
cw[10:12, 9:11, :3] = cw[10:12, 13:15, :3] = (230, 225, 200)
cw[13:15, 9:15, :3] = (20, 10, 10)
cwe = np.zeros((64, 64, 4)); cwe[10:12, 9:11] = cwe[10:12, 13:15] = (255, 250, 220, 255)
save(cw, "textures/entity/ceiling_watcher.png"); save(cwe, "textures/entity/ceiling_watcher_eyes.png")

cm2 = biped_skin((92, 94, 100), (16, 16, 18), 4)      # Camera Man: grey suit, a camera for a head
cm2[8:16, 8:16, :3] = (18, 18, 20)
cm2[10:14, 10:14, :3] = (60, 60, 70)
cm2[11:13, 11:13, :3] = (200, 30, 30)                 # lens
cm2[0:8, 8:16, :3] = (24, 24, 26)
cm2[16:32, 16:40, :3] = np.array((70, 72, 78)) + rng.normal(0, 3, (16, 24, 1))
cm2[20:32, 19:21, :3] = (150, 20, 20)                 # red tie
cme = np.zeros((64, 64, 4)); cme[11:13, 11:13] = (255, 40, 40, 255)
save(cm2, "textures/entity/camera_man.png"); save(cme, "textures/entity/camera_man_eyes.png")

fc = biped_skin((222, 214, 204), (228, 220, 210), 4)  # Faceling: pale and completely faceless
fc[16:32, 16:40, :3] = np.array((60, 64, 74)) + rng.normal(0, 4, (16, 24, 1))   # plain clothes
save(fc, "textures/entity/faceling.png"); save(np.zeros((64, 64, 4)), "textures/entity/faceling_eyes.png")

save(sprite([
    "................", "................", "..kkkkkkkkkkkk..", "..kwwwwwwwwwwk..", "..kwllllllllwk..",
    "..kwwwwwwwwwwk..", "..kkkkkkkkkkkk..", "..kkggkkkkggkk..", "..kgkkgkkgkkgk..", "..kkggkkkkggkk..",
    "..kkkkkkkkkkkk..", "..kkkkkkkkkkkk..", "................", "................", "................", "................"],
    {"k": (24, 24, 26, 255), "w": (230, 226, 210, 255), "l": (190, 40, 40, 255), "g": (110, 110, 118, 255)}),
    "textures/item/vhs_tape.png")
save(sprite([
    "................", "......kkkk......", ".....kmmmmk.....", "....kmggggmk....", "....kmgGggmk....",
    "....kmgGGgmk....", "....kmggggmk....", "....kmmmmmmk....", "....kmrmmbmk....", "....kmmmmmmk....",
    "....kmmmmmmk....", "....kyyyyyyk....", ".....kkkkkk.....", "......kk........", "......kk........", "................"],
    {"k": (20, 20, 22, 255), "m": (66, 70, 76, 255), "g": (20, 60, 30, 255), "G": (110, 255, 140, 255),
     "r": (220, 50, 50, 255), "b": (90, 150, 255, 255), "y": (230, 180, 40, 255)}),
    "textures/item/trc_locator.png")


# ================================ v0.8: next-up entities & items ================================
fl = biped_skin((10, 10, 16), (14, 14, 22), 5)        # Flicker: an inky silhouette with a pale smear of a face
fl[10:13, 9:15, :3] = (40, 40, 50)
fle = np.zeros((64, 64, 4)); fle[11, 9] = fle[11, 14] = (240, 240, 210, 255); fle[13, 10:14] = (140, 140, 120, 200)
save(fl, "textures/entity/flicker.png"); save(fle, "textures/entity/flicker_eyes.png")

cc2 = np.zeros((32, 64, 4), float)                    # Carpet Crawler (quadruped layout): carpet-coloured, bald patches, teeth
cc2[..., :3] = np.array((130, 108, 62)) + rng.normal(0, 12, (32, 64, 1))
cc2[..., 3] = 255
for _ in range(30):
    y, x = rng.integers(0, 32), rng.integers(0, 64)
    cc2[y, x, :3] = (190, 150, 140)
cc2[11, 9:11, :3] = cc2[11, 13:15, :3] = (20, 20, 10)
cc2[14, 8:16, :3] = (230, 225, 210)
save(cc2, "textures/entity/carpet_crawler.png")

save(sprite([
    "................", "..........k.....", "..........k.....", ".........kk.....", "......kkkkkk....",
    ".....kmmmmmmk...", ".....kmggggmk...", ".....kmgGGgmk...", ".....kmggggmk...", ".....kmmmmmmk...",
    ".....kmbmbmmk...", ".....kmmbmbmk...", ".....kmbmbmmk...", ".....kmmmmmmk...", "......kkkkkk....", "................"],
    {"k": (20, 20, 22, 255), "m": (60, 64, 50, 255), "g": (30, 60, 30, 255), "G": (120, 255, 120, 255), "b": (120, 120, 110, 255)}),
    "textures/item/walkie_talkie.png")


# ================================ v0.9: swimmer, bellhop, mannequin ================================
sw = biped_skin((214, 222, 226), (226, 232, 236), 5)   # Swimmer: waterlogged-pale, hollow eyes, hair like weed
sw[0:8, 8:16, :3] = (40, 60, 50); sw[8:10, 8:16, :3] = (40, 60, 50)
sw[10:13, 9:11, :3] = sw[10:13, 13:15, :3] = (20, 30, 34)
swe = np.zeros((64, 64, 4)); swe[11, 9:11] = swe[11, 13:15] = (160, 230, 255, 255)
save(sw, "textures/entity/swimmer.png"); save(swe, "textures/entity/swimmer_eyes.png")
bh = biped_skin((150, 22, 26), (222, 196, 170), 4)     # Bellhop: red uniform, gold buttons, a too-wide smile
bh[0:8, 8:16, :3] = (150, 22, 26)                       # little red cap
bh[11, 9:11, :3] = bh[11, 13:15, :3] = (20, 20, 20)
bh[14, 8:16, :3] = (30, 10, 10); bh[13, 8, :3] = bh[13, 15, :3] = (30, 10, 10)
for y in (21, 24, 27):
    bh[y, 22, :3] = (230, 190, 60)
bhe = np.zeros((64, 64, 4))
save(bh, "textures/entity/bellhop.png"); save(bhe, "textures/entity/bellhop_eyes.png")
mq = biped_skin((232, 222, 204), (238, 228, 210), 3)   # Living Mannequin: smooth, blank, seams at the joints
mq[16:32, :, :3] -= 6
for y in (20, 26):
    mq[y, :, :3] -= 25
save(mq, "textures/entity/living_mannequin.png"); save(np.zeros((64, 64, 4)), "textures/entity/living_mannequin_eyes.png")
