# THRESHOLD — Roadmap

*A Backrooms mod. You work for Threshold Recovery Corp. (TRC): they send you in with a bodycam, you get footage, get out, get paid — then survive the nightmares.*

Fabric, Minecraft 1.21.x. Check things off as they're done. Add ideas anywhere —
the **Ideas inbox** at the bottom is for anything not sorted yet.

---

## v0.1 — First playable (Level 0)
- [x] Project setup (Fabric, Gradle, dev client runs)
- [x] Level 0 dimension — endless yellow maze generator
- [x] Blocks: yellow wallpaper, moist carpet, ceiling tile, fluorescent light
- [x] Noclip entry: small chance when suffocating in a wall
- [x] Fog + darker sky, no natural mob spawns
- [x] Ambient fluorescent hum (loops, louder near lights)
- [x] Flickering lights (random lights turn off/on)
- [x] Almond Water item (drinkable)
- [x] One entity: the Stalker (follows you, stops when looked at)

## v0.2 — Survival
- [x] Sanity meter (HUD bar)
  - [x] Drains in darkness / when alone / near entities
  - [x] Almond Water restores it
  - [x] Low sanity: whispers, screen shake, fake footsteps, distortion shader
- [x] Flashlight + batteries
- [x] Supply crates with loot (spawn in rooms)
- [x] Lore notes / scraps of paper (random messages)
- [x] Death in the Backrooms → respawn in Level 0 (decided: you stay trapped)

## v0.3 — More levels
- [x] Level 1 — concrete warehouse, puddles, supply crates
- [x] Level 2 — hot narrow pipe tunnels, steam hazards
- [x] Level 37 "Poolrooms" — white tile, water, calm (no entities)
- [x] Level ! (Run For Your Life) — red-lit hallway chase
- [x] Level transitions: Exit Doors, falling through Level 2's floor, crouch-leaning into walls ("noclip again")
- [x] Exit back to the Overworld (end door of Level !, rare Poolrooms doors)

## v0.2 extras (added by request)
- [x] Insanity: hallucinated footsteps/whispers/shrieks, fake Stalker, heartbeat, vignette
- [x] Supply Crate + Filing Cabinet containers
- [x] Rare offices (desks, CRT monitors, office chairs you can sit in, filing cabinets) + lone chairs

## v0.4 — Entities
- [x] Smiler — glowing grin in dark areas, attacks if light goes out
- [x] Hound — fast chaser, hears sprinting
- [x] Hollow — the Level ! chaser (added in v0.3)
- [x] Lurker — faceless watcher; attacks sanity, creeps closer when you look away (Stalker already does the statue thing)
- [x] Party Guest — friendly until you hit it or let it get too close
- [x] Friendly wanderer / trader (trades Almond Water, batteries)
- [x] Entity sounds + jumpscares (toggleable: config/threshold.properties)

## v0.4b — THRESHOLD (added by request)
- [x] Name: THRESHOLD / Threshold Recovery Corp.
- [x] Bodycam: REC overlay, timestamp, battery readout, handheld camera shake
- [x] Flashlight on G (clipped to the bodycam: works from anywhere in inventory)
- [x] Optional camera static (K to toggle, or config)
- [x] Company: starter kit, Field Briefing, Deployment Pager sends you in
- [x] Debrief + pay chits for levels surveyed and entities caught on footage
- [x] TRC Supply Terminal shop (chits -> gear, Dreamcatcher, Calm Pills)
- [x] Nightmares: once you've escaped, one hunts you every night; 3 grabs = dragged back in
- [x] New levels: Parking Deep, Hotel Vacancy
- [x] Levels go in order (0 → 1 → 2 → Parking → Hotel → Poolrooms → ! → out), title card on arrival
- [x] Nightmares are rare (~1 in 5 nights)
- [x] Settings screen (O / Mod Menu): bodycam, filter, static, fog, shake, jumpscares
- [x] Published: GitHub (Modrinth/CurseForge pending tokens)
- [x] Headless gametests: ./gradlew runGametest
- [x] Contracts: one job per deployment (film / reach / recover / survive / survey), bonus chits + XP, shown on the bodycam
- [x] Ranks: Trainee → Field Tech → Recovery Specialist → Senior Specialist → Site Lead; unlock Pro Flashlight, Noclip Charge, Extraction Beacon, Golden Almond Water
- [x] Nightmares scale with escapes: likelier (15% → 35%), tougher, faster, grab twice instead of 3×, bring Smilers

## v0.7 — THE THRESHOLD update (added by request)
- [x] Levels go in order and are enclosed, with landmark rooms in every level
- [x] Level 0: Atrium, Flooded Room, Cubicle Farm · Level 1: Storage Aisles, Container Yard · Level 2: Boiler Room
- [x] Parking Deep: dividers, stairwells to nowhere, collapses · Hotel: grand Lobby · Level !: arches + red alcoves
- [x] New levels: Closing Time (dead mall), Blue Hour (school at dusk)
- [x] Finale: THE THRESHOLD — causeway over a sunset sea, colossal arches, floating cubes, beacon-lit Door. Escaping lifts the haunting.
- [x] Blackouts (my addition): the power dies around you and something comes in the dark
- [x] Level preview renderer in the test suite (floor plans + sections of every level)

