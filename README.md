# Kakei
A personal JPY expense tracker for Android 8.0 and later. Package ID `com.angon.kakei`.

## Install and start
Open Kakei.apk on your Android phone and allow installation from the app you used to open it. Alternatively, connect an authorized USB debugging device and run `adb install -r Kakei.apk`.

Choose **Open my device ledger** for an empty personal book. **Open sample ledger** opens a separate book with fictional transactions. Both live in the app’s private storage and persist when it closes. Clearing app data or uninstalling removes these books. Anyone who can unlock the phone and open the app can access the device and sample books.

## Track spending
Use **Add entry** to record expenses, income, card purchases or card bills. Enter a category and a positive whole-yen amount. Toggle **Scheduled payment** or **Expected income** to keep an item open. Choose **Mark paid** or **Mark received** and select the actual completion date. The original scheduled date stays on the entry. To correct a mistaken entry, delete and re-enter it.

Use **Summary** and the month arrows for actual and projected cash flow and spending by category. The upcoming and overdue list covers all months. **Entries** groups completed items by actual date and open items by scheduled date.

| Entry | Spending | Cash flow |
| --- | --- | --- |
| Expense | Actual payment date | Outflow on actual date |
| Income | Excluded | Inflow on actual receipt date |
| Card purchase | Purchase date | None |
| Card bill | Actual payment date only when Include in spending is selected | Outflow on actual payment date |

Leave **Include in spending** off when entering the individual purchases on a statement. Switch it on for a statement entered as a single spending item. Projected net equals actual net plus outstanding expected income minus outstanding payments scheduled in the selected month. Once settled, the item leaves its scheduled-month projection.

## Build
Open this folder in Android Studio with SDK Platform 36, Build Tools 36 and a compatible JDK (Android Studio’s bundled JDK works). The wrapper uses Gradle 9.1.0. On Windows run `.\gradlew.bat assembleDebug`. On macOS/Linux use `sh gradlew assembleDebug`. The APK is in `app/build/outputs/apk/debug/`. The local ledger works without Firebase configuration.

## Connect your private Firebase project
1. Create a new project in the Firebase console. Register an Android app with package name `com.angon.kakei`. Download its configuration to `app/google-services.json`.
2. Enable Email/Password under Authentication → Sign-in method. Create the default Cloud Firestore database in production mode and select its region.
3. Install the Firebase CLI and run `firebase login`. In this project folder, deploy the owner-only rules using `firebase deploy --only firestore:rules --project YOUR_PROJECT_ID`.
4. Rebuild and install. Choose **Create a new account** or **Sign in**. Each account starts empty. Device and sample entries stay local. Cloud entries are stored at `users/{uid}/entries/{entryId}`. The app attaches a snapshot listener for the current account and drops the previous list on sign-out. Firestore queues supported writes offline and reports pending sync in the header. Initial sign-in requires connectivity.

## Signing and publishing
The original project folder contains the generated private upload key at `signing/kakei-upload.p12` and its passwords in `keystore.properties`. Back up both privately before publishing. These two files are excluded from the source archive. To update the supplied APK in place, build with that same key. To start a distinct signing history from the archive, set JAVA_HOME and run `.\signing\New-ReleaseKey.ps1` on Windows. A different key cannot update the installed APK in place.

With signing material present, run `.\gradlew.bat assembleRelease` for a signed APK or `.\gradlew.bat bundleRelease` for a Play bundle. Outputs are under `app/build/outputs/apk/release/` and `app/build/outputs/bundle/release/`. For Google Play, configure the Firebase project for the cloud build, choose Play App Signing, complete the store listing and data safety disclosures, and submit the signed bundle from your developer account.

## Checks
- With a Kotlin compiler, run `kotlinc app/src/main/java/com/angon/kakei/Finance.kt checks/FinanceChecks.kt -include-runtime -d finance-checks.jar`, then `java -jar finance-checks.jar`. This covers month boundaries, original and actual dates, expected income, card purchase totals and statement-only spending.
- With Node 20+, Java 21+ and the Firebase CLI, run `firebase emulators:exec --only auth,firestore --project demo-kakei "node checks/privacy.mjs"`. The test creates two disposable email/password accounts and exercises owner access, cross-account denials and completion rules.
- On a configured device, sign in, load the ledger, go offline, add an entry, then reconnect. Check that the pending indicator clears and a second device signed into the same account receives the entry.

## Source layout
`Finance.kt` defines entries, sample data and pure calculations. `Stores.kt` handles local storage and Firestore operations. `Session.kt` manages authentication, subscriptions and UI state. `MainActivity.kt` contains Compose screens and input controls. The root contains Firestore rules and emulator configuration.

