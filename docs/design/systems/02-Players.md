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
