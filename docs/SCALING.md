# From prototype to product

The Round 2 prototype proves the full loop on one phone: hide, mark, log, trace, and detect tampering. This document explains how each part would be built for real use, and in what order.

## 1. What the prototype does, and what it fakes

| Part | Prototype | Product |
| --- | --- | --- |
| Finding ID fields | On-device text, barcode and face detection with general rules (ID numbers, PAN, dates of birth, the ID's own QR, the photo); the user can cover more by hand | Detection tuned to each Indian ID layout (section 2) |
| Marks | Repeated text code + 3 QR marks | Same, plus an invisible mark (section 3) |
| Reading damaged copies | QR marks by camera; text code typed by hand | On-device AI that reads damaged text marks (section 3) |
| Log | Encrypted, tamper-evident, on one phone | Same, plus an encrypted backup the user controls (section 4) |
| Users | Individuals | Individuals free; hostels, rental agencies and HR teams paid (section 5) |

## 2. Finding sensitive fields on any ID

1. **Find the card.** Detect its four corners and straighten the photo (OpenCV).
2. **Recognise the document.** A small on-device image classifier picks the layout: Aadhaar, PAN, driving licence, voter ID, passport, student ID or bank passbook.
3. **Find the fields.** On-device text recognition (ML Kit, which reads Latin and Devanagari script) plus rules per layout. For example, a 12-digit group on an Aadhaar card is the number, and 5 letters, 4 digits and a letter on a PAN card is the PAN.
4. **The user always confirms.** Suggested boxes are shown, and the user can add, move or remove any box before sharing.

**Built today:** step 3 without the per-layout rules, and step 4 (`FieldDetector.kt`, and drag-to-cover in `MakeCopyScreens.kt`). It already finds the ID number, date of birth, ID QR and photo on a real student ID. Steps 1 and 2 come next.

Training data comes from synthetic cards we generate, never from real IDs.

## 3. Marks that survive more damage

| Layer | Survives | Status |
| --- | --- | --- |
| 3 QR marks, error correction level H | Crumpling, half the card missing, compression | Built and tested (simulated) |
| Repeated text code | Losing every QR mark | Printed; reading by camera is next |
| Invisible mark in the image pattern | Someone cropping the visible marks | Future |

**Reading damaged text marks.** A small neural network, trained on generated marks with blur, folds, shadows, tilt and compression, predicts each of the 6 characters or "unreadable". Readings from several marks and frames are combined place by place. The code rules guarantee that 3 correct characters identify a copy, and the app needs 4 before naming anyone. The model is converted to run on the phone (LiteRT) and is compared with ready-made text recognition on the same test set.

**Measuring it.** 20 printed copies for each type of damage: clean, WhatsApp-compressed, crumpled, half missing, photocopied twice, plus marks from outside the log. For each we report correct, cannot identify, and **wrong person**, which must stay at zero.

## 4. Keeping the log safe over time

- **Encrypted backup, user-controlled.** Export the log as a file encrypted with a passphrase only the user knows. Nothing is stored by us.
- **Moving to a new phone.** Import the backup; the chain of seals is checked on import.
- **Proving a record's date.** Optionally, the user can publish only the fingerprint of a new log entry to a public timestamp service. This proves a record existed on a date without revealing it. This is the only feature that would need internet, and it would be opt-in.

## 5. Organisation edition

Hostels, PGs, rental agencies and HR teams hold hundreds of ID copies. India's data protection duties, including security safeguards, apply from May 2027.

- Mark each received copy with a staff member's code, so a leak can be traced inside the organisation.
- Shared log on the organisation's own server, with the same chain of seals and access records.
- KisneDiya would support their safeguards. It does not make a business legally compliant on its own.

## 6. Running well on the phone

- The camera reads about 4 frames a second at 1280×720 and keeps only the newest frame.
- The camera and the AI model are released as soon as a copy is identified.
- Targets on a mid-range phone: a trace in under 2 seconds, and making a copy in under 1 second.
- Battery, heat, memory and frame rate are measured on the device for every release.

## 7. Order of work

| Stage | Adds |
| --- | --- |
| Round 2 prototype (done) | Full loop on one phone, on-device AI field detection, QR tracing by camera, tamper-evident log |
| Final, Dec 26–27 | Tested on the iQOO 16; reading damaged text marks by camera; measured results on printed copies |
| First release | Aadhaar, PAN and driving licence layouts; Hindi and Kannada screens; encrypted backup |
| Later | Organisation edition, invisible marks, more ID types and languages |

## 8. Risks

| Risk | Plan |
| --- | --- |
| Aadhaar photocopies are being phased out | Pitch for every document: PAN, licences, student IDs, rental papers, bank documents |
| A recipient refuses a masked copy | The user chooses what to show; the marks stay either way |
| A wrong match blames an innocent person | 4-character rule, "cannot identify" by default, and results that say "given to", never "leaked by" |
| The phone is lost | Encrypted backup (section 4) |
