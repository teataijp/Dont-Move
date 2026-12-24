# Compliance with the master specification, sections 01 to 07

Independent audit against `docs/design/Dont-Move-Master.md`. Status: Done, Partial, Missing, Deviates. "Proposed" values may differ.

Evidence: **F** server fixture with bots, **U** pure unit test, **C** picture from the first real-client tour (software rendering), **R** code reading only.
F proves server behaviour, not controls, pictures, voice or feel. "Done" with R alone means nobody has seen it work.

Totals: 139 Done, 2 Partial, 0 Missing, 1 Deviates of 142 rows.

Fixture runs for this audit, all passing: scenario, smoke, player, body (40) and alien, compliance (19) on the final code of this branch; compliance, review, station, task, audio (55) and round, scenario, item, lobby (50) just before dev/alien was merged in. The first full run, before the merges, had 15 failures of 134 (alien, task 16, audio, one station check).

## 01 · Lobby, roles and rounds

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| World preset, isolated void, integrated and dedicated | Done | station/StationChunkGenerator, data worldgen | F every fixture boots the preset; C Solo/integrated |
| Ordinary worlds unaffected | Done | every hook gated by `isStation` | R only; no fixture boots an ordinary world |
| Daylight, weather, spawns, building, mining, hunger, crafting, XP, inventory, advancements, death messages off | Done | round/WorldRules, player/PlayerServer | F round/chat-and-rules, player/vanilla-off, player/slots |
| Vanilla audio and music off (menu clicks become ui.click) | Done | audio/client/SoundShaper, AudioClient | R |
| Skins kept; names, speaker heads and labels hidden | Done | RenderNameTagEvent, VoiceIconMixin, VoiceGroupMixin | C no names in any shot; R for voice icons |
| Text chat off in play, also for ghosts; lobby chat kept; no /msg, /me, /teammsg bypass | Done | WorldRules.command | F round/chat-and-rules |
| 12 players maximum, starts at every count | Done | RoundEngine, PlayerListMixin | F round/roster-sizes |
| Warnings (voice, three-person, few, lopsided) never block Start | Done | RoundEngine.sendPanel | F roster-sizes; voice warning R |
| Solo trial: unranked, no empty-team win, exit | Done | Victory, Op.EXIT_TRIAL, ObserverScreen (host key) | F roster-sizes, U VictoryTest; screen R |
| Shuttle: size, double height, window, model, vending, mirror, mic check, results board | Done | lobby/Shuttle, Amenities | F lobby/layout, amenities; C lobby-* |
| Shuttle: pushes, ragdolls, no damage, fallen people and props return | Done | lobby/Lobby.bringBack | F lobby/return, body/refusals |
| Practice stock separate from match items | Done | LobbyItem | F lobby/gear-separation |
| Basketball: two ordered sensors, one count | Done | HoopSim | F lobby/basketball |
| Bowling: ball or body, reset | Done | PinSim | F lobby/bowling |
| Pool: aim, strength, pockets, scratch | Done | PoolSim | F lobby/pool |
| Range: moving targets, accuracy, reaction, gun rack | Done | RangeSim | F lobby/range |
| Arcade: rhythm, sequence memory, local scores | Done | sim/Game | F lobby/arcade |
| Photobooth: countdown, posed group on the wall, no upload | Done | PhotoBooth | F lobby/photobooth |
| Strength tester: one peak per swing | Done | BagSim | F lobby/strength |
| First joiner hosts, transfer, handover to longest connected | Done | RoundEngine.logout | F round/host-and-presets |
| Host panel: roster, voice state, presets, Start, clamping, frozen snapshot | Done | HostScreen, core/Setting | F host-and-presets; panel look R (the tour shot was covered by the guide) |
| Exposed categories (time, aliens, objectives, difficulty, morph, abilities, health, weapons, hazards, throw, detection) | Done | core/Setting (22 values) | U, R |
| No role assignment or active roles in the panel | Done | RoundNet.Panel | F round/role-secrecy, scenario/private-data |
| Defaults: 10 min, 4 jobs, 1 alien per full six, 60/15/45/10/10 s | Done | core/Setting, RoleDraw | F scenario/roster-6/8/12 |
| Role weight min(2.5, 1+0.25n), kept by UUID, reset on alien, none for trials or observers | Done | RoleDraw, RecordStore | U RolesTest; F round/late-join |
| Red cube over fellow aliens for living aliens only | Done | RoundNet.Fellows, AlienMarkers | F role-secrecy (data); drawing R |
| Prepare: reset, roles, weapons, jobs; failure returns to lobby | Done | RoundEngine.prepareStep | F round/preparation-failure |
| Reveal 3 s, same layout for both roles, real lock time | Done | RoundHud.reveal | C reveal-* |
| Active: clocks start together, everything works from tick zero | Done | RoundEngine.tick | F round/victories |
| Station clocks, Tab time, final-minute timer | Done | Meshes.clock, MapHud, RoundHud | C tab-map, active-citizen; final-minute HUD R |
| Victory rules, tie order, one result | Done | Victory, RoundEngine.finish | F round/victories; U VictoryTest |
| Results 3 s / 4 s / 3 s, shuttle at 10 s | Done | RoundHud.results | F victories (200 to 203 ticks); C |
| Results line-up: aliens transform | Done | round/client/Lineup | was **broken** in the tour pictures; fixed here, R only until the next tour |
| Everyone on one voice channel at the end | Done | VoiceRouter Audience.ALL | F audio/voice-audiences |
| Reset completeness | Done | RoundEngine.cleanWorld, StationLayout.reset | F scenario/twenty-rounds, round/loop-20, station/reset |
| Death: items once, one fixed corpse, varied pose, no search or drag | Done | RoundEngine.die, CorpseEntity | F round/death-and-ghosts, corpse-poses; C corpse |
| Disconnect is the same transaction, host included | Done | RoundEngine.logout | F round/disconnects, scenario/disconnects |
| Late arrivals and reconnects wait or observe | Done | Op.OBSERVE, Op.SHUTTLE | F round/late-join |
| Ghosts: blue glow, flight, collision, hidden from the living, no triggers or noise | Done | Ghosts, round/mixin, GhostRender | F death-and-ghosts; C ghost-self (too dark there, glow changed since) |
| Lifetime profiles, leaderboard terminal, all listed statistics | Done | RecordStore, LeaderboardScreen | U RecordStoreTest; F round/victories |
| Awards only for qualifying actions; speech never recorded | Done | Awards (17 kinds) | U; R |
| Only completed rounds survive a crash | Done | RecordStore.dirty | F round/interrupted-server |

