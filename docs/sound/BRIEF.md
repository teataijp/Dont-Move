# Sound brief: Don't Move 1.6.0

The owner asked for: "custom sound effects ... Use sound engineers and developers to make sounds inspired from horror games and
sci-fi games like Alien Isolation. These sounds should be professionally made and dynamic inside of the game."

**Direction.** A tired, human-built space station with something alive inside it. Analogue sci-fi: relays, tape-worn tones,
pneumatics, heavy magnets, cheap speakers, big cold metal. Dread comes from space, silence and things heard through walls, not
from constant loudness. Genre inspiration only: never imitate a specific recognisable sound, motif, melody or creature call of
Alien: Isolation or any other work. Everything is synthesised from our own code. No samples, no downloads, no AI audio services.

**Quality bar.** The present sounds are thin single-idea recipes ("a noise burst with an envelope"). Every new one is built like
a film effect: attack / body / tail / sweetener layers, each different in timbre and slightly offset in time; a sub or weight
layer where mass is involved; a character layer (friction, resonance, wet, electrical); real level contrast between moments; a
tail that ends naturally in silence. Takes of one event must differ in structure (timing, pitch, which layer dominates), not only
in noise seed. Avoid: naked sine beeps, obvious white-noise bursts, musical chimes that sound like a phone, constant hiss,
harsh 2-5 kHz build-up, clicks at the ends, everything being the same length or the same spectrum.

**Nobody here can hear.** Work with evidence: `python3 tools/assets/listen.py /tmp/x.png a.ogg b.ogg` draws waveform and
spectrogram and prints level, crest and band balance. Look at the picture of every event at least once, compare with the old
take, and judge as a mixer would: does energy sit where the described object has it, is there an attack, are layers visible, does
the tail decay, is a hit crest > 12 dB, is a breath not flat noise. Never claim you listened.

**Tools.** `tools/assets/audiolib/dsp.py` (struck bodies, noise, envelopes, loops) and `studio.py` (stick-slip friction, groans,
bowed wires, plucked wires, granular, tape speed, convolution spaces, comp, punch, sat, weight, master, circular loop tools).
Read both fully first, and `human.py`/`creature.py` for the idiom. Keep helper functions you need in your own file. Runtime
deps: numpy, scipy only.

**How a recipe is written** (in your own file, registered last, so it replaces the old one of the same name):
    from studio import *
    from human import add
    add('alien.step', fn, db=-20, range=26, dur=.7, var=6, sub='Heavy steps', hd=True)
- `fn(r, seconds) -> mono array`; may return longer than `seconds`. `r` is a seeded numpy Generator: use only it for randomness.
- `hd=True` makes your `dur` and `var` count (otherwise old request files override them). Always set it.
- Keep `db`, `range` and `sub` (subtitle) as the old entry has them unless there is a reason; find them in `sounds.json`,
  `src/main/lang/audio.json` and the old recipe. `db` is loudness of the loudest 60 ms; a mix pass comes later. The hearing
  distance is a game rule: do not change `range` of existing events.
- Several events are cut or retriggered by gameplay: grep the Java use of each event (`"name"` or composed names) and keep the
  *informative onset* where it was: attack within the first 20 ms for reactions to input (checker: nothing may start later than
  60 ms), and do not make rapid sounds (steps, clicks, shots, claw steps) long enough to smear: tails there under about .5 s.
- Loops: `loop=True`, seamless (use loop* helpers, `wrap`, `circ`, `circspace`); length up to 14 s for beds; `stream=True` beds.
- Positional sounds are mono. Only sounds played in the listener's head may be stereo (`wide`, shape (n,2)).
- Render: `python3 tools/assets/audio.py --only prefix,prefix` then `--check`. 2 CPU cores are shared by six people: render only
  what you changed, never everything. One take must render in under ~2 s.
- Size budget for the whole mod: 22 MB of ogg. Takes: 4-8 for frequent sounds, 2-4 for rare ones.

**Fairness rules (the game is hidden-role social deduction).** Sound must never tell anyone who the alien is, or that one is
near, except through the existing audible events at their existing ranges. Private feedback stays private. Sounds that imitate a
gameplay cue (vent crawling, claws, a morph) must not be used as random scares.

**Working rules.** Work only in your own git worktree (path in your task) on your branch; edit only the files named as yours; never
`git add` generated ogg, `sounds.json` or `src/main/lang/audio.json` (restore them with `git checkout` before committing: they
are regenerated once after all branches join). Commit your source. Do not push. Do not start subagents. No game server runs
unless your task says so. Finish with a short report: what you made, what you checked and what you could not, any new event names.
