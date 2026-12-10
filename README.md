# Finance Manager (FinMngr) — Comprehensive Architecture, Methodology & Developer Guide

A cross-platform, offline-capable wealth management suite comprising a shared **Compose Multiplatform UI** (`finance-ui`), a native **Android App** (`finance-android`), a native **Windows Desktop App** (`finance-windows`), a shared pure-JVM **Domain Core Module** (`finance-core`), and a **Google Sheets REST API Backend** powered by Google Apps Script (`google-apps-script/androidscript.gs`).

**Android & Windows Version:** `7.12` (Android `versionCode 63`)

**Platforms:**
- **Shared UI (`finance-ui`):** Compose Multiplatform `1.7.0` (`commonMain` across Android & Windows Desktop) + `FinMngrChrome` & `FinMngrHostState`/`FinMngrHostCallbacks` + Compose `stabilityConfigurationFile` + **Customizable Budget Cycle Start Day (`1–28`) & Non-Owner Queue UI Suppression + Optional Google Drive Sync Toggle for non-Sheet accounts** + **Category Manager (`addCategory`/`deleteCategory`) enabled for all signed-in accounts including `samiyasti@gmail.com`** + **Holdings Tab, Overview KPI/MF Actions & MF Dialogs exclusively for `samiyasti@gmail.com`** + adaptive Navigation Rail (`>= 720.dp`) & floating bottom bar
- **Android (`finance-android`):** `compileSdk 34` | `targetSdk 34` | `minSdk 26` (Android 8.0+) | **Kotlin `2.0.21` (K2)** (`0` Java source files) + **KSP** + **Hilt `2.51.1` (`FinMngrMainViewModel` + `StateFlow`)** + Room `2.6.1` + `enableEdgeToEdge()` + Predictive Back + dynamic `FLAG_SECURE` + `<dataExtractionRules>` + `<monochrome>` icon + **Per-account active repository state with account-validated async sync and cache application** + **Sign-out clears active financial state** + **Direct Public AMFI / `mfapi.in` Live NAV Refresh & Holdings strictly scoped to `samiyasti@gmail.com`** + **Per-Account Encrypted Caches & `workspaceResetAtMs` Clean Reset** + **Account-Scoped Fingerprint / Shared PIN Lock** + **Automatic Background Google Drive Sync** + **LAN Peer-to-Peer Sync** + **ART Baseline Profile** + Robolectric `4.13` + R8 Minified Release Verified
- **Windows Desktop (`finance-windows`):** JVM `17` | Kotlin `2.0.21` (K2) + Compose Desktop (Skiko) + **JNA Windows DPAPI AES Key Wrapping** + **System Tray (`Tray`) Controls** + **Per-Account Scoped Cache, Queue & Sync Metadata** + **Holdings & NAV Refresh strictly scoped to `samiyasti@gmail.com`** + **Mandatory Sign-In Gate** + **Built-In Browser PKCE Google OAuth & Automatic Background Drive Sync** + `jpackage` (`app-image` / `msi` / `exe`)
- **Shared Core (`finance-core`):** Pure-JVM Kotlin domain math, `AmfiNavEngine` (AMFI + `mfapi.in` quote resolution & valuation math), `OptimisticActionParser` (shared Android/Desktop action parser), `FinanceCoreRollup`, `SyncProtocol`, `AppPinSecurity`, `PeerSyncProtocol`, and `GoogleDriveSyncClient` (`appDataFolder` + Distributed Lease Lock + `If-Match` ETag CAS + `overwriteRemote`)

Both apps display their version in the app header. Mutual fund trade history can be filtered by fund category, savings-bucket subcategory (such as Emergency Mutual Fund or Credit Mutual Fund), scheme, and buy/redeem type. Opening history from a holding preselects and locks its category, savings bucket, and scheme; adding a trade from that history carries the selected bucket into the new trade form. Choosing a scheme does not overwrite an explicitly selected bucket. Opening general history keeps filters editable.

**Ready-to-Run Artifacts:**
- **Android APK:** [Download FinanceManager.apk](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (Android `7.12`, version code `63`, debug signed)
- **Windows Installer EXE:** [Download Finance Manager.exe](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`7.12`, full app with bundled runtime)
- **Release policy:** Both Drive links are public and stable; each new release replaces the file at the same link instead of archiving the previous binaries.
- **Windows Launcher:** [`FinanceManager-Windows.bat`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/FinanceManager-Windows.bat) or installed `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes)

> [!TIP]
> **Quick Build One-Liners (Windows PowerShell from Repository Root):**
> - **Build Android APK + Tests + Lint:**
>   ```powershell
>   cd finance-android; .\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon; if ($LASTEXITCODE -eq 0) { Copy-Item "C:\build\FinanceManager\app\outputs\apk\debug\app-debug.apk" -Destination "..\FinanceManager.apk" -Force }; cd ..
>   ```
> - **Build & Install Windows Native `.exe` + Tests:**
>   ```powershell
>   powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1
>   ```
> - **Build Shareable Windows Installer `.exe`:**
>   ```powershell
>   powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1 -PackageType exe
>   ```

---

## Table of Contents
1. [Core Business Considerations & Working Methodology](#1-core-business-considerations--domain-rules)
   - [Google Account Authentication & Strict Authorization](#google-account-authentication--strict-authorization)
   - [Billing Cycle & The 6th-to-5th Rule](#billing-cycle--the-6th-to-5th-rule)
   - [Zero-Latency Sync Engine, CacheService & `ifRevision` Protocol](#zero-latency-sync-engine--cache-busting-architecture)
   - [Transaction Working Methodology (`Expense`, `Income`, `Do not Consider`) & Full Lifecycle (`Add`, `Edit`, `Delete`)](#transaction-lifecycle-add-edit--delete-architecture)
   - [Running Balance (Remainder) Synchronization & Account Reconciliation](#running-balance-remainder-synchronization--account-reconciliation)
   - [Dual Sub-Category System](#dual-sub-category-system)
   - [SIP Tracer Architecture & Constraints](#sip-tracer-architecture--constraints)
   - [Financial Goals Management & Dynamic Allocations](#financial-goals-management--dynamic-allocations)
   - [LIC & Tata AIA Policies (Controlled Updates, 'Mark as Paid' & Add Flow)](#lic--tata-aia-policies)
   - [Credit Cards Management (Billed vs Unbilled, Adding Cards & 1-Month Due Date Advance)](#credit-cards-management)
   - [Upcoming Due Date Reminders & Automated Daily System Notifications](#upcoming-due-date-reminders--automated-daily-system-notifications)
   - [Insurance Financing Visual Representation](#insurance-financing-visual-representation)
   - [Mutual Fund Transactions (Buy vs. Redeem)](#mutual-fund-transactions-buy-vs-redeem)
   - [Overview, Aurora Design System & Windows Keyboard Shortcuts](#app-branding--ux-modernization)
2. [System Architecture & Data Flow](#2-system-architecture--data-flow)
   - [Cross-Platform High-Level Architecture (`finance-core` + Android + Windows + Apps Script)](#high-level-architecture)
   - [End-to-End Conditional Sync & Offline Mutation Queue Flow](#end-to-end-data-flow)
   - [Multi-Tier Authorization & Encryption Model](#multi-tier-authorization-flow)
   - [Handling Google Apps Script HTTP 302 Redirects](#handling-google-apps-script-http-302-redirects)
3. [Google Sheets Database Schema](#3-google-sheets-database-schema)
4. [Project File Structure (`finance-core`, `finance-android`, `finance-windows`, `google-apps-script`)](#4-project-file-structure)
5. [Key Components & Responsibilities](#5-key-components--responsibilities)
6. [Building, Packaging & Running (Android APK + Windows EXE)](#6-building--packaging-the-android-apk-step-by-step-guide)
   - [Prerequisites & Toolchain Setup](#prerequisites--toolchain-setup)
   - [Building & Installing the Android APK](#detailed-step-by-step-build-workflow-windows-powershell)
   - [Building, Packaging & Running the Windows Desktop App (`.bat` & `.exe`)](#building-packaging--running-the-windows-desktop-app)
   - [Running Tests & CI/CD Workflows (`.github/workflows/ci.yml`)](#running-tests--cicd-workflows)
7. [Debugging & Troubleshooting Guide (Android, Windows & Apps Script)](#7-debugging--troubleshooting-guide)
   - [Testing Google Apps Script Endpoints (`ifRevision`, `editTransaction`, `Do not Consider`)](#testing-google-apps-script-endpoints)
   - [Debugging Android (ADB Logcat, Lint & Room/Cache)](#inspecting-logcat-logs)
   - [Debugging Windows Desktop (`DesktopSecurity`, Coroutines & `jpackage`)](#debugging-windows-desktop)
8. [Google Apps Script Deployment Guide (`androidscript.gs`)](#8-google-apps-script-deployment-guide)
9. [Project Changelog (`CHANGELOG.md`)](#9-project-changelog)

---

## 1. Core Business Considerations & Domain Rules

### Google Account Authentication & Strict Authorization
The application manages sensitive personal financial data, investment balances, and live transaction sync. It strictly enforces a single-user security model:
* **Authorized Identity**: Access to view or edit data is exclusively granted to:
  $$\mathbf{samiyasti@gmail.com}$$
* **Multi-Layer Enforcement Architecture**:
  1. **UI Layer (`MainActivity`)**:
     - When not signed in or signed in with any unauthorized Google account:
       - Displays a full-screen blocking overlay (`layoutUnauthorized`) with a red shield/lock icon (`ic_lock.xml`), **"You are not authorized"** title, and context-aware messaging.
       - The active fragment container is completely hidden (`View.GONE`).
       - Bottom navigation tabs are disabled (`setEnabled(false)`).
       - Contextual action buttons are disabled.
       - Header Net Worth displays `"Protected"` and Cycle info displays `"Access Restricted"`.
       - Provides a prominent `"Switch to samiyasti@gmail.com"` / `"Sign in with samiyasti@gmail.com"` button to invoke Google Play Services account chooser.
  2. **Dialog & Form Layer**:
     - Every bottom sheet modal (`AddTransactionBottomSheet`, `AddMutualFundTransactionBottomSheet`, `EditSipBottomSheet`, `SipTracerBottomSheet`, `ViewMfTransactionsBottomSheet`, `EditPolicyBottomSheet`, `AddPolicyBottomSheet`) checks `GoogleAuthManager.isAuthorized()` in `onCreateView()`. If unauthorized, it immediately dismisses and displays a warning toast.
  3. **Repository Layer (`FinanceRepository`)**:
     - `getDatabase()` returns `null` when unauthorized, preventing cached financial numbers from leaking into memory or views.
     - All mutation methods (`addTransaction`, `editTransaction`, `deleteTransaction`, `addMutualFundTransaction`, `deleteMutualFundTransaction`, `updateSip`, `updateSipStatus`, `addSip`, `deleteSip`, `updatePolicy`, `addPolicy`, `addCreditCard`, `updateCreditCard`, `markCreditCardBillGenerated`, `markCreditCardPaid`, `addGoal`, `updateGoal`, `deleteGoal`, `syncWithGoogleSheets`) reject calls immediately with an authorization error callback prior to initiating any network requests or local staging.
  4. **Authentication Manager (`GoogleAuthManager`)**:
     - Centralized singleton wrapping Google Play Services `GoogleSignInClient`.
     - Caches `GoogleSignInAccount` and notifies registered listeners (`AuthListener`) on auth state changes.
     - Implements `isAuthorized()` verifying `currentAccount != null && "samiyasti@gmail.com".equalsIgnoreCase(currentAccount.getEmail().trim())`.
     - Implements `switchAccount(activity)` which first calls `signOut()` so Google's native account chooser pops up reliably.

---

### Billing Cycle & The 6th-to-5th Rule
* **The Rule**: Monthly budget cycles run from the **6th of the current month to the 5th of the following month**.
* **Date 1 to 5 Boundary**:
  - Transactions dated between the **1st and 5th of Month M** belong to the **Month M-1 cycle**.
  - Transactions dated between the **6th and 31st of Month M** belong to the **Month M cycle**.
  - *Example*: A transaction on `02/11/2026` belongs to the **October 2026 cycle**, while a transaction on `07/11/2026` belongs to the **November 2026 cycle**.
* **Code Enforcement**: In `Transaction.java` and `CalculationEngine.java`, cycle assignment strictly inspects the numeric day and shifts the effective month:
  ```java
  public boolean isInCycle(int cycleYear, int cycleMonth) {
      int txDay = getDay();
      int txMonth = getMonth(); // 1-12
      int txYear = getYear();

      int effectiveMonth = (txDay < 6) ? (txMonth - 1) : txMonth;
      int effectiveYear = txYear;
      if (effectiveMonth == 0) {
          effectiveMonth = 12;
          effectiveYear--;
      }
      return effectiveYear == cycleYear && effectiveMonth == cycleMonth;
  }
  ```
  *(Never use string matching like `date.contains("11/2026")` because it erroneously assigns Nov 1-5 to the November cycle).*
* **Active Cycle Determination**:
  - The active billing cycle is **strictly anchored to the real-world current calendar date** (`now` in `Asia/Kolkata` timezone).
  - It is **never** pushed forward or determined by the latest/maximum transaction date present in the Google Sheet (preventing advance recurring bills, future SIPs, or test transactions from prematurely marking the current cycle as completed).
  - In `CycleChartView.java`, the interactive cycle analytics chart automatically focuses and highlights the active cycle bar (`isActiveCycle`) upon loading.

---

### Zero-Latency Local-First Batch Sync & Cache-Busting Architecture
Google Apps Script Web Apps sit behind Google Front End (GFE) edge proxies and mobile carriers that can cache unparameterized GET responses, while full-spreadsheet serializations take several seconds when unchanged. FinMngr v7.8 pairs conditional reads with **100% free local-first batch sync**:

1. **Instant Local-First CRUD & `SyncProtocol` (`SyncProtocol.kt`):**
   - Every synced sheet (`Transactions`, `Credit Cards`, `Goals`, `SIP Tracer`, `LIC AND TATA AIA`, `Mutual Fund Transactions`) carries **`Sync ID`** (UUID v4) and **`Sync Updated At`** (UTC ISO-8601) columns; `ensureSheetSyncIds()` auto-backfills any missing or placeholder (`"Done"`) IDs during sync.
   - All Transaction adds/edits/deletes and **all** domain CRUDs (`addMutualFundTransaction`, `deleteMutualFundTransaction`, `addSip`, `updateSip`, `updateSipStatus`, `deleteSip`, `addPolicy`, `updatePolicy`, `addCreditCard`, `updateCreditCard`, `markCreditCardBillGenerated`, `markCreditCardPaid`, `addGoal`, `updateGoal`, `deleteGoal`) apply optimistically in memory and stage encrypted local queues (`dirtyTransactions`, `tombstones`, `rawActions`) in **< 10 ms**, showing `⬆N queued` in the header so nothing writes to Google Sheets until **Sync**.
   - Local offline edit+edit and add+delete pairs (including local `addMutualFundTransaction` + `deleteMutualFundTransaction`) on the same `syncId` are automatically coalesced/canceled before network push.
   - **End-to-End Idempotency & Duplicate Protection:** Non-idempotent OkHttp POST clients disable silent connection retries (`retryOnConnectionFailure(false)` in `OkHttpGasClient.kt` & `DesktopRepository.kt`), clients generate deterministic UUID `syncId`s before staging, and `androidscript.gs` deduplicates repeated pushes via `findTransactionRowBySyncIdOrId` / `findSheetRowBySyncId_` across every `add*` and `deleteMutualFundTransaction` handler.
   - **Sync on Launch:** Both Android (`MainActivity`) and Windows (`Main.kt`) trigger an automatic push-and-pull sync on startup.

2. **Single-Roundtrip `batchPushAndPull` + Conditional `ifRevision` Sync:**
   - When pending local edits exist, clients send one `POST { action: "batchPushAndPull", dirtyTransactions, tombstones, rawActions, ifRevision }` payload to `androidscript.gs` (falling back seamlessly to individual legacy POST actions if an older script deployment is live).
   - Server-side `batchPushAndPull` resolves rows by `syncId` first (`findTransactionRowBySyncIdOrId`), processes tombstones bottom-up to preserve row indices, applies adds/edits/rawActions, runs `ensureSheetSyncIds()` + `runCalculationScriptsAndFlush()`, and returns `{ status: "success", revision, pushStats, data }` in one roundtrip.
   - When no pending changes exist, clients append a cache-busting timestamp + nonce (`&_t=<ms>&_nonce=<8hex>`) and `&ifRevision=<lastKnownRev>`. If unchanged, the server checks `PropertiesService` (`DB_REVISION`) and returns `{ "status": "not_modified", "revision": "..." }` immediately.
   - **Schema Auto-Refresh, Midnight IST Clock & Direct Sheet Edit Invalidation:** Pressing **F5 / Sync Now** or swipe-to-refresh passes `&force=1`. Clients refresh `currentCycle.daysLeft` against the current `Asia/Kolkata` calendar date via `refreshLocalClockIfNeeded()` on launch/resume/`not_modified`/widget updates. On the backend (`androidscript.gs`), `calculateDailyInterest()`, `processTransactionsRows()`, `processMutualFunds()`, and an installable/simple `onEdit(e)` trigger call `invalidateDbCacheAndBumpRevision()` so direct Google Sheet edits sync reliably. Clients also detect legacy caches (`needsMfActualRefresh`) and pull fresh data once automatically.

3. **Server-Side Chunked `CacheService`, Write Lock & Encrypted Persistence:**
   - `doPost(e)` acquires `LockService.getScriptLock().tryLock(30000)` to serialize concurrent Android & Windows writes.
   - `action=all` reads/writes 85 KB chunked JSON into `ScriptCache` (300s TTL) keyed by `DB_REVISION`.
   - **Queue Inspector Drawer (`Show Queue` / `Queue (N)`):** Tapping the queued badge in Android `MainActivity` or Windows `Main.kt` opens a modal listing every staged local Add/Edit/Delete/MF/SIP/Policy/Card/Goal item (`SyncProtocol.describePendingState`), allowing per-item **Discard**, **Clear All**, or **Sync Now**.
   - **Android (`OfflineSyncBridge.kt` + `Room` + `WorkManager` + `EncryptedCacheHelper.kt`):** Local DB cache (`finance_cache.enc.json`) and pending sync JSON are encrypted directly with Android Keystore `KeyGenParameterSpec` AES-256-GCM (`FMGCM1` format) without deprecated Jetpack `security-crypto`, and optional `GAS_API_SECRET` (`local.properties`) attaches `apiSecret` to requests.
   - **Windows (`DesktopSecurity.kt` + `DesktopRepository.kt`):** Local cache (`~/.financemanager/cache.enc`) and staged sync queue (`~/.financemanager/pending_mutations.enc`) are encrypted with AES-256-GCM (`~/.financemanager/.key`), reading optional overrides (`gasUrl`, `apiSecret`) from env vars, JVM `-Dfinmngr.*`, or `~/.financemanager/config.properties`.

---

### Transaction Lifecycle: Add, Edit & Delete Architecture
Both Android and Windows support **Add**, **Edit**, and **Delete** workflows across three canonical transaction types shared via [`FinanceCoreMath.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-core/src/main/kotlin/com/samiy/financemanager/core/FinanceCoreMath.kt):

