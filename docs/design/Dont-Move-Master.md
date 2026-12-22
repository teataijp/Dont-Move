# Don't Move
## Game design and technical specification · Version 1.0

**Minecraft Java 1.21.1 · NeoForge · Java 21 · 6–8 intended players · 12 maximum**

A friend stands on the calibration pad. You call out the next arrow. Across the room, a pointed tail slips through a ceiling grate. You have one second to decide whether to finish the sequence, whisper a warning or run.

Asterion is a luxury orbital station where cooperation creates noise and noise gives a disguised hunter a trail. Keep the social spaces playful and the creature encounters frightening. Preserve the comedy of rigid Minecraft characters and serious physical consequences. Build original rooms, controls, assets and sound.

### Reading this specification

The named game is Don't Move. Asterion is the station. This is a development plan. Treat direct rules as requirements. Figures explicitly described as proposed, tuning, examples, estimates or suggested defaults can be adjusted after testing. Architecture and timing conflict resolutions are implementation recommendations. The sample match length, ammo probability tables and combat tuning remain provisional.

The ten sections below contain the full system requirements. The supplied roadmap defines 24 acceptance tests. The first playable demonstration should take real players from shuttle to private reveal, through one sound-driven hunt and cooperative work, then back through results with inventory, voice and physics restored.

### Contents

- 01 · Lobby, roles and rounds
- 02 · Players, health and input
- 03 · The Clapper
- 04 · Throws, collisions and recovery
- 05 · Weapons and portable items
- 06 · Asterion and navigation
- 07 · Shared task catalogue
- 08 · Acoustic simulation and Simple Voice Chat
- 09 · Rendering, animation and HUD
- 10 · Implementation boundaries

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

---

## 02 · Players, health and input

Use original skins, vanilla proportions and rigid limbs with polished full-body poses and traditional floating first-person hands. Model acceleration, braking, leaning, independent head turns, momentum transfer and collision pushes. Jump wherever geometry permits, including furniture. No automatic vault or unarmed combat. Sprint consumes stamina. Convey exhaustion by breathing, movement and subtle screen cues. Proposed sprint budget 12 s, recover over 8 s after 2 s rest. Start speeds 4.3 walking, 7 sprinting and 2 crouching in blocks per second. Food restores stamina and temporarily suppresses exhaustion.

### Action routing

| Input | Behavior |
|---|---|
| WASD, Ctrl, Shift, Space | Move, sprint, crouch and jump. Crouch also whispers. Space requests ragdoll recovery or exits the calibration pad. |
| Left click | Empty hand does nothing. Held items attack or use their primary action immediately. No charged human melee. |
| Right click | Empty hand picks up targeted loose items, uses targeted machinery, otherwise points the actual arm toward the crosshair while held. Occupied hand interacts with compatible targets or inspects its item. |
| Firearm right click | Short tap interacts or inspects. Hold to aim down sights. Suggested threshold 180 ms. Release after aiming never interacts. |
| Wheel | Toggle between exactly two slots. Permit every portable item in either. Replicate only the selected item to other players. |
| G | Tap to drop, hold and release to throw. Preserve item identity, orientation and ammunition. |
| Z | Voluntary living ragdoll retaining velocity in human form only. |
| V / E | Alien morph toggle / use ceiling vent. |
| Tab / Q | Hold map / host lobby settings. |
| F / R | Creature Listen / tail attack. No human flashlight or reload. |

Rebind all actions. Apply state priority from results and incapacitation through capture, pad, vent, creature and ordinary hands. Do not allow an input consumed by one state to leak into the next. Captured players use A/D exclusively for struggle. Suppress Minecraft offhand, hotbar number swapping, vanilla drop and inventory opening. Prevent first-person wall clipping when inspecting.

### Health

Citizens and disguised aliens have 20 HP. Transformed aliens have 40 HP. Maintain two independent pools for each Alien. Upon taking damage, restart a shared three-second delay. Regenerate both pools simultaneously, including the inactive one, at 10% of their own maximum per second. At 20 ticks/s use 0.1 and 0.2 HP per tick after 60 undamaged ticks, or equivalent fixed-point arithmetic. Clamp to each cap. Damage only the current pool. Zero immediately kills before any other change of form or regeneration.

Example: a disguised alien falls to 8/20 then transforms and takes 16 damage, leaving 24/40. After the latest delay and two full seconds of healing, pools read 12/20 and 32/40. Reverting uses the 12 HP pool. Transforming never heals by itself.

