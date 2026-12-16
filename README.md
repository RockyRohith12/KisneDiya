# KisneDiya: Python test kit

KisneDiya marks every ID copy you share, so a copy found later can be traced to the person who received it. This kit tests the marks before we build the Android app.

**Use made-up IDs only.** Never put a real ID in this repository.

## Set up (VS Code terminal)

Windows:

```
py -m venv .venv
.venv\Scripts\python -m pip install -r requirements.txt
```

Mac or Linux:

```
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
```

In the commands below, replace `python` with `.venv\Scripts\python` (Windows) or `.venv/bin/python` (Mac, Linux).

## Run

| Command | What it does |
| --- | --- |
| `python make_test_sheet.py` | Makes `output/print_me.pdf` with three marked copies. Running it again makes new codes, so print again too. |
| `python trace.py photos/crumpled.jpg` | Reads the QR marks in a photo and names the recipient |
| `python trace.py --typed "K7?4M?"` | Traces from a text mark you read yourself; use `?` for unreadable places |
| `python check_damage.py` | Simulated damage test (takes about a minute) |
| `python -m pytest` | Runs the automatic checks |

## How it decides

- Any two codes differ in at least four of their six places.
- Four matching characters, two ahead of the next copy: identified.
- A weaker lead with three or more matching: possible match.
- Otherwise: cannot identify. It never guesses.

## Limits of this kit

- The log is a plain file. The phone app will encrypt it.
- Only QR marks are read automatically. Reading damaged text marks is the next step.
- Simulated damage is not proof. Test real printed and crumpled paper.

## Credits

Built during the iQOO Builders Cup with help from Claude (AI). Uses Pillow, NumPy, segno, zxing-cpp and pytest. Fonts: DejaVu, licence in `assets/LICENSE_DEJAVU`.
