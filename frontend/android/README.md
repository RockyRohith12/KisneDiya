# KisneDiya frontend (Kotlin + Jetpack Compose)

The Android screens for KisneDiya. The code and tracing rules are ported one-to-one from the Python kit (`core/codes.py`, `core/matcher.py`), so the app decides exactly like the tested engine.

> Not compiled yet. It was written outside Android Studio. Expect a few small fixes on the first build.

## Add it to the project

1. In Android Studio: **New Project → Empty Activity (Compose)**, package `com.kisnediya.app`, minimum SDK **API 30**.
2. Copy the `app/src/main` folder over the new project's `app/src/main`.
3. Merge `app/build.gradle.kts.snippet` into `app/build.gradle.kts`, then Sync.
4. Run it on the phone. On the Scan screen, tap **Use the sample card (demo)** to try the whole flow without a real ID.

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
- **No INTERNET permission** in the manifest, so the app physically cannot send data anywhere
- Backups and device transfer are switched off (`data_extraction_rules.xml`, `backup_rules.xml`)
- An optional second fingerprint check before opening My copies
- Shared files go to `cache/shared` only, never the gallery, and are deleted on the next launch or share

**3. Extremely sensitive data**
- Each field is labelled Extremely sensitive / Sensitive / Normal. The ID number and the ID's own QR (which on Aadhaar holds all your details and photo) are hidden by default.
- Showing an extremely sensitive field takes a second confirmation that explains the risk, and the Review screen then shows a red warning
- Hidden parts are drawn as solid black boxes, never blurred, and the export is a newly drawn bitmap with no EXIF, camera or location data
- The scan lives only in memory (`Draft.scan`). It is recycled after the copy is made, when the app locks, or when you leave the flow.
- The stored record is just code + recipient + purpose + date + which fields were hidden. There's no ID number and no image.

## For the backend teammate: where to plug in

| Hook | File | What to do |
|---|---|---|
| Encrypted log | `data/CopyRepository.kt` | Implement `CopyRepository` with Room + SQLCipher, passphrase wrapped by an Android Keystore key. `deleteAll()` also deletes the key. |
| QR marks on copies | `data/CopyRenderer.kt` | Add the 3 `KD:<code>` QR marks with ZXing, at the same positions as `marks.py` |
| Card crop and field boxes | `ScanScreen` in `MakeCopyScreens.kt` | Replace `SampleCard.boxes` with OpenCV crop + ML Kit text detection |
| Trace from a photo | `KisneApp.kt` → `TraceScreen(onScanPhoto = …)` | Camera → read the QR and text marks → `vm.traceReadings(listOf(...))` |
| Save settings and the promise flag | `KisneViewModel.kt` | Store them in DataStore |
