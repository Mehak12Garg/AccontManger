# MyKhata 2.0 – customers, suppliers, daily dashboard, free multi-phone sync

Native Android app: Kotlin, Jetpack Compose, Room (local database), Firebase Authentication + Cloud Firestore
(free **Spark** plan only). No ads, no subscription, no SMS/OTP, no WhatsApp Business API.

## Status (please read)
* The code was written without access to the Android build tools, so **it has not been compiled or run yet**.
  Your first GitHub Actions / Android Studio build is the first real compile. If anything fails, copy the
  error text and send it back; fixes are normally one-liners.
* **Cloud sync has NOT been tested on real devices** (no Firebase project exists yet). It is tested only after you
  complete the setup below and try it on two phones (see "Two-phone test").
* The app works 100% offline without any Firebase setup. Without `google-services.json` the project still builds and
  simply runs in local-only mode ("Cloud sync is not set up" appears in Settings).

## What changed from your existing app
* Existing Room database is upgraded **v1 -> v2 with a migration** (no data loss, no destructive fallback). All old
  customers/transactions stay, become "customers", and are queued for upload on first login. `MigrationTest` checks this.
* Bottom tabs: **Home / Customers / Suppliers**. Settings (account, sync, backup, logout) is the gear icon.
* Home dashboard: Today's Given, Today's Received, total customer outstanding, filters (Today, Yesterday, Last 7 days,
  This Month, Custom range), date-wise customer transactions. Only customer **Given** counts as sales; Received is never
  counted as sales; suppliers are never included.
* Suppliers: separate list. "Payable" (you owe more) and "Paid" (you paid). Same balance maths as customers.
* Given / Received entry screen: amount first, numeric keyboard opens automatically, amount required, description
  optional (quick suggestions), date and time automatic (tap Change only if you want another date).
* Share Balance (customers): sends only `Your pending balance: ₹5,000` through WhatsApp/share sheet.
  After saving a customer entry you are *asked* whether to share `Today's entry: ₹2,000 Given. Total pending balance: ₹7,000.`
  Nothing is ever sent automatically.
* Backup: JSON export/import (customers and suppliers in separate lists), plus the older CSV. **Restore now merges**: it
  never deletes or overwrites existing data and skips records that already exist (matched by unique id; same
  mobile number in the same list is also treated as the same person).

## Step 1 – Create your free Firebase project (Spark plan)
1. Go to https://console.firebase.google.com and sign in with a Google account. **Add project** -> name `MyKhata`.
   Turn Google Analytics **off**. Leave the plan as **Spark (no cost)**. Never click "Upgrade" and never add a billing
   account; without billing, Google cannot charge you (when a free limit is reached, the cloud simply refuses requests).
2. **Build -> Authentication -> Get started -> Sign-in method -> Email/Password -> Enable -> Save.**
   (If asked to upgrade to "Identity Platform", skip it; plain email/password is free.)
3. **Build -> Firestore Database -> Create database** -> choose a nearby region (e.g. `asia-south1` Mumbai) ->
   start in **production mode**.
4. Firestore -> **Rules** tab -> paste the contents of `firestore.rules` from this project -> **Publish**.
   (Rules mean each account can only read/write its own data under `users/<its uid>`.)
5. Project settings (gear) -> **Add app -> Android**. Package name: `com.mykhata.app`. Skip SHA-1. Download
   **`google-services.json`**.
6. Put that file at **`app/google-services.json`** (next to `app/build.gradle.kts`). Do not edit it. Never use or share a
   file from someone else.
7. Rebuild the app. Settings now shows "Not logged in"; the app opens on the login screen.

### Only ONE personal account
Open the app, tap **First time? Create account**, register your email and password. Afterwards, in the Firebase console:
**Authentication -> Settings -> User actions -> untick "Enable create (sign-up)"**. Nobody else can then register.
(You can still log in on any number of phones with the same email and password.)

