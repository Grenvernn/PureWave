#!/usr/bin/env python3
"""Render legacy launcher and store PNGs from the Android vector.

Run with Python 3, Pillow, and Inkscape installed:
    python3 scripts/render_launcher_icons.py
"""

import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory
from xml.etree import ElementTree
from xml.sax.saxutils import quoteattr

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def gradient_stops(gradient):
    return "\n".join(
        f'<stop offset="{offset}" stop-color={quoteattr(gradient.get(ANDROID + color))}/>'
        for offset, color in (("0", "startColor"), (".5", "centerColor"), ("1", "endColor"))
    )


def launcher_svg():
    vector = ElementTree.parse(RES / "drawable/ic_launcher_foreground.xml")
    path = vector.find("path")
    stroke = path.find(".//gradient")
    background = ElementTree.parse(RES / "drawable/ic_launcher_background.xml").find("gradient")
    assert background.get(ANDROID + "angle") == "315"
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72">
    <defs>
        <linearGradient id="background" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="108" y2="108">
            {gradient_stops(background)}
        </linearGradient>
        <linearGradient id="foreground" gradientUnits="userSpaceOnUse"
            x1={quoteattr(stroke.get(ANDROID + "startX"))} y1={quoteattr(stroke.get(ANDROID + "startY"))}
            x2={quoteattr(stroke.get(ANDROID + "endX"))} y2={quoteattr(stroke.get(ANDROID + "endY"))}>
            {gradient_stops(stroke)}
        </linearGradient>
    </defs>
    <rect width="108" height="108" fill="url(#background)"/>
    <path d={quoteattr(path.get(ANDROID + "pathData"))}
        fill="none" stroke="url(#foreground)" stroke-width={quoteattr(path.get(ANDROID + "strokeWidth"))}
        stroke-linecap={quoteattr(path.get(ANDROID + "strokeLineCap"))}
        stroke-linejoin={quoteattr(path.get(ANDROID + "strokeLineJoin"))}/>
</svg>"""


def masked_icon(square, radius):
    size = square.width
    mask = Image.new("L", square.size)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=size * radius, fill=255)
    icon = square.copy()
    icon.putalpha(mask)
    return icon


def main():
    with TemporaryDirectory() as temporary:
        source = Path(temporary) / "launcher.svg"
        rendered = source.with_suffix(".png")
        source.write_text(launcher_svg(), encoding="utf-8")
        subprocess.run(
            ["inkscape", str(source), "--export-width=768", f"--export-filename={rendered}"],
            check=True,
        )
        with Image.open(rendered) as image:
            square = image.convert("RGBA")

    rounded = masked_icon(square, 0.23)
    circle = masked_icon(square, 0.5)
    resize = Image.Resampling.LANCZOS
    for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        folder = RES / f"mipmap-{density}"
        rounded.resize((size, size), resize).save(folder / "ic_launcher.png", optimize=True)
        circle.resize((size, size), resize).save(folder / "ic_launcher_round.png", optimize=True)

    store = ROOT / "dist/play-listing"
    for size in (192, 512):
        square.resize((size, size), resize).save(store / f"icon-{size}.png", optimize=True)

    feature = Image.new("RGBA", (1024, 500), "#14131C")
    feature.alpha_composite(rounded.resize((300, 300), resize), (80, 100))
    feature.alpha_composite(circle.resize((480, 480), resize), (540, 10))
    feature.save(store / "feature-graphic-1024x500.png", optimize=True)


if __name__ == "__main__":
    main()
