import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
from core.codes import ALPHABET, new_code
from core.matcher import match


def make_log(size):
    log = []
    for _ in range(size):
        log.append({"code": new_code(c["code"] for c in log)})
    return log


def test_typed_stranger_codes_are_rarely_named():
    """A typed full code from outside the log: well under 1% may be named with 50 copies."""
    random.seed(1)
    log = make_log(50)
    named = sum(match("".join(random.choice(ALPHABET) for _ in range(6)), log).status == "identified"
                for _ in range(20000))
    assert named / 20000 < 0.005


def test_up_to_two_unreadable_places_always_finds_the_right_copy():
    random.seed(2)
    log = make_log(50)
    for c in log:
        for _ in range(50):
            hide = random.sample(range(6), 2)
            reading = "".join("?" if i in hide else ch for i, ch in enumerate(c["code"]))
            r = match(reading, log)
            assert r.status == "identified" and r.copy is c