1. **Transaction Types & Dynamic Debit/Credit Rules**:
   | Type | UI Inputs Shown | Sheet Columns Written | Impact on Budget / Cycle Spend |
   |---|---|---|---|
   | **`Expense`** | Only **`Debit Amount (₹)`** | `debitWithoutSign = debit`, `debit = -debit`, `credit = 0` | **Included** in Cycle Budget Spend, Daily Trajectory, and Category totals |
   | **`Income`** | Only **`Credit Amount (₹)`** | `credit = credit`, `debitWithoutSign = 0`, `debit = 0` | **Excluded** from spend; increases account balance & net worth |
   | **`Do not Consider`** | **Both `Debit Amount (₹)` and `Credit Amount (₹)`** | Enter **Debit only**, **Credit only**, or **Both** (`net = credit - debit`) | **Excluded** from Cycle Spend; updates bank account, loan, or tagged credit card billed/unbilled balances |

2. **Smart Sub-Category Matching (`FinanceCoreMath.suggestSubCategory`)**:
   - Typing keywords into `Sub-Category` (Android) or `Notes` (Windows)—for example `swiggy`, `uber`, `blinkit`, `airtel`, `lic`, or phrases matching past ledger notes—checks historical notes frequency first and built-in merchant heuristics second, automatically suggesting or selecting the matching sub-category.

3. **In-Place Edit Transaction (`editTransaction`) & Unbilled/Billed Offset Resolution (`resolveTransactionOffsetTarget`)**:
   - **Android:** Tap any Ledger item → click **Edit** in `TransactionDetailsBottomSheet` → `AddTransactionBottomSheet.newInstanceForEdit(tx)` opens pre-filled (preserving `syncId`) and stages an instant local edit pushed via `batchPushAndPull` (or `action: "editTransaction"`).
   - **Windows:** Select a row in **Ledger** and click **Edit** (or double-click → **Edit**) → `DesktopForms.showEditTransaction` stages the local edit by `syncId`/`id`.
   - **Atomic Card & Offset Adjustment:** Server-side `addTransaction` and `editTransaction` both resolve `Is Effecting Unbilled Amount` via shared helper `resolveTransactionOffsetTarget(tx, forceUnbilledForDebit)`, respecting explicit `isEffectingUnbilled: false` even if `ccOffsetTarget` is omitted. On edit, the previous credit card billed/unbilled offset is reversed before writing updated values and applying any new tag.

4. **Viewing Details & Deleting Transactions (`deleteTransaction`)**:
   - Clicking **Delete** (in Android `TransactionDetailsBottomSheet` / Ledger card or Windows Ledger toolbar / Details dialog) removes the row after confirmation and reverses its tagged credit card offset (`Unbilled` delta or `Billed` restoration + `Unpaid` status + 1-month due date rollback if a payment had settled a bill).

---

### Running Balance (Remainder) Synchronization & Account Reconciliation
* **Chronological Balance Integrity**:
  - Remainder represents the running balance of a bank account or outstanding balance of a loan after each transaction.
  - Toggling between Credit and Debit or editing historical transactions no longer corrupts balances.
* **Dual Opening Balance Feeds**:
  - Initial balances are sourced from `Account Opening Balance` and `Loans Opening Balance` sheets.
* **Server-Side Recalculation (`calculateRemainders()`)**:
  - `androidscript.gs` incorporates a batch recalculation routine that processes rows chronologically per account and per loan, correctly computing:
    $$\text{Balance}_{t} = \text{Balance}_{t-1} + \text{Credit} + \text{Debit} \quad (\text{Debit is signed negative})$$
  - Batch-updates Column E (`Remainder`) across the entire `Transactions` sheet in a single API operation.

---

### Dual Sub-Category System
The application distinguishes between two different concepts of "sub-category":

| Dimension | Scope | Examples | Used By |
|---|---|---|---|
| **Fund Asset Sub-Category** | Investment asset class | `Liquid`, `Flexi Cap`, `Small Cap`, `Mid Cap` | AMC classification |
| **Category Tables Sub-Category (Savings Type)** | Budgeting & account allocation | `Kuvera Surplus(Family)`, `Mutual Fund`, `Credit Mutual Fund` | Ledger transactions & Holding badges |

* **Holding Card Badge**: Displays `h.savingsType` (e.g. `Kuvera Surplus(Family)`).
* **Holding Click Filtering**: Clicking on a holding card (e.g. `DSP LIQUID FUND`) opens transaction history filtered by:
  1. Scheme Name / Scheme Code / Scheme Id.
  2. The Category Tables subcategory (`h.savingsType`), **not** the fund asset class (`Liquid`).

