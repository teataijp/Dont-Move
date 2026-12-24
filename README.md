# Don't Move

Social deduction and creature horror aboard **Asterion**, a luxury orbital station. Two maps to choose from. NeoForge, Minecraft Java 1.21.1, best with 6 to 8 players, 12 maximum.

Citizens finish every shared job before the clock runs out. Eliminating the aliens helps, but the jobs still have to be done. Aliens look like everyone else until they transform into **The Clapper**, which cannot see people who stay silent. They win by eliminating every citizen or running out the clock.

## Install (every player and the server)

| Mod | Version |
|---|---|
| Minecraft / NeoForge | 1.21.1 / 21.1.209 or newer (tested on 21.1.268) |
| `dontmove-neoforge-1.21.1-1.6.1.jar` | this repository |
| Stalker | 1.0.0, the build in `docs/design/Build-inputs.txt` |
| Ragdollified | 1.2.2 |
| Zarith | 0.4.0 |
| GeckoLib | 4.9.6 |
| Simple Voice Chat | 2.6.22 |

The other mods are not bundled. Never install the `-dev` jar in a real game.

**Single player host / LAN / Essential:** Create New World, then World Type **Don't Move**. Minecraft shows its usual one-time "experimental settings" notice for custom worlds; continue.

**Dedicated server:** in `server.properties` set `level-type=dontmove\:asterion` before the first start, `view-distance` 8 or more, and open the voice chat UDP port (24454 by default).

## Play

1. Everyone arrives in the shuttle. In the shuttle, V opens the voice chat setup. The first person to join is the host.
2. The host presses **C** for settings, presets, the roster and **Start**. The first tab picks the map: **Asterion Nova**, the default: wide open rooms round an uneven hall and a bent boulevard, everything on one level, 29 vents with one in every room and passage; or **Asterion**, the wheel: twelve rooms around one great hall. The station outside the windows is exchanged at once, no new world needed.
3. Roles are revealed privately. The round starts in the Central Atrium.
4. Hold **Tab** for the map, the jobs and the clock. At least one job always needs three living people.

| Key | Human | Creature |
|---|---|---|
| WASD, Ctrl, Shift, Space | Move, sprint (loud), sneak and whisper, jump | Move, sprint, crawl, attach to or leave a surface |
| Left click | Use or fire the held item | Claw. Hold to lunge |
| Right click | Pick up, operate, point. Hold with a gun to aim | Grab. Left click then throws |
| Wheel | Switch between your two slots | |
| Q | Tap to drop, hold and release to throw | |
| H | Hands up. You drop what you hold; H again, or using your hands, lowers them | |
| Z | Go limp. Space gets you up where you landed | |
| V / E | Aliens only: transform / enter a ceiling vent | Change back / enter a vent |
| F / R | | Listen / tail stab, hold to sweep |
| A, D alternately | Break out of a grab | |

Everything can be rebound under Controls, "Don't Move". Pause menu: **How to play** and **Visuals** (four quality presets, camera shake).

## The 16 jobs

| Job | Where | How |
|---|---|---|
| Chemical Synthesis | Laboratory | Read the formula, add 5 mL doses, fill a flask, analyse it, send the approved flask |
| **Reactor Cooling** (3 people) | Reactor | Fit three cartridges by mark, then three people each hold a valve in the green band for 5 s |
| Power Distribution | Engineering | Pull each cable to the socket with the same symbol, then throw the breaker |
| Food Preparation | Cafeteria | Read the ticket, cook into the green zone, stack bottom to top, serve |
| Cargo Management | Cargo | Match serial, stripe and hazard, carry each crate to its pad |
| Biological Analysis | Medical | Balance equal weights opposite each other, spin, confirm the slide that matches the picture |
| Greenhouse Maintenance | Hydroponics | Set water, light and nutrients from the species card, harvest |
| Communications Repair | Communications | Match the wave with three dials, then key in the receiver's code |
| Waste Processing | Waste | Sort the belt into matching bins and pull the lever, which also clears jams |
| Navigation Calibration | Command | Turn the rings, outermost first, until every planet sits in its gate |
| Battery Charging | Life Support | Charge cells, take them while full, fit them by mark |
| **Pressure Regulation** (3 people) | Life Support and Engineering | One person reads two targets aloud while two others hold those pressures for 3 s |
| Object Assembly | Engineering | Follow the blueprint 1 to 4, then drive the fastener |
| Station Cleaning | Varies | Hold the scrubber on every glowing patch |
| Aquarium Maintenance | Lounge | Swap the filter, set the temperature, feed the listed portions |
| **Directional Calibration** (2 people) | Communications | One stands on the pad, the other calls the arrows from behind the divider |

## Build and test

## Sound

Every sound is synthesised from the recipes in `tools/assets/audiolib` (`python3 tools/assets/audio.py`); the alien is built from five reference recordings supplied by the owner, which are not in the repository (its finished files are). On the station Minecraft's own sounds stay silent.
The dynamic layer (`audio/dynamic`, `audio/client`) follows only what a player has really seen, heard or felt: tension layers and stings, heartbeat and breath, distant events of the station that everyone hears together, room character, distance and walls. Levels are in `Levels.java`; the tension music follows the Music slider, rooms and station the Ambient slider. `atmosphere` in `config/dontmove-visuals.json` (0 to 1.5) scales the layer.

`docs/TESTING.md` explains the server fixtures and the scripted real-client tour. `docs/PROGRESS.md` records the acceptance tests honestly, including what has not been verified. `TEAM.md` is the code contract. All art and sound is generated by the scripts in `tools/assets`.
