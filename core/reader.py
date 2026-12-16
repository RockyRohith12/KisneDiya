"""Reads KisneDiya QR marks in a photo. Damaged text marks come in the next step."""
import zxingcpp
from PIL import Image, ImageOps

from .codes import LENGTH, clean_reading


def read_qr_marks(image: Image.Image) -> list[str]:
    image = ImageOps.exif_transpose(image).convert("L")
    found = []
    for scale in (1.0, 0.5, 2.0):
        if max(image.size) * scale > 6000:
            continue
        size = (round(image.width * scale), round(image.height * scale))
        for mark in zxingcpp.read_barcodes(image.resize(size), formats=zxingcpp.BarcodeFormat.QRCode):
            if mark.text.startswith("KD:") and len(mark.text) == LENGTH + 3:
                found.append(clean_reading(mark.text))
        if found:
            break
    return found