## Step 2 – Build the APK
### With GitHub Actions (your existing workflow)
This project contains `.github/workflows/android.yml` (replace yours with it, or compare).
1. Commit and push the whole project, **including `app/google-services.json`** (it contains only public client
   settings, protected by the Firestore rules). *Alternative:* create a repository secret `GOOGLE_SERVICES_JSON`
   (Settings -> Secrets and variables -> Actions) containing the whole file text; the workflow writes it for you.
2. GitHub -> **Actions** -> latest run -> when green, download the artifact **MyKhata-debug-apk** and unzip it.
### With Android Studio
Open the folder, wait for Gradle sync, press Run (phone with USB debugging) or **Build -> Build APK(s)**.
`app/build/outputs/apk/debug/app-debug.apk`.

Gradle wrapper note: the binary `gradle-wrapper.jar` could not be generated offline. The workflow and Android Studio do
not need it. For `./gradlew` on your computer run once: `gradle wrapper --gradle-version 8.7`.

## Step 3 – Install on your phone
Copy `app-debug.apk` to the phone (WhatsApp to self, Drive, USB), open it, allow "Install unknown apps" for that app,
install. **Installing over the existing MyKhata keeps your data** only if the new APK is signed with the same key as the
old one. Debug APKs built by different computers/GitHub runs have different keys, so Android may say "App not installed".
**Before switching builds: Settings -> Backup and restore -> Save backup file**, then uninstall, install, and restore
(or log in, which downloads your cloud copy). Within one build source (always GitHub Actions) updates install in place,
but GitHub runners generate a new debug key per run, so treat each new APK as "backup first".

## Two-phone test (do this once to confirm sync)
1. Phone A: log in, add a customer + a Given entry. Settings should say "Synced at ...".
2. Phone B: install, log in with the same account. Within ~45 seconds (or tap Settings -> Sync now) the customer appears.
3. Phone B: turn on airplane mode, add a Received entry (works instantly), turn airplane mode off -> it syncs; check Phone A.
4. Edit and delete an entry on one phone and watch the other.
Tell me the result and I will fix anything that fails.

## How sync works (and its honest limits)
* Each phone always works from its own local database. Changes are saved locally first, then uploaded when possible.
* Sync happens while the app is open: right after changes, every 45 seconds, and when you tap "Sync now". There is no
  background sync while the app is closed, and no instant push notification (to stay simple and free).
* Never overwrites cloud with an empty phone: only changed records are uploaded; deleting/restoring never wipes the cloud.
* Conflicts: if the *same* record is edited on two phones before they sync, the most recent edit wins. Separate
  entries added on different phones are all kept (each has a unique id), so balances stay correct. Phone clocks should be
  roughly right (automatic date/time ON).
* Deletes are synced as markers, so a deleted entry disappears on all phones.
* **First login with data on several phones:** log in on ONE phone first and let it finish ("Synced at ..."), then log in on
  the others. If two phones had each typed the *same* customer separately before any login, they will appear twice
  (different ids); delete one, or merge using Backup/Restore (which matches by mobile number).
* This phone belongs to one account: if you try another account on a phone holding data, the login is refused so
  records are never mixed.
* Logging out keeps all data on the phone.

## Free-plan limits (Firebase Spark) – no promises of "unlimited"
Roughly: 20,000 document writes/day, 50,000 reads/day, 1 GiB stored, 10 GiB/month network. A personal khata uses a tiny
fraction (the app only reads documents that changed, and writes only changed records). Google can change these limits.
If a limit is hit the app shows "Free cloud quota reached", keeps everything working offline, and syncs again after the
quota resets. Without a billing account the plan cannot charge you.

## Tests
* `./gradlew test` (or the GitHub workflow): maths, formats, share texts, JSON/CSV backups.
* Android Studio -> right-click `androidTest` -> Run on a phone/emulator:
  `MigrationTest` (old v1 database upgrades with data intact), `KhataFlowTest` (customers + suppliers, balances,
  edit/delete, restart persistence, merge-restore, empty-restore safety).
* Not testable without your Firebase project: login and real cloud sync (see Two-phone test).