## 02 · Players, health and input

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| 4.3 / 7 / 2 blocks per second, acceleration, braking, pushes | Done | MoveMath | U MoveMathTest; feel not tested with people |
| 12 s sprint, 2 s rest, 8 s recovery, food | Done | Stamina | U StaminaTest; F player/steps-and-stamina |
| Exhaustion by breath, sag and vignette | Done | PlayerServer, HandView, Hud | R |
| Right click: pick up, use, else point while held; occupied: use or inspect | Done | player/client/Hands, HoldInput | F player/interact, pointing. Prompts never showed on real clients in the first tour: fix is on dev/qa (ca4192a), not in this branch |
| Left click empty hand does nothing | Done | Hands.press | R |
| Held items attack or operate at once | Partial | item/Hands.primary | F item/T16-melee, T18-uses. Task components do nothing on left click |
| No charged human melee | Done | item/Hands | F T16-melee. The shuttle strength tester does wind up; it is an activity, not combat |
| Firearm tap or hold | Deviates | HoldInput.AIM_TICKS = 4 | 200 ms instead of the suggested 180 ms (client ticks); R |
| Wheel toggles exactly two slots, only the selected item is public | Done | Slots, InventoryMixin | F player/slots, item/T09-privacy |
| G tap drops, hold throws, same instance | Done | HoldInput, CarryInput, Hands.release | F T09-ownership, item/spam, review/carry-components. Task components could **not** be dropped before dev/rev1 |
| Z in human form only, momentum kept | Done | body/Bodies | F body/clear-floor, refusals |
| Rebindable; one owner per input | Done | Keys, InputRouter | U InputRouterTest |
| Captured: A/D only | Done | AlienInput.Captive | R; server side F alien/t13-struggle |
| No offhand, hotbar keys, vanilla drop or inventory | Done | Controls, GamePacketListenerMixin | F player/slots |
| No wall clipping in first person | Done | FirstPerson.retreat | R |
| Two pools, 20/40 HP, shared 3 s delay, both heal 10 % per second | Done | core/HealthPools, player/Health | F player/health-pools, compliance/pools-example |
| Zero kills before anything else | Done | Health.hurt | F health-pools |

