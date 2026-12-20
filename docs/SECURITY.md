# KisneDiya security model

KisneDiya handles copies of government IDs, so it is designed so that there is as little as possible to steal, and so that any change to its records shows.

**In one line: we can't leak your ID, because we never keep it.**

## 1. What is stored, and what is not

| Stored in the encrypted log | Never stored |
| --- | --- |
| Copy code, recipient, purpose, date, document type, which parts were hidden | The ID photo, the ID number, the marked copy, the owner's name |

- The scan exists only in memory while a copy is being made, and is erased afterwards.
- Hidden parts are solid black boxes on a newly drawn image. Nothing is blurred, so nothing can be "un-blurred", and the image carries no camera or location data.
- There is no server and no account. There is no central database to breach.

## 2. Why people can trust it

| Promise | How anyone can check it |
| --- | --- |
| The app cannot send data anywhere | No internet permission. Visible in Settings > Apps > KisneDiya > Permissions. Libraries that ask for it are blocked in the manifest. |
| Records open only for the owner | Fingerprint, face or phone PIN on every open; locks again when the user leaves |
| Other apps can't see the screen | Screenshots, screen recording and the recent-apps preview are blank. On by default; the Security screen shows if the owner has switched it off. |
| Records stay on this phone | Google backup and device transfer are switched off |
| No hidden behaviour | The source code is public |

## 3. Who might attack the log, and what stops them

| Attacker | What they try | Protection | Honest limit |
| --- | --- | --- | --- |
| Someone who steals or borrows the phone | Read who has your ID | Fingerprint lock. The log is encrypted with AES-256-GCM, with the key made inside the phone's secure hardware (Android Keystore), so it cannot be copied out. | A person who can unlock the phone can open the app. |
| Someone who copies the app's files | Read or change the log on another device | Without the hardware key the file can't be decrypted. Any edit breaks the encryption check. | None in practice. |
| **The owner, or malware on a rooted phone** | Change a record to blame an innocent recipient | **Tamper-evident chain** (below): every change is detected and reported. | The log is tamper-evident, not tamper-proof. Someone with full control of the phone can still destroy the whole log. They cannot quietly change part of it. |
| A forger | Copy a mark onto a fake document to frame a recipient | None in the app. | KisneDiya identifies **which copy** this is, not **who misused it**. The app says so on every result. |

## 4. The tamper-evident chain

Each entry in the log is sealed with an HMAC-SHA256 code. The secret key for it lives in the Android Keystore.

```
seal(n) = HMAC(key, seal(n-1) | kind | code | time | fingerprint of the details)
```

- **Change** an old entry: its seal no longer matches.
- **Remove or reorder** an entry: the next entry's seal no longer matches, because each seal includes the one before it.
- **Delete one copy** in the app: a sealed "deleted" entry is added, so the history shows a deletion happened. That copy's personal details are removed for privacy; their fingerprint stays, so the chain still checks.
- **Delete everything**: the file and both keys are destroyed. This is the user's right, and it is visible because the log restarts empty.

The Security screen shows the result of the check, and **Settings > Demo: simulate a tampered record** changes a record the way an attacker would, so the alert can be shown live.

Code: `frontend/android/.../data/SecureCopyRepository.kt`.

## 5. Design decision: no document-type prefix in the code

We considered codes such as `ADA-K7X4MP` for Aadhaar or `PAN-...` for PAN, and rejected them:

1. **Tracing gets weaker.** Every Aadhaar copy would share the same three letters, which say nothing about *which* copy it is. Codes would need to be longer, so printed smaller, and small print is the first thing damage destroys.
2. **It labels high-value targets.** A fraudster sorting leaked copies could pick out Aadhaar at a glance.
3. **It adds nothing.** Whoever holds the copy can already see what document it is.

Instead, the document type is stored in the encrypted log and shown in the trace result: *"Aadhaar copy, given to Green PG, 16 Dec, for rent."*

## 6. What the app never does

- It never uploads an ID or uses a cloud AI service. AI runs on the phone.
- It never says someone "leaked" an ID. Results say "given to".
- It never guesses. Unclear readings give "Cannot identify".
- It is not affiliated with UIDAI or any government body, and it does not replace official verification such as Aadhaar offline QR checks.
