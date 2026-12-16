import sys
from itertools import combinations
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parent.parent))
from core.codes import ALPHABET, MIN_DIFF, clean_reading, differences, new_code
from core.marks import make_copy
from core.matcher import match, vote
from core.reader import read_qr_marks
from core.sample_id import draw_sample_id

LOG = [{"code": "K7X4MP", "recipient": "Lodge"}, {"code": "A3CD9W", "recipient": "PG"}]


def test_codes_stay_far_apart():
    codes = []
    for _ in range(200):
        codes.append(new_code(codes))
    assert all(differences(a, b) >= MIN_DIFF for a, b in combinations(codes, 2))


def test_any_three_places_are_unique():
    codes = []
    for _ in range(200):
        codes.append(new_code(codes))
    for places in combinations(range(6), 3):
        assert len({tuple(c[i] for i in places) for c in codes}) == len(codes)


@pytest.mark.parametrize("reading,status", [
    ("K7X4MP", "identified"), ("K7?4M?", "identified"), ("K7X???", "possible"),
    ("K7????", "unknown"), ("??????", "unknown"), ("TTTTTT", "unknown")])
def test_matching(reading, status):
    assert match(reading, LOG).status == status


def test_empty_log():
    assert match("K7X4MP", []).status == "unknown"


def test_vote_fills_gaps_and_refuses_ties():
    assert vote(["K7??M?", "??X4MP"]) == "K7X4MP"
    assert vote(["K?????", "A?????"])[0] == "?"


def test_clean_reading():
    assert clean_reading("kd:k7x4mp") == "K7X4MP"
    with pytest.raises(ValueError):
        clean_reading("K7X")


def test_copy_reads_back_and_hides_the_original_qr():
    import zxingcpp
    img = make_copy(draw_sample_id(), {"code": "K7X4MP", "recipient": "Lodge", "purpose": "Stay", "date": "16 Dec"})
    assert vote(read_qr_marks(img)) == "K7X4MP"
    assert not any("DEMO" in b.text for b in zxingcpp.read_barcodes(img))


def test_photo_with_several_copies_names_each_one(tmp_path, monkeypatch, capsys):
    import json
    from PIL import Image
    import importlib.util
    spec = importlib.util.spec_from_file_location("kd_trace", Path(__file__).parent.parent / "trace.py")
    kd = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(kd)
    log = [dict(c, purpose="Stay", date="16 Dec") for c in LOG]
    (tmp_path / "output").mkdir()
    (tmp_path / "output/log.json").write_text(json.dumps(log), "utf-8")
    cards = [make_copy(draw_sample_id(), c) for c in log]
    sheet = Image.new("RGB", (cards[0].width, cards[0].height * 2), "white")
    sheet.paste(cards[0], (0, 0))
    sheet.paste(cards[1], (0, cards[0].height))
    sheet.save(tmp_path / "both.png")
    monkeypatch.chdir(tmp_path)
    monkeypatch.setattr(sys, "argv", ["trace.py", "both.png"])
    kd.main()
    out = capsys.readouterr().out
    assert "2 different copies" in out and "GIVEN TO Lodge" in out and "GIVEN TO PG" in out
