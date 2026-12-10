# Finance Manager (FinMngr)

Finance Manager is a Kotlin multiplatform personal-finance application for Android and Windows. It combines a shared Compose UI and domain core with platform-specific storage, authentication, and synchronization adapters. Google Sheets remains the ledger backend for the configured owner account; other signed-in accounts can use local data and optional Google Drive or LAN synchronization.

**Current release:** `7.13` — Android `versionCode 64`

**Platforms:** Android 8.0+ (`minSdk 26`), Windows 10/11, JDK 17
**Primary modules:** `finance-core`, `finance-ui`, `finance-android`, `finance-windows`

## Get the app

- **Android APK:** [Download FinanceManager.apk](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) — version `7.13`, version code `64`, debug-signed. Android may ask you to allow installation from the browser or file manager used to open it.
- **Windows installer:** [Download Finance Manager.exe](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) — version `7.13`, includes a bundled runtime.
- **Windows app launcher:** After installing, launch from the Start Menu or run `%LOCALAPPDATA%\Programs\FinanceManagerApp\FinanceManager.exe`. The repository-root `FinanceManager.exe` is the installer, not the installed app launcher.
- The Drive links are stable: a release replaces the file contents while keeping each link and file ID unchanged.

## User guide

### Sign-in and account modes

Sign in with a Google account. Android uses Google Credential Manager / Google Sign-In; Windows opens the system browser and completes a PKCE sign-in back to the desktop app.

The configured owner account (Android `AUTHORIZED_EMAIL`, default `samiyasti@gmail.com`; Windows currently uses the same address) enables Google Sheets synchronization and the owner-only Holdings features. Other signed-in accounts can use the local finance workspace, create their vital tables, and optionally synchronize that workspace through Google Drive or pair devices over LAN. Google Drive sync is account-scoped: sign in with the same Google account on each device. It is separate from Google Sheets sync.

The app separates cached workspace data by signed-in account. Sign out before handing a device to another person, and do not share an account if the workspaces should remain separate.

### Main screens

- **Overview:** current-cycle budget, spend, balances, cycle analytics, reminders, and summary metrics. Available actions depend on account mode and the data configured.
- **Ledger:** search/filter transactions, open details, add entries, and edit/delete entries. The Details view shows paired source/destination data together.
- **Accounts:** bank accounts, loans, credit cards, running balances, billed and unbilled card amounts, and due-date actions.
- **Planning:** categories and planning tools including goals, SIPs, insurance policies, budgets, and reminders.
- **Holdings:** owner-account mutual-fund holdings, buy/redeem history, and valuation tools. Holdings access is intentionally gated to the Sheets owner.

The exact set of tabs and actions depends on the signed-in account and configured data. Privacy masking and the light/dark theme are presentation preferences; masking does not alter stored values.

Use the in-app search/pickers to find accounts, categories, loans, cards, and schemes. Most ledger and planning changes are local-first: the UI reflects them immediately, while a queued badge communicates pending synchronization. Confirm destructive actions before deleting entries or resetting a workspace.

### Other common workflows

- **Review or change a ledger entry:** open the entry's details from Ledger, then choose Edit or Delete. Deletes have a confirmation and an undo opportunity where offered by the platform. For paired transactions, these actions preserve the source/destination pair.
- **Set up a workspace:** configure categories, bank accounts, and loans before entering transactions. Non-owner workspaces can create their vital tables in the app; the owner workspace uses the connected Sheet data.
- **Track a credit card:** select the `CREDIT CARD` loan on the transaction side that should affect the card, then choose the tagged card. The unbilled option records spend against unbilled balance; the billed option records a billed-statement payment. Card billing and due-date actions are available from Accounts.
- **Plan and monitor:** use Planning for categories, budgets, goals, SIP records, insurance policies, and reminders. Review upcoming or overdue card/policy dates from the reminder/overview surfaces.
- **Review mutual funds:** the Holdings area is available in owner mode. Open a holding's trade history to inspect/filter buys and redemptions; NAV and valuation information comes from the current holding data and supported NAV sources.
- **Use private display settings:** privacy masking hides displayed financial amounts; it does not redact exports, synced data, or screenshots. Treat exported CSV files and screenshots as sensitive.

