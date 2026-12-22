# Don't Move: engineering contract

Spec: `docs/design/Dont-Move-Master.md` (binding), chapters in `docs/design/systems/`, tests in `docs/design/Dont-Move-Roadmap.md`,
look in `docs/design/Concept.png`. "Proposed" numbers may be tuned, everything else is a requirement. Never silently change a mechanic to make a test pass.

## Workflow
- You own ONE module: its package(s), its `src/main/lang/<module>.json`, its `dontmove.<module>.mixins.json` (package `com.dontmove.<module>.mixin`),
  its fixtures `src/dev/java/com/dontmove/dev/<Module>Tests.java` (class with `public static void register()`), its pure tests `src/test/java/com/dontmove/<module>/*Test.java`,
  its asset script `tools/assets/<module>.py`. Do not edit other modules, `api/`, `core/`, `client/ClientState.java`, `Inputs`, `InputContext`, build scripts.
  You MAY add new pure classes to `core/` if only you use them. If a shared contract is missing something, work around it locally and say so in your report.
- `tools/build.sh` compiles everything (real NeoForge 21.1.268 classes + required mods) and makes the production jar. `tools/unit.sh` runs pure tests.
  `tools/server.sh <fixture-prefix> [seconds]` boots a real dedicated server with bots and prints `[DMTEST]` results; full log `run/out.log`. Read `SmokeTests.java`, `TestCtx`, `Bot` first.
  Only two servers run at once on this machine (it queues); give Bash calls a 600000 ms timeout. Filter to your own fixtures.
- Look up signatures with `source tools/env.sh; javap -p -cp $MC/mc-dev.jar net.minecraft.…` (add `-c` for behaviour). Dependency jars: `$MC/mods`, unpacked Stalker/Ragdollified/Zarith in `$MC/x/`, Stalker source in `/home/claude/stalker` (branch aaa-animations = the supplied jar). Never guess a signature. There is no internet for Maven.
- No game client can run on this machine (no LWJGL natives). Client code must still compile and be written defensively. Real client runs with screenshots happen later in CI.
- Commit often on your current branch with `git add` of your own files. Never push, switch branches, or touch other worktrees. No sub-agents.
- Quality bar: this is played live by a YouTube group. No TODOs, no placeholder behaviour, no log spam, no per-tick allocation storms, no blocking the server thread.
  Prefer compact, readable code; comments only for the non-obvious. Untrusted input: every client payload checks phase, round id, liveness, ownership, reach, line of sight, cooldown on the server.

## Runtime rules
- Everything is gated by `Services.station.isStation(level)`; ordinary worlds must be untouched.
- Server is authoritative. Cross-module calls go through `Services.*` (null-safe inert defaults). Your `init` installs your implementation. Never import another module's internals.
- Send payloads only through `Net.*`. Register your own payloads on `RegisterPayloadHandlersEvent` with ids `dontmove:<module>/<name>`. Client handlers live in `<module>/client` and are only referenced behind a dist check / lambda so a dedicated server never loads them.
- Private data (role, hidden slot, ammo, puzzle solutions/clues, alien pulses) goes only to entitled players. Fellow-alien info only to aliens.
- Items live in vanilla inventory slots 0 and 1 only. The other vanilla slots stay empty. Selected slot = vanilla `inventory.selected` (0 or 1).
- Vanilla health is held at max; real health is `Participant.health`. Hurt players only with `Services.health.hurt`.
- Priority inside a server tick: departures/releases, inputs, movement/contact, damage/deaths, objectives, timers. Victory is checked after each atomic event.
- Right-click targets implement `api/Interactive` (blocks or entities). The player module does targeting, prompts and validation.
- Controls: implement `InputContext` and `Inputs.register` it. HUD: NeoForge `RegisterGuiLayersEvent`, drawn with `client/ui/Ui`. Default screen stays clear; show things contextually, with the bound key name from `Inputs.keyName`.
- Sounds: `Sfx.play(level, pos, "group.name", vol, pitch)`. List every name you use with a one-line description in `tools/assets/sounds/<module>.txt` as `name | description | seconds | variants`. The audio engineer synthesises them all. Gameplay noise is a separate call to `Services.noise`.
- 20 ticks/s. Velocities in code are blocks/tick unless named otherwise.

## Geometry
- North is -Z. Deck centre (0,0); floor block y=63, feet y=64. Plaza radius 20, promenade to 30, departments 30-55 as 30-degree wedges, `core/Room` has the order, colours and polar helpers (`x(radius, offsetDeg)`).
- Neighbouring rooms connect through permanently open arches (5-8 wide) in the radial walls near radius ~43; each room opens to the promenade at radius 30. No doors anywhere. 13 ceiling vents, one per Room, joined by an overhead duct ring with spurs.
- Shuttle: centre (0, -125), floor block y=89, feet y=90, footprint 38 (x) x 44 (z), interior about x -18..18, z -146..-104, two storeys, big window facing south (+Z) toward Asterion.
- World is drawn once into `StationTemplate` through `Canvas` parts (`StationTemplate.addPart(order, drawer)`), then world generation and reset both use it. Later orders overwrite earlier ones.
- Original art only: no third-party game content. Block textures 64x64, saturated clean accents on ivory/black titanium, slightly darker than the concept. No blood, floating dust or flashlights.
