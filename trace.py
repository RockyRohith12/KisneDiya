"""Step 2: find out who a copy was given to.

    python trace.py photos/crumpled.jpg      reads the QR marks in a photo
    python trace.py --typed K7?4M?           type what you can read, ? for the rest
"""
import argparse

from PIL import Image

from core.codes import clean_reading
from core.log import CopyLog
from core.matcher import match
from core.reader import read_qr_marks


def show(reading, copies):
    r = match(reading, copies)
    if r.status == "unknown":
        print(f"Cannot identify this copy (read {reading}).")
        return
    c = r.copy
    start = "GIVEN TO" if r.status == "identified" else "POSSIBLE MATCH, read another mark:"
    print(f"{start} {c['recipient']}, {c['purpose']}, {c['date']}")
    print(f"{r.matched} of 6 characters matched (read {reading}, copy is {c['code']}).")


def main():
    p = argparse.ArgumentParser(description="Trace a KisneDiya copy")
    p.add_argument("photo", nargs="?", help="photo of the found copy")
    p.add_argument("--typed", help="the code as you read it, ? for unreadable places")
    args = p.parse_args()
    if bool(args.photo) == bool(args.typed):
        p.error("give either a photo or --typed CODE")

    if args.typed:
        try:
            readings = [clean_reading(args.typed)]
        except ValueError as e:
            p.error(str(e))
    else:
        try:
            marks = read_qr_marks(Image.open(args.photo))
        except OSError:
            p.error(f"cannot open {args.photo} as a photo (iPhone .heic files: save as .jpg first)")
        if not marks:
            print("No QR mark could be read. Look for a text mark and use --typed.")
            return
        # A QR mark reads completely or not at all, so different codes mean
        # different copies. Never vote between them.
        readings = list(dict.fromkeys(marks))
        if len(readings) > 1:
            print(f"This photo shows {len(readings)} different copies:")

    copies = CopyLog().copies
    for reading in readings:
        if args.photo and reading not in {c["code"] for c in copies}:
            # A QR mark reads completely or not at all: no exact match means not ours.
            print(f"Cannot identify this copy: {reading} was not made from this log.")
            continue
        show(reading, copies)


if __name__ == "__main__":
    main()