## v0.5 — Polish
- [x] Custom textures for everything (no placeholders)
- [ ] Sound design pass (hum, distant footsteps, buzzing, echoes)
- [x] Config: client options (O) + game rules for sanity rate, noclip chance, nightmares, blackouts
- [x] Advancements (every level, paychecks, promotions, mimics, the finale)
- [ ] Multiplayer testing
- [x] Mod icon + description, released on GitHub / Modrinth / CurseForge

---

## v0.6 — Mimics
- [x] Player Mimic — copies a player's skin + name, walks like them, turns hostile when close
- [x] Voice Mimic — replays sounds you made (doors, footsteps, eating) from the wrong direction
- [x] Wanderer Mimic — looks like the friendly trader, but its eyes don't blink / it doesn't cast light
- [x] Item Mimic (Crate Mimic)
- [x] Exit Mimic (Door Mimic, throws you back a level)
- [x] Mimic tells: subtle giveaways (stiff walk, no footstep sound, wrong name color) so careful players can spot them

## v0.7 — New entities
- [x] Flicker — eats the light around it; only hurts you in the dark; frozen by a flashlight beam; lights flicker harder as it gets close
- [x] Carpet Crawler — a lump under the carpet that bursts out when you stand still, bumps along under the floor
- [x] Faceling — faceless drifter
- [x] Camera Man — follows you at a distance, only visible through the camcorder
- [x] Ceiling Watcher — hangs in missing ceiling tiles, drops on players who stand still
- [x] Static Hound (Hounds hunt in packs)

## v0.8 — Custom levels (original)
- [x] Level "Blue Hour" — endless empty school hallways at dusk, lockers, distant bell
- [x] Level "Parking Deep" — infinite parking garage, car alarms, sodium lights (one floor for now)
- [x] Level "Closing Time" — dead mall, dark storefronts, escalators going nowhere, muzak
- [x] Level "Hotel Vacancy" — carpeted hotel corridors, dark rooms, some doors lead to other levels
- [x] Level "Static Office" — cubicle farm, CRT monitors
- [x] Level "Drained" — empty pool complex (secret)

## v0.9 — Footage-inspired levels (YouTube found-footage style)
Original designs inspired by the general look of popular Backrooms videos — not copies of any one series.
- [x] Found-footage overlay (scanlines, timestamp, REC dot, tracking glitches) — built into the bodycam
- [x] Research Facility (Level 8) — labs, servers, archives, occupied containment cells — sterile corridors, glass observation rooms, abandoned lab equipment, warning signs
- [x] Office complex level (Static Office)
- [x] Classic pool rooms (Poolrooms rebuilt: vaulted tunnels, pillar pools, Grand Natatorium)
- [x] Red-light chase corridor (Level !, now with arches and alcoves)
- [x] "Tape" collectibles (12 VHS tapes with lore, TRC bounty)
- [x] Bodycam boot-up sequence on your first deployment

## Later / maybe
- [ ] More levels (Level 3 electrical station, Level 4 office, Level 6 lights out, Level 11 city, Level 974 kitty)
- [ ] Backrooms "M.E.G." base / safe zone with NPCs
- [x] TRC Locator — glitchy exit finder (can't tell a Door Mimic from a door)
- [x] VHS camcorder filter mode (the bodycam filter)
- [ ] Craftable Backrooms blocks for building in the Overworld
- [x] Hardcore mode (/gamerule thresholdHardcore)

## Next up (ideas)
- [x] Carpet Crawler — a lump under the carpet that bursts out when you stand still
- [x] Flicker — eats the light around it; only hurts you in the dark; frozen by a flashlight beam
- [x] Level "Static Office" (Level 5) and secret level "Drained" (down the Natatorium's drain)
- [x] Research Facility (Level 8) — labs, servers, archives, occupied containment cells
- [x] Co-op: Walkie-Talkie (teammates' level + distance on the bodycam, radio your position)
- [ ] Co-op: shared contracts, revive a downed teammate
- [x] Secret level reached through the Grand Natatorium's drain
- [ ] Multiplayer playtest

## v0.9 — Unpredictable (added by request)
- [x] Anomalies: knocking, rooms rearranging, lost time, gifts, doubles, watchers
- [x] Wrong-turn doors (7% of exits lead somewhere else)
- [x] New levels: Last Train (flooded subway), Overgrowth (sunlit greenhouse)
- [x] New entities: Swimmer, Bellhop (tip him!), Living Mannequin
- [x] Shader-friendly: glowing pool floors, buoys, floating stained glass, light pillars at THE THRESHOLD
- [x] Super-rare Poolrooms relics adrift at THE THRESHOLD

## Later ideas
- [ ] A "deep end" boss in Drained
- [ ] Daily TRC bulletin with a rotating bonus contract
- [ ] Bodycam photo mode (save a still with the HUD burned in)
- [ ] Player-built safe rooms that keep entities out

## Ideas inbox
<!-- dump new ideas here, sort them later -->
- 