### Add a transaction

1. Open **Ledger** and choose **Add**.
2. Select exactly one **Source Bank Account** or **Source Loan / Credit Pool**. Source is required.
3. Optionally select exactly one **Destination Bank Account** or **Destination Loan / Credit Pool**. Do not select both destination types.
4. Choose the transaction type and enter its amount(s), date, category, and optional notes.
5. If either side uses the `CREDIT CARD` loan, its tagged-card selector is shown independently. Choose the relevant card and set whether that side affects unbilled spend or pays down a billed statement.
6. Save. The change is applied locally immediately; synchronization may happen automatically or when you choose Sync.

`Expense` records a debit, `Income` records a credit, and `Do not Consider` allows debit, credit, or both without counting it as normal budget spend. Other date, amount, and credit-card validations continue to apply.

#### How destinations are stored

The Google Sheet does **not** need destination columns. A transaction with a destination is represented by two ordinary rows in the existing Transactions sheet: the source row and a destination row with reversed credit/debit and net values. The Expense/Income type is reversed on the destination row; `Do not Consider` remains `Do not Consider`. Each row stores its own account/loan and credit-card impact.

The destination row is linked using a `destination:`-prefixed sync ID. Android and Windows recognize a matched pair and show it as one transaction with source and destination details. The sheet itself still contains two rows. Editing, deleting, undoing, or restoring the combined UI item operates on both rows. If no destination is selected, only the source row is saved.

Tagged-card selection and billed/unbilled impact are independent on the source and destination. The source selector depends only on the source being the `CREDIT CARD` loan; the destination selector depends only on the destination being that loan.

### Synchronization, queues, and offline work

- **Google Sheets:** enabled for the configured owner account. Local edits are queued and synchronized through the Google Apps Script endpoint. A pending/queued indicator means the local edit is saved but has not yet been sent.
- **Google Drive:** optional encrypted workspace synchronization for a signed-in account; enable it in the account or peer-sync settings. Devices must use the same Google account.
- **LAN peer sync:** pair trusted devices using the app's peer-sync flow. Use this only on a network you trust.
- Manual sync is available from the sync control; Windows also supports **F5**. The queue inspector allows reviewing or discarding queued work. Do not clear the queue if it contains changes you still need.

The 6th-to-5th cycle is the default budget cycle. Non-Sheets workspaces can configure a cycle start day from 1 through 28. Date and cycle calculations use India Standard Time.

Budget classification is based on transaction type: Expenses count as spend, Income increases balances without increasing expense totals, and `Do not Consider` changes account/card balances without counting as ordinary budget spend. Do not select `Do not Consider` merely to make a transaction disappear; it still participates in balances.

## System architecture

```mermaid
flowchart LR
    Android["Android host\nMainActivity + ViewModel"] --> Shared["finance-ui\nCompose Multiplatform UI"]
    Windows["Windows host\nMain.kt + desktop adapter"] --> Shared
    Shared --> Core["finance-core\nmath, models, sync protocols"]
    Android --> AndroidData["FinanceRepository\nRoom + encrypted cache"]
    Windows --> DesktopData["DesktopRepository\nencrypted local workspace"]
    AndroidData --> GAS["Google Apps Script JSON API"]
    DesktopData --> GAS
    GAS --> Sheets[("Google Sheets")]
    AndroidData <--> Drive["Google Drive appDataFolder"]
    DesktopData <--> Drive
    AndroidData <--> LAN["LAN peer sync"]
    DesktopData <--> LAN
```

### Module responsibilities

