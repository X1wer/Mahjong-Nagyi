"""Generates the game's short sound effects into app/src/main/res/raw (16-bit mono WAV).

Run from the project folder:  python tools/make_sounds.py
"""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"


def bell(freq, length, volume=0.5, decay=6.0):
    """A soft bell-like note: a sine with a quieter octave, fading out."""
    n = int(RATE * length)
    out = []
    for i in range(n):
        t = i / RATE
        attack = min(1.0, t / 0.008)
        env = attack * math.exp(-decay * t)
        s = math.sin(2 * math.pi * freq * t) + 0.3 * math.sin(2 * math.pi * 2 * freq * t)
        out.append(volume * env * s / 1.3)
    return out


def silence(length):
    return [0.0] * int(RATE * length)


def mix_sequence(notes):
    """notes: list of (start_seconds, samples)."""
    total = max(int(start * RATE) + len(s) for start, s in notes)
    out = [0.0] * total
    for start, s in notes:
        o = int(start * RATE)
        for i, v in enumerate(s):
            out[o + i] += v
    return out


def write(name, samples):
    OUT.mkdir(parents=True, exist_ok=True)
    peak = max(1e-9, max(abs(v) for v in samples))
    scale = min(1.0, 0.95 / peak)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(v * scale * 32767)) for v in samples))


def main():
    # Selecting a tile: a short, quiet tick.
    write("tap", bell(1046.5, 0.09, volume=0.35, decay=40))
    # A pair taken: two rising notes.
    write("match", mix_sequence([(0.0, bell(659.3, 0.35, 0.5, 9)), (0.09, bell(987.8, 0.45, 0.5, 7))]))
    # A tile that cannot be taken: a soft low note, not a buzzer.
    write("wrong", bell(220.0, 0.25, volume=0.45, decay=14))
    # Shuffle: a quick run of notes up.
    notes = [523.3, 587.3, 659.3, 698.5, 784.0]
    write("shuffle", mix_sequence([(i * 0.05, bell(f, 0.2, 0.35, 18)) for i, f in enumerate(notes)]))
    # Level done: a happy arpeggio.
    arp = [523.3, 659.3, 784.0, 1046.5]
    seq = [(i * 0.15, bell(f, 0.6, 0.5, 5)) for i, f in enumerate(arp)]
    seq.append((0.6, bell(1046.5, 1.2, 0.45, 2.5)))
    seq.append((0.6, bell(784.0, 1.2, 0.3, 2.5)))
    write("win", mix_sequence(seq))


if __name__ == "__main__":
    random.seed(1)
    main()