---

### SIP Tracer Architecture & Constraints
The SIP Tracer tracks systematic investment commitments across multiple platforms and bank accounts:
* **Dual Month View**: Monitors "This Month's SIP" vs "Next Month's SIP (Final)".
* **Full Cross-Platform CRUD (`addSip`, `updateSip`, `updateSipStatus`, `deleteSip`)**: SIP entries can be added, edited, toggled, or deleted directly from both Android and Windows (including `Sync ID` / `Sync Updated At` tracking):
  - This Month Amount & Next Month Amount (Numeric).
  - This Month & Next Month selections (`Jan`, `Feb`, ... `Dec`).
  - Payment Statuses (`Not Paid` / `Paid`).
  - Platform (`amc/upiauto`, `indmoney`, `amc/enach`, `groww`, `NA`).
  - Linked Bank Account (`Slice`, `sbi`, `Pnb`, `Hdfc`, etc.).
* **1-Tap Quick Toggles**: Main list cards (Android) and toolbar buttons (Windows) support fast `Not Paid` / `Paid` toggling without opening the full edit form.

---

### Financial Goals Management & Dynamic Allocations
* **Dynamic Multi-Asset Schema (`Goals` Sheet)**:
  - Columns: `Goals Name`, `Goal Amount`, `Occured Till Date`, `Achived Till Date`, `Contribution JSON`.
  - Replaces legacy hardcoded savings percentages with a flexible `Contribution JSON` mapping architecture that links each goal to specific Bank Accounts (e.g. `HDFC SAVINGS`, `PNB`, `SBI`, `PURSE`) and Mutual Funds (e.g. `Mutual Fund`, `Family Savings`, `Emergency Mutual Fund`) along with their respective contribution weighting percentages (e.g. `1.0`, `0.3`).
* **Simultaneous Multi-Account & Multi-Holding Contribution Architecture**:
  - A single financial goal can now be contributed by **multiple bank accounts** AND **multiple mutual fund holdings / categories** at the exact same time (e.g. `Emergency Fund` funded by `PNB (100%)`, `HDFC SAVINGS (100%)`, `PURSE (100%)`, and `Emergency Mutual Fund (100%)`).
  - Both `AddGoalBottomSheet` and `EditGoalBottomSheet` feature dynamic row builders (`[＋ Add Account]` and `[＋ Add Holding]`), allowing users to dynamically add, configure percentages, and remove linked assets.
* **Dynamic Exclusive Dropdown Filtering**:
  - Once any Bank Account or Mutual Fund Holding is linked in a row, it is dynamically **excluded from the selection options** of all other rows and new row additions, eliminating accidental duplication.
  - Removing a row (`✕`) or changing an existing row's dropdown immediately returns the released asset to the available options across all other rows.
* **Universal Touch-to-Dismiss Soft Keyboard**:
  - Integrated `KeyboardHelper.setupAutoDismissKeyboard` directly into `BaseBottomSheetDialogFragment` and `NestedScrollView` scroll listeners, automatically dismissing the numeric/soft keyboard and clearing focus whenever the user taps on any non-editable surface (cards, labels, drag handles, backgrounds) or scrolls the view.
* **Auto-Set Configuration Pre-population on Edit**:
  - Tapping `[✏️ Edit]` on any goal automatically inspects `contributionJson`, parses all contributing accounts and mutual funds, and populates the dynamic rows with their exact percentages.
  - The goal's own consumed percentages are dynamically exempted (`excludeGoalName = goal.name`), freeing up its capacity so the user can easily adjust percentages or switch sources.
* **Strict Mutual Exclusivity (Manual Tracking vs. Linked Assets)**:
  - **Manual Tracking**: When selected, all linked asset sections (both bank accounts and mutual funds) are disabled and collapsed, and the initial/manual saved amount field is enabled.
  - **Link Assets**: When selected, manual saved amount input is disabled/cleared, and multi-asset account & holding configuration rows are activated.
* **Google Sheet Column 4 Formula Preservation (`androidscript.gs`)**:
  - `addGoal` appends an empty string `''` to Column 4, and `updateGoal` excludes Column 4 from updates, allowing Google Sheet array formulas (such as `=MAP(...)` calculating achieved amounts) to execute without being overwritten by the API.
* **Dynamic Recalculation Engine (`CalculationEngine`)**:
  - Replicates Google Sheets `MAP` / `LAMBDA` array formulas in local Android logic, evaluating live account balances and current mutual fund valuations in real time to calculate accumulated funds and percentage achieved even when operating offline.
  - Linked Asset Summary: Automatically resolves and displays human-readable contribution sources on each goal card (e.g. `Linked: HDFC SAVINGS, PNB • MF (30%)`).
* **Add Goal Workflow (`AddGoalBottomSheet`)**:
  - Tapping `[＋ Add Goal]` in the Financial Goals header opens an intuitive creation modal.
  - Users provide Goal Name, Target Amount, Initial Amount (optional), and choose a Contribution Asset Linker:
    - **Manual Asset Allocation**: Allocates an explicit rupee contribution without auto-linking.
    - **Link to Bank Account**: Dynamically selects an active bank account (100% balance allocation).
    - **Link to Mutual Fund Category**: Selects a mutual fund savings category with a configurable contribution percentage (e.g. 30%).
  - Appends the new goal directly to the `Goals` sheet in Google Sheets via `action === 'addGoal'`.
* **Goal Contribution Breakdown Modal (`GoalContributionBottomSheet`)**:
  - Every goal card features a prominent `[📊 View Contribution Breakdown]` button, and tapping the contribution summary pill (`tvGoalSavingAllocation`) also opens the breakdown.
  - Tapping this launches `GoalContributionBottomSheet`, which provides complete transparency into how the goal's accumulated funds are calculated:
    - **Milestone Overview**: Target Goal, Accumulated Funds, Progress Bar, Percentage Achieved, and remaining rupee amount needed to hit target.
    - **Itemized Source Breakdown**: Each contributing source (Bank Account, Mutual Fund category, or Manual Savings) is rendered with its live asset balance/valuation, allocation percentage, and net rupee contribution.
    - **Underlying Holdings Drill-Down**: For Mutual Fund allocations, every individual fund scheme in the category is itemized with its scheme name, market valuation, and calculated rupee share contributed to the goal.
    - **Direct Quick Actions**: Includes `[✏️ Edit Goal]` to immediately jump into editing the goal's targets/allocations and `[Done]` to dismiss.
* **Edit Goal Workflow (`EditGoalBottomSheet`)**:
  - Every goal card now provides a dedicated `[✏️ Edit]` button next to `[🗑️ Remove]`.
  - Tapping `[✏️ Edit]` launches `EditGoalBottomSheet`, pre-populated with current Goal Name, Target Amount, Initial/Saved Funds, and linked Account/Mutual Fund allocation rules.
  - During editing, the goal's own currently consumed percentage is dynamically exempted (`excludeGoalName = goal.name`), freeing up its capacity so the user can easily adjust percentages or switch to any other source with available capacity.
  - Changes are updated in Google Sheets via `action === 'updateGoal'` with immediate optimistic in-memory rendering.
* **Remaining Consumption Display & Zero-Allocation Selection Prevention (`AllocationSourceAdapter`)**:
  - The source selection dropdowns for both Bank Accounts and Mutual Funds utilize `AllocationSourceAdapter`, dynamically displaying live remaining capacity next to each asset (e.g. `Mutual Fund • 70% available`, `PNB • 100% available`).
  - Any source with **0% remaining capacity** (100% consumed by other goals) is flagged with `• 0% available (Fully Allocated 🔒)`, grayed out with 45% opacity, and strictly **blocked from selection** via `isEnabled(position) == false` and automatic selection reversion.
* **Strict Multi-Goal Source Allocation Cap (x + y ≤ 100% Rule)**:
  - Across all active goals, no single asset source (Bank Account or Mutual Fund Category) can have a cumulative allocation exceeding 100% ($$\sum_{g} \text{percentage}(g, \text{source}) \le 100\%$$).
  - For example, if Goal A consumes 30% of `Mutual Fund`, any subsequent goal may consume at most the remaining 70% of `Mutual Fund`.
  - When selecting an account or mutual fund category in the Add Goal modal, the app dynamically inspects all existing goals and displays real-time allocation status:
    - If allocation is available: Displays a mint green badge with available percentage (e.g. `Available to allocate: 70.0% (30.0% allocated across other goals)`) and caps input defaults.
    - If 100% is already exhausted: Displays a high-contrast amber/rose warning badge (`⚠️ Fully Allocated: 100.0% already allocated across goals (0% remaining)`), clears percentage input to 0, and disables the input field.
  - Multi-tier validation enforces the rule across the UI form, `FinanceRepository`, and `androidscript.gs` backend.
* **Remove Goal Option**:
  - Every goal card now provides a dedicated `[🗑️ Remove]` button.
  - Displays a safety confirmation dialog before permanently removing the goal from both the local cache and Google Sheets via `action === 'deleteGoal'`.
* **Tracked Metrics**:
  - **Target Amount**: Total planned milestone fund (e.g. ₹2,00,000).
  - **Accumulated Balance**: Live calculated funds accumulated from linked sources.
  - **Achieved Percentage**: Progress toward completion ($$\text{Achieved} = \frac{\text{Current Amount}}{\text{Target Amount}} \times 100$$).
  - **Contribution Summary**: Linked accounts and mutual fund category weightings.
  - **Progress Indicator**: High-contrast emerald progress bar showing achievement percentage.

---

### LIC & Tata AIA Policies
The application tracks life, health, and vehicle insurance policies across LIC and Tata AIA Life Insurance:

* **13-Column Schema with Birth & Maturity Dates**:
  - Policy Number, Birth Date, Amount, Last Paid Date, Due Date, Maturity Date (Last Date), Installments Remaining (Formula), Sub-Category, Category, ID, Password, Sum Assured, Status / Notes.
* **Controlled Date Editor & 'Mark as Paid' (`EditPolicyBottomSheet` on Android, `DesktopForms.showEditPolicy` on Windows)**:
  - **Lockdown on Core Terms**: Policy Number, Premium Amount, Category, Sum Assured, and Notes remain locked on edit to protect policy structure.
  - **'Mark Paid' Quick Action**:
    - Sets Last Paid Date to **Today** (`dd/MM/yyyy`).
    - Automatically advances Due Date by **+1 year** (e.g. `14/11/2026` $\rightarrow$ `14/11/2027`), locking manual due date editing while checked.
    - **Maturity Date Cap**: The advanced Due Date is strictly capped so it cannot exceed the policy's Maturity Date (`lastDate`), and sets `installmentsRemaining = "0"` on the final installment (serialized cleanly by both Android `FinanceRepository.updatePolicy` and Windows `showEditPolicy`).
* **Matured / Stopped Policy Detection (`isPolicyFullyPaidOrMatured` / `isFullyPaidOrMatured`)**:
  - Consistently flags policies as `"Stopped / Fully Paid"` across both Android and Windows when `installmentsRemaining <= 0` / `"matured"` / `"completed"`, when `notes` mention `"fully paid"`, `"matured"`, `"surrender pending"`, or `"stopped"`, or when `lastPaid` / `dueDate` reaches maturity.
  - Matured/stopped policies hide the `Mark Paid` option and are automatically excluded from Upcoming Due Reminders and daily notifications.
* **Strict Date Boundary Enforcement (`DateTimeHelper` / Windows Form Validation)**:
  - **Last Paid Date**: Restricted to past or present dates on Android via `setupPastDatePicker`.
  - **Due Date & Maturity Boundary**: Restricted to present/future and capped at Maturity Date (`Due Date <= Maturity Date`).