| Module | Responsibility |
|---|---|
| `finance-core` | Platform-neutral finance calculations, transaction/cycle rules, JSON serialization, optimistic-action reducers, sync IDs and batch protocol, Drive bundle and LAN peer-sync engines, mutual-fund NAV resolution. |
| `finance-ui` | Shared Compose screens, dialogs, UI models/drafts, filtering, presentation formatting, and snapshot construction. It has no direct Android or Windows repository dependency. |
| `finance-android` | Android application host, Google sign-in, lifecycle/ViewModel, repository and Apps Script transport, Room persistence, encrypted cache, WorkManager/background sync, widget and Android-specific adapters. |
| `finance-windows` | Desktop entry point, browser PKCE authentication, Swing/platform integration, repository, DPAPI-backed encryption, packaging, and desktop-specific host callbacks. It renders the shared Compose UI. |
| `google-apps-script/androidscript.gs` | Spreadsheet JSON API and server-side sheet operations, revision/cache handling, validation, locks, row calculations, and sync-ID support. `ScriptCache`/`PropertiesService` are performance and revision mechanisms, not user-workspace storage. |

### Write and sync flow

1. The shared form validates input and creates a `TxDraft`.
2. Platform adapters update the local database optimistically and stage the corresponding changes for sync. A source/destination pair receives a stable relationship through the source sync ID and `SyncProtocol.destinationSyncId`.
3. A sync with pending edits sends `batchPushAndPull`; the script applies writes under a script lock, updates the sheet, recalculates dependent values, and returns the latest snapshot.
4. A sync without edits can use the known database revision (`ifRevision`) to avoid fetching an unchanged spreadsheet. A forced sync refreshes the snapshot.
5. Snapshot construction uses `UiSnapshotBuilder.combinePairedTransactions` to hide the matched destination row in the UI and attach destination details to the source model.

Existing sheet columns are retained for destination pairs. When changing this feature, keep sync IDs stable through edits and ensure create, update, delete, undo, and account-switch behavior is handled on both platforms.

### Synchronization contracts

- **Apps Script / Sheets:** clients send JSON GET/POST requests. Pending changes use `batchPushAndPull` when available; the clients retain compatibility paths for supported legacy actions. Transactions and other supported entities use sync IDs to make retries idempotent. The script serializes writes with `LockService`; database revisions allow unchanged reads to return without rebuilding the complete response. Header-based column mapping protects supported sheets from column reordering.
- **Google Drive:** `finance-core/DriveSyncEngine.kt` merges an encrypted workspace bundle stored in the user's private `appDataFolder`. The client checks that the signed-in account matches the bundle owner, coordinates writers with a short-lived Drive lease, and uses ETag conditional updates/retries so two devices do not silently overwrite each other's updates.
- **LAN:** `finance-core/PeerSyncEngine.kt` implements peer bundle exchange and authenticated/encrypted peer sessions. Pair only devices that belong to you and trust the local network; Drive and LAN are different transports and can be enabled independently.
- **Local queues:** the Android repository/`OfflineSyncBridge` and Windows repository stage mutations until a successful sync. Keep mutations account-scoped, preserve sync IDs on edits, and do not clear a queue on a transient network failure.

The clients refresh their in-memory snapshots from the repositories; `finance-ui` receives a `FinMngrHostState` plus `FinMngrHostCallbacks` and stays unaware of whether a change is backed by Sheets, Drive, LAN, or local-only storage.

The Sheet remains an existing-schema backend: the UI's combined destination transaction is a projection over two stored rows, not a new database entity or an Apps Script destination column. Source and destination use ordinary row fields, and each card-impact record is attached to the row for that side.

### Finance calculation rules

- Dates are parsed as dates, normalized for the configured cycle start, and evaluated in IST. The owner Sheet workspace follows its 6th-to-5th cycle; non-Sheets workspaces may choose a start day from 1 to 28.
- A transaction's signed net is `credit - debit`. Balance and remainder calculations apply the signed debit/credit chronologically to the selected account or loan.
- A tagged credit-card loan can track either an unbilled purchase or a billed-statement payment. Source and destination each carry their own tag and impact choice.
- Mutual-fund transaction inputs and calculated holding values are distinct. Preserve the spreadsheet's formula-owned fields and use the established valuation/recalculation code when changing trade processing.

### Google Sheets data model

