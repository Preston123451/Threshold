# THRESHOLD

![THRESHOLD](THRESHOLD.png)

*A Backrooms mod for Minecraft (Fabric 1.21.1).*

> **Threshold Recovery Corp.** is hiring. You'll be sent into the Backrooms with a bodycam,
> a flashlight and a pager. Get footage. Get out. Get paid.
> TRC is not responsible for what follows you home.

## Screenshots

![THE THRESHOLD — the causeway, the plaza and the Door at sunset](docs/the-threshold.jpg)
*THE THRESHOLD: the final level. Walk the causeway, climb to the Door, escape.*

![THE THRESHOLD with Complementary Shaders - Unbound](docs/the-threshold-shaders.jpg)
*The same view with [Complementary Shaders - Unbound](https://modrinth.com/shader/complementary-unbound) — recommended.*

## How it plays

1. **Join a world** — you're issued a TRC kit: Field Briefing, Deployment Pager, flashlight, batteries, Almond Water and a Supply Terminal.
2. **Use the Deployment Pager** — hold still, and you're inserted into **Level 0**.
3. **Survive and explore** — find Exit Doors between levels, scavenge supply crates and filing cabinets, keep your sanity up, and get clear bodycam footage of anything you meet.
4. **Go deeper** — the levels go in order, each one stranger than the last. The only way out is through **Level !** at the very bottom. You're debriefed and paid in **TRC chits** for every level surveyed and every entity caught on tape.
5. **Spend your pay** at the Supply Terminal — batteries, Almond Water, Calm Pills, Dreamcatchers, gear.
6. **Sleep with one eye open** — after your first extraction, some nights a **Nightmare** comes for you. Kill it or survive until dawn. If it grabs you three times, you wake up back in the Backrooms.

Also: suffocating in a wall in the normal world has a small chance to noclip you in, and dying in the Backrooms doesn't get you out.

## Levels

You descend through the levels in order. Every level has its own landmark rooms.

| # | Level | What it's like |
|---|---|---|
| **0** | The Yellow Rooms | The endless maze. Two-storey atriums, flooded rooms, cubicle farms, abandoned offices. |
| **1** | The Warehouse | Cold concrete. Storage aisles, container yards, puddles. |
| **2** | Pipe Tunnels | Cramped and hot. Steam vents, holes in the floor, towering boiler rooms. |
| **3** | Parking Deep | An endless garage. Abandoned cars, stairwells to nowhere, collapsed ceilings. |
| **4** | Last Train | A flooded subway station. Vaulted tile halls, rails under still water, abandoned trains with their lights on. |
| **5** | Hotel Vacancy | Red-and-gold corridors, dark rooms, a grand lobby. Not every door leads to a room. |
| **6** | Static Office | An endless open-plan office. Cubicles, CRT monitors, glass conference rooms. |
| **7** | Closing Time | A dead two-storey mall. Escalators, fountains, skylights, mannequins in the windows. |
| **8** | Blue Hour | A school at dusk. Lockers, chalkboards, courtyards under a deep blue sky. |
| **9** | Overgrowth | An endless greenhouse under real sunlight. Glass roofs, glowing berry vines, canals with lily pads. |
| **10** | Research Facility | TRC's own abandoned site. Labs, servers, archives — and containment cells that aren't empty. |
| **11** | The Poolrooms | White tile, vaulted tunnels, pillar pools, skylights — and the Grand Natatorium. Nothing hunts you here. |
| **!** | Run | One long red corridor. Something is chasing you. |
| **?** | ??? | Some say there's something under the Grand Natatorium. |
| **∞** | THE THRESHOLD | A causeway across a sunset sea, under colossal arches. At the end, the Door. |

Every way down takes you one level deeper: **Exit Doors** (watch out for Door Mimics), **crouching against a wall**, or **falling through the floor**. Die, and you start over at Level 0. Walk through the Door at the end of THE THRESHOLD to truly escape.

## Entities

- **Stalker** — only moves while nobody is looking at it.
- **Smiler** — a grin in the dark that drifts through walls. Shine a flashlight on it.
- **Hound** — blind; hunts by sound. Don't sprint.
- **Lurker** — stands at the end of the hall. Attacks your mind, not your body.
- **Party Guest** — so happy to see you. Don't let it get too close.
- **Hollow** — the thing in Level !.
- **Wanderer** — a friendly survivor who trades.
- **Nightmare** — what followed you home.
- **Ceiling Watcher** — hangs from the ceiling. Don't stand still underneath it.
- **Camera Man** — only shows up in the camera's static. It's filming you too.
- **Faceling** — harmless, unless you shine a light in its face.
- **Carpet Crawler** — the carpet ripples. Keep moving.
- **Flicker** — the lights die as it gets closer. Pin it in your flashlight beam.
- **Swimmer** — lies on the bottom of the pools. Don't swim.
- **Bellhop** — "Your room is ready." Tip him.
- **Living Mannequin** — the mall's mannequins, closer every time you look back.

Expect the unexpected: **anomalies** strike at random — knocking from inside the walls, rooms that rearrange around you, lost time — and every so often a door doesn't lead where it should.
- **Mimics** — a player who isn't, a crate that bites, a door that lies, a Wanderer with the wrong eyes. Learn their tells.

## Sanity

Drains in the dark, near entities, and the longer you're down there. Recovers in light, in the Poolrooms, sitting in office chairs, with Almond Water and Calm Pills. Low sanity brings hallucinations: footsteps behind you, whispers, things that aren't there, and at zero, it starts to hurt.

## The job

Every deployment TRC hands you a **contract**. Complete it and extract for bonus chits and XP, and climb the ranks from Trainee to Site Lead to unlock better gear: Pro Flashlight, TRC Locator, Noclip Charge, Extraction Beacon, Golden Almond Water. Collect all **12 VHS tapes** to learn what TRC really wants.

## Controls

| Key | Action |
|---|---|
| **G** | Toggle the bodycam flashlight (any flashlight in your inventory) |
| **K** | Toggle camera static |
| **O** | THRESHOLD settings (also in Mod Menu) |
| Right-click Walkie-Talkie | Radio your position to teammates (their levels show on your bodycam) |
| Crouch against a wall | ...see what happens |

## Settings

Every camera effect can be turned off — press **O** in game (or use Mod Menu), or edit `config/threshold.properties`:

| Option | Default | What it does |
|---|---|---|
| `bodycam` | true | REC overlay, timestamp, battery readout |
| `filter` | true | Scanlines, tracking glitches, insanity vignette |
| `static` | true | Camera static that grows near threats |
| `customFog` | true | Coloured per-level fog (off = vanilla fog) |
| `cameraShake` | 1.0 | Handheld shake, 0 (off) to 3 |
| `jumpscares` | true | Full-screen jumpscare images (sounds still play) |

## Server settings (game rules)

| Rule | Default | |
|---|---|---|
| `thresholdSanityDrain` | 1.0 | Sanity drain multiplier |
| `thresholdNoclipChance` | 20 | % chance per suffocation hit to noclip in |
| `thresholdNightmares` | true | Nightmares after escaping |
| `thresholdBlackouts` | true | Random power cuts |
| `thresholdHardcore` | false | 3× noclip chance, 1.5× sanity drain, more entities |

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft **1.21.1**.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the THRESHOLD jar in your `mods` folder.
   Download: [GitHub Releases](https://github.com/Preston123451/Threshold/releases) · [Modrinth](https://modrinth.com/mod/threshold-backrooms) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/threshold)
3. Optional: [Mod Menu](https://modrinth.com/mod/modmenu) for the settings button.
4. Optional but highly recommended: [Iris](https://modrinth.com/mod/iris) + [Complementary Shaders - Unbound](https://modrinth.com/shader/complementary-unbound). THRESHOLD's levels look incredible with it.

Testing commands (cheats on): `/backrooms enter`, `/backrooms leave`, `/backrooms goto <level>`.

## Building

```
./gradlew build        # jar in build/libs/
./gradlew runClient    # dev client
python3 tools/check_assets.py   # verify sounds/textures/models line up
```

All textures and sounds are generated by `tools/gen_textures.py` and `tools/gen_sounds.py`.

## Credits

Inspired by the Backrooms — the internet's shared creepypasta about noclipping out of reality. All code, textures and sounds in this mod are original.

## License

All Rights Reserved. You may download and play THRESHOLD and include it in modpacks that link to an official download page. Do not reupload it or reuse its code or assets without permission.
