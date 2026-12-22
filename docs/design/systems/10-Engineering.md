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