The spreadsheet is the source of truth for the owner workspace. The Apps Script resolves important transaction and credit-card fields by header name, rather than assuming every column remains in a fixed position. Existing synced entities use sync identifiers and timestamps where supported.

| Sheet / data set | Purpose |
|---|---|
| Transactions | Ledger entries, including both ordinary transactions and the two rows that represent a UI transaction with a destination. |
| Account Opening Balance / Loans Opening Balance | Starting balances used by balance and remainder calculations. |
| Current Account Balance / Current Loan OutStanding | Current bank and liability summaries. |
| Credit Cards | Card due dates, billed/unbilled amounts, payment status, and card sync identifiers. |
| Budget / Category Tables | Cycle budget inputs and category/subcategory definitions. |
| Mutual Investment Holdings / Mutual Fund Transactions | Current holdings plus buy/redeem history and derived valuation data. |
| SIP Tracer / Goals / LIC AND TATA AIA | Planning, goal, and insurance-policy records. |
| Expense Tracker | Additional categorized expense data used by the spreadsheet and app. |

Do not add client-only destination columns to the sheet. Paired transaction rows use the existing transaction schema.

For normal transaction rows, `Credit`, signed `Debit`, and `NET` represent the effect on the selected source. The UI accepts non-negative debit/credit amounts and computes `net = credit - debit`; `Remainder` is a chronological running balance. `Sync ID` identifies a row across retries and edits. The prefixed destination ID is a client pairing convention, not a new sheet column.

Mutual-fund holdings and many summary values are formula/calculation outputs. Keep Apps Script writes away from formula-owned cells; run the existing recalculation path rather than writing derived balances from a UI adapter.

## Authorization, privacy, and local data

```mermaid
flowchart TD
    SignIn["Google sign-in"] --> Account{"Signed-in email"}
    Account -->|"Configured owner"| Owner["Google Sheets + owner-only Holdings"]
    Owner --> OwnerSync["Optional Drive workspace sync + LAN"]
    Account -->|"Other signed-in account"| Local["Account-scoped local workspace"]
    Local --> Optional["Optional Google Drive appDataFolder + LAN"]
    SignIn -->|"Sign out / switch account"| Clear["Clear active in-memory state; load only the selected account cache"]
```

- **Sheets authorization:** client-side account checks enable Sheets synchronization and owner-only features for the configured owner email. The Android value defaults to `samiyasti@gmail.com` and can be overridden at build time. Windows checks the same address in `DesktopSecurity.isSheetSyncAllowed`.
- **Android account lifecycle:** `GoogleAuthManager` reports identity changes to `FinMngrMainViewModel`; the repository validates the active account before applying asynchronous sync results. A sign-out clears active financial state from memory and the widget. Switching accounts loads that account's cache rather than displaying the previous account's data.
- **Windows account lifecycle:** `DesktopGoogleAuthManager` uses OAuth PKCE and a loopback callback. `DesktopSecurity` stores the session encrypted; the repository scopes cache and queue files to the signed-in account and checks account identity before applying sync responses.
- **Other accounts:** non-owner accounts are not sent through the Sheets repository path; they can use local workspace data, optional Drive sync, and LAN peer sync.
- **Apps Script secret:** API-secret verification is optional. If `API_SECRET` is set in Apps Script project properties, the Android/Windows clients must be configured with the matching secret. If it is unset, the script does not enforce this shared-secret check. Treat a publicly reachable Apps Script deployment as an exposed endpoint unless its access controls are configured deliberately.
- **Android local storage:** the JSON cache is encrypted with AES-GCM using an Android Keystore key. Room stores local transaction/sync state used by the offline bridge. Android app-private storage is not a substitute for backing up unsynced work.
- **Windows local storage:** app data lives under `%USERPROFILE%\.financemanager`. Cache, queue, PIN, peer keys, and Google session data are encrypted with AES-GCM; on Windows, DPAPI protects the local AES key.
- **Google Drive sync:** uses the Drive `appDataFolder` scope and a private app data file. This workspace sync is distinct from the stable public release-download files linked above.
- **Credentials:** never commit `local.properties`, OAuth client secrets, API secrets, signing passwords, private signing keys, tokens, or real financial exports. Use local configuration or CI secrets.