## 03 · The Clapper

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| Supplied model, camera, clips kept | Done | alien/client | C creature-* |
| Disguised aliens: all equipment, tasks and vents, normal vision | Done | AlienServer | F alien/real-vents, task fixtures use an alien |
| No private voice, filter, feeding, feigned death | Done | absent | R |
| Morph 30 ticks each way, staged, slow, no attack | Done | MorphRules, Rig | F alien/t12-morph, compliance/morph-key (real deck, V key); C morph-1..5 |
| Morph drops both slots once | Done | morphKey | F t12-morph, review/carry-components |
| Locks: minimum stay, attack, damage; taser overrides | Done | MorphRules | U MorphRulesTest; F t12-morph |
| Fit check before and in ducts | Done | settle | F alien/t12-fit |
| Humans visible inside 3 blocks, else in their own skin, through walls, while a pulse lasts | Done | AlienVision, NoiseEngine | F audio/pulse-entitled-only, tracking-expiry; C creature-fp-pulse |
| Thrown object marks the impact, not the thrower | Done | NoiseEngine.world | F audio/world-is-anonymous |
| Ability table: damage, cooldowns, once per attack | Done | Attack | F alien/attacks |
| Listen: stationary, exactly 5 s, double range | Done | listen | F alien/t13-listen, audio/radii-and-listen. The 20 s cooldown counts from the end of listening |
| Crawl, walls and ceilings, inversion, seams | Done | SurfaceMover | F alien/t12-surfaces, t12-convex, deck-walls; camera R |
| 13 vents, one per room, physical ducts, no jumps | Done | Ducts, Vents | F station/vents, alien/real-vents; U DeckTest |
| Citizens cannot enter vents | Done | ask() role check | F alien/t12-vents |
| Human climbs out; tail first, body exactly 20 ticks later | Done | TAIL_TICKS | F alien/t12-vents |
| Drop grab needs real overlap, sidestep works | Done | path | F alien/t12-vents |
| Forced human or dead alien lands beneath the opening | Done | evacuate | F t12-vents, review/duct-leaver |
| Grab: carry, aim, throw only | Done | capture, start | F alien/t13-releases |
| Escape 3 to 6 s, meter, release before throw, pair cleared | Done | core/Struggle | U StruggleTest; F t13-struggle, t13-releases |

## 04 · Throws, collisions and recovery

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| Stand up where the body landed (stairs, levels, doorways) | Done | body/Recovery | F body/stairs, balcony, doorway, clear-floor |
| One server-owned record, serials, stale frames refused | Done | Bodies | F clear-floor, ending |
| Swept core, no tunnelling | Done | body/Core, Space | F body/no-tunnelling, random |
| Visible limbs follow the core | Done | Steering, Ragdolls | U SteeringTest; C ragdoll-* (real physics only if the CI had the real Ragdollified jar) |
| Hidden player, voice, camera, hits travel with the body | Done | Bodies.place | F clear-floor |
| Throw damage table, glancing contact, no double charge | Done | core/DamageCurves | F body/throw-distances, falls |
| Ragdoll threshold below damage threshold | Done | DamageCurves | F body/falls |
| Body against body, bounded chains | Done | Bodies.collide | F body/knock-on, two-bodies |
| Visible item ejected once, hidden slot private | Done | Bodies.eject | F knock-on, compliance/task-components |
| Space queues, never cancels a throw or a taser | Done | attempt | F queued-space, taser-lock |
| Blocked recovery, moving machinery | Done | Recovery.find | F furniture-gap, moving-obstacle, low-overhead |
| Development log of release, impact, spot | Done | Bodies (DEV) | R |

## 05 · Weapons and portable items

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| Spawn chances 45/65/80, weighted fallback, knife and crowbar always | Done | Gun.rollSpawns, Items.spawnRound | F item/T16-spawn; U ItemLogicTest |
| Ammunition tables, rolled once, never refilled, private | Done | Gun.odds, Secret | U; F T09-privacy |
| Empty guns click, aim, throw | Done | Hands.fire | F T16-guns |
| Shotgun, Eagle, Taser numbers | Done | Gun | F T16-guns, T16-taser |
| Knife 7 / 8 thrown, lodges, retrievable | Done | props.json, PropEntity.lodge | F T16-melee, T18-knife |
| Crowbar 5 HP, 0.95 s, 3 blocks, cannot open vents | Done | props.json | F T16-melee; vents F t12-vents |
| 2x only for firearm heads and point-first throws | Done | Hands.fire, PropEntity.hitPlayer | F T16-guns, T18-knife |
| Taser: 0 HP, frees, reverts, cooldown, 3 s, no reveal | Done | Hands.taser | F T16-taser |
| Animated pump, slide, trigger, recoil on the shot frame | Done | PartRenderer | C item-*-fire (stills only) |
| Inspect | Done | HoldInput.inspect | R |
| Material physics, breaking, embedding, contact limits | Done | PropBody, PropEntity | F T18-props, T18-impacts, load-300 |
| Listed roster complete | Done | props.json (75) | U; F T18-uses; C item-*-fp |
| Scanner shows health, never role | Done | Hands.scan | F T18-uses; R |
| No wearables, flashlight, radio | Done | absent | U ItemLogicTest |
| Shots and hits statistic | Done | Hands.fire | thrown props used to count as gun hits (accuracy over 100 %); fixed here |

