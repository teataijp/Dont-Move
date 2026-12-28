# Progress and acceptance record

## 1.6.3

Ghosts hear the living as well as each other, at the usual distance and through the same walls. The living still neither hear nor see ghosts. Nearby voices are almost free of echo; the room comes in with distance.

## 1.6.2

- A heard player is shown to the creature in their own skin, through walls, until the pulse fades (was a flat blue shape).
- See-through items: the overlap pass of 1.4.0 read the height of non-square item textures wrongly and lifted solid faces off their bodies. Fixed, item models rebuilt; `tools/assets/noholes.py` now looks at every model from 74 sides.
- Heartbeat, frightened and wounded breathing removed; the tension layers lost their low thuds and the swelling sub that could pass for them. Out-of-breath after a run stays.

## 1.6.1

All 42 alien events rebuilt around the owner's reference recordings: no pitched bone knocks, growl, tearing and weight instead. Ranges unchanged, levels 1 to 2.5 dB up.

## 1.6.0

All sounds redesigned (`docs/sound/BRIEF.md`, `tools/assets/audiolib/hd_*.py`), dynamic sound layer (`audio/dynamic`, `audio/client`), crawling in ducts now sounds like sheet metal.
Checks: 1,186 files decoded and inspected; server suites round, scenario, alien, body, task, item on Nova (`item/T09-ownership` failed once and passed twice alone), audio on the first map, whose positions it uses; client tours sound (recorded), nova, tasks, fight. Nobody has listened to the result with ears: levels rest on measurements.

## 1.2.0

Second map Asterion II (`core/Plan`, `station/deck`), chosen in the lobby settings; the first map is block for block unchanged (`Wheel*` builders). `core/Layout` holds the floor plan of the map in play and everything that needs geometry asks it. A change of map, and every server start, compares the authored chunks with the template, so worlds from older versions are brought up to date.
Owner's rule changes: eliminating every alien no longer ends a round (section 01 said it did), only finished jobs, no living citizen, or the clock; the end fades to black, names the winners, then shows the results. H raises the hands and drops the held item. The world itself no longer bobs with the walk, only the hand, so station and planet stand still together.
Checks: layout audit 0 violations on both maps including an airtight test of the ship; server fixtures on both maps; client tour `tour/ship`.

## 1.1.0

Turning 3D map, sky independent of view bobbing, ball racks aligned, 70 % knockdown for light objects thrown at a head (heavy ones always knock down), settings on C and drop/throw on Q (new binding ids, so saved options do not keep the old keys), vent passage reworked in `alien/VentPath` (both sides compute the same bend over the rim), grates drawn only from below.
Tests: all server fixtures pass; client tours lobby, items, fight and vents pass. `docs/design/Asterion-layout-proposal.png` is a PROPOSAL and waits for the owner's approval; it would replace the 13 vents, the open arches and the open atrium of the specification. Sources in `tools/layout`.

## 1.0.0


Build under test: commit `1af122b`, NeoForge 21.1.268, Stalker 1.0.0 and Ragdollified 1.2.2 (hashes match `docs/design/Build-inputs.txt`), Zarith 0.4.0, GeckoLib 4.9.6, Simple Voice Chat 2.6.22.

Evidence types: **server** = real dedicated server with simulated players through the real login path (154 fixtures pass, plus restart and ordinary-world runs). **client** = two real game clients on GitHub run 51071040598, software rendering, scripted, screenshots reviewed. **unit** = pure logic tests. Nobody has yet played this build with real people, microphones or GPUs.

