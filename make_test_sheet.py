"""Step 1: make three marked copies of a made-up ID on one printable A4 sheet."""
from pathlib import Path

from PIL import Image

from core.log import CopyLog
from core.marks import make_copy
from core.sample_id import DPI, draw_sample_id, mm

PEOPLE = [("Sri Sai Lodge", "Check-in", "16 Dec 2026", 3.0),
          ("Green PG", "Rent", "16 Dec 2026", 4.0),
          ("Quick Jobs", "Application", "16 Dec 2026", 5.0)]


def main():
    out = Path("output")
    out.mkdir(exist_ok=True)
    (out / "log.json").unlink(missing_ok=True)     # start a fresh test each time
    log, card = CopyLog(out / "log.json"), draw_sample_id()
    sheet = Image.new("RGB", (mm(210), mm(297)), "white")
    for i, (recipient, purpose, date, size) in enumerate(PEOPLE):
        copy = log.add(recipient, purpose, date)
        marked = make_copy(card, copy, text_mm=size)
        marked.save(out / f"copy_{i + 1}.png", dpi=(DPI, DPI))
        sheet.paste(marked, (mm(40), mm(12 + i * 93)))
        print(f"Copy {i + 1}: {copy['code']}  {recipient}  (mark size {size} mm)")
    sheet.save(out / "print_me.pdf", resolution=DPI)
    print("\nPrint output/print_me.pdf at 100% (actual size).")


if __name__ == "__main__":
    main()
