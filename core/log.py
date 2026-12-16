"""Copy log for this test kit.

This is a plain JSON file, which is fine ONLY because we use made-up IDs.
The phone app will use an encrypted database instead.
"""
import json
from pathlib import Path

from .codes import new_code


class CopyLog:
    def __init__(self, path="output/log.json"):
        self.path = Path(path)
        self.copies = json.loads(self.path.read_text("utf-8")) if self.path.exists() else []

    def add(self, recipient: str, purpose: str, date: str) -> dict:
        copy = {"code": new_code(c["code"] for c in self.copies),
                "recipient": recipient, "purpose": purpose, "date": date}
        self.copies.append(copy)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self.path.write_text(json.dumps(self.copies, indent=2, ensure_ascii=False), "utf-8")
        return copy