| ID | Status | Evidence and limits |
|---|---|---|
| T01 | Passed | server, client. Preset exists, ordinary world untouched (`ordinary/untouched`) |
| T02 | Partly passed | server, client: Clapper transition, real Jolt ragdoll with recovery, custom shading. Voice occlusion only by model and by injecting real Opus packets on the server |
| T03 | Passed | server, unit (10,000 draws) |
| T04 | Passed | server |
| T05 | Passed | server |
| T06 | Passed | server, unit |
| T07 | Passed | server with simulated players; transformation denied at 1,199 and allowed at 1,200 |
| T08 | Passed | server, client. No sight line from the pad in 745,000 rays |
| T09 | Passed | server, client |
| T10 | Passed with a limit | server: 252 random throws, listed situations, delayed bursty packets. client: recovery error 0.000 blocks at 0, 80 and 180 ms for slides, and for a real alien throw. Every listed obstacle has not been repeated on real clients with latency |
| T11 | Passed | server |
| T12 | Passed | server, client |
| T13 | Passed | server, unit |
| T14 | Partly passed | unit, server. Never listened to by a person |
| T15 | Partly passed | server: no delivery after death, no group bypass, no leak between audiences. Real playback not heard |
| T16 | Passed | server, unit |
| T17 | Passed | server, unit (4,000 seeds), client films all 16 |
| T18 | Passed | server |
| T19 | Passed | server flood fill of the deck, 13 vents, map |
| T20 | Mostly passed | server, client: all seven activities. Pictures reviewed on the Performance preset; the other three only in the offline harness |
| T21 | Passed | server, client |
| T22 | Passed with simulated players | server: 6, 8 and 12 players, 20 rounds in a row, memory 231 MB after round 2 and after round 20 |
| T23 | Not run on real hardware | Server tick about 3 ms median, 8 ms at the 95th percentile. No GPU frame rate has been measured |
| T24 | Partly passed | Packaged and documented. A fresh install by a person is still to do |

## Version 1.3.0, Asterion Prime

Third map: 24,400 square blocks of floor against 10,000 on Asterion II, 30 vents, seven tunnel stairs, 15 bridges and two carriages. Both older maps are block for block unchanged. Layout checks: 0 violations, airtight. Server fixtures on the new map (layout, vents, reset, hazards, moving parts, 16 jobs, aliens, round rules, scenarios with 20 rounds in a row) and the client tour with two carriage rides passed. The fight tour, on the first map, failed twice at climbing one pillar in Cargo and then passed; the same intermittent failure exists since 1.2.0. Not measured: frame rate on real graphics cards, and a round with real people.

## Version 1.4.0, Asterion Nova

Fourth map: 9,340 square blocks of floor on one walkable level, 13 rooms, a bent boulevard, five bridges, 29 vents (one or more in every space). The carriage is closed scenery. Overlapping surfaces: `tools/preview/flicker.sh` reports 0 on all four maps (blocks, signs, clocks, and machines at three moments); `tools/assets/noflicker.py --check` reports 0 in 856 models. Some machine parts that swing through each other can still touch for an instant. Layout audit: 0 violations on all four maps; Asterion Nova is airtight. Server fixtures on the new map passed: nova, task, alien, round, scenario, item, body, station. Two start marks one block apart were found there and fixed. station, ship and prime passed on their own maps. Client tours nova, lobby, ship, prime and tasks passed. The fight tour was not run again. Not measured: frame rate on real graphics cards, and a round with real people.

## Version 1.4.1, Asterion Nova as an open plan

Every room of the fourth map redesigned: partitions, hedges, back rows, inner rooms and most free-standing pieces removed; one landmark per room stays, furniture stands in small groups on the walls. Solid blocks between floor and ducts 11,419 before, 5,425 now; floor free of furniture 71% before, 87% now. Audit 0 violations, 0 overlapping surfaces on Asterion Nova. Server fixtures passed on it: nova, task, alien, round, scenario. The other three maps are unchanged. Not measured: how the longer sight lines shift the balance between crew and aliens with real people.

## Version 1.5.0, two maps

Asterion II and Asterion Prime are removed with their code, fixtures, tours and pictures (about 7,900 lines). Asterion Nova is map 1 and the default, Asterion is map 0; both are block for block what they were (hash over blocks, marks, vents, hazards and crane compared before and after). Records from before 1.5.0 open on Asterion Nova. Audit 0 violations and 0 overlapping surfaces on both.

`docs/COMPLIANCE.md` lists sections 01 to 07 requirement by requirement.

## Open risks, most useful first

1. A real session with 6 or more people: voice levels, hunting by sound, balance and movement feel.
2. Frame rate on real graphics cards. If it is low, use Pause, Visuals, Performance.
3. Sodium, Iris and Essential were not available for testing. The visual effects switch themselves off when an Iris shader pack is active.
4. Creature climbing: holding only forward stops under some overhangs; steer around them.

## Reproduce

`docs/TESTING.md`. Server: `tools/build.sh && tools/server.sh all 3000`. Client: write `tour/lobby,tour/tasks,tour/items,tour/fight <time>` into `.github/client-run` and push.
