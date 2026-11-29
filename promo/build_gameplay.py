"""Gameplay teaser from first-person server renders: slow zoom, captions, end card."""

from __future__ import annotations

import json
import os

from PIL import Image, ImageDraw

import build_videos as base

HERE = os.path.dirname(os.path.abspath(__file__))
SCENES = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes4"
SIZE = (720, 1280)
FPS = 24

SEGMENTS = [
    ("c3.png", "THIS IS GALEHEART", 2.8),
    ("c2.png", "NO /HOME. NO /TPA.", 2.4),
    ("c5.png", "THE SKY IS HOSTILE", 2.4),
    ("c4.png", "TEN HEARTS. ONE WORLD.", 2.8),
]

CAPTION_Y = 1010


def load(name):
    image = Image.open(os.path.join(SCENES, name)).convert("RGB")
    return image.resize(SIZE, Image.LANCZOS)


def ken_burns(image, progress, zoom=0.07, pan_x=14, pan_y=-10):
    scale = 1.0 + zoom * progress
    width = int(SIZE[0] * scale)
    height = int(SIZE[1] * scale)
    scaled = image.resize((width, height), Image.LANCZOS)
    max_x = width - SIZE[0]
    max_y = height - SIZE[1]
    left = int(max_x / 2 + pan_x * progress)
    top = int(max_y / 2 + pan_y * progress)
    return scaled.crop((max(0, min(max_x, left)), max(0, min(max_y, top)),
                        max(0, min(max_x, left)) + SIZE[0], max(0, min(max_y, top)) + SIZE[1]))


def caption(draw, text, alpha):
    size = 54 if len(text) < 22 else 42
    value = int(255 * max(0.0, min(1.0, alpha)))
    draw.text((SIZE[0] // 2, CAPTION_Y), text, font=base.font(size),
              fill=(value, value, value), anchor="mm",
              stroke_width=4, stroke_fill=(0, 0, 0, int(190 * max(0.0, min(1.0, alpha)))))


def main():
    logo = base.logo_image(520)
    writer = base.open_writer(os.path.join(HERE, "gameplay2.mp4"))

    events = [(0.0, "whoosh", 0.8)]
    clock = 0.0
    for _, _, duration in SEGMENTS:
        events.append((clock + 0.04, "impact", 0.7))
        clock += duration
    events.append((clock, "chime", 0.9))

    clock = 0.0
    for name, text, duration in SEGMENTS:
        image = load(name)
        frames = int(FPS * duration)
        for index in range(frames):
            progress = index / max(1, frames - 1)
            frame = ken_burns(image, progress).convert("RGBA")
            draw = ImageDraw.Draw(frame)
            fade_in = min(1.0, (index / FPS) / 0.3)
            fade_out = min(1.0, (duration - index / FPS) / 0.35)
            caption(draw, text, min(fade_in, fade_out))
            base.emit(writer, frame)
        clock += duration

    end_frames = int(FPS * 1.6)
    for index in range(end_frames):
        progress = index / max(1, end_frames - 1)
        frame = Image.new("RGBA", SIZE, (7, 10, 15, 255))
        draw = ImageDraw.Draw(frame)
        alpha = min(1.0, progress / 0.35)
        layer = base.fade_in(logo, alpha)
        frame.alpha_composite(layer, ((SIZE[0] - layer.width) // 2, 500))
        if progress > 0.3:
            draw.text((SIZE[0] // 2, 940), "DISCORD IN BIO", font=base.font(30),
                      fill=(255, 255, 255), anchor="mm")
            draw.text((SIZE[0] // 2, 1000), "d3.rionix.cloud:25039", font=base.font(26),
                      fill=(150, 200, 225), anchor="mm")
        base.emit(writer, frame)

    writer.close()
    print("written gameplay2.mp4")

    with open(os.path.join(HERE, "gameplay_timing.json"), "w", encoding="utf-8") as handle:
        json.dump({"gameplay2.mp4": events}, handle, indent=1)
    print("timing written")


if __name__ == "__main__":
    main()
