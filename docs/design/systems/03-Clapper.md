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