---

## 03 · The Clapper

Retain the supplied creature's skull, narrow spiked tail, model, sound-pulse perception, camera and appropriate animation clips. Treat its form as a distinct state from its secretly assigned role. Human-form aliens can use all equipment, kill, genuinely contribute to tasks and enter vents. They have normal vision. No private voice, voice filter, feeding, feigned death, breath holding or ordinary voluntary creature ragdoll.

### Morph and perception

V initiates a 1.5 s transition with severely limited movement, camera rotation and no attack. Validate timing and fit before committing. At accepted forward morph drop both inventory slots once. Animate hunch, spine/shoulders, claws, skull, then tail across 30 ticks. Use a separate reversion sequence. Proposed timing uses 30 ticks for both directions, switches hitbox and active pool on completion, and starts the minimum stay or cooldown then. Store independent deadlines. Normal reversion requires the latest of minimum stay, attack lock and damage lock. Taser overrides these restrictions.

In creature form keep architecture visible. Reveal living humans continuously inside three blocks. Outside this radius only valid noises produce brief silhouettes that **track the moving emitter** until expiry. No stationary afterimage. Repeat sounds extend visibility within a bounded window. Maintain ally cubes separately. Suppress unauthorized body, equipment, shadow, reflection and voice-icon cues. A thrown wrench creates a disturbance at its impact without revealing the thrower's current position.

### Ability reference

Numbers marked here for attack damage and cooldown are initial tuning values. Apply the final selected listening duration and multiplier exactly.

| Input | Action | Starting balance |
|---|---|---|
| LMB | Alternate physical claw arcs | 6 HP every 0.85 s |
| Hold LMB | Crouch and lunge in aim direction, recover after a miss | 10 HP, 8 s cooldown |
| RMB | Reach and grab one eligible human | No initial damage, 15 s cooldown |
| R tap | Coil and stab along aim | 12 HP, 5 blocks, 10 s cooldown |
| R hold | Wide sweep with knockback | 5 HP, 12 s cooldown |
| F | Stationary enhanced listening | Exactly 5 s and double detection distance with all occlusion intact. Proposed cooldown 20 s. |
| Shift | Crawl | Low profile with animated transitions |
| Space at surface | Attach or detach | Follow walls and ceilings with full camera rotation including inversion |

Set active hit windows on animation events. Hit each target at most once per attack. Transport the heading across surface seams, use collision sweeps to avoid passing through corners, solve tail movement independently with gravity and contact sounds. Camera and walking basis must agree after a full floor–wall–ceiling–floor circuit.

### Vents

One ceiling vent per room including the Atrium. Both alien forms press E beneath it to leap in. Citizens cannot enter, even with a crowbar. Physical connected ducts, no instant room jumps. Suggested layout uses an overhead loop with radial spurs to the hub. Give vents explicit entry volumes, occupancy, exits, and collision clearance. No voice routing between departments via ducts. Direct local speech remains subject to local walls.

Human form exits by ordinary climbing. In creature form the tail emerges first. Delay body release exactly 20 ticks from visible tail emergence. Offer a targeted drop grab on RMB during descent. Validate actual overlap when passing the victim, respect grab cooldown and let a victim sidestep. On miss land normally. Check clearance before morphing in ducts. Place safe human release anchors beneath openings for involuntary reversion or death.

### Grab and escape

Bind the victim's upper torso to a hand anchor. Preserve voice and look direction. The alien can carry and aim. Its only follow-up action is throwing via LMB. No squeeze, deliberate damaging hold, execution, vent transport or weapon-assisted escape. Prevent voluntary reversion or vent entry while carrying. Stun, qualifying heavy interruption, death or disconnect releases the victim immediately.

A/D alternate to advance a visible struggle meter. Escape automatically after 6 s and as early as 3 s with perfect play. Proposed implementation adds one progress tick per server tick plus five per accepted alternating rising edge, max 60 bonus ticks. Require 120 total and 60 elapsed. Reject held repeats. At the same tick process release before throw. Clear paired state on all exits.

---

## 04 · Throws, collisions and recovery

**Non-negotiable acceptance condition.** After Space the player stands where the physical ragdoll landed, including after bouncing down stairs or onto another level. Returning to the launch point fails the milestone.

### Ownership and motion

