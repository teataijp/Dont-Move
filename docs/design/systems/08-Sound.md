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
