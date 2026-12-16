"""Hides chosen fields and prints the copy code many times across the copy."""
from PIL import Image, ImageDraw

from .sample_id import box, font, mm, qr_image


def hide_fields(card: Image.Image, fields) -> Image.Image:
    out = card.copy()
    d = ImageDraw.Draw(out)
    for name in fields:
        d.rectangle(box(name), fill="black")
    return out


def add_marks(card: Image.Image, copy: dict, text_mm: float = 4.0, qr_mm: float = 15) -> Image.Image:
    """text_mm is the font size of the code. Change it if printed marks are hard to read."""
    out = card.convert("RGBA")
    layer = Image.new("RGBA", out.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    code_font = font("DejaVuSansMono-Bold.ttf", text_mm)
    small_font = font("DejaVuSans-Bold.ttf", text_mm * 0.5)
    code_text = "►" + copy["code"]           # the arrow shows where place 1 starts
    small_text = f"{copy['recipient']} · {copy['purpose']} · {copy['date']}".upper()

    code_w = d.textlength(code_text, font=code_font)
    step_x = int(max(code_w, d.textlength(small_text, font=small_font)) + mm(4))
    step_y = mm(text_mm * 2.6)
    style = {"fill": (150, 20, 30, 215), "stroke_fill": (255, 255, 255, 190)}
    for row, y in enumerate(range(mm(15.5), out.height - mm(5), step_y)):
        for x in range(-step_x + (row % 2) * step_x // 2 + mm(2), out.width, step_x):
            d.text((x, y), code_text, font=code_font, stroke_width=mm(0.25), **style)
            d.text((x, y + mm(text_mm * 1.15)), small_text, font=small_font,
                   stroke_width=mm(0.15), **style)
    out = Image.alpha_composite(out, layer).convert("RGB")

    # Three QR marks, placed so that any straight half of the copy keeps a whole one.
    qr = qr_image("KD:" + copy["code"], qr_mm, error="h", version=1)
    for x, y in ((21.5, 43), (78, 17), (112, 64)):
        out.paste(qr, (mm(x), mm(y)))
    return out


def make_copy(card: Image.Image, copy: dict, hide=("number", "qr"), **options) -> Image.Image:
    return add_marks(hide_fields(card, hide), copy, **options)
