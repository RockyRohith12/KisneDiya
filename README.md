# KisneDiya

**Every ID copy remembers who it was given to.**

People in India hand out ID copies to lodges, landlords, SIM sellers and job agents, then lose track of them. If one is misused, the owner cannot tell which copy leaked. KisneDiya marks each copy before it is shared, so a copy found later can be traced to the person who received it.

![A made-up student card with its ID number hidden and the KisneDiya code repeated across it](docs/sample_copy.png)

*A made-up ID. This project never uses real ones.*

Built by Team Dynamic_Duo for the iQOO Builders Cup, India Edition, Open Innovation track.

## Status

Round 2 prototype. It shows every function on one phone; [docs/SCALING.md](docs/SCALING.md) explains how each part grows into a product.

| Part | State |
| --- | --- |
| Python engine: codes, marks, matching, damage tests | Working |
| Android app: scan, choose what to hide, mark, share | Prototype (fields found on the sample card only) |
| Trace by camera with on-device ML Kit | Prototype |
| Encrypted, tamper-evident log with fingerprint lock | Prototype |
| Web prototype (`frontend/prototype`) | Working, offline |
| Reading damaged text marks with on-device AI | Planned |
| Field detection on real Aadhaar, PAN and other layouts | Planned |

## Repository layout

| Folder | What it is |
| --- | --- |
| `frontend/android/` | The Android app (Kotlin, Jetpack Compose). Open this folder in Android Studio. |
| `frontend/prototype/` | Clickable web prototype. Open `index.html` in Chrome. |
| `core/`, `trace.py`, `make_test_sheet.py` | Python engine and test kit |
| `docs/` | [Security model](docs/SECURITY.md) and [scaling plan](docs/SCALING.md) |

## How it works

1. **Protect:** hide what the recipient does not need, such as the ID number and QR code.
2. **Mark:** repeat a six-character code across the copy, with the recipient, purpose and date. Three QR marks carry the same code.
3. **Remember:** save who received each copy in a log.
4. **Trace:** read the marks on a found copy and match them with the log.

### Why a damaged code still works

Any two codes in the log differ in at least four of their six places. So any three characters read correctly, in known places, can belong to only one copy in that log.

| Characters that match | Result |
| --- | --- |
| 4 or more, at least 2 ahead of the next copy | Identified |
| 3 or more, with a smaller lead | Possible match, asks for another mark |
| Anything less | Cannot identify |

Naming the wrong person is worse than naming nobody, so the app says when it cannot tell.

## Run the Android app

1. Install Android Studio and open the `frontend/android` folder.
2. Wait for Gradle sync, connect a phone with USB debugging on, and press **Run**.
3. On the Scan screen, tap **Use the sample card (demo)** to try the whole flow without a real ID.

Details: [frontend/android/README.md](frontend/android/README.md).

## Python test kit: set up

You need Python 3.10 or newer.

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

## Use

These commands are for Windows. On Mac or Linux, use `.venv/bin/python` instead.

| Command | What it does |
| --- | --- |
| `.venv\Scripts\python make_test_sheet.py` | Makes three marked copies and a printable sheet in `output`. Each run creates new codes. |
| `.venv\Scripts\python trace.py photos/crumpled.jpg` | Traces a copy from a photo |
| `.venv\Scripts\python trace.py --typed "K7?4M?"` | Traces from a code you read yourself, with `?` for unreadable places |
| `.venv\Scripts\python check_damage.py` | Runs the simulated damage test |
| `.venv\Scripts\python -m pytest` | Runs the automatic checks |

## Simulated test results

QR marks only, 100 copies for each type of damage. The damage is made by software, so these results do not show how real crumpled paper will behave. Tests on printed copies come next.

| Damage | Correct | Not read | Wrong person |
| --- | --- | --- | --- |
| Tilted photo | 100 | 0 | 0 |
| WhatsApp-like compression | 100 | 0 | 0 |
| Crumpled | 100 | 0 | 0 |
| Half missing | 100 | 0 | 0 |
| Photocopied twice | 100 | 0 | 0 |
| Half missing, crumpled and compressed | 85 | 15 | 0 |

## Privacy and security

- The app has no internet permission, never stores the ID photo or number, and keeps its log encrypted and tamper-evident on the phone. Full details and the threat model: [docs/SECURITY.md](docs/SECURITY.md).
- Use made-up IDs only. Never commit a real ID, or a photo of one.
- The Python kit's log is a plain file, acceptable only for made-up data.

## Limits

- It identifies a copy, not a culprit. Someone may have taken the copy from the recipient.
- Removing every mark, or retyping the details, defeats it.
- It cannot recall a copy already shared.
- Some services may legally need an unmasked ID.
- It is not affiliated with UIDAI or any government body.

## Python kit layout

| Path | Contents |
| --- | --- |
| `core/` | Codes, marks, reader, matcher, log, sample ID and simulated damage |
| `tests/` | Automatic checks |
| `assets/` | Fonts and their licence |

## Team

Team Dynamic_Duo: V Rohith and Anushka.

Built during the iQOO Builders Cup with help from Claude, an AI assistant by Anthropic.

## Licence

The code is under the [MIT Licence](LICENSE). Libraries and fonts keep their own licences, listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
