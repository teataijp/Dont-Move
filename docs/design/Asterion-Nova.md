# Asterion Nova: design brief

> **Changed in 1.4.1: open plan.** The owner found the first build far too crowded. Where this brief asks for density, cover, sub-areas or layered dressing, it no longer applies. Now: clear floors and long sight lines; one landmark per room; no partitions, hedges or back rows; furniture only in small groups on the walls (`NovaOpen.group`), with bare wall between them. The rules on one level, flicker, jobs, hazards and vents stay.

The owner loves the three existing maps and asks for a fourth: parts of all three, about as big as the first, **not symmetrical**, built by "an elite swarm". His rules for this one, word for word: "Make absolutely sure that there are no overlapping textures in any blocks or pieces that cause texture flashing. Also, make sure that blocks are not overlapping." and "make sure that there is only one level to this and any other levels are purely for visuals and do not have connectors for players to reach them".

The plan is fixed in `core/Nova.java` (picture: `docs/design/Mixed-map-plan.png`, look first): a round hall with four fan-shaped rooms on its west side, straight rooms along a bent boulevard ("The Bend") in the east, five little bridges over open space. `Frame.java` builds floors, walls, windows, doorways, ceilings, roofs, keel. `Ducts.java` (29 grates, every room and bridge has one) and `Tram.java` (one closed carriage on a beam at y 67 along the Bend into the hall, scenery only) are done. Do not change those or any shared file; if something blocks you, report it.

## The two hard rules
1. **One level.** Players stand on the main floor (feet y 64) and on ordinary furniture, never higher than y 66. No stairs, ladders, ramps, galleries that can be reached, sunken floors deeper than one block, lofts or platforms you can hop onto step by step. Upper storeys, balconies, windows of other flats, catwalks and terraces are welcome as **pictures**: the creature can climb walls, so every such ledge must also be closed off (glass front, dense planting, railings filled in, or shallower than 3 blocks): no 3x3 patch of open floor with headroom above y 66. The audit checks both ("another level reached", "open upper floor"). The ship's versions of your rooms use stairs and galleries: re-imagine those parts on the floor.
2. **No flicker, no overlap.** Run `MAP=3 tools/preview/flicker.sh` (about a minute; add `x0,z0,x1,z1` to see only your area) after every larger step; it must print nothing for your rooms. It finds faces on the same plane that overlap, at three moments of the clock. In your moving machines keep any two faces that look the same way at least 0.02 blocks apart, let boxes of different size meet instead of sharing a side, and never let a machine poke into a room block; also think about moments the check does not sample. The space of door signs and clocks is reserved (`put` refuses it): keep their view free too.

## Character
Not symmetrical anywhere: off-centre landmarks, uneven bays, diagonal paths, things of different size and height answering each other. It is compact, so density and detail count: every room a memorable place with one landmark seen from its main door, three or more distinct sub-areas on the floor, layered ceiling and light, dressing down to the last shelf, cover that breaks sight lines (nobody sees a whole room from one door), and at least two ways round. Take a hint of all three maps: the first one's cosy round warmth, the second one's crafted ship detail, the third one's monumental pieces and lit bands. Quality bar: `docs/previews/` and the code of the other maps, and then better. Reuse techniques, not layouts.

## Your job
Fill your rooms in your own files only. Every job, hazard and machine of the ship's version of your room must be present (same task anchor names, same hazard names, kinds, damage and timings; ship files: `Concourse`, `Bow`, `West`, `Wards`, `Works`). Jobs stand on the main floor as always. Add new ideas, among them the moving set pieces reserved for you in your `MeshNova*.java` (set `bounds` honestly, under about 1,400 quads each; study `Meshes.java` for the pen; machines are pure functions of the clock and never solid, give them a solid base).

## Drawing
World coordinates, x east, z south, main floor feet y = `F` = 64 (floor block 63), galleries feet y = `UP` = 70 (floor block 69). `Frame.map.zones` holds the zones. Create one `View v = new View(d, Room.X, "<prop area>")` per room and draw through it; it refuses overlaps and reports them. Read `View.java` completely, it has furniture, stairs (`flight`), `walkway`, `rails`, `screen`, `divider`, `tree`, `container`, `task`, `area`, `hazard`, `machine`, `floors`, `ceiling`. Block names: `src/main/resources/dontmove_station/blocks.json` (keys). Room keys: atrium command comms lab medical engineering reactor life waste cargo cafeteria hydro lounge. Colour blocks exist per key: wall_ panel_ floor_ floor2_ inlay_ strip_ screen_ neon_ rug_ banner_ sofa_ counter_ console_ monitor_ rack_.
Draw order inside a room: structure (levels, screens, big landmark) → `task`/`area`/`reserve` → furniture → dressing → `floors`/`ceiling`.

Prop areas (first argument of props): atrium `dressing`, command `command`, comms `office`, lab `lab`, medical `medical`, engineering reactor life waste cargo `engineering`, cafeteria `cafeteria`, hydro `dressing`, lounge `recreation`.

Everything above also needs to know: ceilings are at `F + ceiling` of the zone; `v.up` fills to y 103; `Tram` carriages sweep x (or z) within 1.45 of the beam centre between y 68 and 72, keep that free, and stairs, screens and tall furniture off the beam (y 67) itself. Under a beam there are 3 clear blocks.