* **Add Policy Option (`AddPolicyBottomSheet` & `DesktopForms.showAddPolicy`)**:
  - Aligned fields across both platforms: Policy Number, Sub-Category (`LIC Policies`, `Tata AIA Policy`, `Health Insurance`, `Term Insurance`, `Brother LIC Policies`, `Sister LIC Policies`), derived Category (`Savings`, `Brother Savings`, `Sister Savings`, `Insurance`), Birth Date, Due Date, Last Paid Date, Maturity Date (`lastDate`), Premium Amount, Sum Assured, Notes, plus `Sync ID` & `Sync Updated At`.
  - **Auto-Calculated Installments**: `Installment Remains` is computed automatically on `LIC AND TATA AIA` via Row 2 `=MAP(...)` formula (`Category` in Col I is also `=MAP(...)`).
* **Dynamic Badges**: Policy cards in `AccountsFragment` display the actual policy sub-category as a badge instead of hardcoded labels.

---

### Credit Cards Management
The application features a dedicated Credit Cards management engine to track monthly card statements, unbilled real-time spends, due dates, and payment workflows:

* **6-Column Google Sheet Schema (`Credit Cards`)**:
  - Card Name, Billed Amount, Unbilled Amount, Due Date, Last Paid, Status.
* **Transaction Tagging to Credit Cards (`AddTransactionBottomSheet`)**:
  - When creating a transaction under the **`CREDIT CARD` loan account**, the app displays a **"Tag to Credit Card"** dropdown populated with all active credit cards.
  - Users can select an existing card or click **`＋ Add Card`** to register a new card inline without leaving the transaction flow.
  - Selecting a credit card automatically increments that card's unbilled balance upon adding the transaction:
    $$\text{Unbilled Amount}_{\text{new}} = \text{Unbilled Amount}_{\text{current}} + \text{Transaction Net}$$
  - **Credit Card Bill Payments via Tagged Credit Transactions (`net > 0`)**:
    - When a credit transaction (`net > 0`) tagged to a credit card is added while the card's **Unbilled Amount is ₹0.00**:
      - **Protects Unbilled Balance**: Leaves the unbilled amount completely untouched at ₹0.00.
      - **Automatic Mark as Paid Workflow**: If the credit transaction amount equals the card's active **Billed Amount**:
        - Resets `Billed Amount` to **₹0.00**.
        - Automatically advances `Due Date` by exactly **+1 calendar month** ($$m \rightarrow m + 1$$).
        - Sets `Last Paid Date` to today's date (`dd/MM/yyyy`).
        - Sets card status to **`Paid`**.
        - Synchronizes atomically across the backend Google Sheet and in-memory Android client cache.
  - **Dedicated `tagged credit card` Column in Google Sheets**:
    - Tagged card names are permanently written into the dedicated **`tagged credit card`** column in the `Transactions` tab.
    - **Dynamic Column Detection (`findTransactionsTaggedCardColumn`)**: The Google Apps Script backend dynamically inspects row 1 headers and automatically resolves the `tagged credit card` column index, regardless of which physical column position it is placed in.
  - **Prominent Card Badges in Ledger**:
    - Displayed in Row 1 of each transaction card as a dedicated Sky Blue chip (`[💳 Card Name]`).
    - Formatted in Row 2 category description (e.g. `Shopping • Personal • 💳 Tata Neu Infinity`).
    - Visible with full metadata and deletion warning in the **Transaction Details modal** (`TransactionDetailsBottomSheet`).
  - **Offset Unbilled vs. Billed Target Option (`AddTransactionBottomSheet`)**:
    - When tagging a transaction to a Credit Card, an interactive option allows choosing whether the transaction offsets the **Unbilled Amount** or the **Billed Amount** (saved to the sheet under column **`Is Effecting Unbilled Amount`** as `TRUE` or `FALSE`):
      - **Net Debit (`net <= 0`)**: Checked by default and locked/disabled (cannot be unchecked, writes `TRUE`), ensuring debit spending always accumulates in unbilled balance.
      - **Credit Transactions (`net > 0`)**: Unchecked by default (writes `FALSE`), allowing payments to directly reduce/settle the billed statement balance. The user can check it if they wish to offset unbilled instead (writes `TRUE`).
      - If settling the billed amount reduces it to zero, the card is automatically marked as `Paid`, advancing the due date by `+1 month` automatically.
  - **Exact Credit Card Reversal on Transaction Deletion**:
    - Deleting a transaction tagged to a credit card reverses its exact effect:
      - If it affected **Unbilled**: reverses the spend/refund delta ($\text{Unbilled} \leftarrow \max(0, \text{Unbilled} - \text{Delta})$).
      - If it affected **Billed**: restores the billed balance ($\text{Billed} \leftarrow \text{Billed} + \text{Credit}$). If the card was previously marked as `Paid`, deleting the transaction rolls back the due date by 1 month and marks it `Unpaid`.
    - Reversal applies instantly in local in-memory cache and synchronizes atomically to Google Sheets `Credit Cards` tab.
* **Adding Credit Cards (`AddCreditCardBottomSheet`)**:
  - **Card Name**: **Mandatory & Unique** (verified against local memory and sheet records using case-insensitive validation).
  - **Due Date**: **Optional** (integrated with `CustomCalendarDialog` date picker).
  - **Billed Amount**: **Optional** (defaults to ₹0.00).
  - **Unbilled Amount**: **Not prompted** (automatically initialized to ₹0.00; populated via tagged transactions).
  - Can be initiated via **`+ Add Card`** in the Accounts tab or inline within `AddTransactionBottomSheet`.
* **'✓ Mark as Paid' 1-Tap Action (Auto-Advances Due Date by 1 Month)**:
  - Accessible via a prominent emerald button on any credit card item with a billed balance.
  - **Automatic 1-Month Due Date Advancement**: Advances the due date by exactly 1 calendar month ($$m \rightarrow m + 1$$, rolling December to January and advancing year, capping day to target month length).
  - **Zero Manual Input**: Eliminates date pickers during the payment workflow—the app advances the date and records today as `Last Paid Date` automatically.
  - Resets `Billed Amount` to **₹0.00** and marks status as **`Paid`**.
* **'⚡ Bill Generated' Action (Converts Unbilled to Billed)**:
  - Visible on credit card cards whenever `Unbilled Amount > 0`.
  - Atomically converts unbilled spending into the active billed statement balance:
    $$\text{Billed Amount} \leftarrow \text{Unbilled Amount}, \quad \text{Unbilled Amount} \leftarrow 0.00$$
  - Updates card status to **`Unpaid`** (if billed amount > 0) and syncs immediately to the Google Sheet via `markCreditCardBillGenerated`.
* **'✏️ Update Due / Bill' Modal (`EditCreditCardBottomSheet`)**:
  - Dedicated bottom sheet allowing modification of `Due Date` and `Billed Amount` only.
  - **Strict Workflow Guard**: The user **cannot mark the card as paid from this modal**, preventing accidental payment state corruption.

---

### Upcoming Due Date Reminders & Automated Daily System Notifications
To prevent missed credit card statements or lapsed insurance policies, FinMngr integrates a proactive dual reminder system:

* **Overview Page Countdown Toasters (`item_due_reminder.xml`)**:
  - Appears at the top of the Overview screen in a dedicated high-visibility container.
  - **LIC & Tata AIA Policies**: Displays an alert when a policy due date is within upcoming **14 days** ($0 \le \text{daysLeft} \le 14$) and policy is active.
  - **Credit Cards**: Displays an alert when a credit card has **`Billed Amount > 0`** and due date is within upcoming **14 days** ($0 \le \text{daysLeft} \le 14$).
  - **Dynamic Countdown Counter**: Renders a dynamic counter that automatically decrements by 1 each passing day ($d \rightarrow d - 1$):
    - `Due in X days` (Amber `#F59E0B` badge for 1 to 14 days)
    - `Due Today!` (Urgent Crimson `#F43F5E` badge)
    - `Overdue by X days!` (Crimson `#F43F5E` badge for past-due items)
  - **Interactive 1-Tap Resolution**:
    - Tapping a policy reminder opens `EditPolicyBottomSheet` with the 1-tap **'Mark as Paid'** button.
    - Tapping a credit card reminder opens `EditCreditCardBottomSheet`.
* **Automated Daily System Notifications (`ReminderNotificationManager`)**:
  - FinMngr creates an Android Notification Channel: `due_date_reminders_channel` (Importance: `HIGH`, with vibration and sound).
  - **Strict Daily Gating (1 Notification Per Day Per Reminder)**:
    - FinMngr caches notification timestamps in `SharedPreferences` under key `last_notified_<key>` with format `yyyy-MM-dd`.
    - Guarantees each due reminder fires **strictly once per calendar day**, eliminating repetitive notification spam on app launches or auto-sync cycles.
  - Decrements the day countdown on every notification payload so the user is always informed of the exact days remaining.

---

### Insurance Financing Visual Representation
* **Business Logic**: The total annual insurance premiums across all policies are financed by the `Health And Life Insurance` goal fund.
* **Visual Representation Card (Android `AccountsFragment` & Windows `Goals & Insurance` tab)**:
  - **3-Column KPI Metric Row**:
    1. **Total Annual Premiums** (Amber/Sky): Sum of policy premiums ($\sum \text{Policy Premiums}$).
    2. **Goal Funded (Health & Life)** (Mint Green): Accumulated balance in `Health And Life Insurance` goal.
    3. **Goal Target** (Cyan/Amber): Full target capacity (e.g. `₹60,000`).
  - **Funding Percentage Badge**:
    $$\text{Funding \%} = \frac{\text{Goal Accumulated}}{\text{Total Annual Premiums}} \times 100$$
    - Styled Mint if $\ge 100\%$, or Amber if underfunded.
  - **Progress Bar**: High-contrast progress bar comparing funded balance against total annual obligations (`FluidProgressBar` on Windows).
  - **Dynamic Remaining Deficit Note**: Shows exact remaining deficit or `"Annual insurance premiums are 100% funded by your Health & Life Goal!"`.

---

### Universal Custom Calendar Dialog V2
The custom calendar dialog (`CustomCalendarDialog.java` & `dialog_custom_calendar.xml`) delivers a desktop-grade date selection experience strictly styled to FinMngr's futuristic dark aesthetic:
* **Container & Header**: Deep navy rounded card (`#131B26`, 20dp corner radius, `#223247` border) with title and close button.
* **Quick Presets**: 1-tap shortcut pills:
  - `[ Today ]`
  - `[ Yesterday ]`
  - `[ 6th (Cycle Start) ]`
  - `[ 1st of Month ]`
* **Month & Year Picker Modal (`dialog_select_month_year.xml`)**:
  - **Decade Quick-Jump**: Horizontal selector bar allowing instant navigation across decades (from 1940 to 2070).
  - **Smooth Scrollable Year Grid**: Quick-pick any individual year (`item_calendar_year.xml`).
  - **12-Month Grid**: Immediate selection of target month.
* **7-Column Day Grid**: Day cells with haptic feedback. Today's date features a subtle mint ring (`#34D399`), and selected dates are highlighted with a solid emerald green circle (`#10B981`) and bold white text.
* **MinDate & MaxDate Constraints**: Smoothly disables unavailable dates (e.g. past dates for Due Date or future dates for Last Paid Date).
* **Formatting**: Formats selected dates strictly to `dd/MM/yyyy`.

---

### Mutual Fund Transactions (`Amount` vs. `Actual Inv`) & Holdings Pipeline
* **Buy / SIP**:
  - Positive units; user enters Amount, NAV, and Units.
  - Paid amount is written to **`Actual Invested`** (Column J / 10), while **`Invested / Redeemed Amount`** (Column I / 9) is computed by sheet formula (`ROUND(Units * NAV, 2)`), cleanly capturing minor stamp-duty differences (`Cost = Actual - Amount` in Column K).
* **Redeem**:
  - Negative units; `Actual Invested` is left blank (displays `—` in Windows `Actual Inv` column when empty), while `Amount` shows the redeemed proceeds (`-Units * NAV`).