Use a single server-owned living body record per UUID and round. Store a unique body serial, latest validated pelvis transform, velocity, support surface, control restrictions and earliest recovery time. Scope packets to this record. Route voluntary collapse, high-speed impact, taser and throws through one state machine. A living body may become a fixed corpse on death, never a second death ragdoll.

For Z, preserve momentum. For throws, sample the animated hand release once and apply the aimed velocity. Use an authoritative swept core plus synchronized articulated motion. Investigate the supplied Ragdollified synchronization first. If a client produces limb poses, constrain accepted body movement server-side against elapsed time, velocity, swept geometry, side of partitions and support. Drive the visible pelvis to that same accepted path. Reject stale, duplicate and wrong-owner frames. Transfer simulation or resume the server core on stream loss. Keep the hidden player, proximity voice, acoustic events, camera and hit location with the moving body.

### Damage

Use custom impact velocity for falls, with a lower ragdoll threshold than the damaging threshold. Normal jumps and ordinary steps are safe. For alien throws, calculate traveled distance from release to first substantial obstacle contact. Ignore fingertip brushes. Interpolate the proposed full-impact damage curve.

| Blocks | 0–1 | 2 | 3 | 5 | 8 | 12 | 16+ |
|---|---|---|---|---|---|---|---|
| HP | 16 | 14 | 12 | 9 | 6 | 4 | 2 |

Scale down for glancing or slow contact using the incoming normal speed. A direct short wall throw hurts more than the same launch into a distant wall. Do not double-charge vanilla fall damage and throw damage for the same contact. Resolve a new fall only after a distinct drop. Striking another living player transfers momentum, can damage both and can start another ragdoll. Deduplicate impulse pairs per collision episode and bound chain energy. Strong involuntary impacts can eject the visible item once. Voluntary collapse retains both. The hidden slot remains private until death or forward morph.

### Recovery protocol

1. Space submits the current body serial. Acknowledge and queue if airborne or electrically stunned. Do not let Space cancel a throw before impact.
2. Freeze a fresh accepted pose for recovery when supported. If still moving violently, wait for a safe contact and resample. Never substitute the pre-ragdoll location.
3. Project the pelvis to its actual nearby support with a short downward sweep. Check the full standing collision box there, then crouched clearance. Include modded tables, rails and active machinery. If blocked, search outward on the same reachable support, using collision sweeps. Never cross a wall or select the floor below a table or balcony.
4. Prefer the exact horizontal coordinates. If fully trapped, keep tracking the body, resolve penetration locally and retry rather than teleporting to spawn. Preserve orientation using the last stable torso direction.
5. In one server transaction place the player, set posture, clear old momentum and fall distance, retire the body and restore controls. Broadcast a reliable final transform and serial. Blend to the get-up pose at that anchor. Ignore late ragdoll frames. Fatal damage cancels recovery.

Log release, first impact, final pelvis, support ID, chosen recovery point and displacement in development. Proposed clear-floor tolerance is 0.25 blocks horizontally after reconciliation. Obstruction fallback must log the collision reason and nearest legal alternative.

---

## 05 · Weapons and portable items

Unrestricted friendly fire. Randomly place at most one of each firearm among authored desk, shelf, locker, drawer and hidden anchors. Suggested independent chances are 45% shotgun, 65% Desert Eagle and 80% taser. When none roll, perform a weighted choice for one firearm. Supply knife and crowbar every round. Separate weapon placement from task solution seeds.

### Finite ammunition

Generate ammunition exactly once per gun. No reserve, pickup ammunition, reload action, replenishment after switching or restocking on transfer. The following percentages are proposed low-biased distributions for quantities starting at one.

| Weapon | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|
| Pump shotgun | 55 | 30 | 12 | 3 | — | — | — |
| Desert Eagle | 35 | 28 | 18 | 10 | 5 | 3 | 1 |
| Taser | 65 | 28 | 7 | — | — | — | — |

Empty guns can aim, click, be inspected, transferred and thrown. Remaining ammunition is private. Animate pump, ejection, slides, triggers and inspection honestly. Suppress vanilla attack animations. Model articulated components in detailed pixel-textured 3D. Recoil and muzzle lighting must agree with the shot frame.

### Proposed tuning

