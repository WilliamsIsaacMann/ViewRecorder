#!/usr/bin/env python3
"""Mux a View Recorder frame sequence into an MP4 with ffmpeg.

The recorder pauses while a GUI is open, so the frames are numbered
consecutively and constant-frame-rate playback already excludes the inventory
time - no timestamp maths is needed here. frames.csv is kept for reference and
for players who want variable-frame-rate output.

Usage:
    python3 tools/frames_to_mp4.py recordings/recording-20261221-180000
    python3 tools/frames_to_mp4.py <recording dir> --fps 20 --crf 16
"""
import argparse
import json
import os
import subprocess
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("recording")
    parser.add_argument("--output", default=None)
    parser.add_argument("--fps", type=float, default=None,
                        help="override metadata captureFps")
    parser.add_argument("--crf", type=int, default=18)
    args = parser.parse_args()

    metadata_path = os.path.join(args.recording, "metadata.json")
    frames_dir = os.path.join(args.recording, "frames")
    if not os.path.isdir(frames_dir):
        raise SystemExit(f"no frames directory in {args.recording}")

    metadata = {}
    if os.path.isfile(metadata_path):
        with open(metadata_path, encoding="utf-8") as handle:
            metadata = json.load(handle)

    fps = args.fps or metadata.get("captureFps") or 20
    extension = "png" if metadata.get("format") == "png" else "jpg"
    first = sorted(f for f in os.listdir(frames_dir) if f.endswith("." + extension))
    if not first:
        raise SystemExit(f"no .{extension} frames in {frames_dir}")

    output = args.output
    if not output:
        name = os.path.basename(os.path.normpath(args.recording)) + ".mp4"
        exported = os.path.join("recordings", "exported")
        os.makedirs(exported, exist_ok=True)
        output = os.path.join(exported, name)

    command = [
        "ffmpeg", "-y",
        "-framerate", str(fps),
        "-start_number", "1",
        "-i", os.path.join(frames_dir, f"%06d.{extension}"),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", str(args.crf),
        output,
    ]
    print(" ".join(command))
    result = subprocess.run(command)
    if result.returncode != 0:
        sys.exit(result.returncode)
    print(f"wrote {output}")


if __name__ == "__main__":
    main()