## 06 · Asterion and navigation

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| Round deck, 12 departments in order, plaza 20, promenade 30, 55 outer | Done | deck/Shell, core/Room | U DeckTest; F station/deck; C room-* |
| Open to promenade and both neighbours, no doors | Done | Audit.doors | F station/deck |
| Balcony, walkways, stairs, no dead ends | Done | Audit | F station/deck |
| Landmarks per room | Done | deck/Rooms, Atrium | C room-* for several; the rest R |
| Sky: ringed planet, moons, traffic, debris | Done | SkyRenderer, SpaceTraffic | C exterior (partly covered by the guide) |
| Pad monitor hidden from pad, third person and Tab | Done | Audit.pad | U DeckTest (745,245 rays) |
| Hazards: fan, steam, water, coolant, arc, heat, belt, crane, crusher, incinerator | Done | deck/Rooms, Hazards | F station/hazards, moving |
| Hazard cycle, sound, exact volume, severity setting | Done | Hazard, Hazards | F station/hazards; severity 0 turns them off, R |
| No forced lethal crossing, space beside vents | Done | Audit.hazards | U, F station/deck |
| Tab map: 3D, names, outlines, red dots, list, self, timer, release closes | Done | MapHud | C tab-map, tab-map-closed |
| No through-wall markers, players, items or bodies on the map | Done | MapHud | R; C |
| World signs with room names | Done | Meshes.sign | C |
| Signs and physical monitors show task status | Done | Meshes.sign, clock | was **missing**; added here, R only until the next tour. Task 12 is shown at Life Support, not at Engineering |

## 07 · Shared task catalogue

| Requirement | Status | Where | Evidence and notes |
|---|---|---|---|
| Four distinct, one reserved from 02/12, unused rooms first | Done | logic/Roll | F task/roll-100-seeds |
| Permanent completion, credit once | Done | Job.complete | F task/lifecycle |
| Solutions stay on the server, clues only at the station | Done | TaskManager.clues | F task/privacy, scenario/private-data |
| Reach, sight, form and life checks | Done | TaskManager.use | F task/validation |
| Reservations released on departure, death, disconnect, morph | Done | releaseAll | F task/interrupted, replaced |
| Replenishment with a rate limit | Done | cool/away timers | F task/wrong |
| 01 Chemical Synthesis | Done | JobsA.Chemistry | F task/01-correct |
| 02 Reactor Cooling, three people, 5 s, drift resets the hold only | Done | ReactorJob | F 02-correct, three-person |
| 03 Power Distribution, all judged together | Done | PowerJob | F 03-correct; dropped cable ends now reel in, compliance/task-components |
| 04 Food Preparation | Done | Kitchen | F 04-correct |
| 05 Cargo Management, parcels rest on pads | Done | CargoJob | F 05-correct; dropped or thrown parcels count since this branch, compliance/parcel-comes-to-rest |
| 06 Biological Analysis | Done | Biology | F 06-correct |
| 07 Greenhouse Maintenance | Done | Greenhouse | F 07-correct |
| 08 Communications Repair | Done | CommsJob | F 08-correct |
| 09 Waste Processing | Done | WasteJob | F 09-correct |
| 10 Navigation Calibration | Done | Orbits | F 10-correct |
| 11 Battery Charging | Done | Batteries | F 11-correct |
| 12 Pressure Regulation, reader and two operators, 3 s | Done | PressureJob | F 12-correct, three-person |
| 13 Object Assembly with undo | Done | Assembly | F 13-correct |
| 14 Station Cleaning | Done | Cleaning | F 14-correct, cleaning-everywhere |
| 15 Aquarium Maintenance | Done | Aquarium | F 15-correct |
| 16 Directional Calibration, two people, private list, fresh sequence on error or change | Done | Calibration | F 16-correct, 16-pair. Unplayable on the authored deck at first (reader could not see the screen); fixed by dd7ffce |
| Three-person jobs never shrink after deaths | Done | allSeated | F task/three-person |
| 5 to 30 s of competent work | Partial | Puzzles | never timed with people |

## Not done or not proven

- Nobody has played it: movement feel, combat balance, task length and voice between real people are untested.
- Results transformation, sign and clock status tags have compiled but have not been seen on a client since the change.
- Task components cannot be swung as weapons. Refuse thrown into a waste bin does not count, it has to be put in by hand.
- Sections 08 to 10 are outside this audit.