| Weapon | Per hit | Cadence | Behavior |
|---|---|---|---|
| Shotgun | 12 pellets × 2 HP | 1.25 s | Effective 10 blocks, cutoff 35. Aggregate pellets before reaction. Surviving human ragdolls, surviving creature staggers. |
| Desert Eagle | 11 HP body | 0.55 s | Effective 35 blocks, cutoff 100. Strong recoil. |
| Taser | 0 HP | 2 s | Effective 12 blocks, cutoff 18. Electrical spasms and 3 s recovery lock. |
| Knife | 7 HP melee, 8 HP proposed blade-first throw | 0.65 s | 2.3 blocks melee. More damage on blade-first throws, lodge in compatible materials and allow retrieval. |
| Crowbar | 5 HP melee | 0.95 s | 3 blocks. Heavy blunt impact and metal distractions. Cannot open vents. |

Apply 2× to firearm head impacts and qualifying point-first sharp throws only. No melee multiplier, charged human melee or weapon reload. Trace each pellet against the first valid surface and classify its own hit region. Resolve damage before reaction. Fatal hits immediately use the fixed human corpse regardless of impact. A taser interrupts grabs, forces a transformed target back to its separate human pool, begins the transform cooldown, then ragdolls that human. Do not reveal disguised aliens hit by a taser.

### Props

Give portable objects stable IDs, weight, shape, material, friction, restitution, grip/inspection transforms, melee action, speed curve, sound set and break/embedding rules. Bounce and ricochet using material and impact angle. Ordinary items can kill based on mass and velocity. Heavy hits can stagger creatures and interrupt grabs. Keep destroyed task resources replaceable. No wearable equipment, even for hats or masks. All handheld items fit either slot.

| Area | Production roster and distinctive uses |
|---|---|
| Cafeteria | Mug and plate shatter, pan clangs, fork, spoon, rolling pin, bread, burger, shakeable soda, squeeze bottle, banana and slipping peel. |
| Engineering | Wrench, screwdriver, hammer, spraying extinguisher, heavy fuel container, powered battery, toolbox, rolling cable spool, mask prop. No flashlight. |
| Medical and lab | Clipboard, vial, health scanner, chemical container, empty syringe prop, pressure monitor, rattling pill bottle, microscope slide, glove props, animated specimen jar. Scanner shows health without secret role data. |
| Command and offices | Keyboard, mouse, clicking stapler, pen, movable chair, fluttering papers, briefcase, ringing desk phone, functioning calculator, squeaking duck. No voice relay. |
| Recreation | Basketball, bowling ball and pins, pool ball and cue, plush toy, horn, harmless foam dart launcher, air horn, traffic cone, rubber chicken, mop and wet floor sign. |
| Additional set dressing | Add department-specific items such as sample racks, numbered mugs, plant trays and filter cartridges. Keep decorative and task-critical variants visually distinguishable. |

On pickup, reserve a reachable item and empty selected slot atomically. On drop/throw transfer the same instance to the world. Never serialize a duplicate via the vanilla inventory. Limit repeated damage while one object rests against a target.

---

## 06 · Asterion and navigation

Use a single handcrafted circular main deck, roughly 110 blocks across, with elevated balconies, walkways and overhead ducts. Spacious, high ceilings, large furniture islands and partial screens provide cover. Use the bundled Asterion-Deck-01.pdf as a circulation diagram. The promenade is a route within the Atrium. Each wedge connects to the promenade and both neighbors through permanently open passages. No doors, shutters, locks or blackout mechanics. Preserve clear walking and climbing paths. Place exactly 13 ceiling vents, one per named space, none added for corridors.

### Art and placement schedule

North is Command. Advance clockwise in 30° steps. Proposed circular blockout uses center (0,0), interior plaza radius 20, promenade to radius 30, outer departments to radius 55. Set floor height locally. Start entrances 5–8 blocks wide. Ceiling heights 8–12 in departments and up to 22 in focal rooms. Keep all routes accessible at natural jump height or via stairs.

| Room and accent | Landmark and interaction | Vent near | Ambient masking proposal |
|---|---|---|---|
| Central Atrium · #EAF7FF | Cyan holographic planet, group spawn, benches, trees, balcony | Outer seats | 0% |
| Command · #FFD36B | Gold planetary model, captain chair | Chair rear | 0% |
| Communications · #176BFF | Blue waveforms and screened calibration pad | Pad approach | 0% |
| Laboratory · #A855F7 | Violet suspended samples, dispenser and analyzer | Prep counter | 0% |
| Medical · #63FFD1 | Mint beds, scanners and microscope | Exam beds | 0% |
| Engineering · #FF791F | Orange turbines, terminals, workshop | Turbine gap | 40% |
| Reactor · #FF294C | Crimson rotating containment rings and catwalks | Outer platform | 30% |
| Life Support · #00C9BC | Turquoise filters, water tanks and valves | Tank gap | 20% |
| Waste · #AEFF32 | Lime conveyor, industrial crusher, incinerator | Conveyor intake | 30% |
| Cargo · #FFD21C | Yellow container stacks, moving crane | Stacks | 20% |
| Cafeteria · #FFAA62 | Amber booths, kitchen, arcade and bar | Dining booths | 10% |
| Hydroponics · #35E878 | Emerald garden, hanging vegetation, irrigation | Hanging plants | 10% |
| Lounge · #6754FF | Indigo aquarium, seating and silent dance floor | Aquarium seats | 0% |