* **Strict Field Separation (`getMutualFundTransactions`)**:
  - `androidscript.gs` returns `amount` strictly from Column I (`Invested / Redeemed Amount`) and `actualInvested` strictly from Column J (`Actual Invested`), plus `cost`.
  - Both Windows (`Main.kt`) and Android (`MutualFundTransaction`) keep `Amount` = Column I and `Actual Inv` = Column J (`—` if zero/blank) without conflating the two.
* **Holdings Aggregation & NAV Resolution (`processMutualFunds` & `applyXlookupFormula`)**:
  - `applyXlookupFormula()` maps `All Nav` case-insensitively and preserves existing `Scheme Id` (Col B) and `Current NAV` (Col N) if a scheme is missing from `All Nav`.
  - `doesHoldingMatchMfTx_()` normalizes numeric/string `Scheme Code`s, refuses cross-scheme matches when both sides have distinct non-empty codes, and falls back to `Scheme Name` only when a code is missing, while separating holdings by `Category`, `Sub-category`, `Savings Type`, and `Platform`.
  - `processMutualFunds()` locates the `Processed` header (`Col Q / 17`) dynamically (never overwriting `Sync ID` in Col S), guards against floating-point dust (`holdingsToUpdate > 0.0001`), and preserves Row 2 `=MAP(...)` formulas even when Row 2 holdings are fully redeemed.
* **Direct Add & Delete MF Transactions with Automatic Holding Reversal (`deleteMutualFundTransaction`)**:
  - Each holding card (Android) / toolbar (Windows) supports adding transactions pre-filled and locked to that fund's scheme & `Savings Type`, with folio autocomplete filtered to that scheme.
  - Both Android (`ViewMfTransactionsBottomSheet` → `🗑️ Delete`) and Windows (`Main.createMfTransactionsPanel` → `Delete Selected`) support deleting any Mutual Fund transaction with local optimistic reversal until Sync:
    - Cancels queued local-only adds directly if unsynced (`stageDeleteMfTransaction`).
    - On Sync, server-side `deleteMutualFundTransaction` locates the row idempotently by `Sync ID` (with scheme/date/folio/units fallback for legacy rows), reverses processed Buy (`units`, `investedValue`, `avgBuyingNav` subtraction or holding exhaustion) and processed Redeem (unit/cost restoration or holding recreation if exhausted) deltas in `Mutual Investment Holdings`, skips holdings changes if `Processed != "Done"`, preserves Row 2 `=MAP(...)` formulas via `deleteMfTransactionRowPreservingMap_()`, and recalculates Goals.

---

### Sheet Row 2 `=MAP(...)` Formula Co-existence
Several live sheets use Row 2 `=MAP(...)` array formulas that fail with `#REF!` if any data cell (or Row 2 itself) in a formula column is written via API. Both `androidscript.gs` writes and deletions explicitly skip formula columns:
* **`Mutual Fund Transactions`**: Targeted writes touch only input columns (`B:H`, `J`, `L:N`, `R:T`) and `deleteMfTransactionRowPreservingMap_()` preserves Row 2 formulas when deleting Row 2, leaving **A (`Scheme Name`)**, **I (`Invested / Redeemed Amount`)**, **K (`Cost`)**, **O (`P&L`)**, and **P (`Days Invested`)** untouched; `Processed` is written strictly to **Q (`17`)**.
* **`Mutual Investment Holdings`**: `writeMfHoldingValueColumns_()` writes only **B (`Scheme Code`)**, **D:F (`Category`, `Sub-category`, `Savings Type`)**, and **H:K (`Source`, `Units`, `Avg Buying Nav`, `Invested Value`)**, leaving **A (`Scheme Name`)**, **C (`Scheme Id`)**, **G (`Savings Catgory`)**, and **L:Q (`NAV` through `After tax Return Approx`)** `=MAP(...)` formulas untouched. When all holdings are exhausted, Row 2 is cleared selectively without deleting its formulas.
* **`Transactions`**: `addTransaction` and `editTransaction` never overwrite formula columns **C (`Debit`)**, **D (`NET`)**, or **J (`Category`)**.
* **`Goals` & `LIC AND TATA AIA`**: `updateGoal` skips **D (`Achived Till Date`)**; `addPolicy`/`updatePolicy` preserve **G (`Installment Remains`)** and **I (`Category`)** formulas.
* **`Goals` Column Aliasing (`updateGoalsOccurredTillDate`)**: Resolves shorthand/misspelled `Contribution JSON` keys (`"catgory"`, `"category"`, `"savings category"` → `Savings Catgory`; `"savings type"`, `"type"` → `Savings Type`; with fallback from `"catgory"` to `Savings Type` when a value like `"Emergency Mutual Fund"` resides in Col F).

---

### Overview & Financial KPI Calculations
* **Net Worth Formula**:
  $$\text{Net Worth} = \sum \text{Bank Balances} + \sum \text{Mutual Fund Current Values} - \sum \text{Loan Outstanding}$$
* **Interest Accrued Rule**:
  Accrued interest aggregates bank account interest (`Category == "Interest"` and `Type == "Bank"`). It **strictly excludes** loan interest.
* **Balanced 2x2 Grid**: Overview cards are arranged in an unscrollable 2x2 grid:
  1. Net Worth (Total Valuation, 1D Gain, ROI)
  2. Bank Balances (Liquid funds across Slice, SBI, PNB, HDFC)
  3. Total Assets (Mutual funds, gold, equity)
  4. Loan Debt (Total liabilities)

---

### Interactive Cycle Analytics Charts
The Cycles screen features an interactive multi-series comparison chart (`CycleChartView`) comparing historical and active cycle metrics:
* **Metric Series**:
  - **Budget** (Sky Blue `#38BDF8`)
  - **Total Expense** (Rose Red `#F43F5E`)
  - **Total Investment** (Amber Gold `#F59E0B`)
* **Interactive Touch Scrubbing & Inspector**:
  - Users can tap or drag across cycles with immediate haptic feedback (`HapticFeedbackConstants.CLOCK_TICK`).
  - Active cycle indicator dot (Emerald `#10B981`) flags current billing cycle.
  - Interactive Selected Cycle Detail Card updates in real time with Budget, Actual Spend, % Utilized, Total Invested, and Net Surplus/Deficit.
* **Range & Series Filters**:
  - Filter by **6M** (Last 6 cycles), **1Y** (Last 12 cycles), or **All** historical cycles.
  - Interactive chip toggles allow isolating or hiding individual metric bars (Budget, Expense, Investment).
* **Live Sync**: Active cycle's expense and budget values dynamically reflect live transaction additions from `activeCycle.totalSpend` and `activeCycle.budget`.

---

### Cycle Expense Tracker (Past vs Current Cycle Comparison)
The **Expense Tracker** compares itemized spending and investments between the **past cycle** and **current active cycle**:
* **Savings vs. Expenses Business Rules**:
  - **Category of Saving** (e.g., Mutual Fund, Emergency Fund, US Stocks, NPS, PPF, LIC, Family Savings):
    $$\text{Current Cycle} \ge \text{Past Cycle} \implies \mathbf{Good\ /\ Better} \quad (\text{Emerald Badge: } \text{▲ Saved More})$$
    $$\text{Current Cycle} < \text{Past Cycle} \implies \mathbf{Alert} \quad (\text{Amber Badge: } \text{▼ Less Saved})$$
  - **Other Categories / Expenses** (e.g., Electricity, Food, Transit, House Rent, Mobile Bill, Family Expenses):
    $$\text{Current Cycle} \le \text{Past Cycle} \implies \mathbf{Good\ /\ Better} \quad (\text{Emerald Badge: } \text{▼ Reduced Expense})$$
    $$\text{Current Cycle} > \text{Past Cycle} \implies \mathbf{Alert} \quad (\text{Rose Red Badge: } \text{▲ Higher Expense})$$
* **Interactive Filtering & Summary**:
  - **Filter Tabs**: Toggle between **All Items**, **Savings**, and **Expenses**.
  - **Summary Counters**: Header displays live count of **On-Track/Good** vs. **Alert** items.
  - **Three-Column Metrics**: Each card presents **Current Cycle Cost**, **Past Cycle Cost**, and **Target / Budget** amount.
* **Backend Sync**:
  - Fetched from the `Expense Tracker` sheet in Google Sheets via `androidscript.gs` (`action=all`).
  - Automatically reconciled with active billing cycle transactions by `CalculationEngine`.

---

### App Branding & UX Modernization
* **Visual Identity**:
  - **Modern Punch-Color App Icon**: Electric violet → cyan → emerald-mint upward growth ribbon & arrow with a warm amber-gold orb on a deep midnight-obsidian canvas (`#090E24`). Exported across all Android mipmaps (`mdpi`–`xxxhdpi`), adaptive foreground/background (`@color/ic_launcher_background`), header logo pill (`ic_finmngr_piggy.png`), and multi-resolution Windows `finmngr.ico` (`16`–`256` px) + `logo_finmngr.png` (`256×256` square squircle) + multi-size `Taskbar`/`JFrame` `iconImages`.
  - **Logo Wordmark**: `FinMngr` typography with custom color split (**F** in `#FFFFFF`, **in** in `#1BB5A6`, **Mngr** in `#F59E0B`) + dynamic app version in the header (`v7.12` on both platforms).
* **Contextual Action Buttons (FAB Removal)**:
  - The floating action button (FAB) has been removed to maximize viewable screen space and avoid covering cards.
  - Contextual buttons are embedded cleanly in their respective screens:
    - **Ledger Screen**: Embedded `+ Record Transaction` button in toolbar/header.
    - **Holdings Screen**: Embedded `+ Add Investment` button.
    - **Accounts Screen**: Embedded `+ Add Policy` button.
* **Soft Keyboard Auto-Dismissal (`KeyboardHelper`)**:
  - Tapping the keyboard tick / Done action (`IME_ACTION_DONE`) immediately dismisses the keyboard and clears field focus.
  - Tapping anywhere outside input fields (card backgrounds, labels, containers, or scrolling) immediately hides the keyboard.
* **Modal Dialogs over Dropdowns**: Centered modal dialogs (`AlertDialog.Builder`) are used for picking months, platforms, and bank accounts, preventing layout jumping or keyboard overlap.

---

### Pastel Color Design System & Aurora Theme
FinMngr v3.5 upgrades the UI to a low-glare **Aurora Fintech** design system with soft-contrast Light & Dark palettes across both Android and Windows:

