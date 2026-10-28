"""Read-only pixel audit for Still screenshots and exports; requires Pillow."""
import argparse
import json
from pathlib import Path

from PIL import Image


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("images", type=Path, nargs="+")
    parser.add_argument("--crop", type=int, nargs=4, metavar=("LEFT", "TOP", "RIGHT", "BOTTOM"))
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    results = []
    for path in args.images:
        with Image.open(path) as source:
            image = source.convert("RGB")
            if args.crop:
                image = image.crop(tuple(args.crop))
            chromatic = 0
            max_delta = 0
            pixel_data = getattr(image, "get_flattened_data", image.getdata)()
            for pixel in pixel_data:
                delta = max(pixel) - min(pixel)
                chromatic += delta != 0
                max_delta = max(max_delta, delta)
            results.append({
                "file": path.name,
                "dimensions": list(source.size),
                "crop": args.crop,
                "pixelsChecked": image.width * image.height,
                "chromaticPixels": chromatic,
                "maxChannelDelta": max_delta,
            })
    payload = json.dumps(results, indent=2) + "\n"
    if args.output:
        args.output.write_text(payload, encoding="utf-8")
    print(payload, end="")
    raise SystemExit(1 if any(item["chromaticPixels"] for item in results) else 0)


if __name__ == "__main__":
    main()
