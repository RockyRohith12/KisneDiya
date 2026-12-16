"""Six-character copy codes that stay tell-apart-able when damaged.

Every new code differs from every earlier code in at least MIN_DIFF places,
so any three characters read correctly, in known places, belong to only one
copy in the log.
"""
import secrets

ALPHABET = "ACDEFHJKLMNPQRTUVWXY3479"  # no look-alikes such as 0/O, 5/S, 8/B
LENGTH = 6
MIN_DIFF = 4
UNREADABLE = "?"


def differences(a: str, b: str) -> int:
    return sum(x != y for x, y in zip(a, b))


def new_code(existing, max_tries: int = 100_000) -> str:
    """Return a random code far enough from all existing ones."""
    existing = list(existing)
    for _ in range(max_tries):
        code = "".join(secrets.choice(ALPHABET) for _ in range(LENGTH))
        if all(differences(code, old) >= MIN_DIFF for old in existing):
            return code
    raise RuntimeError("Could not find a free code. The log is too full.")


def clean_reading(text: str) -> str:
    """Turn a typed or scanned reading into exactly six places.

    Use ? for a character you cannot read, for example K7?4M?
    """
    text = text.strip().upper().replace(" ", "").replace("-", "")
    if text.startswith("KD:"):
        text = text[3:]
    if len(text) != LENGTH:
        raise ValueError(f"Need {LENGTH} places, got {len(text)}. Use ? for unreadable ones.")
    return "".join(c if c in ALPHABET else UNREADABLE for c in text)
