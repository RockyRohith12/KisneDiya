"""Decide which copy a damaged code belongs to, or admit we cannot tell."""
from collections import Counter
from dataclasses import dataclass

from .codes import LENGTH, UNREADABLE

CONFIRM = 4   # characters that must match before we name a recipient
POSSIBLE = 3
MARGIN = 2    # how far ahead of the second-best copy the winner must be


@dataclass
class Result:
    status: str          # "identified", "possible" or "unknown"
    copy: dict | None
    matched: int
    reading: str


def vote(readings) -> str:
    """Combine several readings of the same code, one place at a time."""
    out = []
    for place in range(LENGTH):
        seen = Counter(r[place] for r in readings if r[place] != UNREADABLE)
        top = seen.most_common(2)
        if not top or (len(top) == 2 and top[0][1] == top[1][1]):
            out.append(UNREADABLE)   # nothing read, or a tie
        else:
            out.append(top[0][0])
    return "".join(out)


def match(reading: str, log) -> Result:
    """log is a list of dicts that each have a "code"."""
    scored = sorted(
        ((sum(a == b for a, b in zip(reading, c["code"])), c) for c in log),
        key=lambda pair: pair[0], reverse=True)
    if not scored:
        return Result("unknown", None, 0, reading)
    best, copy = scored[0]
    second = scored[1][0] if len(scored) > 1 else 0
    if best - second >= MARGIN and best >= CONFIRM:
        return Result("identified", copy, best, reading)
    if best > second and best >= POSSIBLE:
        return Result("possible", copy, best, reading)
    return Result("unknown", None, best, reading)