Use luxury ivory composites, black titanium, brushed aluminum, frosted glass, neon cyberpunk signage and polished resin. Model curved architecture, custom furniture, recessed strips, seams, cables and mechanical joints at consistent scale. Fold leisure activities into departments. Through windows show a ringed planet, moons, stars, spacecraft, satellite infrastructure and drifting debris. Keep lighting stable as the sky moves. The concept art guides color and composition. Build the pad monitor behind a solid divider outside the operator's view and grade the final interior slightly darker than the concept.

### Physical hazards

Stage industrial fans, steam and water jets as directional pushes that can ragdoll, coolant as a slippery patch, electrical contacts as involuntary spasms, hot cooking surfaces and spills as damage, conveyors and cranes as moving supports, crushers and incinerators as potentially lethal. Give each a visible operating cycle, spatial sound, accurate collision volume and escape route. No invisible kill planes through walkable surfaces. Never require an unavoidable lethal crossing to finish a task. Leave safe recovery space beside vents.

### Navigation

Tab holds a transparent projected 3D station map over live gameplay. Preserve peripheral vision, sound and vulnerability. Derive meshes and labels from actual room transforms. Render named rooms, colored outlines, depth-aware labels, red dots anchored at unfinished tasks, progress list, completed checks, self marker and timer. Release closes immediately. World signs and physical task monitors show room names and status. No through-wall objective markers, other players, weapons, corpses or exact loose-component locations. Physical clocks and Tab show time throughout. During the final minute add the HUD timer without changing illumination.

---

## 07 · Shared task catalogue

Roll four distinct tasks by default. Reserve one uniform pick from Reactor Cooling and Pressure Regulation, then sample the rest without replacement, preferring unused rooms. More than one cooperative job is legal. All living humans including disguised aliens may make genuine progress. No role-revealing interaction, instant sabotage button or special alien-only puzzle outcome. Physical interference, withholding components, lying and disrupting incomplete jobs are valid. Secure completed jobs forever for this round. Allow several copies of critical components and replenishment terminals with a short rate limit. Track unique socket IDs to prevent duplicate credit.

Trial tuning aims for 5–30 seconds of competent interaction excluding travel. Generate reachable configurations from a server seed. Keep the solution on the server and expose only the clues the current workstation should display. Display world-space equipment that leaves surroundings visible. Release reservations on departure, death, disconnection or transformation. Keep accepted steps unless a task specifies a local reset.

