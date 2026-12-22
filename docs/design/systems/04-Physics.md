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
