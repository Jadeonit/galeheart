"""Weather teaser in the format that performed: server footage, captions, end card."""

from __future__ import annotations

import json
import os

from PIL import Image, ImageDraw

import build_videos as base

HERE = os.path.dirname(os.path.abspath(__file__))
SCENES = r"C:\Users\user\AppData\Local\Temp\opencode\gh-bots\scenes"
SIZE = (720, 1280)
FPS = 24

SEGMENTS = [
    ("s3.png", "THE SKY IS TRYING", "TO KILL YOU", 2.6),
    ("s1.png", "ACID RAIN. FIRE RAIN.", "BLIZZARDS.", 2.6),
    ("s2.png", "ONE HOUR OF WARNING.", "", 2.4),
    ("s4.png", "THEN IT LANDS.", "", 2.6),
]


def load(name):
    return Image.open(os.path.join(SCENES, name)).convert("RGB").resize(SIZE, Image.LANCZOS)


def ken_burns(image, progress):
    scale = 1.0 + 0.07 * progress
    scaled = image.resize((int(SIZE[0] * scale), int(SIZE[1] * scale)), Image.LANCZOS)
    max_x = scaled.width - SIZE[0]
    max_y = scaled.height - SIZE[1]
    left = max(0, min(max_x, int(max_x / 2 + 12 * progress)))
    top = max(0, min(max_y, int(max_y / 2 - 10 * progress)))
    return scaled.crop((left, top, left + SIZE[0], top + SIZE[1]))


def shade(frame):
    overlay = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    for y in range(SIZE[1]):
        if y < 300:
            alpha = int(80 * (1 - y / 300))
        elif y > 800:
            alpha = int(140 * ((y - 800) / (SIZE[1] - 800)) ** 1.4)
        else:
            alpha = 0
        if alpha:
            draw.line([(0, y), (SIZE[0], y)], fill=(0, 0, 0, alpha))
    frame.alpha_composite(overlay)
    return frame


def main():
    logo = base.logo_image(520)
    writer = base.open_writer(os.path.join(HERE, "weather_teaser.mp4"))

    events = [(0.0, "whoosh", 0.8)]
    clock = 0.0
    for _, _, _, duration in SEGMENTS:
        events.append((clock + 0.04, "impact", 0.65))
        clock += duration
    events.append((clock, "chime", 0.9))

    for name, top, bottom, duration in SEGMENTS:
        image = load(name)
        frames = int(FPS * duration)
        for index in range(frames):
            progress = index / max(1, frames - 1)
            frame = shade(ken_burns(image, progress).convert("RGBA"))
            draw = ImageDraw.Draw(frame)
            fade_in = min(1.0, (index / FPS) / 0.3)
            fade_out = min(1.0, (duration - index / FPS) / 0.3)
            alpha = max(0.0, min(fade_in, fade_out))
            value = int(255 * alpha)
            draw.text((SIZE[0] // 2, 960), top, font=base.font(46), fill=(value, value, value), anchor="mm",
                      stroke_width=3, stroke_fill=(0, 0, 0))
            if bottom:
                draw.text((SIZE[0] // 2, 1020), bottom, font=base.font(46), fill=(value, value, value), anchor="mm",
                          stroke_width=3, stroke_fill=(0, 0, 0))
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
    print("written weather_teaser.mp4")
    with open(os.path.join(HERE, "weather_timing.json"), "w", encoding="utf-8") as handle:
        json.dump({"weather_teaser.mp4": events}, handle, indent=1)


if __name__ == "__main__":
    main()
