## 01 · Lobby, roles and rounds

**Entry.** Select the Don't Move world preset in Minecraft Java 1.21.1. Support integrated and dedicated servers. Asterion and its shuttle occupy an isolated space environment. Preserve vanilla menus and leave ordinary worlds unaffected. Disable terrain outside the authored scene, daylight changes, weather, mob spawns, building, mining, hunger, crafting, XP, vanilla inventory, death messages, advancements and unsolicited vanilla audio here. Retain skins. Hide all floating usernames, including speaker labels. Disable vanilla text chat during active play, including for ghosts. Retain lobby chat and permitted commands without allowing bypasses through whispers, role inspection or team messages.

**Capacity.** Maximum 12 connected players, target 6–8. Permit starts at every available count. Warn about missing voice connections, insufficient players for three-person work and degenerate matches without blocking Start. Proposed solo handling uses an unranked systems trial with no immediate empty-team victory. One participant can test movement and tasks. Preserve the normal three-person requirement and give the trial an exit. Keep normal multiplayer victory checks at two and above.

### Shuttle

Build a luxury passenger shuttle overlooking Asterion. Suggested footprint 38 × 44 blocks, double-height lounge, sweeping window, seating, central model, vending machines, mirror, microphone check and previous results board. Preserve pushes, throwing, collisions, voluntary ragdolls and recovery with zero health damage. Return fallen players and lost props to safe lobby anchors. Separate practice stock from match inventory.

| Activity | Interaction and completion |
|---|---|
| Basketball | Throw a bouncing ball through two ordered hoop sensors. Increment once on downward crossing. |
| Bowling | Roll a ball or tumble through ten pins. Score fallen pins and reset when the lane clears. |
| Pool | Aim a cue, set strength, strike balls and count pockets. Return the cue ball after a scratch. |
| Range | Hit moving targets. Show accuracy and reaction time. Replace depleted practice guns at a rack. |
| Arcade | Supply functional machines, e.g. directional rhythm and sequence memory with local scores. |
| Photobooth | Trigger a visible countdown and display the posed in-game group on the booth wall. No external uploads. |
| Strength tester | Hit the bag. Display one peak impulse per swing with automatic reset. |

The first joiner hosts. Allow explicit transfer and automatic handover to the longest-connected eligible participant on a dedicated server. Keep roster order stable on ties. Closing an integrated server ends that session. Persist only completed results across unexpected shutdowns.

### Host interface

Q opens a transparent settings panel in the lobby for the host. Show roster, voice connection status, warnings, named preset save/load and a prominent Start button. Allow several persistent names. Validate ranges server-side and freeze a settings snapshot on Start. Expose major categories including time, alien count, objective count and difficulty, transformation and ability timings, health, weapon spawn weights, hazard severity, throwing force and detection sensitivity. Do not expose role assignment or active roles. Preserve fixed rules such as no reloads and permanent task completion.

| Default | Value |
|---|---|
| Duration | 10 minutes proposed, host adjustable |
| Objectives | 4 distinct, selectable count 1–16, always reserve a three-person job |
| Aliens | One per full six with minimum one in a multiplayer round. Thus 6–11 get one and 12 get two. Limit overrides to leave a citizen. |
| Form timers | Initial lock 60 s, creature minimum 15 s, next transform 45 s after reverting, reversion locks 10 s after attacking and 10 s after damage. All host adjustable. |
| Role selection | Weighted random without replacement. Never allow handpicking. |

Proposed weight = min(2.5, 1 + 0.25 × consecutive citizen rounds). Retain by UUID across reconnects, update once per real round, reset on Alien assignment. Do not give lobby observers or trial accounts extra weight. Send each player their own role privately. Only aliens see a small glowing red cube above each living fellow alien, including disguised teammates. Hide cubes from ghosts and after death.

### State transitions

1. **Lobby → preparing.** Snapshot the roster. Rebuild dirty station state, remove shuttle items, sample roles, spawn weapons, initialize four jobs by default. Recover a failed preparation to the lobby without recording results.
2. **Reveal.** Place everyone at separated Central Atrium anchors. Display equal-length fullscreen reveals with identical public behavior. Suggested 3 s, cyan CITIZEN or crimson ALIEN with the actual configured lock duration. No music.
3. **Active.** Start the round clock and transformation clock together when control returns. Human-form attacks, tasks, timers and all win checks work from tick zero. Show station clocks, time on Tab and a contextual final-minute timer.
4. **Resolve.** Citizens win immediately on final task or elimination of all aliens. Aliens win on elimination of all citizens or timeout. No voting or meetings. Proposed tie rule processes valid actions in server receipt order before timeout at the boundary. Resolve one explosion or collision batch atomically. If everyone dies simultaneously with no completed final task, award Aliens. Commit one result only.
5. **Results.** Reunite everyone on proximity voice at end. Show animated original-skin lineup with aliens transforming, winner and reason, individual stats and humorous awards. Proposed allocation 3 s reveal, 4 s stats, 3 s awards. At 10 s return everyone automatically to the shuttle.
6. **Reset.** Clear ghosts, bodies, vent occupants, ragdolls, morph data, task locks, effects, noise pulses, voice groups, item ownership and timers. Restore moved machinery, broken props and hazards. Retain presets, weights and lifetime totals.

### Death, spectators and statistics

Death in either form is permanent. Drop both items exactly once. Immediately show a fixed human corpse at ground contact with original skin and a varied pose. No death animation, active corpse physics, alien remains, blood, labels, searching, dragging or removal until reset. Switch voice out of the living channel at death. A disconnect during active play applies this same transaction, then checks victory, even for the host. Never kill a ghost twice. Late arrivals and reconnects wait in the shuttle or choose ghost observation.

Ghosts see one another as translucent blue-glowing skins. Allow walking and toggled flight with solid collision, no noclip. No auto role information. Ghosts can learn through direct observation. Exclude them from all living perception, shadows, reflections, physical interactions, triggers and noise. Isolate shuttle observers from living station voice. Provide ghost-only proximity chat.

Persist lifetime profiles and leaderboards at a physical lobby terminal. Count team wins, participation, eliminations by team, objectives, damage dealt/received, shots/hits, throws, time survived, alien time, grabs, rescues and ragdoll time. Use distinct event IDs. Example awards include Frequent Flyer for airborne throw travel, Floor Inspector for voluntary ragdoll time, Human Bowling Ball for secondary hits, Suspiciously Helpful for alien work and Professional Yapper for speaking time. Show awards only for qualifying actions. Keep temporary voice measurements numerical and never record speech.
