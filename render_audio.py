"""Generate the offline alarm recordings with Kokoro ONNX and FFmpeg."""
import argparse
import math
import pathlib
import subprocess
import tempfile
import wave
from array import array

import numpy as np
from kokoro_onnx import Kokoro

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("model", help="Path to kokoro-v1.0.int8.onnx")
parser.add_argument("voices", help="Path to voices-v1.0.bin")
args = parser.parse_args()
voice = Kokoro(args.model, args.voices)

root = pathlib.Path(__file__).resolve().parent
for style in ("meditations", "adapted"):
    rows = [line.split("\t", 1) for line in (root / f"{style}.tsv").read_text().splitlines()]
    for index, (_, quote) in enumerate(rows):
        with tempfile.TemporaryDirectory() as directory:
            tone = pathlib.Path(directory) / "tone.wav"
            spoken = pathlib.Path(directory) / "speech.wav"
            speech, voice_rate = voice.create(
                quote.replace("—", ", "), voice="bm_george", speed=0.91, lang="en-gb"
            )
            with wave.open(str(spoken), "wb") as output:
                output.setparams((1, 2, voice_rate, 0, "NONE", "not compressed"))
                pcm = (np.clip(speech, -1, 1) * 32767).astype("<i2")
                output.writeframes(pcm.tobytes())
            samples = array("h")
            sample_rate = 16000
            for sample in range(int(1.1 * sample_rate)):
                time = sample / sample_rate
                value = 0
                for start, frequency in [(0, 523.25), (0.32, 659.25)]:
                    age = time - start
                    if age >= 0:
                        value += min(1, age * 100) * math.exp(-7 * age) * math.sin(2 * math.pi * frequency * age)
                samples.append(int(10500 * value))
            with wave.open(str(tone), "wb") as output:
                output.setparams((1, 2, sample_rate, 0, "NONE", "not compressed"))
                output.writeframes(samples.tobytes())
            subprocess.run([
                "ffmpeg", "-loglevel", "error", "-y", "-i", str(tone),
                "-i", str(spoken),
                "-filter_complex",
                f"[1:a]asetrate={round(voice_rate * 0.94)},aresample=24000,"
                "volume=1.25,alimiter=limit=0.9,apad=pad_dur=3[voice];"
                "[0:a][voice]concat=n=2:v=0:a=1",
                "-c:a", "libvorbis", "-q:a", "4",
                str(root / "res" / "raw" / f"{style}_{index}.ogg")
            ], check=True)

    with (root / "res" / "raw" / f"{style}.txt").open("w") as output:
        for section, quote in rows:
            output.write(f"{section}\t{quote}\n")