| ID · Room | Physical actions and randomized clue | Server completion rule |
|---|---|---|
| 01 Chemical Synthesis · Laboratory | Meter four color-coded ingredients in 5 mL steps from a formula, analyze and deliver. | Exact volumes at analyzer and approved container returned. Wrong mix can be flushed. |
| 02 Reactor Cooling · Reactor | Obtain three marked cartridges. Three distinct people each regulate one valve. Adjustments affect neighboring gauges. | All sockets match and three occupied controls keep gauges in band for 5 s. Drift resets hold only. |
| 03 Power Distribution · Engineering | Pull five loose plugs to matching colors and symbols. Generate a reachable permutation respecting cable lengths. | All connections correct together. Miswires spark and release. |
| 04 Food Preparation · Cafeteria | Read a short order, cook one component, stack ingredients and serve. | Correct ordered recipe on tray within cook window. Discard burnt food and retry. |
| 05 Cargo Management · Cargo | Match serial, stripe and hazard clues on a manifest, carry tagged parcels to pads. | Correct distinct parcels rest on assigned pads. |
| 06 Biological Analysis · Medical | Balance paired samples in centrifuge, spin and identify the pictured abnormal slide. | Correct sample separated. No player role information. |
| 07 Greenhouse Maintenance · Hydroponics | Use species cards to tune water, light and nutrients. | Reach healthy growth and harvest. Incorrect conditions wilt but remain reversible. |
| 08 Communications Repair · Communications | Tune frequency, phase and amplitude to match a waveform. Enter the local receiver code. | Matching dials and code. Include a visual code equivalent. No station voice broadcast. |
| 09 Waste Processing · Waste | Match labeled waste to physical bins and cycle disposal. | All assigned items processed. Clear a wrong-bin jam by lever. |
| 10 Navigation Calibration · Command | Rotate holographic orbit rings to align reference markers. | All within tolerance. Animate the successful alignment locally. |
| 11 Battery Charging · Life Support | Dock depleted cells, watch charge strips and transport to marked sockets. | All required sockets powered by distinct charged cells. |
| 12 Pressure Regulation · Life Support and Engineering | One reader at a live target panel, two remote operators each matching a different pressure. | Require three distinct occupants with reader contact and both gauges stable for a proposed 3 s. |
| 13 Object Assembly · Engineering | Follow exploded blueprint to insert casing, gear, spring and board. | Correct order locked by final fastener. Allow undo on incomplete work. |
| 14 Station Cleaning · Selected department | Use a cleaning tool over illuminated oil, food or dust patches. | All seeded patches cleaned. No blood layer. |
| 15 Aquarium Maintenance · Lounge | Read species care labels, replace filter, tune temperature and feed. | Conditions in range and correct feed dispensed. |
| 16 Directional Calibration · Communications | Reader calls arrows to pad operator. | Two distinct participants complete an ordered sequence. Detailed below. |

### Directional Calibration

Position a raised 3-block pad with four bright arrows and a monitor around a thick screen within ordinary voice distance. Block sight from all operator camera angles, reflected views and Tab. Require one operator on the pad and another at the reader position. Only a legitimate reader receives the arrow list. Others can overhear directions naturally. Prevent staging the sequence by oneself and then switching stations.

While anchored, suspend horizontal movement, preserve camera and proximity chat, and route fresh W/A/S/D edges to ↑/←/↓/→ regardless of facing. Space exits immediately. Start with eight randomized symbols as tuning. Show dim white outlines, pulse cyan for the current arrow, fill correct arrows green bottom-to-top, then illuminate the entire row. Proposed wrong input flashes red, sounds a local detectable buzzer and generates a fresh sequence. Prevent held-key repeats. On interruption release movement and restart this attempt only. Never add inversions, a third player or a second pad.

### Deliberate endgame constraint

A three-person task always requires three distinct living participants. Never reduce, substitute or auto-complete it after deaths. Alien assistance is valid. If progress becomes impossible or the alien refuses, citizens must eliminate the remaining aliens before time runs out. Do not disclose the living role count in a warning.

---

## 08 · Acoustic simulation and Simple Voice Chat

Build a shared station acoustic model used by voice, effects and hunting. Preserve natural speech dynamics with minimal processing. Retain gentle peak protection, microphone calibration and conservative filtering. No strong auto-leveling, voice changer, special recording mode or music anywhere. No radios for communication, player intercom, private alien channel or ventilation voice relay. A transformed player's real voice remains recognizable.

### Signal and event paths

1. Use Simple Voice Chat for live transport. Verify the installed version's supported decoded-sample, routing and playback hooks. Avoid double playback or stacking two distance curves. Separate living, ghost and lobby audiences before delivery. Eliminate group bypass. Warn the host of missing connections without blocking play. Report unknown microphone state honestly.
2. Measure voice activity after noise-floor rejection and before playback processing. Prefer supported server-side metering of transmitted audio. If unavailable, prototype bounded calibrated activity reports correlated with actual voice events. Never infer loudness from packet counts or save recordings. Keep per-listener gain and local mute out of detection calculations.
3. Set unobstructed playback reach to 30 blocks standing and 10 crouching. Crouch immediately applies the whisper cap. Blend gain and filtering smoothly without leaking speech past the cap. Use actual microphone intensity for creature detection. Starting quiet/normal/loud/peak radii are 12/20/26/30 standing and 5/7/9/10 crouched.
4. Build a graph of permanently open arches with material-tagged wall segments. For a source/listener pair compare clear paths, attenuated direct transmission and shortest open paths. Apply distance loss, stronger high-frequency wall filtering and directional arrival from the final visible opening. Mix bounded reflections and reverb. Smooth transitions at corners. Cache stable paths, refresh when endpoints move and bound ray work. Exclude duct shortcuts for voices.
5. Compute hearing from the same geometric losses. One proposed test is path distance ≤ source radius × path transmission × nearby machinery factor × listen multiplier. Machinery reduces detection only near active loud sources. Use the strongest relevant masker, fading toward the edge. Enhanced Listen doubles detection for exactly 5 s, including the ordinary crouched detection base, with occlusion intact. Playback distance stays unchanged. Never route blocked speech as intelligible extended playback.
6. Dispatch time-limited server-authorized pulses. Suppress the supplied mod's duplicate default packet-noise behavior where needed. Track moving subjects while visible. Flush queued living playback and pending voice pulses on death. Resolve dead-sender packets by voice epoch. Retain spatial proximity when groups reunite at results.