## Rules the checks enforce
- Ducts are sealed boxes at y 72 to 75 and run through rooms (`plan_duct`). You may not touch them; make them look intended (hangers, trims below, cable trays beside them). Grates are 3x3; the 3x3 column below each stays free from the floor to y 71, and nothing dangerous within 3.4 blocks of it. No walkway under a grate.
- Task anchors: `v.task(name, x, z, facing)` = clear 2x2 plus a clear 2x2 for the user, at F. Keep them apart, out of sight of the doors where you can (backs to the room is good for drama), never needing a hazard crossing. `v.area(14, x, z)` one open 3x3 per room (not the atrium), with open floor within 2 to 6 blocks around it for cleaning patches.
- Task equipment is placed on the anchors by the game, so leave them empty; dress around them.
- Hazard volumes stay over 0.9 from any task user's standing place and always have a way around.
- At least 6 weapon spots and 20 prop spots per room, more in big ones, on real surfaces and reachable (within 3 blocks of an eye, not through a wall). Use `shelf`, `drawers`, `counter`, `weapon`, `prop`.
- Sitting height, tables and counters at believable scale. No floating blocks. Plants need planters.
- Everything is one template: no block may depend on randomness other than `v.rnd`.

- The game sends the whole map to weak computers: prefer full blocks and existing decor over thousands of tiny ones, and never fill a volume nobody can see.

- Ducts hang at y 72 to 75 through all rooms, 5 wide. Dress them as intended beams. Bridges are tiny and wholly under a grate: keep their floor clear and work with walls, glass, ceiling and light.

## Working
You have your own git worktree. `export MAP=3` in every shell. Build and look, many times: `MAP=3 SKIP=1 tools/preview/deck.sh plan@x,z,size "x,z>x,z" "x,z,y>x,z,y" roomname` (views in `tools/preview/shots.py`; the first run without SKIP=1). It prints PROBLEM lines: finish with none for your rooms. Then `MAP=3 tools/preview/audit.sh`; it needs spawn marks to run fully, so while the hall is empty add 12 temporary ones in a scratch copy or judge the lines you get. Fix every line that concerns your rooms.
The machine has two cores shared by nine designers: two to four views per run, never the game server or the full unit suite, no waiting loops. Keep scratch files in your worktree's `out/`, not in `/tmp`.
View your pictures with the Read tool and be your own harshest critic: at least five rounds of look, list what is weak, improve. Check from every door, from the middle, and the plan.
Commit to your branch with small commits. Never push. Never start further agents. Never touch files outside your list. Final report under 20 lines: what is in each room, new ideas, open problems, unsure anchors, and the last flicker result for your area.

## Who does what
| Files | Rooms | Notes |
|---|---|---|
| `NovaHall.java`, `MeshNovaHall.java` (`heliostat`, `tides`) | Round Hall (zone 1), centre (-14,-9), radius 20, 26 high | 16 spawn marks (`d.spawns`, see `Concourse.java`) on open floor, 1.2 apart, 8 from hazards. The carriage ends at (-1.5,-7.5) on its beam. A great off-centre landmark; a spiral floor; picture balconies behind glass. Grates at (-12,-25), (-28,-6), (0,-12), (-14,5). |
| `NovaBend.java`, `MeshNovaBend.java` (`kite`, `clockwork`) | The Bend and the five bridges (zones 14 and up, room ATRIUM; restrict every cells/floors/ceiling call to them) | An L-shaped street 10 wide and 14 high: shopfronts, lamps, trees, benches, kiosks, cover all along, beam at z -8 then x 33, 3 clear below it. At least 10 weapon and 24 prop spots. |
| `NovaFan.java`, `MeshNovaFan.java` (`samovar`, `mobile`) | Cafeteria, Lounge | Fan-shaped; work with the curve. |
| `NovaBow.java`, `MeshNovaBow.java` (`sextant`, `choir`) | Command, Communications | Command 18 high with the great curved window. Communications: the set `16/*` keeps exactly the ship's relative geometry and heights (the audit ray-tests every camera; the pad itself, feet y 65, is fine). |
| `NovaGreen.java`, `MeshNovaGreen.java` (`lanterns`, `cascade`) | Hydroponics, 52 blocks of fan, 22 high | Glazed roof (ceiling and `Frame.roof(zone)`), forest, pond one block deep, lost paths. |
| `NovaYard.java`, `MeshNovaYard.java` (`carousel_crates`, `shredder`) | Cargo, Waste | Cargo is L-shaped; the crane runs along x at z 17 from x -8 to 3.5, load y 68..70, 3 along x and 2 across (`Crane.java`, done; draw its rails; keep its way clear, and nobody may reach the load's roof). Containers stacked two high must not be climbable. |
| `NovaWorks.java`, `MeshNovaWorks.java` (`dynamo`, `tokamak`) | Engineering, Reactor | Engineering a long hall 45 deep; Reactor 28 high. |
| `NovaWards.java`, `MeshNovaWards.java` (`prism`, `ribcage`) | Medical, Laboratory, Life Support | |
| `NovaHull.java`, `MeshNovaHull.java` (`comet`, `halo`) | Everything outside | Uneven silhouette seen from the shuttle (0, 91, -103) and through the windows; the small voids between rooms are courtyards of space. Only add, stay airtight, nothing within z < -72, y 48..111, x and z within +-110, keep glazed roofs clear (Hydroponics, and skylights: only cover full hull blocks). About 40,000 blocks at most. |
