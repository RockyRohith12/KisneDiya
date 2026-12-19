# KisneDiya frontend (Kotlin + Jetpack Compose)

The Android screens for KisneDiya. The code and tracing rules are ported one-to-one from the Python kit (`core/codes.py`, `core/matcher.py`), so the app decides exactly like the tested engine.

This folder is a complete Android Studio project.

## Build and run

1. Install Android Studio (it includes the Android SDK and a Java runtime).
2. **File > Open** and choose this `frontend/android` folder, not the repository root.
3. Wait for Gradle sync. The first sync downloads Gradle and the libraries, which takes a while.
4. On your phone: turn on Developer options and USB debugging, connect it by USB and allow the computer.
5. Select the phone at the top and press **Run**.
6. On the Scan screen, tap **Use the sample card (demo)** to try the whole flow without a real ID.

If sync fails with a Java version error: **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**, choose a JDK 17 or 21. Don't accept "upgrade Android Gradle Plugin" prompts during the hackathon unless sync fails without them.

## Demo flow

1. Unlock with fingerprint or PIN, accept the promise.
2. **Protect an ID**: sample card, choose document, recipient and purpose, check what is hidden, make the copy.
3. Share the copy to another phone or open it on a laptop screen.
4. **Trace > Scan with camera**: point at one QR mark on the copy. The recipient appears.
5. **Security**: "Tamper-evident log" shows the check. **Settings > Demo: simulate a tampered record**, then the Security screen shows an alert.

## Screens

Lock → First-run promise → Home → Scan → Recipient and purpose → Hide fields → Review → Done (share)
Bottom tabs: Home · My copies · Trace · Security (→ Settings)

## How the three criteria are met

**1. Reassuring people**
- A promise screen before first use, which can be reopened later: no internet, the ID isn't kept, only a code is stored, no accusations, the user is in control (`LockAndPromise.kt`)
- "On this phone · Works offline · Encrypted" chips on Home
- The Review screen shows exactly what the receiver gets, what is hidden, and who the copy is marked for
- Trace results come in three honest states: Identified, Possible, and "We won't guess". The wording says "given to", never "leaked by" (`TraceScreens.kt`)
- Delete one record, or everything, at any time. No account needed.

**2. App security**
- Fingerprint, face or phone PIN on every open. The app locks again when you leave it, with a configurable delay (`AppLock.kt`, `MainActivity.kt`)
- The app refuses to run on a phone with no screen lock
- `FLAG_SECURE` blanks screenshots, screen recordings and the recent-apps preview
- **No INTERNET permission** in the manifest, so the app cannot send data anywhere. The permission that ML Kit's libraries request is removed with `tools:node="remove"`
- Backups and device transfer are switched off (`data_extraction_rules.xml`, `backup_rules.xml`)
- An optional second fingerprint check before opening My copies
- The log is AES-256-GCM encrypted with a Keystore key, and every entry is sealed into an HMAC chain, so any change is detected (`SecureCopyRepository.kt`)
- Shared files go to `cache/shared` only, never the gallery, and are deleted on the next launch or share

**3. Extremely sensitive data**
- Each field is labelled Extremely sensitive / Sensitive / Normal. The ID number and the ID's own QR (which on Aadhaar holds all your details and photo) are hidden by default.
- Showing an extremely sensitive field takes a second confirmation that explains the risk, and the Review screen then shows a red warning
- Hidden parts are drawn as solid black boxes, never blurred, and the export is a newly drawn bitmap with no EXIF, camera or location data
- The scan lives only in memory (`Draft.scan`). It is recycled after the copy is made, when the app locks, or when you leave the flow.
- The stored record is just code + recipient + purpose + date + which fields were hidden. There's no ID number and no image.

## Status of each part

| Part | File | State |
|---|---|---|
| QR marks on copies | `data/QrMarks.kt`, `data/CopyRenderer.kt` | Written; same places and content as `core/marks.py`. Test on a phone. |
| Trace by camera | `ui/screens/TraceCamera.kt` | Written, on-device ML Kit. Test on a phone. |
| Encrypted, tamper-evident log | `data/SecureCopyRepository.kt` | Written; see `docs/SECURITY.md`. Test on a phone. |
| Document type in the log | `domain/Models.kt` | Written |
| Card crop and field boxes for real IDs | `ScanScreen` in `MakeCopyScreens.kt` | Planned, see `docs/SCALING.md` |
| Reading damaged text marks by camera | `TraceCamera.kt` | Planned |