#### Dual Low-Glare Aurora Palettes
1. **Dark Aurora Palette (`values-night/colors.xml` / `ThemeColors.applyTheme(true)`):**
   - **Canvas & Cards:** Deep slate indigo canvas (`#111625`), elevated card surfaces (`#1A2236`), soft `1dp` category borders (`card_violet_border`, `card_emerald_border`, `card_sky_border`, `card_rose_border`, `card_amber_border`), and low-glare primary text (`#E5EAF3`).
   - **Gradient Card Drawables (`finance-android`):** [`bg_header_aurora.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_header_aurora.xml), [`bg_card_violet.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card_violet.xml), [`bg_card_emerald.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card_emerald.xml), [`bg_card_sky.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card_sky.xml), [`bg_card_rose.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card_rose.xml), and [`bg_card_amber.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card_amber.xml).
   - **Windows Vector Icons & UI Polish ([`VectorIcons.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/VectorIcons.kt), [`FluidComponents.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/FluidComponents.kt), [`DesktopUiHelpers.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/DesktopUiHelpers.kt)):** Procedural `Graphics2D` icons replace emoji glyphs (`⚡`/`✓` tofu-free); `FluidProgressBar` adds luminance-aware label contrast and `Mint`/`Amber`/`Rose` budget status coloring; `styledTable()` right-aligns numeric/currency columns and center-aligns text/date/status columns across every table.

2. **Light Aurora Palette (`values/colors.xml` / `ThemeColors.applyTheme(false)`):**
   - **Canvas & Cards:** Cool mist canvas (`#F2F4F8`), soft porcelain surfaces (`#FAFBFD`), muted pastel gradient stops, charcoal text (`#1E293B`), and soft pastel borders.

#### Windows Desktop Keyboard Shortcuts
| Shortcut | Action |
|---|---|
| **`Ctrl + N`** | Open Add Transaction dialog |
| **`Ctrl + F`** | Switch to Ledger tab & focus search box |
| **`Ctrl + E`** | Export filtered Ledger to CSV |
| **`Ctrl + T`** | Toggle Light / Dark Aurora theme |
| **`F5`** / **`Ctrl + R`** | Force full resync with Google Sheets (bypass cache) |

#### 1-Tap Header Theme Switcher & Seamless Instant Reflection
* **Instant In-Place Reflection**: Tapping `btnThemeToggle` immediately re-renders every pixel on the active screen without requiring the user to navigate or switch tabs. The Activity state is preserved via `saved_tab_id` and restored via `selectTabById()`.
* **One-Tap Header Action**: A dedicated theme switcher button (`btnThemeToggle`) with a half-filled contrast vector glyph (`ic_theme_toggle.xml`) sits directly in the top app bar beside the sync button.
* **Haptic & Visual Feedback**: Tapping the button animates a 360° rotation and displays a queued floating toast HUD upon recreation (*"☀️ Switched to Pastel Light Theme"* / *"🌙 Switched to Pastel Dark Theme"*).
* **Persistent Preference**: Managed by `ThemeManager.java`, which synchronously commits choices in `SharedPreferences` (`finmngr_theme_prefs`) and dispatches `AppCompatDelegate.setDefaultNightMode()`. Native Activity recreation is enabled by removing `uiMode` from `android:configChanges` in `AndroidManifest.xml`.
* **Canvas & Custom View Adaptability**: Custom components like `CycleChartView` dynamically query `ContextCompat.getColor()` for all canvas paints (budget, expense, investment, axis, and highlight cursors), ensuring flawless rendering across both themes without restarts.

---

### Instant Optimistic Updates & Global Visual Sync Feedback Engine
FinMngr masks the 8–15 second network latency of Google Apps Script server executions through instantaneous optimistic cache mutations coupled with real-time global background sync indicators:

1. **Instant Zero-Latency In-Memory Mutations ($0\text{ ms}$ Perception)**:
   - When a user performs state mutations—such as **Mark as Paid**, **Bill Generated**, adding or deleting transactions—the in-memory database in `FinanceRepository` updates immediately.
   - Balances, cycle totals, and credit card figures are recalculated instantaneously via `CalculationEngine.recalculate()`, persisted to local cache, and emitted via `notifySyncListeners()`. The UI reflects changes instantly with zero screen freezing or hesitation.

2. **Global Visual Updating Indicators**:
   - **Top Indeterminate Progress Bar (`progressBarGlobalSync`)**: A 3dp horizontal accent bar anchored at the very top of `activity_main.xml` animates smoothly while any network mutation or full sync is active.
   - **Continuous Rotational Sync Button (`btnRefresh`)**: The header refresh button spins continuously in a smooth 360° loop from the exact moment an action is triggered until the Google Apps Script endpoint returns confirmation.
   - **`SyncStatusListener` Interface**: Decoupled listener registry notifying all application components when background sync begins and ends (`onSyncStarted` / `onSyncFinished`).

---

### Unified Modal & Dialog Design Language
To maintain a strict, cohesive pastel aesthetic, all bottom sheets, dialogs, and alerts adhere to a standardized visual specification:

* **Pill Buttons Everywhere**:
  - All `<Button>` elements throughout the app have been upgraded to `<com.google.android.material.button.MaterialButton>` with corner radii of `21dp` to `25dp` (`bg_pill_primary`, `bg_pill_dark`), `textAllCaps="false"`, and proper pastel background tints (`@color/colorPrimary` / `@color/bg_card`).
  - No legacy flat, sharp-cornered unstyled text buttons exist anywhere in the application.
* **Smooth 24dp Rounded Bottom Sheets (`bg_bottom_sheet`)**:
  - All bottom sheets utilize `@drawable/bg_bottom_sheet` featuring 24dp rounded top corners, `@color/bg_card` fill, and a subtle `@color/border_dark` border.
  - Paired with `FinMngrBottomSheetDialogTheme` (`android:background="@android:color/transparent"`), eliminating dark square container clipping.
* **Standardized Clean Typography**:
  - Modal headers feature clean bold typography and explanatory subtitle text without visual emoji clutter.
  - Date inputs feature calendar vector indicators (`@drawable/ic_calendar` tinted with `@color/colorPrimary`).
* **Universal Confirmation, Contextual Balances & Searchable Selectors (`FinMngrDialog`, `SearchablePickerHelper`, `DesktopUiHelpers`)**:
  - Replaces raw Android OS `AlertDialog` instances with `FinMngrDialog.java` (`dialog_finmngr_modal.xml`, `dialog_finmngr_single_choice.xml`).
  - Supports standard confirmations (`showConfirmation`), destructive actions (`showDestructiveConfirmation` with coral rose styling), account management (`showAccountDialog`), live substring type-to-search across all Android Spinners/pickers (`SearchablePickerHelper.attachSpinner`, `KeyboardHelper.createSubstringAdapter`) and all Windows `JComboBox` dropdowns (`DesktopUiHelpers.makeSearchable` + `SelectOption`), and inline contextual balance labels beside Bank Accounts, Loan Accounts, Credit Cards (`Billed` + `Unbilled`), and Mutual Fund Holdings (`Units` + `Current Value` / `NAV`).

---

### Universal In-App Floating Toaster HUD
FinMngr replaces native unstyled OS-level toasts with a centralized floating HUD (`FinMngrToast.java`):

* **Floating Pill Layout (`layoutInAppToast`)**: Anchored gracefully above the bottom navigation bar with a subtle blur effect and drop shadow.
* **Semantic Pastel Tints**:
  - **Success / Info**: Sage Mint (`@color/colorPrimary`).
  - **Warning**: Honey Amber (`@color/colorWarning`).
  - **Destructive / Error**: Rose Coral (`@color/colorExpense`).
* **Smooth Spring Motion**: Animates into view with smooth slide-up and fade transitions, auto-dismissing after 2.8 seconds or immediately upon consecutive updates.

---

## 2. System Architecture & Data Flow

### High-Level Architecture

```mermaid
flowchart TD
    Core["finance-core (Pure-JVM Kotlin)
FinanceCoreMath + SyncProtocol (UUID Sync IDs, Tombstones, batchPushAndPull)"]

    subgraph AndroidApp["Android Client (finance-android v7.12)"]
        Auth["GoogleAuthManager + BiometricLockHelper"]
        UI_A["UI Layer (MainActivity, Fragments, BottomSheets, Widget)"]
        Repo_A["FinanceRepository + OfflineSyncBridge + OkHttpGasClient"]
        Room["Room DB (Transactions + PendingMutationEntity) + WorkManager"]
        Enc_A[("AES-256-GCM EncryptedCacheHelper + pending_sync")]
        UI_A --> Repo_A
        Repo_A --> Enc_A
        Repo_A --> Room
        Auth --> UI_A
    end

    subgraph WindowsApp["Windows Desktop Client (finance-windows v7.12)"]
        UI_W["MainKt + DesktopForms + DesktopCharts + FluidComponents + VectorIcons"]
        Repo_W["DesktopRepository (Local-First Batch Sync + Offline Queue)"]
        Enc_W[("AES-256-GCM cache.enc + pending_mutations.enc")]
        UI_W --> Repo_W
        Repo_W --> Enc_W
    end

    subgraph Backend["Google Cloud Backend"]
        GAS["Google Apps Script (androidscript.gs / Combined.gs)
LockService | CacheService | ensureSheetSyncIds | DB_REVISION | API_SECRET"]
        Sheet[("Google Sheets Database (Finance Report)")]
        GAS <-->|"SpreadsheetApp API + Flush"| Sheet
    end

    Core --> AndroidApp
    Core --> WindowsApp
    Repo_A <-->|"HTTPS JSON (302 Redirect, batchPushAndPull, ifRevision)"| GAS
    Repo_W <-->|"HTTPS JSON (302 Redirect, batchPushAndPull, ifRevision)"| GAS
```

---

### End-to-End Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant Client as Android / Windows Client
    participant Queue as Local Cache & Pending Sync State
    participant GAS as Apps Script (androidscript.gs)
    participant Cache as ScriptCache & Properties
    participant GSheet as Google Sheets

    User->>Client: Adds / Edits / Deletes Transaction
    Client->>Queue: Apply optimistic DB + stage dirtyTx/tombstone/rawAction (<10ms)
    Client-->>User: Immediate UI update + "queued" badge

    User->>Client: App Launch / Manual Sync (F5)
    alt Pending Local Changes Exist
        Client->>GAS: POST { action: "batchPushAndPull", dirtyTransactions, tombstones, rawActions, ifRevision }
        GAS->>GAS: LockService.getScriptLock().tryLock(30000)
        GAS->>GSheet: Apply tombstones bottom-up -> upserts by syncId -> rawActions -> ensureSheetSyncIds()
        GAS->>GSheet: runCalculationScriptsAndFlush() -> bump DB_REVISION
        GAS-->>Client: 200 OK { status: "success", revision, pushStats, data }
        Client->>Queue: Clear pending queue, save encrypted cache & revision
    else Queue Empty
        Client->>GAS: GET ?action=all&ifRevision=rev&_t=...&_nonce=...
        GAS->>Cache: Check DB_REVISION == ifRevision (unless force=1 / needsMfActualRefresh)
        alt Unchanged Revision
            Cache-->>GAS: Match
            GAS-->>Client: 200 OK { status: "not_modified", revision }
        else Changed or Forced
            GAS->>Cache: Try chunked ScriptCache
            opt Cache Miss
                GAS->>GSheet: ensureSheetSyncIds() + Read sheets
                GSheet-->>GAS: Normalized JSON DTOs
                GAS->>Cache: Write 85KB JSON chunks (300s TTL)
            end
            GAS-->>Client: 200 OK { status: "success", revision, data }
            Client->>Queue: Save AES-256-GCM encrypted cache + revision
        end
    end
```

---

### Multi-Tier Authorization Flow

```mermaid
flowchart TD
    Start["User Interaction"] --> AuthCheck{"Google Account == samiyasti@gmail.com?"}
    
    AuthCheck -- NO --> Block["BLOCK ACCESS"]
    Block --> ShowOverlay["Display 'You are not authorized'"]
    Block --> MaskNetWorth["Mask Header Net Worth to 'Protected'"]
    Block --> HideFragments["Hide Fragment Container & Action Buttons"]
    Block --> DisableNav["Disable Bottom Navigation Tabs"]
    Block --> RepoNull["FinanceRepository.getDatabase() returns null"]
    Block --> AbortMutations["Reject sync, add, edit & delete requests"]

    AuthCheck -- YES --> Allow["GRANT FULL ACCESS"]
    Allow --> HideOverlay["Hide Unauthorized Overlay"]
    Allow --> ShowFragments["Display Fragments & Enable Nav"]
    Allow --> DisplayMetrics["Render Live Net Worth & Cycle Metrics"]
    Allow --> EnableSync["Enable Live Google Sheet Syncing & Mutations"]
```

---

### Handling Google Apps Script HTTP 302 Redirects
When calling Google Apps Script Web Apps with a `POST` method:
1. Google Apps Script responds with `HTTP 302 Found` (or `303 See Other`) pointing to `https://script.googleusercontent.com/macros/echo?...`.
2. Standard Android `HttpURLConnection` does not automatically follow redirects across HTTP/HTTPS protocol transitions or POST-to-GET redirects.
3. `FinanceRepository.executeHttpPost()` explicitly captures `302/303` response codes, extracts the target URL from the `Location` header, establishes a new connection, and consumes the final response stream seamlessly.

---

## 3. Google Sheets Database Schema

The Google Spreadsheet acts as the relational database across 12 specialized sheets:

| Sheet Name | Key Columns | Purpose |
|---|---|---|
| **Transactions** | Date, Credit, Debit (`=MAP`), NET (`=MAP`), Remainder, Sub Category, Type, Loans, Account, Category (`=MAP`), Year, Month, Debit with out Sign, Tagged Credit Card, Is Effecting Unbilled Amount, Scanned For Budget Analisys, **Sync ID**, **Sync Updated At** | General ledger (`A:R`, 18 columns; dynamically resolved via `findTransactionsColumnIndices`) |
| **Account Opening Balance** | Account Name, Opening Balance | Initial liquid account baseline for running balance calculations |
| **Loans Opening Balance** | Loan Name, Opening Balance | Initial liability baseline for running balance calculations |
| **Mutual Investment Holdings** | Scheme Name (`=MAP`), Scheme Code, Scheme Id (`=MAP`), Category, Sub-category, Savings Type, Savings Catgory (`=MAP`), Source, Units, Avg Buying Nav, Invested Value, NAV..AfterTax (`L:Q =MAP`), Previous Value (`R`) | Current portfolio valuation & live AMFI NAV tracking (`A:R`, 18 columns; Row 2 `=MAP` preserved by `writeMfHoldingValueColumns_`) |
| **Mutual Fund Transactions** | Scheme Name (`=MAP`), Scheme Id, Date, Fund Category, Fund Sub Category, Platform, Sub Category, Folio Number, Invested / Redeemed Amount (`=MAP`), Actual Invested, Cost (`=MAP`), Units, Buy NAV/Reedem NAV, Current NAV, P&L (`=MAP`), Days Invested (`=MAP`), Processed, Scheme Code, **Sync ID**, **Sync Updated At** | Detailed Buy/Redeem ledger (`A:T`, 20 columns; returns both `amount` and `actualInvested`) |
| **SIP Tracer** | Fund Name, Role in Architecture, This Month's SIP, This Month, Payment Status, Next SIP (Final), Next Month, Next Month's Payment Status, Linked Bank Account, Platform, **Sync ID**, **Sync Updated At** | Monthly SIP deployment roadmap (`A:L`, 12 columns; full CRUD) |
| **Current Account Balance** | Accounts, Current Balance | Liquid bank account balances |
| **Current Loan OutStanding** | Loans, Current OutStanding, Interest Rate, IsDebt | Liabilities and debt tracking |
| **Budget** | Year, Month, Month Number, BUDGET, Spend, Remainder, Can Spend Per Day, Investment | Budget limits and daily spending allowances |
| **Category Tables** | Category Name, SubCategory | Category hierarchy definitions |
| **Goals** | Goals Name, Goal Amount, Occured Till Date, Achived Till Date (`=MAP`), Contribution JSON, **Sync ID**, **Sync Updated At** | Dynamic multi-asset goals (`A:G`, 7 columns; full CRUD + `Contribution JSON` alias support) |
| **LIC AND TATA AIA** | Policy Number, Birth Date, Amount, Last Paid, Due Date, Last Date (Maturity), Installment Remains (`=MAP`), Sub Category, Category (`=MAP`), Id, Password, Sum Assured, Status / Notes, **Sync ID**, **Sync Updated At** | Insurance policy master ledger (`A:O`, 15 columns) |
| **Credit Cards** | Card Name, Due Date, Unbilled Amount, Billed Amount, Last Paid, Paid Status, **Sync ID**, **Sync Updated At** | Credit card statement bills, unbilled spends, and due tracking (`A:H`, 8 columns; dynamically resolved via `findCreditCardColumnIndices`) |

---

## 4. Project File Structure

```text
Finance-Manager/
├── .github/workflows/ci.yml              # GitHub Actions CI (Android unit+lint, Windows + finance-core check)
├── CHANGELOG.md                          # Version-by-version release history (up to v7.12)
├── FinanceManager-Windows.bat            # Windows desktop quick launcher (dist binary or Gradle run)
├── FinanceManager.apk                    # Ready-to-install Android debug APK (v7.12; size listed above)
├── README.md                             # System design, working methodology, build, run & debug guide
├── google-apps-script/
│   └── androidscript.gs                  # Google Apps Script REST gateway (batchPushAndPull, CacheService, LockService)
├── finance-core/                         # Shared pure-JVM Kotlin domain module
│   ├── build.gradle.kts
│   └── src/
│       ├── main/kotlin/com/samiy/financemanager/core/
│       │   ├── FinanceCoreMath.kt
│       │   └── SyncProtocol.kt           # Shared UUID Sync ID, Tombstone & batchPushAndPull payload builder
│       └── test/kotlin/com/samiy/financemanager/core/FinanceCoreMathTest.kt
├── finance-windows/                      # Native Windows Desktop App (FlatLaf + Coroutines + jpackage)
│   ├── build.gradle.kts                  # Depends on :finance-core, OkHttp, Gson, FlatLaf, Coroutines
│   ├── settings.gradle.kts
│   ├── package-windows.ps1               # Automated test, installDist, jpackage EXE build & icon cache refresh
│   └── src/
│       ├── main/kotlin/com/samiy/financemanager/desktop/
│       │   ├── Main.kt                   # Main desktop window, Goal Financing, Insurance Mark Paid, shortcuts
│       │   ├── DesktopUiHelpers.kt       # ThemeColors, right/center table alignment, KPI/table builders
│       │   ├── DesktopForms.kt           # Dynamic Debit/Credit, Mark Policy Paid, Edit/Add forms
│       │   ├── DesktopCharts.kt          # Graphics2D Cycle Bar, Trajectory & Holdings Growth charts
│       │   ├── DesktopModels.kt          # Desktop DTOs (Sync IDs, matured policy check, FinanceCoreMath)
│       │   ├── DesktopRepository.kt      # Local-first batchPushAndPull, ifRevision, schema auto-refresh
│       │   ├── DesktopSecurity.kt        # AES-256-GCM encryption (~/.financemanager/*.enc) & prefs
│       │   ├── FluidComponents.kt        # FluidCardPanel, FluidPillButton, FluidProgressBar
│       │   └── VectorIcons.kt            # DPI-crisp Graphics2D vector icons
│       ├── main/resources/               # Punch-color app icon (finmngr.ico multi-res, logo_finmngr.png)
│       └── test/kotlin/com/samiy/financemanager/desktop/DesktopModelsTest.kt
└── finance-android/                      # Native Android App (Kotlin + Java + KSP + Hilt + Room + WorkManager)
    ├── build.gradle.kts
    ├── gradle/libs.versions.toml         # Version catalog (AGP 8.2.1, Kotlin 1.9.22, KSP, Hilt 2.51.1, Room 2.6.1)
    ├── gradle.properties                 # Sets project.buildDir=C:/build/FinanceManager
    ├── settings.gradle.kts               # Includes :app and :finance-core
    ├── gradlew / gradlew.bat
    └── app/
        ├── build.gradle.kts              # compileSdk 34, targetSdk 34, minSdk 26, versionName "3.6" (vCode 25)
        ├── src/test/java/com/samiy/financemanager/
        │   ├── CalculationEngineGoalTest.java
        │   ├── FinanceDatabaseTest.java
        │   ├── SearchablePickerHelperTest.java
        │   └── TransactionCycleTest.java
        └── src/main/
            ├── AndroidManifest.xml
            ├── java/com/samiy/financemanager/
            │   ├── FinMngrApplication.kt # Hilt @HiltAndroidApp + WorkManager scheduling
            │   ├── MainActivity.java
            │   ├── auth/                 # GoogleAuthManager, BiometricLockHelper.kt
            │   ├── data/                 # FinanceRepository, CalculationEngine, OkHttpGasClient, Room, EncryptedCacheHelper
            │   ├── di/AppModule.kt
            │   ├── ui/                   # Fragments, Adapters, Dialogs/BottomSheets, Custom Charts
            │   ├── util/                 # DateTimeHelper, KeyboardHelper, SearchablePickerHelper, BackgroundSyncWorker, ThemeManager
            │   └── widget/BudgetWidgetProvider.java
            └── res/
                ├── drawable/             # bg_card_{violet,emerald,sky,rose,amber}.xml, bg_header_aurora.xml
                ├── layout/
                └── values/ & values-night/colors.xml  # Softened Light & Dark Aurora palettes
```

---

## 5. Key Components & Responsibilities

| Component | Platform | Responsibility |
|---|---|---|
| `FinanceCoreMath` / `SyncProtocol` | Shared Core | Single source of truth for 6th–5th cycle boundaries, credit card due offsets, goal weighted asset totals, `Expense`/`Income`/`Do not Consider` validation, smart sub-category suggestion, UUID `Sync ID` generation, and `batchPushAndPull` payload construction. |
| `GoogleAuthManager` / `BiometricLockHelper` | Android | Enforces `AUTHORIZED_EMAIL` Google Sign-In + optional biometric prompt lock. |
| `FinanceRepository` / `OfflineSyncBridge` / `EncryptedCacheHelper` | Android | Stages `<10ms` local-first CRUD, merges `dirtyTransactions` & `tombstones` via `batchPushAndPull`, stores AES-256-GCM cache, mirrors to Room SQLite, auto-syncs on launch, and flushes via `WorkManager`. |
| `TransactionDetailsBottomSheet` / `AddTransactionBottomSheet` | Android | Inspects transaction rows and handles both creating and in-place editing (`newInstanceForEdit`) preserving `syncId` with smart sub-category matching. |
| `Main.kt` / `DesktopUiHelpers.kt` / `DesktopForms.kt` / `FluidComponents.kt` | Windows | FlatLaf multi-tab desktop UI with `FluidProgressBar`, right/center-aligned tables, contextual balance searchable dropdowns (`SelectOption` + `makeSearchable`), Health & Life Insurance Financing card, `Mark Paid` policy workflow, keyboard shortcuts, and `DesktopCharts`. |
| `FinMngrDialog` / `SearchablePickerHelper` / `KeyboardHelper` | Android | Unified pastel confirmation/single-choice modals with live substring search and contextual balances across Spinners, `AutoCompleteTextView`s, and bottom sheets. |
| `DesktopRepository` / `DesktopSecurity` | Windows | Encrypts `~/.financemanager/cache.enc` & `pending_mutations.enc` with AES-256-GCM; stages local-first CRUD, pushes `batchPushAndPull` with legacy fallback, and auto-refreshes schema on cache upgrade. |
| `androidscript.gs` (`Combined.gs`) | Google Apps Script | `LockService` write mutex, 85 KB chunked `ScriptCache`, `ensureSheetSyncIds()`, `findSheetRowBySyncId_` idempotent `add*` dedup, `batchPushAndPull`, `deleteMutualFundTransaction` holding reversal, `DB_REVISION`, Row 2 `=MAP` formula preservation in `processMutualFunds()` / `addMutualFundTransaction`, `actualInvested` exposure, and Goal alias mapping. |

---

## 6. Building, Packaging & Running (Android APK & Windows EXE)

Follow this guide to build, test, package, and run both the **Android APK** (`FinanceManager.apk`) and the **Windows Desktop Executable** (`Finance Manager.exe`).

---

### Quick Build Commands

#### Build Android APK + Unit Tests + Lint (Windows PowerShell):
```powershell
cd finance-android
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
if ($LASTEXITCODE -eq 0) {
    Copy-Item "C:\build\FinanceManager\app\outputs\apk\debug\app-debug.apk" -Destination "..\FinanceManager.apk" -Force
}
cd ..
```

#### Build, Package & Install Windows Native `.exe` (Windows PowerShell):
```powershell
powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1
```

#### Build a Shareable Windows Installer `.exe`:
```powershell
powershell -ExecutionPolicy Bypass -File .\finance-windows\package-windows.ps1 -PackageType exe
# Creates C:\build\FinanceManagerWindows\root\jpackage\Finance Manager-7.12.exe
```
Share that installer file; unlike the app-image launcher, it includes the full app and bundled runtime and installs them on the recipient's Windows PC.

#### Quick-Run Windows App from Source (No Packaging):
```powershell
.\FinanceManager-Windows.bat
# Or directly via Gradle:
.\finance-android\gradlew.bat -p finance-windows run --no-daemon
```

---

### Prerequisites & Toolchain Setup

1. **Java Development Kit (JDK 17)** (must include **`jpackage`** for Windows `.exe` packaging):
   - Check with: `java -version` and `jpackage --version`.
   - Both Android and Windows target Java 17 (`JavaVersion.VERSION_17`).
2. **Android SDK (API Level 34)**:
   - `compileSdk = 34`, `targetSdk = 34`, `minSdk = 26`.
   - Ensure Android SDK Platform-Tools (`adb`) and Build-Tools are installed.
3. **Optional Configuration Overrides:**
   - **Android (`finance-android/local.properties`):** Set `GAS_URL=...` and `AUTHORIZED_EMAIL=...` to override the compiled defaults in `app/build.gradle.kts` (`BuildConfig.GAS_URL`, `BuildConfig.AUTHORIZED_EMAIL`).
   - **Windows Environment Variable:** Set `$env:FINMNGR_GAS_URL = "https://script.google.com/..."` to point the desktop app to a staging/custom Apps Script URL without recompiling.

---

### Version Bumping (Before Building New Releases)

For each release, keep Android's `versionName`, Windows' package version, and the version shown in both app headers identical.
1. **Android (`finance-android/app/build.gradle.kts`):**
   ```kotlin
   defaultConfig {
       applicationId = "com.samiy.financemanager"
       minSdk = 26
       targetSdk = 34
       versionCode = 63       // Increment by 1 for each Android release
       versionName = "7.12"    // Semantic version string
   }
   ```
2. **Windows Packaging (`finance-windows/package-windows.ps1`):** Set `$Version` to the same value as Android's `versionName` (for example, `"7.12"`); update `DesktopUiMapper.APP_VERSION` to keep the Windows app header aligned.
3. **Release Documentation:** Add the new version and date to `CHANGELOG.md`; update the current version and artifact details in this README.
4. **Publish GitHub Release:** Tag and push the matching version (for example, `v7.12`) to trigger [`.github/workflows/release.yml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/.github/workflows/release.yml).

---

### Detailed Step-by-Step Android Build Workflow (Windows PowerShell)

1. **Navigate & Compile with KSP:**
   ```powershell
   cd finance-android
   .\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
   ```
   - `KSP` (`1.9.22-1.0.17`) generates Room (`2.6.1`) DAOs and Hilt (`2.51.1`) DI components without slow `kapt` Java stubs.
   - Outputs are redirected via `finance-android/gradle.properties` (`project.buildDir=C:/build/FinanceManager`) so OneDrive never thrashes or locks `.class`/`.dex` build artifacts.
2. **Verify & Mirror Output APK:**
   ```powershell
   Copy-Item "C:\build\FinanceManager\app\outputs\apk\debug\app-debug.apk" -Destination "..\FinanceManager.apk" -Force
   Get-Item "..\FinanceManager.apk" | Select-Object Name, Length, LastWriteTime
   ```
3. **Install onto Device (`adb`):**
   ```powershell
   adb install -r ..\FinanceManager.apk
   ```

---

### Building, Packaging & Running the Windows Desktop App

1. **How [`package-windows.ps1`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/package-windows.ps1) Builds & Installs `Finance Manager.exe`:**
   - Runs `.\finance-android\gradlew.bat -p finance-windows check installDist --no-daemon` (compiles `:finance-core`, compiles desktop Kotlin, runs JUnit tests, creates standalone JAR distribution in `finance-windows/build/install/FinanceManagerWindows/lib`).
   - For the default `app-image` package, checks whether `Finance Manager.exe` is open before replacing the locally installed app.
   - Runs JDK 17 `jpackage --type app-image --name "Finance Manager" --app-version "7.12" --icon finance-windows/src/main/resources/finmngr.ico ...` to generate a self-contained app image with a bundled minimal JVM runtime (no system JRE required to run!).
   - Copies the packaged app to `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` and refreshes Start Menu shortcut & Windows Explorer icon cache (`ie4uinit.exe`).
   - To create a single-file installer for sharing, run `.\finance-windows\package-windows.ps1 -PackageType exe`; it creates `C:\build\FinanceManagerWindows\root\jpackage\Finance Manager-7.12.exe`.
2. **Launching the Installed Desktop App:**
   - Double-click **`%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe`** (or run `& "$env:LOCALAPPDATA\Programs\FinanceManagerApp\Finance Manager.exe"`).
   - Data and AES-256-GCM encryption keys live outside the install folder under `%USERPROFILE%\.financemanager\`, so reinstalling or upgrading preserves your cache, offline queue, and Light/Dark theme preference.

---

### Running Tests & CI/CD Workflows

The repository includes [`.github/workflows/ci.yml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/.github/workflows/ci.yml) which runs automatically on `push` / `pull_request` to `master` / `main`:
- **Android CI (`ubuntu-latest`, JDK 17):** `./gradlew testDebugUnitTest lintDebug --no-daemon` (covers `:finance-core:test`, Android unit tests `CalculationEngineGoalTest`, `FinanceDatabaseTest`, `TransactionCycleTest`, and zero-error Android Lint).
- **Windows CI (`windows-latest`, JDK 17):** `.\finance-android\gradlew.bat -p finance-windows check --no-daemon` (covers `:finance-core:test`, `FinanceCoreMathTest`, and `DesktopModelsTest`).

---

## 7. Debugging & Troubleshooting Guide (Android, Windows & Apps Script)

### Testing Google Apps Script Endpoints
Verify the live Web App directly from PowerShell or Node.js without opening either UI:

1. **Test GET (Full DB + Conditional `ifRevision`):**
   ```powershell
   node -e "fetch('YOUR_GAS_URL?action=all&_t=' + Date.now(), {redirect: 'follow'}).then(r => r.json()).then(d => console.log('Status:', d.status, 'Revision:', d.revision, 'Tx:', d.data?.transactions?.length))"
   # Conditional check expecting { status: 'not_modified', revision }:
   node -e "fetch('YOUR_GAS_URL?action=all&ifRevision=LAST_REV&_t=' + Date.now(), {redirect: 'follow'}).then(r => r.json()).then(console.log)"
   ```
2. **Test POST (`Do not Consider` with both Debit & Credit):**
   ```javascript
   fetch('YOUR_GAS_URL', {
     method: 'POST',
     headers: { 'Content-Type': 'application/json' },
     body: JSON.stringify({
       action: 'addTransaction',
       transaction: { date: '30/11/2026', type: 'Do not Consider', subCategory: 'Transfer', account: 'HDFC SAVINGS', debitWithoutSign: 1000, credit: 1000 }
     }),
     redirect: 'follow'
   }).then(r => r.json()).then(console.log);
   ```
3. **Test POST (`editTransaction`):**
   ```javascript
   fetch('YOUR_GAS_URL', {
     method: 'POST',
     headers: { 'Content-Type': 'application/json' },
     body: JSON.stringify({
       action: 'editTransaction',
       id: 42,
       transaction: { id: 42, date: '30/11/2026', type: 'Expense', subCategory: 'Food', account: 'HDFC SAVINGS', debitWithoutSign: 350, credit: 0 }
     }),
     redirect: 'follow'
   }).then(r => r.json()).then(console.log);
   ```
4. **Google Apps Script Execution Logs:** In your Google Sheet → **Extensions → Apps Script → Executions**, inspect server execution duration, lock contention, and `console.warn` stacktraces in real time.

### Inspecting Logcat Logs
Connect your Android phone/emulator over ADB and filter by app tags:
```bash
adb logcat -s FinanceRepository OfflineSyncBridge EncryptedCacheHelper GoogleAuthManager CalculationEngine MainActivity
```
* **Inspect Lint Reports:** Open `C:\build\FinanceManager\app\reports\lint-results-debug.html` (or `.txt`) after running `lintDebug`.
* **Stale Gradle / KSP Cache Fix:**
  ```powershell
  .\gradlew.bat --stop
  Remove-Item "C:\build\FinanceManager" -Recurse -Force -ErrorAction SilentlyContinue
  .\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
  ```

### Debugging Windows Desktop (`finance-windows`)
1. **Live Stacktraces & Console Logs:** Double-clicking `Finance Manager.exe` suppresses terminal stdout. To inspect live JVM exceptions, launch via console:
   ```powershell
   .\finance-android\gradlew.bat -p finance-windows run --no-daemon
   ```
2. **Inspect / Reset Encrypted Local Cache or Offline Queue:**
   - Stored under `%USERPROFILE%\.financemanager\`:
     - `.key` (AES-256 key)
     - `cache.enc` (encrypted synced database)
     - `pending_mutations.enc` (encrypted offline write queue)
     - `pin.enc` (encrypted shared app PIN credential)
     - `peer_keys.enc` (encrypted paired LAN peer AES-256 keys)
     - `google_auth.enc` (encrypted Windows Google OAuth access/refresh tokens & signed-in email)
     - `config.properties` (`googleClientId`, `googleClientSecret`, optional `gasUrl` / `apiSecret`)
     - `prefs.properties` (`darkTheme`, `dbRevision`, `peerDeviceId`, `lastSheetSyncAtMs`, `flushedSyncIds`, `lastAuthEmail`)
   - To force a clean cache rebuild, close the app and delete `cache.enc` / `prefs.properties` (keep `pending_mutations.enc` if you have unsynced offline edits!).
3. **`Copy-Item` / `jpackage` File Lock Error (`awt.dll` or `Finance Manager.exe` in use):**
   - Always run `.\finance-windows\package-windows.ps1` (it stops any open `Finance Manager` process automatically before copying the new build) or close `Finance Manager.exe` manually first.

### Common Pitfalls & Fixes

1. **"You are not authorized" on Android:** Sign in with `AUTHORIZED_EMAIL` (`samiyasti@gmail.com`) and verify the debug SHA-1 fingerprint matches your Google Cloud OAuth Client ID.
2. **Changes in `androidscript.gs` not reflecting in live apps:** Updating the local file does not deploy it automatically—you must paste it into **Extensions → Apps Script** and create a **New version** under **Deploy → Manage deployments**.
3. **Transactions on Date 1–5 Appearing in Wrong Cycle:** Ensure code calls `FinanceCoreMath.isTransactionInCycle(...)` / `Transaction.isInCycle(...)` (`day < 6 ? month - 1 : month`), never date-string substring checks.

---

## 8. Google Apps Script Deployment Guide

Whenever modifying `androidscript.gs`:
1. Open the [Finance Report Google Sheet](https://docs.google.com/spreadsheets/d/1IUekkxG3Au1ZBO5wOkk8Tit6ZZAuLhjiJjlKpTaUg_A/edit).
2. Click **Extensions** > **Apps Script**.
3. Replace the entire code with the contents of `google-apps-script/androidscript.gs`.
4. Click **Deploy** > **Manage deployments** (or **New deployment**).
5. Configuration:
   - **Type**: Web app
   - **Execute as**: `Me` (your Google account)
   - **Who has access**: `Anyone`
6. Click **Deploy**.
7. If the deployment URL changes, update `GAS_URL` in `FinanceRepository.java` and recompile.

> [!NOTE]
> **100% Dynamic Column Order Resilience (`Transactions` & `Credit Cards`)**:
> `androidscript.gs` incorporates comprehensive dynamic column finders (`findTransactionsColumnIndices` and `findCreditCardColumnIndices`). In both `Transactions` and `Credit Cards` sheets, every column (Date, Credit, Debit, Net, Remainder, Sub Category, Type, Loans, Account, Category, Year, Month, Debit Without Sign, Status/Scanned, Tagged Credit Card) is resolved dynamically by matching header names rather than static column numbers. Users can freely rearrange, reorder, or reposition columns in Google Sheets without breaking `getTransactions`, `addTransaction`, `deleteTransaction`, or `calculateRemainders`.

---

## 9. Project Changelog

A comprehensive, historical version-by-version log of all architectural improvements, features, UI refinements, and fixes is maintained in:
👉 [**`CHANGELOG.md`**](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/CHANGELOG.md)
