#!/usr/bin/env python3
"""Generate Our Cloud Storage binary assets (icons) from original artwork.

Binary assets are generated in CI so the repository stays text-only.
Artwork: white cloud silhouette with a paper-plane cutout on black.
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..")


def cloud(draw, cx, cy, w, fill):
    h = w * 0.62
    draw.rounded_rectangle([cx - w / 2, cy - h * 0.05, cx + w / 2, cy + h / 2],
                           radius=h * 0.28, fill=fill)
    draw.ellipse([cx - w * 0.42, cy - h * 0.42, cx - w * 0.02, cy + h * 0.18], fill=fill)
    draw.ellipse([cx - w * 0.18, cy - h * 0.62, cx + w * 0.34, cy + h * 0.10], fill=fill)
    draw.ellipse([cx + w * 0.10, cy - h * 0.30, cx + w * 0.50, cy + h * 0.20], fill=fill)


def make(size, bg, cloud_fill, plane_fill, scale=0.78):
    s = size * 4
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0) if bg is None else bg)
    d = ImageDraw.Draw(im)
    cloud(d, s / 2, s * 0.54, s * scale, cloud_fill)
    cx, cy = s / 2, s * 0.55
    w = s * scale * 0.42
    h = w * 0.72
    d.polygon([(cx - w / 2, cy), (cx + w / 2, cy - h / 2),
               (cx + w * 0.08, cy + h / 2), (cx - w * 0.05, cy + h * 0.12)],
              fill=plane_fill)
    return im.resize((size, size), Image.LANCZOS)


def save(im, rel):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)
    print("generated", rel)


def main():
    dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, sz in dens.items():
        fg = round(sz * 108 / 48)
        d = f"android/src/main/res/mipmap-{name}"
        icon = make(sz, (0, 0, 0, 255), (255, 255, 255, 255), (0, 0, 0, 255), scale=0.72)
        save(icon, f"{d}/ic_launcher.webp")
        save(icon, f"{d}/ic_launcher_round.webp")
        save(make(fg, None, (255, 255, 255, 255), (0, 0, 0, 0), scale=0.62),
             f"{d}/ic_launcher_foreground.webp")
        save(make(fg, None, (255, 255, 255, 255), (255, 255, 255, 255), scale=0.62),
             f"{d}/ic_launcher_monochrome.webp")
        # notification small icon: white cloud on transparent
        nsz = {"mdpi": 24, "hdpi": 36, "xhdpi": 48, "xxhdpi": 72, "xxxhdpi": 96}[name]
        save(make(nsz, None, (255, 255, 255, 255), (0, 0, 0, 0), scale=0.9),
             f"android/src/main/res/drawable-{name}/ic_notification.webp")
    # TV banner 320x180 (xhdpi) / 480x270 (xxhdpi): black with white cloud
    for name, (w, h) in {"xhdpi": (320, 180), "xxhdpi": (480, 270)}.items():
        im = Image.new("RGBA", (w * 2, h * 2), (0, 0, 0, 255))
        d = ImageDraw.Draw(im)
        cloud(d, w, h * 1.05, w * 0.9, (255, 255, 255, 255))
        save(im.resize((w, h), Image.LANCZOS),
             f"android/src/main/res/drawable-{name}/tv_banner.webp")
    save(make(512, (0, 0, 0, 255), (255, 255, 255, 255), (0, 0, 0, 255), scale=0.72),
         "android/src/main/ic_launcher-playstore.png")
    save(make(192, (0, 0, 0, 255), (255, 255, 255, 255), (0, 0, 0, 255), scale=0.72),
         "ui/src/commonMain/composeResources/drawable/ic_launcher.webp")
    save(make(432, None, (255, 255, 255, 255), (255, 255, 255, 255), scale=0.62),
         "ui/src/commonMain/composeResources/drawable/ic_launcher_monochrome.webp")


if __name__ == "__main__":
    main()