Account-scoped storage and client-side UI gating reduce accidental cross-account exposure, but do not replace correct Google Cloud, Apps Script, spreadsheet, or OAuth deployment permissions.

## Repository map and change guide

```text
Finance-Manager/
├── .github/workflows/             # CI and tag-triggered release workflows
├── CHANGELOG.md                   # Release history
├── FinanceManager-Windows.bat     # Launch installed app or fall back to Gradle
├── FinanceManager.apk             # Current debug APK mirrored at repository root
├── finance-core/src/              # Shared Kotlin domain and sync engines
├── finance-ui/src/commonMain/     # Shared Compose UI and UI models
├── finance-android/app/src/main/   # Android host, data, auth, local persistence
├── finance-windows/src/main/      # Desktop host, repository, security and adapter
├── finance-windows/package-windows.ps1
└── google-apps-script/
    ├── androidscript.gs           # Apps Script source of truth
    └── clasp-deploy.ps1           # Optional Apps Script deployment helper
```

| Change area | Start here |
|---|---|
| Transaction form and dialogs | `finance-ui/src/commonMain/kotlin/com/samiy/financemanager/ui/dialogs/TransactionDialogs.kt` |
| Shared transaction drafts and UI data | `finance-ui/src/commonMain/kotlin/com/samiy/financemanager/ui/model/FinMngrUiModels.kt` |
| Pair grouping and shared snapshot rules | `finance-ui/src/commonMain/kotlin/com/samiy/financemanager/ui/model/UiSnapshotBuilder.kt` |
| Shared business rules and sync identifiers | `finance-core/src/main/kotlin/com/samiy/financemanager/core/FinanceCoreMath.kt`, `SyncProtocol.kt` |
| Android UI host and callbacks | `finance-android/app/src/main/java/com/samiy/financemanager/MainActivity.kt`, `ui/compose/AndroidUiAdapter.kt` |
| Android state/repository/storage | `ui/FinMngrMainViewModel.kt`, `data/FinanceRepository.kt`, `data/local/` |
| Windows host and adapter | `finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/Main.kt`, `DesktopUiAdapter.kt` |
| Windows repository and security | `DesktopRepository.kt`, `DesktopSecurity.kt`, `DesktopGoogleAuthManager.kt` |
| Sheets schema and endpoint behavior | `google-apps-script/androidscript.gs` |
| Build and release automation | `finance-android/app/build.gradle.kts`, `finance-windows/package-windows.ps1`, `.github/workflows/` |

For a new shared form field, update the shared draft/model and both platform adapters. For a sheet-backed field, also update the Apps Script mapping and test old rows without that field. Keep Android and Windows behavior aligned.

### Important design boundaries

1. **UI versus persistence:** shared composables invoke callbacks; repositories/adapters own mutation and synchronization. Do not call Android APIs or desktop-only APIs from `finance-ui`.
2. **Domain versus sheet mapping:** `finance-core` owns reusable rules; platform repositories and Apps Script translate between domain records and each external persistence format.
3. **User-entered versus derived data:** store the user's inputs, preserve sheet formulas, and use shared calculations or the Apps Script recalculation path for derived balances.
4. **Account ownership:** include the active account in cache/queue reads and validate it again after asynchronous work. Never apply a response after the signed-in account changes.
5. **Compatibility:** existing Google Sheets rows may have missing optional values or sync IDs. Maintain safe decoding/backfill paths and test both legacy and current data.

## Developer setup

### Requirements

- JDK 17. Use the checked-in Gradle wrappers rather than installing Gradle globally.
- Android SDK platform/build tools for API 34; set `ANDROID_HOME` or configure the SDK location in an untracked `finance-android/local.properties`.
- For Windows packaging, run on Windows with a JDK that includes `jpackage`.
- Node.js 20 is used by CI for the Apps Script syntax check. Android Studio or IntelliJ IDEA is optional.

### Local configuration

`finance-android/local.properties` is local-only and ignored by Git. Relevant optional values are:

