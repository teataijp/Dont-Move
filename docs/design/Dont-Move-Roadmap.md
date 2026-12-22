# Don't Move | Implementation roadmap and acceptance suite

This is an unexecuted test plan. Work in order. For every test preserve dependency versions, world seed, client count, inputs, expected versus actual conditions and build identifier. Keep core logic executable without a renderer. Use remote clients for any claim involving voice, body synchronization or visual identity.

## M0 · Boot and dependency experiments

- **T01** Launch clean integrated and dedicated servers with the recorded loader, two supplied JARs and their dependencies. Join two remote clients. Confirm the station preset exists and normal worlds still work. Capture both logs.
- **T02** In a disposable test chamber, exercise one Clapper transition, one remote speech pulse, one moving ragdoll with recovery, one shadowed custom material and one voice occlusion change. Record supported interfaces, defaults that must be suppressed, observed failures and fallback ownership. Reject duplicate death bodies or two copies of a voice.

## M1 · Deterministic round core

- **T03** Run roster sizes 1, 2, 3, 6, 8, 11 and 12. Warn on unsuitable counts. Reject a 13th connection. Check default assignments at 6, 11 and 12, no duplicates, and lower recent-alien weights over 10,000 seeded samples. Host cannot assign roles.
- **T04** Transfer host, attempt settings changes from former host, save two presets, restart and reload both. Confirm the frozen live settings remain unchanged.
- **T05** Simulate each of four victory causes, including first-minute kills and final-task/timeout conflict. Expect exactly one winner, one statistics commit, then lobby at 200 ticks. Disconnect the final alien and verify immediate citizen victory.
- **T06** Damage both pools, hit again at tick 59, verify no early gain. Use the example in section 02 and verify both caps. Zero HP never heals. Verify simulated rounds preserve weights across reconnects.

## M2 · Playable vertical slice

Build a graybox Atrium, Communications, Engineering and Life Support, plus a minimal shuttle and two connected ceiling vents. Deliver an end-to-end playable loop before mass asset production.

- **T07** Use four or more connected players. Run Directional Calibration and Pressure Regulation in the same round. Test both teams' victory in separate runs. Confirm ordinary kills work at tick 1 and morph is denied at 1,199 and available at 1,200 at default settings.
- **T08** Check reader-only arrow visibility, reflected views, rapid key repeats, camera rotation, Space exit, wrong-input buzzer and restart. Ensure a solo operator cannot finish. Lose participants until the three-person job is impossible. Confirm it remains incomplete and killing all aliens still wins.
- **T09** Attempt concurrent grabs of one item, tap interaction versus held aim, wheel mid-action and hidden-slot inspection. Confirm one owner, accurate pointing and no private inventory leaks.

## M3 · Physics and Clapper

- **T10** Test Z while standing, sprinting, jumping and falling. For alien throws, repeat clear floor, doorway, stairs, tabletop, balcony drop, moving obstacle, corner, furniture gap, low overhead and secondary player collision. Run with 0, 80 and 180 ms simulated latency and two simultaneous bodies. Record support and coordinates from server and both clients. Fail on snapback, wrong floor, duplicate body, clipping or over 0.25 blocks clear-floor error.
- **T11** Compare direct wall impacts at 1, 5 and 12 blocks using identical release speeds. Damage decreases monotonically. Check glancing contact, multi-person knockdown, single damage event per contact episode, no damage from settling and no Space cancellation in flight.
- **T12** Confirm 30-tick transition, severe movement restriction, both items dropped once, all cooldown overrides and forced reversion. Test walls, inverted ceiling, tail intersections, human vent jump, creature tail visible 20 ticks before drop, successful grab and sidestep. Citizens fail vent entry.
- **T13** Measure idle escape at 120 ticks and fastest legal alternation at 60. Repeating A alone fails to accelerate beyond the first edge. Taser, heavy interrupt, disconnect and simultaneous escape/throw each clear paired state once. Verify five-second Listen expires after 100 ticks.

## M4 · Audio, equipment and full objective catalogue

- **T14** Test speech at 9, 11, 29 and 31 blocks in a clear lane. Verify 30/10 playback caps and earlier detection for louder speech. Change listener gain without changing pulses. Test a wall, open arch, ducts and turbine. Listen doubles radius while preserving losses. At three blocks silence gives visibility. A noisy moving target tracks only during its pulse.
- **T15** Kill a speaker mid-word. No subsequent living playback, ghost trigger, lingering queued words or inter-group leak. Rejoin proximity at results. Confirm warning-only voice disconnect, no alien vocal filter, no music and no group voice bypass.
- **T16** Sample 10,000 weapon seeds. Every round has a firearm, at most one per type. Verify conditional ammo distribution against the configured weights with sampling tolerance. Fire to zero, drop, transfer and inspect. No refill. Verify 2× eligible headshots, ordinary melee, lethal fixed corpse, nonlethal reactions and taser override.
- **T17** For all 16 jobs test correct, wrong, interrupted, replaced and repeated submission. Verify completion is monotonic. For each count 1–16 sample 100 seeds with no duplicates and a guaranteed three-person task. Confirm alien contributions count.
- **T18** Exercise all prop families, ricochet, head-first versus handle-first knife, stamina restoration, involuntary ejection, fatal object impacts and scanner privacy. Verify absence of wearable actions and flashlights.

## M5 · Authored world and presentation

- **T19** Walk from each department to both neighbors and the promenade. Count 13 ceiling vents, match Tab anchors to room names and exercise every hazard. Compare recovery on detailed models against graybox tests.
- **T20** Complete all seven lobby activities, survive high-energy impacts, ensure practice gear cannot cross into play. Inspect every material, skin, animation, HUD and shadow at all four presets. Verify hidden players remain hidden in secondary views. Verify stable lighting and zero motion blur, blood or automatic threat overlays.
- **T21** Check ghost flight against thin glass, floors and ceiling, no noclip. Compare living and ghost viewpoints for blue skins, collision, role secrecy and speech. Verify late-arrival choice, host disconnect and no respawn via reconnect.

## M6 · Release rehearsal

- **T22** Run 6-, 8- and 12-player multiplayer sessions. Loop at least 20 automated resets. Compare item counts, corpses, queued audio, role data, physical bodies, task reservations, memory and repeated award totals to expected baselines. Replay a stale action after reset and confirm rejection.
- **T23** Record frame times by preset/hardware, server tick percentiles against the 50 ms tick budget, network volume, audio delay, recovery error and crash logs. Perform an interrupted-server restart and verify preserved profiles and clean lobby.
- **T24** Package the mod, required dependency list, dedicated-server world preset instructions, client settings, input chart, test results, asset provenance and known issues. Reinstall on a clean instance and repeat T01 and T07. Keep debug fixtures out of live gameplay.

## Evidence for handoff

For each ID mark Passed, Failed, Blocked or Not run. Link an actual log, deterministic assertion or observed recording. A clean compile establishes compilation only. An unverified test stays open. Never approve release with a reproducible recovery snapback, role leak, live-to-ghost voice leak, duplicate item, cross-round mutation or permanent round stall.
