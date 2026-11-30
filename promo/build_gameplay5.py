"""Gameplay teaser v5: one clean first-person frame, four framings, no world edges."""

from __future__ import annotations

import json
import os

from PIL import Image, ImageDraw

import build_videos as base

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCE = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes7\f1.png"
SIZE = (720, 1280)
FPS = 24

# (zoom, centre x, centre y, caption top, caption bottom)
SHOTS = [
    (1.00, 0.50, 0.50, "THIS IS", "GALEHEART"),
    (1.25, 0.45, 0.55, "TEN HEARTS.", "ONE WORLD."),
    (1.45, 0.32, 0.62, "NO /HOME.", "NO /TPA."),
    (1.70, 0.31, 0.63, "THE SKY IS", "HOSTILE"),
]


def frame_at(image, zoom, cx, cy, drift):
    width, height = image.size
    crop_h = height / (zoom + drift)
    crop_w = crop_h * (SIZE[0] / SIZE[1])
    if crop_w > width:
        crop_h = width * (SIZE[1] / SIZE[0])
        crop_w = width
    left = min(max(0, cx * width - crop_w / 2), width - crop_w)
    top = min(max(0, cy * height - crop_h / 2), height - crop_h)
    return image.crop((int(left), int(top), int(left + crop_w), int(top + crop_h))).resize(SIZE, Image.LANCZOS)


def main():
    image = Image.open(SOURCE).convert("RGB")
    logo = base.logo_image(520)
    writer = base.open_writer(os.path.join(HERE, "gameplay5.mp4"))

    duration = 2.5
    events = [(0.0, "whoosh", 0.8)]
    for index in range(len(SHOTS)):
        events.append((index * duration + 0.04, "impact", 0.65))
    events.append((len(SHOTS) * duration, "chime", 0.9))

    for zoom, cx, cy, top, bottom in SHOTS:
        frames = int(FPS * duration)
        for index in range(frames):
            progress = index / max(1, frames - 1)
            frame = frame_at(image, zoom, cx, cy, 0.06 * progress).convert("RGBA")
            draw = ImageDraw.Draw(frame)
            alpha = max(0.0, min(min(1.0, (index / FPS) / 0.3), (duration - index / FPS) / 0.3))
            value = int(255 * alpha)
            draw.text((SIZE[0] // 2, 990), top, font=base.font(48), fill=(value, value, value),
                      anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
            draw.text((SIZE[0] // 2, 1052), bottom, font=base.font(48), fill=(value, value, value),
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
    print("written gameplay5.mp4")
    with open(os.path.join(HERE, "gameplay5_timing.json"), "w", encoding="utf-8") as handle:
        json.dump({"gameplay5.mp4": events}, handle, indent=1)


if __name__ == "__main__":
    main()