### Initial sound targets

| Event | Open detection radius | Pulse |
|---|---|---|
| Silent living target | 3 blocks | Continuous while close |
| Crouched movement | 4 | 0.3 s |
| Walking | 12 | 0.7 s |
| Sprinting | 30 | 1.2 s |
| Landing | 20 | 1 s |
| Dropped prop | 15 | 0.8 s at contact |
| Hard metal throw | 30 | 1.2 s at contact |
| Shotgun / pistol / taser | 90 / 80 / 25 | Up to 2 s |

Tune reverb decay in seconds starting with Atrium 2.6, Command 1.1, Communications 0.6, Laboratory 1.3, Medical 1, Engineering 1.8, Reactor 3.2, Life Support 1.7, Waste 2, Cargo 2.8, Cafeteria 1.2, Hydroponics 0.8 and Lounge 1.6. Test nearby gunfire for brief subtle muffling only.

### Sound production

Commission or author original variations for footwear by surface, cloth, breath, grip, item pairs by impulse, ejection, machinery, footsteps overhead and all ability transitions. The Clapper needs separate irregular airflow, skull and joint movement, weighted feet and claws, crawling, vent contact, tail rattle and localized tail scrape, transformation, listening, lunge, release and hurt sounds. Anchor scraping to the actual moving contact point. Tie sounds to real animation markers, suppress repeated resting contacts and avoid consecutive identical takes.

Occasional dry corporate messages come from fixed speakers on a schedule independent of match events. Suggested 90–180 s with no repeats. Example “The aquarium is closed for inventory. If a fish asks, you haven't seen us.” Never signal a nearby alien or a death.

---

## 09 · Rendering, animation and HUD

Aim for a darker, stylized version of the supplied concept with readable faces and clean saturated room accents. Use 64×64 texel density per full block face. Keep original player skins at native resolution. Assign materials for ceramic, polished resin, aluminum, frosted glass, plastic, rubber, fabric and organic surfaces. Use albedo, emissive, normal, metallic, roughness, opacity and occlusion channels as appropriate.

### Frame plan

Bake static bounce light and soft environmental shadows. Render dynamic shadows from players, machinery, loose objects and the articulated tail. Add transient light for muzzle flashes, electrical arcs, sparks and reactions. Use ambient occlusion, blurred floor/glass/metal reflections with fallback probes, atmospheric light scattering and antialiasing. Compose HDR with controlled neon bloom, exposure adaptation, color grading, restrained lens flares, vignette, slight chromatic aberration and subtle animated grain strongest in shadows. Keep the HUD and legible text out of the post-process chain.

No motion blur, floating dust, lens dirt, blood, threat-driven distortion, proximity warnings or round-driven lighting changes. Subtle character fill keeps skins readable. Match visibility masks in reflections, shadows, first-person hands and auxiliary views. Hidden citizens must not leak into alien vision. Show the actual alien's shadows to citizens.

| Preset | Cost controls |
|---|---|
| Performance | Baked lighting, short shadow atlas, probe reflections, reduced sampling |
| Balanced | Medium shadow resolution, limited screen-space reflections and scattering |
| High | Detailed moving contact shadows, improved reflections and light shafts |
| Cinematic | Highest quality stable sampling and material detail for capture |

All presets preserve clues, silhouette visibility and legibility. Benchmark before promising frame rates. No dedicated cinematic camera, replay or recording system.

### Animation and camera

