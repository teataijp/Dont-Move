# Testing Don't Move

Three layers, cheapest first. "Local" is the development machine with `/home/claude/mcdev`; it cannot run a game client.

| Layer | Command | Proves |
|---|---|---|
| Pure logic | `tools/build.sh && tools/unit.sh` (CI: `./gradlew build`) | maths, state machines without Minecraft |
| Server with bots | `tools/server.sh <prefix>[,<prefix>] [seconds]` | real dedicated server, real join path, real payload handlers |
| Real clients | GitHub workflow `client` | rendering, input, HUD, two remote clients, integrated server |

Results of a fixture are `PASS`, `FAIL` or `SKIP`. SKIP means the module it needs is still an inert default; it is never counted as a pass.
Bots prove nothing about rendering, voice or latency.

## Server fixtures

`tools/server.sh all 1500` runs everything. The whole-game fixtures live in `ScenarioTests.java`:

| Fixture | Checks |
|---|---|
| `scenario/roster-6`, `-8`, `-12` | natural role draw (1, 1, 2 aliens), separate Atrium starts, everyone back in the shuttle empty-handed |
| `scenario/citizens-by-objectives`, `-by-kills`, `aliens-by-kills`, `aliens-by-timeout` | each victory cause, the winner that clients are told, results then lobby in about 200 ticks |
| `scenario/death` | one death, items dropped once, ghost, no second kill |
| `scenario/stale-payloads` | every client payload with a round id is replayed with the previous id and changes nothing; garbage from all players never throws or kicks |
| `scenario/private-data` | everything an ordinary citizen receives is re-encoded as wire bytes and searched for roles, aliens, ammunition, hidden slots and puzzle data |
| `scenario/disconnects` | leaving in every phase, last alien leaves, no respawn by reconnect, empty server returns to the lobby |
| `scenario/twenty-rounds` | round ids, entity counts, dug blocks restored, heap after GC |

An interrupted server needs two boots of the same world:

    tools/server.sh restart/a 200          # killed in the middle of a round
    KEEP=1 tools/server.sh restart/b 200   # must start in a clean lobby

Objectives in `citizens-by-objectives` are committed through a wrapped `TaskService`, so the victory path is real but the puzzles are not
played. Puzzle rules belong to `TaskTests`. Fixed roles are written by reflection right after the draw and before the reveal.

## Manual sessions

Put `dontmove-dev.jar` next to the mod and start the game and server with `-Ddontmove.dev=true`. Never ship that jar.
`/dmdev status | bots <n> | start [aliens] | tp <room or anchor> | give <item> | hurt <player> <hp> | ragdoll <player> | revert <player> | complete | end citizens|aliens | skip <seconds>`.

## Real clients on GitHub

`.github/workflows/client.yml` starts a dedicated server with the world preset and two clients ("Actor" plays, "Camera" films) on software
OpenGL (Mesa llvmpipe, Xvfb, 1280x720). Each part is its own job and replaces its own results branch:

| Part | Source | Branch | Films |
|---|---|---|---|
| `tour/lobby` | `TourLobby` | `ci-lobby` | every activity in use, guide, host panel, then the same world once in singleplayer |
| `tour/tasks` | `TourTasks` | `ci-tasks` | all 16 jobs, establishing shot and mid-use; job 16 from operator and reader |
| `tour/fight` | `TourFight`, `Tour` | `ci-fight` | reveal, HUD, ragdolls, guns, alien, vents, ghosts, results, leaderboard (render distance 12) |
| `tour/sound` | `TourSound` | `ci-sound` | `AudioClient.status` with a creature behind a wall (nothing may change) and in view |
| `tour/items` | `Tour`, `TourFight.latency` | `ci-items` | rooms, map, every item, recovery at 80 and 180 ms (render distance 10) |

    echo "tour/lobby,tour/tasks,tour/items,tour/fight $(date +%s)" > .github/client-run     # name only the parts you need
    git add .github/client-run && git commit -m "Client tour" && git push origin dev/qa
    gh run watch -R teataijp/Dont-Move $(gh run list -R teataijp/Dont-Move -w client -L 1 --json databaseId --jq '.[0].databaseId')
    tools/fetch_ci.sh lobby tasks items fight          # out-ci/<part>/SUMMARY.txt, Actor/*.jpg, Camera/*.jpg, logs

A failed step does not stop its tour. The client half that presses keys, moves the camera and takes pictures is `client/ClientRunner.java`.
Clients draw about three frames a second, so bursts slow the server down (`pace`); a picture that needs an exact tick can still miss it.
Clients of `tour/items` connect through `tools/relay.py`, which delays both directions; the step writes the delay into a file.
The recovery lines in the log compare the position after getting up on the server and both clients. The latency steps test voluntary slides, not throws.
`PERF` and deck arrival lines are software rendering on two virtual CPUs shared by three JVMs: compare them between runs, never quote them as
player frame rates or loading times. Voice cannot be tested there.

Server fixtures run there too, without clients: write `server:scenario $(date +%s)` or `server:restart $(date +%s)` (does both boots) into
`.github/client-run` instead. Once the workflow is on `main`: `gh workflow run client -R teataijp/Dont-Move --ref <branch> -f tour=tour/fight`.

## Builds

`.github/workflows/build.yml` compiles with Gradle, runs the pure tests, checks that the jar contains no developer or third-party classes and,
on `main` only, puts the jar on branch `builds`: `git fetch origin builds && git checkout FETCH_HEAD -- .` in an empty folder.

`tools/fetch_deps.sh` fills `libs/` from `tools/deps.lock`: GeckoLib and Simple Voice Chat from Modrinth by content hash, Stalker from the
orphan branch `ci-deps`, Ragdollified 1.2.2 and Zarith 0.4.0 from their official CurseForge links (override with the repository variables
`URL_RAGDOLLIFIED` and `URL_ZARITH`). All are checked by SHA-256 and none may be committed. If a link is emptied, a signature-only stub
(`tools/make_stubs.py`, `tools/stubs/*.sig`) takes its place: it compiles and boots but has no physics, so ragdoll pictures from such a run
are not evidence. Locally, `MODS_DIR=/home/claude/mcdev/mods tools/fetch_deps.sh` copies the real jars.
Regenerate a stub after a dependency update with `tools/make_stubs.py dump <jar> tools/stubs/<mod>.sig com/raiiiden/<mod>/`.
