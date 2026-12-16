"""Draws a made-up student card. Never use a real person's ID in this project."""
from pathlib import Path

import segno
from PIL import Image, ImageDraw, ImageFont

ASSETS = Path(__file__).parent.parent / "assets"
DPI = 300
CARD_MM = (130, 82)

# Boxes in millimetres: left, top, right, bottom
FIELDS = {
    "photo": (6, 20, 36, 58),
    "name": (41, 21, 92, 31),
    "number": (41, 47, 92, 57),
    "qr": (97, 22, 123, 48),
}


def mm(value: float) -> int:
    return round(value * DPI / 25.4)


def box(field: str):
    return tuple(mm(v) for v in FIELDS[field])


def font(name: str, height_mm: float):
    return ImageFont.truetype(str(ASSETS / name), mm(height_mm))


def qr_image(data: str, size_mm: float, **options) -> Image.Image:
    code = segno.make(data, micro=False, boost_error=False, **options)
    rows = [list(r) for r in code.matrix_iter(border=4)]
    img = Image.new("L", (len(rows[0]), len(rows)), 255)
    img.putdata([0 if cell else 255 for row in rows for cell in row])
    return img.resize((mm(size_mm), mm(size_mm)), Image.Resampling.NEAREST).convert("RGB")


def draw_sample_id() -> Image.Image:
    card = Image.new("RGB", (mm(CARD_MM[0]), mm(CARD_MM[1])), "#eef3f8")
    d = ImageDraw.Draw(card)
    d.rectangle((0, 0, card.width, mm(14)), fill="#274b73")
    d.text((mm(6), mm(3.2)), "DEMO COLLEGE  ·  SAMPLE STUDENT CARD",
           font=font("DejaVuSans-Bold.ttf", 5), fill="white")

    x0, y0, x1, y1 = box("photo")
    d.rectangle((x0, y0, x1, y1), fill="#cfd9e4")
    cx = (x0 + x1) // 2
    d.ellipse((cx - mm(7), y0 + mm(6), cx + mm(7), y0 + mm(21)), fill="#7d90a5")
    d.pieslice((cx - mm(13), y0 + mm(24), cx + mm(13), y0 + mm(52)), 180, 360, fill="#7d90a5")

    label, value = font("DejaVuSans.ttf", 3), font("DejaVuSans-Bold.ttf", 4.6)
    for y, title, text in ((21, "Name", "Asha Example"), (34, "Course", "B.Tech, Year 3"),
                           (47, "ID number", "DEMO-1234-5678")):
        d.text((mm(41), mm(y)), title, font=label, fill="#4c5b6b")
        d.text((mm(41), mm(y + 4)), text, font=value, fill="#15202b")
    card.paste(qr_image("SAMPLE ID DEMO-1234-5678", 26, error="m"), box("qr")[:2])
    d.text((mm(6), mm(CARD_MM[1] - 7)), "Not a real ID. Made for testing KisneDiya.",
           font=label, fill="#4c5b6b")
    d.rectangle((0, 0, card.width - 1, card.height - 1), outline="#274b73", width=4)
    return card
