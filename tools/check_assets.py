"""Sanity-checks resources against the code before launching. Run: python3 tools/check_assets.py
Catches: unregistered sound events, missing .ogg files, missing textures, items/blocks/entities
without models or names. Exits 1 if anything is wrong."""
import glob
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(__file__), "..")
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "backrooms")
D = os.path.join(RES, "data", "backrooms")
JAVA = os.path.join(ROOT, "src", "main", "java")
problems = []

java = ""
for f in glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True):
    java += open(f).read()

# Sounds
registered_sounds = set(re.findall(r'SoundEvent \w+ = register\("([^"]+)"\)', java))
sounds = json.load(open(os.path.join(A, "sounds.json")))
for key, entry in sounds.items():
    if key not in registered_sounds:
        problems.append(f"sound event '{key}' in sounds.json is not registered in ModSounds")
    for s in entry["sounds"]:
        name = s["name"] if isinstance(s, dict) else s
        path = os.path.join(A, "sounds", name.split(":")[1] + ".ogg")
        if not os.path.exists(path):
            problems.append(f"missing sound file {path}")
for key in registered_sounds:
    if key not in sounds:
        problems.append(f"registered sound '{key}' has no sounds.json entry")
for f in glob.glob(os.path.join(D, "worldgen", "biome", "*.json")):
    for ref in re.findall(r'"backrooms:([a-z0-9_.]+)"', open(f).read()):
        if ref not in registered_sounds and "." in ref:
            problems.append(f"{os.path.basename(f)} references unregistered sound '{ref}'")

# Models -> textures
for f in glob.glob(os.path.join(A, "models", "**", "*.json"), recursive=True):
    for ref in re.findall(r'"backrooms:((?:block|item)/[a-z0-9_]+)"', open(f).read()):
        if "/models/" not in f or not os.path.exists(os.path.join(A, "textures", ref + ".png")):
            if not os.path.exists(os.path.join(A, "models", ref + ".json")):
                problems.append(f"{os.path.relpath(f, A)} references missing texture/model {ref}")

# Registered names -> item models + lang
lang = json.load(open(os.path.join(A, "lang", "en_us.json")))
blocks = set(re.findall(r'Block \w+ = register\("([a-z0-9_]+)"', java))
items = set(re.findall(r'Item \w+ = register\("([a-z0-9_]+)"', java))
items |= {f"{n}_spawn_egg" for n in re.findall(r'egg\("([a-z0-9_]+)"', java)}
entities = set(re.findall(r'EntityType<\w+> \w+ = register\("([a-z0-9_]+)"', java))
for b in blocks:
    for need in (f"blockstates/{b}.json", f"models/item/{b}.json"):
        if not os.path.exists(os.path.join(A, need)):
            problems.append(f"block {b}: missing {need}")
    if f"block.backrooms.{b}" not in lang:
        problems.append(f"block {b}: missing lang name")
for i in items:
    if not os.path.exists(os.path.join(A, "models", "item", i + ".json")):
        problems.append(f"item {i}: missing item model")
    if f"item.backrooms.{i}" not in lang:
        problems.append(f"item {i}: missing lang name")
for e in entities:
    if f"entity.backrooms.{e}" not in lang:
        problems.append(f"entity {e}: missing lang name")
for tex in re.findall(r'id\("(textures/[a-z0-9_/]+\.png)"\)', java):
    if not os.path.exists(os.path.join(A, tex)):
        problems.append(f"code references missing {tex}")
for name in re.findall(r'new StalkerRenderer<>\(ctx, "([a-z_]+)"', java):
    for suffix in ("", "_eyes"):
        if not os.path.exists(os.path.join(A, "textures", "entity", f"{name}{suffix}.png")):
            problems.append(f"missing textures/entity/{name}{suffix}.png")

# Dimensions -> types / biomes / generators
for f in glob.glob(os.path.join(D, "dimension", "*.json")):
    lid = os.path.basename(f)[:-5]
    for need in (f"dimension_type/{lid}.json", f"worldgen/biome/{lid}.json"):
        if not os.path.exists(os.path.join(D, need)):
            problems.append(f"dimension {lid}: missing {need}")
    if f'id("{lid}"), ' not in java:
        problems.append(f"dimension {lid}: no chunk generator registered")

if problems:
    print("\n".join("✗ " + p for p in problems))
    sys.exit(1)
print(f"✓ assets OK ({len(registered_sounds)} sounds, {len(blocks)} blocks, {len(items)} items, {len(entities)} entities)")
