#!/usr/bin/env python3
"""Builds the anti-aliased corner atlas used by UiStyle.round (radii 1..64 px, four orientations)."""
import pathlib

from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/kromvia/textures/gui/corners.png"
MAX = 64
SS = 8


def coverage(r: int, x: int, y: int) -> float:
    inside = 0
    for i in range(SS):
        for j in range(SS):
            dx = r - (x + (i + 0.5) / SS)
            dy = r - (y + (j + 0.5) / SS)
            inside += dx * dx + dy * dy <= r * r
    return inside / (SS * SS)


def main() -> None:
    width = MAX * (MAX + 1) // 2
    atlas = Image.new("RGBA", (width, MAX * 4), (255, 255, 255, 0))
    for r in range(1, MAX + 1):
        u = r * (r - 1) // 2
        for y in range(r):
            for x in range(r):
                a = round(coverage(r, x, y) * 255)
                for k, (px, py) in enumerate([(x, y), (r - 1 - x, y), (x, r - 1 - y), (r - 1 - x, r - 1 - y)]):
                    atlas.putpixel((u + px, k * MAX + py), (255, 255, 255, a))
    atlas.save(OUT, optimize=True)
    print(f"{OUT.name}: {atlas.size}")


if __name__ == "__main__":
    main()