```properties
GAS_URL=https://script.google.com/macros/s/your-deployment-id/exec
GAS_API_SECRET=...
AUTHORIZED_EMAIL=owner@example.com
GOOGLE_WEB_CLIENT_ID=...
WINDOWS_GOOGLE_CLIENT_ID=...
WINDOWS_GOOGLE_CLIENT_SECRET=...
RELEASE_STORE_FILE=...
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

Use the real configured owner email in your own build; the example is not a credential. Android reads these values when Gradle configures `:app`; Windows reads `WINDOWS_GOOGLE_CLIENT_ID` and `WINDOWS_GOOGLE_CLIENT_SECRET` from this file or `FINMNGR_GOOGLE_CLIENT_ID` / `FINMNGR_GOOGLE_CLIENT_SECRET`. Windows also accepts `FINMNGR_GAS_URL` and `FINMNGR_API_SECRET`; user-level config can be stored in `%USERPROFILE%\.financemanager\config.properties`.

Do not paste secrets into source files, command history, issue reports, or this README. Do not commit generated OAuth resources.

### Run and test Android

From the repository root in PowerShell:

```powershell
Push-Location .\finance-android
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }
Copy-Item 'C:\build\FinanceManager\app\outputs\apk\debug\app-debug.apk' '..\FinanceManager.apk' -Force
Pop-Location
```

Install on a connected device or emulator with `adb install -r .\FinanceManager.apk`. Android build output is redirected to `C:\build\FinanceManager` in this Windows setup to avoid placing large build trees in the synced repository folder.

Run the app from Android Studio by opening `finance-android`, selecting the `app` run configuration, and targeting a device with API 26 or newer.

### Run and package Windows

Run from the repository root:

```powershell
.\finance-android\gradlew.bat -p .\finance-windows run --no-daemon
```

Build, test, and install the runnable app image:

```powershell
powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1 -PackageType app-image
```

Create the shareable Windows installer:

```powershell
powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1 -PackageType exe
```

The app-image executable and its bundled runtime are installed under `%LOCALAPPDATA%\Programs\FinanceManagerApp`. `-PackageType exe` produces a single-file installer and copies it to the ignored repository-root `FinanceManager.exe`; that installer is too large for GitHub's 100 MB per-file limit and is distributed through Drive instead. Run `FinanceManager-Windows.bat` to launch the installed app.

### Tests and CI

```powershell
# Android unit tests and lint
Push-Location .\finance-android
.\gradlew.bat testDebugUnitTest lintDebug --no-daemon
Pop-Location

# Shared core, shared UI and Windows desktop tests
.\finance-android\gradlew.bat -p .\finance-windows check --no-daemon

