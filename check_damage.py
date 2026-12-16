"""Simulated damage test for the QR marks: correct, not read, or WRONG."""
import sys

import numpy as np

from core import damage
from core.codes import new_code
from core.marks import make_copy
from core.matcher import match, vote
from core.reader import read_qr_marks
from core.sample_id import draw_sample_id

TESTS = {
    "clean": lambda im, r: im,
    "tilted photo": damage.photo_tilt,
    "WhatsApp-like": lambda im, r: damage.whatsapp_like(damage.photo_tilt(im, r)),
    "crumpled": lambda im, r: damage.photo_tilt(damage.crease(im, r), r),
    "half missing": damage.keep_half,
    "photocopied twice": damage.photocopy,
    "crumpled + WhatsApp": lambda im, r: damage.whatsapp_like(damage.crease(im, r)),
    "half + crumpled + WhatsApp": lambda im, r: damage.whatsapp_like(damage.crease(damage.keep_half(im, r), r)),
}


def main(count=20):
    rng, card, log = np.random.default_rng(7), draw_sample_id(), []
    for i in range(count):
        log.append({"code": new_code(c["code"] for c in log), "recipient": f"Person {i + 1}",
                    "purpose": "Test", "date": "16 Dec 2026"})
    copies = [make_copy(card, c) for c in log]
    print(f"{'damage':<28}{'correct':>9}{'not read':>10}{'WRONG':>7}")
    for name, spoil in TESTS.items():
        good = wrong = 0
        for c, img in zip(log, copies):
            r = match(vote(read_qr_marks(spoil(img, rng)) or ["??????"]), log)
            good += r.status == "identified" and r.copy is c
            wrong += r.status == "identified" and r.copy is not c
        print(f"{name:<28}{good:>6}/{count}{count - good - wrong:>10}{wrong:>7}")


if __name__ == "__main__":
    main(int(sys.argv[1]) if len(sys.argv) > 1 else 20)
