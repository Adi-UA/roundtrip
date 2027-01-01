#!/usr/bin/env python3
"""Encodes captured Roundtrip cinematic PNG sequences into hero GIFs, WebPs, contact sheets, and a stitched MP4 trailer."""

from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

SCENE_ORDER = [
    "bank_shot",
    "ricochet_blink",
    "fire_and_ice",
    "tidal_vortex",
    "clash_of_rings",
    "solar_burst",
]

MAX_GIF_BYTES = 10_000_000
# (frames per second, width in pixels), smoothest first
GIF_SETTINGS = [(20, 540), (15, 540), (15, 480), (12, 480), (12, 420), (10, 400), (8, 400), (8, 360)]


def run(cmd: list[str]) -> None:
    subprocess.run(cmd, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)


def encode_gif(source: list[str], gif_path: Path) -> None:
    """Writes the smoothest GIF from GIF_SETTINGS that stays under GitHub's image size limit."""
    for gif_fps, width in GIF_SETTINGS:
        scale = f"fps={gif_fps},scale={width}:-1:flags=lanczos"
        run([
            "ffmpeg", "-y", *source,
            "-filter_complex",
            f"{scale},split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];"
            "[b][p]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle",
            "-loop", "0",
            str(gif_path),
        ])
        if gif_path.stat().st_size <= MAX_GIF_BYTES:
            return
    raise RuntimeError(f"{gif_path} is over {MAX_GIF_BYTES} bytes at every GIF setting")


def encode_scene(scene_dir: Path, out_root: Path, fps: int) -> Path | None:
    frames = sorted(scene_dir.glob("frame_*.png"))
    if not frames:
        return None

    name = scene_dir.name
    clips_dir = out_root / "clips"
    gifs_dir = out_root / "gifs"
    sheets_dir = out_root / "sheets"
    for d in (clips_dir, gifs_dir, sheets_dir):
        d.mkdir(parents=True, exist_ok=True)

    pattern = str(scene_dir / "frame_%04d.png")
    clip_mp4 = clips_dir / f"{name}.mp4"
    gif_path = gifs_dir / f"{name}.gif"
    sheet_path = sheets_dir / f"{name}_sheet.png"

    # 1. Crisp H.264 clip (y-axis subtle fade-in/out for clean trailer cuts)
    duration = len(frames) / fps
    fade_out_start = max(0.0, duration - 0.30)
    run([
        "ffmpeg", "-y",
        "-framerate", str(fps),
        "-i", pattern,
        "-vf", f"fade=t=in:st=0:d=0.25,fade=t=out:st={fade_out_start:.2f}:d=0.30,format=yuv420p",
        "-c:v", "libx264", "-crf", "17", "-preset", "slow",
        str(clip_mp4),
    ])

    # 2. Modrinth/GitHub hero GIF
    encode_gif(["-framerate", str(fps), "-i", pattern], gif_path)

    # 3. 3x3 contact sheet for fast visual review
    step = max(1, len(frames) // 9)
    run([
        "ffmpeg", "-y",
        "-framerate", str(fps),
        "-i", pattern,
        "-vf", f"select='not(mod(n\\,{step}))',scale=426:240,tile=3x3",
        "-frames:v", "1",
        str(sheet_path),
    ])

    print(
        f"Encoded {name}: {len(frames)} frames -> "
        f"GIF ({gif_path.stat().st_size // 1024} KB), "
        f"MP4 ({clip_mp4.stat().st_size // 1024} KB)"
    )
    return clip_mp4


def stitch_trailer(clips: list[Path], out_mp4: Path) -> None:
    if not clips:
        return
    concat_file = out_mp4.parent / "concat_list.txt"
    concat_file.write_text("".join(f"file '{c.resolve()}'\n" for c in clips), encoding="utf-8")
    run([
        "ffmpeg", "-y",
        "-f", "concat", "-safe", "0",
        "-i", str(concat_file),
        "-c", "copy",
        str(out_mp4),
    ])
    concat_file.unlink(missing_ok=True)
    print(f"Stitched trailer: {out_mp4} ({out_mp4.stat().st_size // 1024} KB)")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", default="run/fabric/cinematic", help="Captured frames root")
    parser.add_argument("--output", default="media", help="Output media root")
    parser.add_argument("--fps", type=int, default=60, help="Output primary playback FPS")
    args = parser.parse_args()

    if shutil.which("ffmpeg") is None:
        print("ffmpeg is required on PATH", file=sys.stderr)
        return 1

    in_root = Path(args.input)
    out_root = Path(args.output)
    for name in SCENE_ORDER:
        scene_dir = in_root / name
        if scene_dir.is_dir():
            encode_scene(scene_dir, out_root, args.fps)

    clips = [
        out_root / "clips" / f"{name}.mp4"
        for name in SCENE_ORDER
        if (out_root / "clips" / f"{name}.mp4").is_file()
    ]
    if clips:
        trailer = out_root / "roundtrip_trailer.mp4"
        stitch_trailer(clips, trailer)
        encode_gif(["-i", str(trailer)], out_root / "gifs" / "roundtrip_trailer.gif")
    else:
        print(f"No captured scenes found in {in_root}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