# Validate Apps Script JavaScript syntax
node -e "const fs=require('fs'),vm=require('vm'); new vm.Script(fs.readFileSync('google-apps-script/androidscript.gs','utf8')); console.log('GAS syntax valid')"
```

`.github/workflows/ci.yml` runs Android tests/lint/release compilation, Windows/shared module checks, and Apps Script syntax validation on pushes and pull requests to `master` or `main`.

## Versioning and publishing

For a release, keep these values aligned:

1. `finance-android/app/build.gradle.kts`: increment `versionCode` and update `versionName`.
2. `finance-windows/package-windows.ps1`: update `$Version`.
3. `finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/DesktopUiAdapter.kt`: update `APP_VERSION`.
4. Add a dated release entry to `CHANGELOG.md`; update the release links/version in this README.
5. Run both platform checks, build the APK and Windows installer, and verify the installed Windows app launches.
6. Replace the contents of the existing Drive files (do not create new files) to preserve their public IDs and URLs. Confirm the new file size/version after upload.
7. Commit and push the source/docs/APK. The installer remains outside Git due to GitHub's file size limit.
8. Push a `vX.YY` tag to run `.github/workflows/release.yml`, which builds versioned Android APKs and a Windows bundle and publishes a GitHub Release.

The Android `versionCode` must always increase for an installable upgrade. Do not tag a release before the source, changelog, and artifacts are ready.

## Troubleshooting

| Symptom | Checks |
|---|---|
| Sheets sync is unavailable | Sign in with the configured owner email; verify the Apps Script URL and, if enabled, matching API secret. Other accounts use local/Drive/LAN modes, not the Sheet repository. |
| Changes remain queued | Confirm network access and the right account, then use Sync. Review the queue before discarding anything. Apps Script executions and logs are available from the Sheet's **Extensions → Apps Script → Executions**. |
| Drive sync is unavailable | Enable the Drive toggle for that account, approve the Drive app-data consent, and sign in to the same Google account on both devices. Drive sync is separate from Sheets sync. |
| A destination appears as a separate sheet row | This is expected in the spreadsheet. The app combines the row only when both rows have the expected source/destination sync IDs. Do not manually edit the `destination:` prefix. |
| Windows installer opens instead of the app | The repository-root `FinanceManager.exe` is the installer. Launch the installed app from Start Menu, `FinanceManager-Windows.bat`, or `%LOCALAPPDATA%\Programs\FinanceManagerApp\FinanceManager.exe`. |
| Windows packaging fails with a file lock | Close the app first. The `app-image` package script stops a running `FinanceManager` process before replacing the installed files. |
| Android build cannot find SDK | Install Android SDK Platform 34 and Build Tools in Android Studio, set `ANDROID_HOME`, or create local `finance-android/local.properties` with `sdk.dir=...`. |
| A date is assigned to the wrong budget cycle | Check the numeric day and configured cycle start day; calculations use date values and IST, not substring matching on formatted dates. |
| Android runtime behavior is unclear | Use `adb logcat -s FinanceRepository FinMngrMainViewModel OfflineSyncBridge EncryptedCacheHelper GoogleAuthManager`. |
| Desktop stack traces are needed | Run with `.\finance-android\gradlew.bat -p .\finance-windows run --no-daemon` from a terminal. |

Do not delete the local cache or pending queue as a first troubleshooting step. It can remove local-only data or unsynchronized work. Back up or sync first.

### Developer diagnostics

- **Android build/test failures:** run `.\gradlew.bat testDebugUnitTest lintDebug --no-daemon` from `finance-android`. Check the first compiler/test failure, not only the final Gradle summary. Lint HTML is under `C:\build\FinanceManager\app\reports\lint-results-debug.html`.
- **Android sync failures:** inspect logcat for repository and bridge errors, then verify the active account, network, configured GAS URL, and queue state. Do not copy production data into a test report.
- **Apps Script failures:** inspect **Apps Script → Executions** for the request, lock contention, API-secret rejection, or an exception. Confirm the deployed script version and database revision. Use a staging spreadsheet for write tests.
- **Drive merge failures:** confirm the local and remote bundle account emails match. Check if another device is actively syncing; lock contention is reported as a sync failure rather than a successful upload.
- **Windows unit-test/build failures:** run `.\finance-android\gradlew.bat -p .\finance-windows check --no-daemon`. For runtime logging, use the Gradle `run` task from a terminal instead of starting the GUI launcher.
- **Wrong version shown or downloaded:** check Android `versionName`/`versionCode`, Windows `$Version` and `DesktopUiMapper.APP_VERSION`, rebuilt local artifact timestamps, and the Drive file IDs/sizes after replacement.

## Deploying Apps Script changes

The Apps Script deployment is independent of Android/Windows builds. After editing `google-apps-script/androidscript.gs`:

1. Review the script's execution identity, allowed access, and optional `API_SECRET` configuration.
2. Deploy the changed script as a new version of the intended Web App deployment, or use the repository's configured `clasp` workflow.
3. Keep the deployed URL aligned with the Android `GAS_URL` and Windows `FINMNGR_GAS_URL`/user config.
4. Test GET and POST flows against a non-production spreadsheet before changing live financial data.

Apps Script source changes do not become live merely by committing or pushing them. Verify the deployment version in Apps Script and check execution logs after deployment.

## Changelog

See [`CHANGELOG.md`](CHANGELOG.md) for version-by-version changes and verification notes.