Use weighted rigid player poses. Layer locomotion, head yaw and hand actions. Add anticipation, recoil, settling and consistent contact points. Share gameplay markers between first-person floating arms and remote full-body playback. Animate movement, pushes, pointing, reach, inspection, item swapping, throwing, weapon mechanics, grabs, release, recovery, vents, tasks, machines, activities and reveal sequences. Provide at least ten proposed static corpse arrangements from prone, supine and side positions with varied rigid arms and leg angles. No death transition. Use the supplied creature rig for the alien.

Apply restrained bob, directional lean, acceleration lag, impacts, landing compression and recoil. Preserve full orientation on creature surfaces. Stabilize ragdoll camera while following the body. Offer shake intensity. Use depth of field only for inspection, aiming or close machinery. Never obscure control instructions.

### Interface

Clear the default screen. Contextually display health on damage/healing, two slots on changes, private ammo on handling, struggle meter while captured, cooldowns as needed and prompts at valid actions. Include the actual bound key in prompts. Keep station map, results, clocks and role screens readable without color alone. No permanent vanilla HUD or identity overlays.

---

## 10 · Implementation boundaries

Use Java 21 and Minecraft Java 1.21.1. Suggested namespace dontmove. Separate common round simulation, server adapters and client presentation so a headless server never loads renderer, audio or client input classes. Build and pin a compatible NeoForge 21.1.x environment after testing. Treat dependency manifests as minimum constraints.

### Local dependency inventory

| Supplied input | Previously observed integration surface | Verify in M0 |
|---|---|---|
| stalker-neoforge-1.21.1-1.0.0.jar | Requires GeckoLib ≥4.5, lists voicechat optional. Clapper rig, animations, become/revert, pulses, camera, tail and microphone integration. | Check actual transformation API and animation bindings, default noise path, player render and death mixins. Restrict ordinary command bypasses. |
| ragdollified-neoforge-1.21.1-1.2.2(1).jar | Requires NeoForge ≥21.1.209 and Zarith ≥0.1.0. Candidate live start/stop, snapshots, camera, impulse and collision callbacks. | Inspect actual signatures, side restrictions, stream owner, synchronization, Jolt availability and death interception. |

This design uses Simple Voice Chat for communication. Pin its Minecraft-compatible release and confirm the actual event surfaces. Permit players with a failed voice connection after a warning. A connection failure differs from a missing dependency during development. Document fallback behavior.

JARs are external inputs. The package includes their exact SHA-256 identities in the build input list. Stalker's manifest says All Rights Reserved and Ragdollified's says CUSTOM. Reference installed dependencies through adapters. Do not bundle or alter the binaries by default. Existing clips or class names do not prove a working feature. Verify on a running server with remote clients.

### Data ownership

- Match record stores world/session ID, monotonically increasing round ID, phase, frozen settings, start/end ticks, participants, task state, active server items, winner and event ledger.
- Participant record stores UUID, presence, private role, life state, form, locomotion, both health pools, damage tick, stamina, deadlines, paired victim ID, two item IDs, selected slot and optional body serial. Keep role, form, life and movement orthogonal.
- World records cover reachable sockets, anchor transforms, collision hulls, material and acoustic tags, vent graph, task instances, item ownership and immutable spawn templates.
- Client intents include round ID, request sequence and target or input edge. Server validates phase, sender, authority, ownership, reach, geometry, cooldowns, fit and slot revision. Derive damage, role eligibility and ammunition on the server.
- Broadcast public state deltas to appropriate observers. Unicast private role, unused slot, puzzle clue, ammo and alien pulses only to entitled recipients. Send clock baseline and periodic corrections. Reject stale body serials and canceled interactions. Full snapshots on join must respect observer permissions.
- Authoritative ordering per tick processes departing participants and releases, legal inputs, movement and contact, damage and deaths, objective commits, then timers. Check victory after each atomic event and stop mutations on result. Use one server thread for simulation decisions. Pass bounded immutable data between audio/render threads and simulation.

### Recovery and development

Persist presets, role weights and statistics by UUID with versioned records and atomic writes. Commit one ledger per completed round. Start clean in the shuttle after interrupted server sessions. Dirty-object restoration must match original template counts. Exclude development trials from leaderboards.

Provide a separate debug world or build profile with test fixtures for abilities, item spawns, camera transitions, attack windows, artificial impacts, support tracking, all puzzles, lighting, acoustic paths, connection loss and reset. Use deterministic automated fixtures for role-dependent tests. Do not expose manual role assignment to any host. Do not add a recording environment. Profile server tick times, network traffic, voice latency, renderer cost and retained bodies after teardown.
