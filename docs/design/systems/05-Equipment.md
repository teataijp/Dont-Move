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
