"""Builds a gameplay teaser from viewer screenshots: slow zoom, captions, end card."""

from __future__ import annotations

import math
import os

from PIL import Image, ImageDraw, ImageFilter

import build_videos as base

HERE = os.path.dirname(os.path.abspath(__file__))
SCENES = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes"
SIZE = (720, 1280)
FPS = 24

SEGMENTS = [
    ("s1.png", "THIS IS GALEHEART", 3.0),
    ("s2.png", "NO /HOME. NO /TPA.", 2.6),
    ("s3.png", "THE SKY IS HOSTILE", 2.6),
    ("s4.png", "TEN HEARTS. ONE WORLD.", 3.0),
]

CAPTION_Y = 980


def load(name):
    path = os.path.join(SCENES, name)
    image = Image.open(path).convert("RGB")
    return image.resize(SIZE, Image.LANCZOS)


def ken_burns(image, progress, zoom=0.08, pan_x=18, pan_y=-12):
    scale = 1.0 + zoom * progress
    width = int(SIZE[0] * scale)
    height = int(SIZE[1] * scale)
    scaled = image.resize((width, height), Image.LANCZOS)
    max_x = width - SIZE[0]
    max_y = height - SIZE[1]
    left = int(max_x / 2 + pan_x * progress)
    top = int(max_y / 2 + pan_y * progress)
    left = max(0, min(max_x, left))
    top = max(0, min(max_y, top))
    return scaled.crop((left, top, left + SIZE[0], top + SIZE[1]))


def shade(frame):
    overlay = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    for y in range(SIZE[1]):
        if y < 320:
            alpha = int(90 * (1 - y / 320))
        elif y > 780:
            alpha = int(150 * ((y - 780) / (SIZE[1] - 780)) ** 1.4)
        else:
            alpha = 0
        if alpha:
            draw.line([(0, y), (SIZE[0], y)], fill=(0, 0, 0, alpha))
    return frame.convert("RGBA")


def main():
    logo = base.logo_image(520)
    writer = base.open_writer(os.path.join(HERE, "gameplay.mp4"))

    total = sum(segment[2] for segment in SEGMENTS) + 1.6
    events = [(0.0, "whoosh", 0.7)]
    clock = 0.0
    for name, text, duration in SEGMENTS:
        events.append((clock + 0.05, "impact", 0.55))
        clock += duration
    events.append((clock, "chime", 0.8))

    clock = 0.0
    for name, text, duration in SEGMENTS:
        image = load(name)
        frames = int(FPS * duration)
        for index in range(frames):
            progress = index / max(1, frames - 1)
            frame = shade(ken_burns(image, progress))
            draw = ImageDraw.Draw(frame)
            alpha = min(1.0, (index / FPS) / 0.35)
            if progress > 0.75:
                alpha *= max(0.0, (1.0 - progress) / 0.25)
            shade_value = int(255 * max(0.15, alpha))
            size = 52 if len(text) < 22 else 40
            draw.text((SIZE[0] // 2 + 2, CAPTION_Y + 2), text, font=base.font(size),
                      fill=(0, 0, 0), anchor="mm")
            draw.text((SIZE[0] // 2, CAPTION_Y), text, font=base.font(size),
                      fill=(shade_value, shade_value, shade_value), anchor="mm")
            base.emit(writer, frame)
        clock += duration

    end_frames = int(FPS * 1.6)
    for index in range(end_frames):
        progress = index / max(1, end_frames - 1)
        frame = Image.new("RGBA", SIZE, (7, 10, 15, 255))
        draw = ImageDraw.Draw(frame)
        alpha = min(1.0, progress / 0.4)
        layer = base.fade_in(logo, alpha)
        frame.alpha_composite(layer, ((SIZE[0] - layer.width) // 2, 470))
        if progress > 0.3:
            draw.text((SIZE[0] // 2, 900), "DISCORD IN BIO", font=base.font(30), fill=(255, 255, 255), anchor="mm")
            draw.text((SIZE[0] // 2, 960), "d3.rionix.cloud:25039", font=base.font(26),
                      fill=(150, 200, 225), anchor="mm")
        base.emit(writer, frame)

    writer.close()
    print("written gameplay.mp4", total)

    import json
    with open(os.path.join(HERE, "gameplay_timing.json"), "w", encoding="utf-8") as handle:
        json.dump({"gameplay.mp4": events}, handle, indent=1)
    print("timing written")


if __name__ == "__main__":
    main()
