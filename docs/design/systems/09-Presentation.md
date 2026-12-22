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
