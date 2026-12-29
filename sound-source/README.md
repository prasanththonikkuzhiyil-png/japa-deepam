# Count sound source

bead-bounce.ogg is the count sound, supplied by the owner and approved by him on
29 December 2026: a bead landing and bouncing two or three times, soft.

The file here is the master, byte for byte as he sent it (Opus in Ogg, 48 kHz mono,
0.556 s). `app/src/main/res/raw/bead_bounce.ogg` is a copy of this same file, not a
re-encode, so replacing the count sound means replacing both.

It plays on the counter only, once per count, gated by "Sound on each count".
Every other tap in the app keeps click.ogg, and the mala bell keeps bell.ogg.
