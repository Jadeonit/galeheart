"""Gameplay teaser v4: eye-level forest shots with a player in frame."""

from __future__ import annotations

import json
import os

from PIL import Image, ImageDraw

import build_videos as base

HERE = os.path.dirname(os.path.abspath(__file__))
SCENES7 = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes7"
SCENES6 = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes6"
SCENES_OLD = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes"
SIZE = (720, 1280)
FPS = 24

SEGMENTS = [
    (SCENES7, "f1.png", "THIS IS", "GALEHEART", 2.8),
    (SCENES6, "e1.png", "NO /HOME.", "NO /TPA.", 2.4),
    (SCENES6, "e2.png", "THE SKY IS", "HOSTILE", 2.4),
    (SCENES_OLD, "s1.png", "TEN HEARTS.", "ONE WORLD.", 2.8),
]


def load(folder, name):
    image = Image.open(os.path.join(folder, name)).convert("RGB")
    return image.resize(SIZE, Image.LANCZOS)


def ken_burns(image, progress):
    scale = 1.0 + 0.06 * progress
    scaled = image.resize((int(SIZE[0] * scale), int(SIZE[1] * scale)), Image.LANCZOS)
    max_x = scaled.width - SIZE[0]
    max_y = scaled.height - SIZE[1]
    left = max(0, min(max_x, int(max_x / 2 + 10 * progress)))
    top = max(0, min(max_y, int(max_y / 2 - 8 * progress)))
    return scaled.crop((left, top, left + SIZE[0], top + SIZE[1]))


def shade(frame):
    overlay = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    for y in range(SIZE[1]):
        if y > 820:
            alpha = int(135 * ((y - 820) / (SIZE[1] - 820)) ** 1.4)
            draw.line([(0, y), (SIZE[0], y)], fill=(0, 0, 0, alpha))
    frame.alpha_composite(overlay)
    return frame


def main():
    logo = base.logo_image(520)
    writer = base.open_writer(os.path.join(HERE, "gameplay4.mp4"))

    events = [(0.0, "whoosh", 0.8)]
    clock = 0.0
    for *_, duration in SEGMENTS:
        events.append((clock + 0.04, "impact", 0.7))
        clock += duration
    events.append((clock, "chime", 0.9))

    for folder, name, top, bottom, duration in SEGMENTS:
        image = load(folder, name)
        frames = int(FPS * duration)
        for index in range(frames):
            progress = index / max(1, frames - 1)
            frame = shade(ken_burns(image, progress).convert("RGBA"))
            draw = ImageDraw.Draw(frame)
            alpha = max(0.0, min(min(1.0, (index / FPS) / 0.3), (duration - index / FPS) / 0.3))
            value = int(255 * alpha)
            draw.text((SIZE[0] // 2, 980), top, font=base.font(48), fill=(value, value, value),
                      anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
            draw.text((SIZE[0] // 2, 1042), bottom, font=base.font(48), fill=(value, value, value),
                      anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
            base.emit(writer, frame)

    end_frames = int(FPS * 1.6)
    for index in range(end_frames):
        progress = index / max(1, end_frames - 1)
        frame = Image.new("RGBA", SIZE, (7, 10, 15, 255))
        draw = ImageDraw.Draw(frame)
        alpha = min(1.0, progress / 0.35)
        layer = base.fade_in(logo, alpha)
        frame.alpha_composite(layer, ((SIZE[0] - layer.width) // 2, 470))
        if progress > 0.3:
            draw.text((SIZE[0] // 2, 900), "DISCORD IN BIO", font=base.font(30), fill=(255, 255, 255), anchor="mm")
            draw.text((SIZE[0] // 2, 960), "d3.rionix.cloud:25039", font=base.font(26),
                      fill=(150, 200, 225), anchor="mm")
        base.emit(writer, frame)

    writer.close()
    print("written gameplay4.mp4")
    with open(os.path.join(HERE, "gameplay4_timing.json"), "w", encoding="utf-8") as handle:
        json.dump({"gameplay4.mp4": events}, handle, indent=1)


if __name__ == "__main__":
    main()
