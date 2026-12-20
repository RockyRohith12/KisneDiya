# KisneDiya frontend

Two parts:

| Folder | What it is | How to open it |
| --- | --- | --- |
| `prototype/` | A clickable phone prototype that works fully offline. Take a photo of a card, mark and hide the sensitive parts, make the marked copy, then trace a copy from a photo by reading its QR marks. | Open `prototype/index.html` in Chrome. On a phone, "Take photo" opens the camera. |
| `android/` | The working Android app (Kotlin + Jetpack Compose), tested on a real phone | See `android/README.md`. Open the `android` folder itself in Android Studio, or build from the command line. |

**Use made-up IDs only**, like the rest of this repository.

## How the frontend answers the three questions

1. **How do we reassure people?** A plain promise screen before first use, "On this phone · Offline · Encrypted" badges, a preview of exactly what the receiver sees, and honest trace results (Identified / Possible / "We won't guess"). The wording says "given to", never "leaked by".
2. **How is the app secured?** Fingerprint or PIN lock that locks again when you leave, screenshots blocked by default, no INTERNET permission, no cloud backup, and an encrypted, tamper-evident log on the phone. There is no backend server.
3. **How do we protect extremely sensitive data?** Each part is labelled by risk. The ID number and the ID's own QR are hidden by default, and showing them needs a second confirmation. Hidden parts are solid black, never blurred. The photo stays in memory only, and only the code, recipient, purpose and date are stored.

## Matches the Python engine

Codes and tracing follow `core/codes.py` and `core/matcher.py` exactly: 6 characters from `ACDEFHJKLMNPQRTUVWXY3479`, at least 4 differences between any two codes, 4 matches and a lead of 2 to identify, and 3 or more for a possible match. In 400 test cases the web prototype gave the same answer as the Python code every time. The Android app uses the same rules for typed codes, and for camera traces it accepts only an exact QR match.

## Credits

Built with help from Claude (AI). The prototype includes qrcode-generator (MIT, Kazuhiko Arase) and jsQR (Apache-2.0, licence in `prototype/lib/LICENSE-jsQR.txt`).
