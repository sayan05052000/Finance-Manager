# Finance Manager (FinMngr)

Finance Manager is a Kotlin multiplatform personal-finance application for Android and Windows. It combines a shared Compose UI and domain core with platform-specific storage, authentication, and synchronization adapters. Google Sheets remains the ledger backend for the configured owner account; other signed-in accounts can use local data and optional Google Drive or LAN synchronization.

**Current release:** `26.0.0` — Android `versionCode 126`

**Platforms:** Android 8.0+ (`minSdk 26`), Windows 10/11, JDK 21 LTS
**Primary modules:** `finance-core`, `finance-ui`, `finance-android`, `finance-windows`

## Contents

- [End-user guide (installation and reset)](USER_GUIDE.md)
- [Get the app](#get-the-app)
- [User guide](#user-guide)
  - [Sign-in and account modes](#sign-in-and-account-modes)
  - [Main screens](#main-screens)
  - [Other common workflows](#other-common-workflows)
  - [Add a transaction](#add-a-transaction)
  - [How destinations are stored](#how-destinations-are-stored)
  - [Synchronization, queues, and offline work](#synchronization-queues-and-offline-work)
  - [Keyboard shortcuts](#keyboard-shortcuts)
- [System architecture](#system-architecture)
  - [Module responsibilities](#module-responsibilities)
  - [Runtime ownership and data flow](#runtime-ownership-and-data-flow)
  - [Write and sync flow](#write-and-sync-flow)
  - [Synchronization contracts](#synchronization-contracts)
  - [Finance calculation rules](#finance-calculation-rules)
  - [Google Sheets data model](#google-sheets-data-model)
    - [Apps Script HTTP API](#apps-script-http-api)
- [Authorization, privacy, and local data](#authorization-privacy-and-local-data)
- [Repository map and change guide](#repository-map-and-change-guide)
- [Developer setup](#developer-setup)
  - [Requirements](#requirements)
  - [Local configuration](#local-configuration)
  - [Run and test Android](#run-and-test-android)
  - [Run and package Windows](#run-and-package-windows)
  - [Tests and CI](#tests-and-ci)
  - [Making a feature change](#making-a-feature-change)
- [Versioning and publishing](#versioning-and-publishing)
- [Troubleshooting](#troubleshooting)
- [Deploying Apps Script changes](#deploying-apps-script-changes)
- [Changelog](#changelog)

## Get the app

For step-by-step installation and workspace reset instructions, see the [End-User Guide](USER_GUIDE.md).

- **Android APK:** [Download FinanceManager.apk](https://drive.usercontent.google.com/download?id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ&export=download&confirm=t) — version `25.0.0`, version code `125`, R8-minified release with app-specific Baseline Profile (debug-signed fallback for seamless in-place upgrades). Android may ask you to allow installation from the browser or file manager used to open it. In-app auto-updates pull this direct Drive binary; `FinanceManager.apk` is no longer tracked in git history.
- **Windows installer:** [Download FinanceManager.exe](https://drive.usercontent.google.com/download?id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr&export=download&confirm=t) — version `25.0.0`, includes a slimmed bundled runtime.
- **Windows app launcher:** After installing, launch from the Start Menu or run `%LOCALAPPDATA%\Programs\FinanceManagerApp\FinanceManager.exe`. The repository-root `FinanceManager.exe` is the installer, not the installed app launcher.
- The Drive links are stable: a release replaces the file contents while keeping each link and file ID unchanged.

## User guide

### Sign-in and account modes

Sign in with a Google account. Android uses Google Credential Manager / Google Sign-In; Windows opens the system browser and completes a PKCE sign-in back to the desktop app.

The configured owner account (Android `AUTHORIZED_EMAIL`, default `samiyasti@gmail.com`; Windows currently uses the same address) enables Google Sheets synchronization and the owner-only Holdings features. Other signed-in accounts can use the local finance workspace, create their vital tables, and optionally synchronize that workspace through Google Drive or pair devices over LAN. Google Drive sync is account-scoped: sign in with the same Google account on each device. It is separate from Google Sheets sync.

The app separates cached workspace data by signed-in account. Sign out before handing a device to another person, and do not share an account if the workspaces should remain separate.

### Main screens

- **Overview:** estimated net worth with an inline active-cycle progress bar and daily spend allowance, cycle income pill (`Cycle In`), bank balance, holdings value when available, current-cycle spend, card due, quick actions, onboarding checklist (reflecting optional Drive backup for non-Sheets accounts), recent activity, and unpaid card/policy reminders for the next 14 days.
- **Cycle:** active cycle budget, spend, remainder, daily limit, cycle history/chart, off-thread daily trajectory curve, and filterable subcategory comparison (`All | Non-Zero | Over Past Cycle`) with tap-through from any subcategory or historical cycle card directly into **Ledger**. Non-owner workspaces can configure the cycle start day and budget here.
- **Holdings:** owner-account mutual-fund holdings with **Non-Zero** filter + 1-tap sort chips (`Value ↓ | Returns ↓ | ROI % ↓ | 1D ↓`), `ROI %` badges, portfolio weight (`% wt`), buy/redeem history, and valuation tools. Holdings access is intentionally gated to the Sheets owner.
- **Ledger:** instant search, 1-tap type filter pills (`All | Expense | Income | Transfer`), live Net cashflow summary, 1-tap floating `↑ Top` jump, keyboard row navigation (`Up`/`Down` with auto-scroll, `Enter`, `Delete`), 1-tap **Repeat** duplicate action directly on rows and Details/Inspector, add/edit/delete entries, and source/destination pairing.
- **Accounts:** grouped sections (`Banks`, `Loans`, `Cards`, `SIPs`, `Goals`, `Insurance`) with tappable summary KPI cards (`Bank Balance`, `Loans Debt`, `Credit Card Due`, `Monthly SIPs`), persistent **Non-Zero** filter toggle (hide ₹0 banks, loans & cards across restarts), instant Accounts search bar, live pill counts (`filtered/total`), segmented Billed vs Unbilled card utilization bars, 1-tap **Pay Bill** card payment shortcut, searchable entity transaction popups with **Open in Ledger →**, clickable empty states, category management, and (for local workspaces) vital-table setup.
- **Themes & Appearance:** 6 curated presets (**Aurora Emerald**, **Midnight Sapphire**, **Berry Amethyst**, **Daylight Pop**, **Sunlit Paper**, **Coral Pop**) plus switchable **Modern Clean / Soft Friendly** text style via the top-bar **Palette** button, `⋮` → **Themes**, `Ctrl+K`, or Chat (`choose theme`), with smooth animated surface transitions and Windows native titlebar color matching.

The exact set of tabs and actions depends on the signed-in account and configured data. Privacy masking and the light/dark theme are presentation preferences; masking does not alter stored values.

Use the in-app search/pickers to find accounts, categories, loans, cards, and schemes. Most ledger and planning changes are local-first: the UI reflects them immediately, while a queued badge communicates pending synchronization. Confirm destructive actions before deleting entries or resetting a workspace.

### Other common workflows

- **Set up a non-Sheets workspace:** create categories/subcategories, add bank accounts and opening balances, add loans/receivables and opening balances, then set the cycle budget/start day. Drive sync is optional; without it the workspace remains local.
- **Inspect an account or loan:** open **Accounts**, choose **Banks** (for bank accounts) or **Loans** (for loans & receivables) — or tap **Cash** / **Loans** on Overview — and tap the item or its Transactions action. Use **+ Add Tx** to preselect that account/loan as the transaction source.
- **Manage card statements:** add a card with its due date, inspect its transactions, use **Bill Generated** to move unbilled activity to the billed statement when appropriate, and use **Mark Paid +1m** when the statement is paid. Confirm the app's date/amount changes before saving.
- **Update a SIP:** open **Accounts → SIPs**. A SIP tracks fund, role, current/next amount and payment state, linked bank account, and platform. Toggle the current or next status, or advance the SIP to its next cycle after review.
- **Track a goal:** open **Accounts → Goals** and create a manual current balance or link the goal to percentages of bank accounts and mutual-fund savings buckets. Dynamic contributions derive progress from the linked assets; check allocations before saving.
- **Record an insurance premium:** open **Accounts → Insurance**. Add the policy data and due date; on an eligible policy, **Mark Paid +1 Yr** records today's payment and advances the due date by one year (bounded by maturity).
- **Log a mutual-fund trade:** from Overview or Holdings choose **MF Trade / Buy / Redeem**. Select scheme, date, NAV, amount, units, savings bucket, folio, and platform. Amount and units can be derived from one another using NAV. Review the selected holding/bucket before submitting.
- **Filter mutual-fund history:** open all trades or a holding's trade history. Filters include fund category, savings-bucket subcategory, scheme, and buy/redeem. A holding-opened history starts in that holding context; clear filters to return to the general history.
- **Review, repeat, or change a ledger entry:** open the entry's details from Ledger, then choose **Edit**, **Repeat** (pre-fills a new entry with today's date), or **Delete**. Deletes have a confirmation and an undo opportunity where offered by the platform. For paired transactions, these actions preserve the source/destination pair.
- **Track a credit card:** select the `CREDIT CARD` loan on the transaction side that should affect the card, then choose the tagged card. The unbilled option records spend against unbilled balance; the billed option records a billed-statement payment. Card billing and due-date actions are available from Accounts.
- **Use the 100% Offline Chat Assistant:** Tap the **Chat** button directly on the top bar (Sync, Peer Sync, Privacy Mask, Categories, PIN Lock, Theme toggle, and **User Guide / App Tour** live inside the triple-dot **`⋮`** menu). All parsing and execution stay 100% on-device—log/delete transactions, manage SIPs, credit cards, goals, insurance policies, categories, accounts, loans, cycle budgets, MF trades, navigation/app controls, or ask snapshot questions with interactive confirmation cards and contextual **Suggested next** chips shown after every reply.
- **In-App User Guide & Element-Pointing Tour:** The interactive **Spotlight Tour** launches automatically upfront once for each signed-in account so new users never miss any feature, and remains one tap away via the visible **Guide** button (`Book` icon) right on the top bar across Android & Windows (plus **App Guide** on Overview, Desktop rail, Chat, and **`⋮`**)—walking step-by-step across `Overview`, `Chat`, `+`, `Daily Spend Strip`, `Cycle` (budget & cycle date), `Holdings` (when enabled), `Ledger`, `Categories`, `Bank Accounts (+ Account)`, `Loans (+ Loan / Ledger)`, `Credit Cards`, `SIPs`, `Goals`, `Insurance`, `Account & Sync`, `Guide`, and `⋮`, paired with categorized plain-language cards and 1-tap **Try in Chat** command pills.
- **1-Tap In-App App Updates (Upfront Popup):** Both Android and Windows automatically check `version.json` on launch (with retry and resume/periodic re-checks) as well as via **`⋮` → Check for Updates**, automatically popping an upfront **New Update Available** dialog on top of any screen with 1-tap download progress and direct installer launch (plus keeping a persistent **Update Ready** card on Overview if you tap **Later**).
- **Use private display settings:** privacy masking hides displayed financial amounts; it does not redact exports, synced data, or screenshots. Treat exported CSV files and screenshots as sensitive.

The UI is responsive: wide windows/tablets can show multi-column cards/charts, while narrow screens stack the same information. Use the horizontal section chips to move between Accounts subsections.

### Add a transaction

1. Open **Ledger** (or press `Ctrl+N` / tap `+`) — the primary amount input auto-focuses immediately.
2. Choose the transaction type (`Expense`, `Income`, or `Transfer / DNC`) and enter the amount directly or tap **`Target Bal ▾`** to enter a target Bank/Loan balance (calculator evaluates up to 4 decimals with inline math like `450+120`, `1000+18%`, or `(450+150)/2`; saved Ledger amounts round cleanly to 2 decimals while preserving negative `Expense` reversals and negative targets). **`Target Bal ▾`** computes the exact Debit/Credit needed under your selected type (supporting negative `Expense` debit reversals and `Transfer / DNC` destinations). Optional description and category (1-tap frequent sub-category pills or searchable picker). Press `Ctrl+Enter` / IME `Done` anytime to save.
3. Under **Paid From**, toggle `Bank Account` or `Loan / Card` and pick the source via 1-tap frequent source pills or the searchable picker. Source is required.
4. Optionally tap **+ Add Destination / Transfer** (auto-expanded for `Transfer / DNC`) and choose the destination `Bank Account` or `Loan / Card`.
5. If either side uses the `CREDIT CARD` loan, its tagged-card selector is shown independently. Choose the relevant card and set whether that side affects unbilled spend or pays down a billed statement.
6. Adjust the date (`Today` / `Yesterday` / calendar) or expand the **Cycle** pill only if overriding the auto-computed billing cycle, then save. The change is applied locally immediately; synchronization may happen automatically or when you choose Sync.

`Expense` records a debit, `Income` records a credit, and `Do not Consider` allows debit, credit, or both without counting it as normal budget spend. Other date, amount, and credit-card validations continue to apply.

#### How destinations are stored

The Google Sheet does **not** need destination columns. A transaction with a destination is represented by two ordinary rows in the existing Transactions sheet: the source row and a destination row with reversed credit/debit and net values. The source row keeps the selected transaction type; the destination row is always `Do not Consider`, so it changes the destination balance without counting as income or expense. Each row stores its own account/loan and credit-card impact.

The destination row is linked using a `destination:`-prefixed sync ID. Android and Windows recognize a matched pair and show it as one transaction with source and destination details. The sheet itself still contains two rows. Editing, deleting, undoing, or restoring the combined UI item operates on both rows. If no destination is selected, only the source row is saved.

Tagged-card selection and billed/unbilled impact are independent on the source and destination. The source selector depends only on the source being the `CREDIT CARD` loan; the destination selector depends only on the destination being that loan.

### Synchronization, queues, and offline work

- **Google Sheets:** enabled for the configured owner account. Local edits are queued and synchronized through the Google Apps Script endpoint. A pending/queued indicator means the local edit is saved but has not yet been sent.
- **Google Drive:** optional workspace synchronization for a signed-in account; enable it in the account or peer-sync settings. Devices must use the same Google account. The Drive bundle is not encrypted by the app before upload; see the privacy notes below.
- **LAN peer sync:** pair trusted devices using the app's peer-sync flow. Use this only on a network you trust.
- Manual sync is available from the sync control; Windows also supports **F5**. The queue inspector allows reviewing or discarding queued work. Do not clear the queue if it contains changes you still need.

The 6th-to-5th cycle is the default budget cycle. Non-Sheets workspaces can configure a cycle start day from 1 through 28. Date and cycle calculations use India Standard Time.

Budget classification is based on transaction type: Expenses count as spend, Income increases balances without increasing expense totals, and `Do not Consider` changes account/card balances without counting as ordinary budget spend. Do not select `Do not Consider` merely to make a transaction disappear; it still participates in balances.

### Keyboard shortcuts

These shortcuts are implemented by the Windows desktop host:

| Shortcut | Action |
|---|---|
| `Ctrl+N` | Open the quick-add transaction form. |
| `Ctrl+F` | Open Ledger and focus transaction search. |
| `Ctrl+K` | Toggle the command palette. |
| `Ctrl+H` | Toggle privacy masking. |
| `Ctrl+T` | Toggle the light/dark theme. |
| `F5` | Force synchronization for the enabled sync mode. |
| `F1` | Open/close shortcut help. |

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

### Runtime ownership and data flow

| Layer | Android | Windows | Owns |
|---|---|---|---|
| Platform entry point | `MainActivity` and `FinMngrApplication` | `Main.kt` | Window/activity lifecycle, account/session events, platform permissions and service setup. |
| UI state | `FinMngrMainViewModel` (`StateFlow`) | Compose state in `Main.kt` | Current database snapshot, syncing state, active account, tabs/dialog triggers, theme, privacy, PIN lock, and toast state. |
| Shared UI host | `AndroidUiAdapter` builds shared host inputs | `DesktopUiAdapter` implements shared callbacks | Maps platform models/actions to `FinMngrHostState` and `FinMngrHostCallbacks`; shared composables do not open repositories. |
| Shared presentation | `finance-ui` `FinMngrApp` | Same `FinMngrApp` | Navigation, dialogs, filtering, display, and form validation. |
| Domain/repository | `FinanceRepository` and `OptimisticDatabaseMutator` | `DesktopRepository` | Local mutation, account checks, cache/queue lifecycle, transport, sync response application. |
| Shared rules | `finance-core` | `finance-core` | Calculations and wire protocols that must behave identically on both platforms. |

The mutation path is therefore **screen → shared callback → platform adapter → repository/domain mutator → local persistence → new UI snapshot**. Sync is initiated by a platform callback/worker, and the repository emits an updated snapshot after applying a response only if the expected account is still active.

On Android, `MainActivity` observes the Hilt ViewModel and passes immutable snapshots into the shared Compose UI. `FinanceRepository` owns the in-memory finance database; `OptimisticDatabaseMutator` applies common optimistic CRUD rules; `OfflineSyncBridge` connects queue/cache state to Room DAOs; `EncryptedCacheHelper` owns encrypted JSON and sync metadata. The widget and background workers read repository state but must respect the same active-account/sync policy.

On Windows, `Main.kt` owns the desktop window and Compose host. `DesktopUiAdapter` maps `DesktopDatabase` and user actions to the shared UI contract. `DesktopRepository` owns local database state, pending mutations, Google Sheets HTTP operations, Drive/LAN operations, and revision handling. `DesktopSecurity` owns encrypted local files and preferences; `DesktopGoogleAuthManager` owns browser OAuth/PKCE.

`FinMngrHostState` and `FinMngrHostCallbacks` in `finance-ui/.../FinMngrUiModels.kt` are the boundary between the UI and both hosts. Add shared UI behavior there as a callback contract first; implement it in both adapters unless the behavior is intentionally platform-specific.

### Write and sync flow

1. The shared form validates input and creates a `TxDraft`.
2. Platform adapters update the local database optimistically and stage the corresponding changes for sync. A source/destination pair receives a stable relationship through the source sync ID and `SyncProtocol.destinationSyncId`.
3. A sync with pending edits sends `batchPushAndPull`; the script applies writes under a script lock, updates the sheet, recalculates dependent values, and returns the latest snapshot.
4. A sync without edits can use the known database revision (`ifRevision`) to avoid fetching an unchanged spreadsheet. A forced sync refreshes the snapshot.
5. Snapshot construction uses `UiSnapshotBuilder.combinePairedTransactions` to hide the matched destination row in the UI and attach destination details to the source model.

Existing sheet columns are retained for destination pairs. When changing this feature, keep sync IDs stable through edits and ensure create, update, delete, undo, and account-switch behavior is handled on both platforms.

### Synchronization contracts

- **Apps Script / Sheets:** clients send JSON GET/POST requests. A read requests `action=all`; it can include `ifRevision` and a cache-busting nonce, while a forced refresh bypasses the unchanged-revision response. Pending changes use `batchPushAndPull` when available, with dirty transaction records, tombstones, raw actions, revision and force metadata. Clients retain supported legacy action paths. Transactions and other synced entities use sync IDs for retry/idempotency and updates. The script serializes writes with `LockService`; revision checks and chunked `CacheService` responses reduce repeat reads. Header-based column mapping protects supported sheets from column reordering.
- **Apps Script redirect handling:** Web App POST responses can redirect to a `googleusercontent.com` URL. The Android and Windows HTTP clients must follow the redirect and parse the final JSON response; do not replace them with a client that silently drops the response body or changes POST semantics.
- **Google Drive:** `finance-core/DriveSyncEngine.kt` merges a JSON workspace bundle stored in the user's private `appDataFolder`. The app does not encrypt that bundle before uploading it; access is controlled by the signed-in Google account and Drive permissions, with HTTPS protecting transport. The client checks that the signed-in account matches the bundle owner, coordinates writers with a short-lived lease, and uses ETag conditional updates/retries so two devices do not silently overwrite each other's updates. The lease file and workspace file are private app data, unrelated to the public APK/installer files.
- **LAN:** `finance-core/PeerSyncEngine.kt` implements peer bundle exchange with AES-GCM encrypted payloads. UDP discovery advertises device/network details; TCP carries the pairing handshake and encrypted sync bundle. Pair only devices that belong to you and trust the local network; Drive and LAN are different transports and can be enabled independently.
- **Local queues:** the Android repository/`OfflineSyncBridge` and Windows repository stage mutations until a successful sync. Queue operations include dirty transactions, delete tombstones, and non-transaction raw actions. Queue inspection/discard is not the same as server sync. Keep mutations account-scoped, preserve sync IDs on edits, and do not clear a queue on a transient network failure.

The high-level Sheets exchange is:

```mermaid
sequenceDiagram
    actor User
    participant UI as Shared UI
    participant Client as Platform adapter/repository
    participant Queue as Local queue and cache
    participant GAS as Apps Script
    participant Sheet as Google Sheets
    User->>UI: Add, edit, or delete
    UI->>Client: Validated draft via callback
    Client->>Queue: Optimistic update and stage mutation
    Client-->>UI: Updated snapshot and queued count
    User->>Client: Sync
    Client->>GAS: batchPushAndPull (if pending)
    GAS->>GAS: Acquire script lock; deduplicate IDs
    GAS->>Sheet: Apply mutations and recalculate
    Sheet-->>GAS: Updated rows
    GAS-->>Client: Status, revision, and snapshot
    Client->>Queue: Apply snapshot and clear acknowledged work
```

For a retry-safe change, sync IDs must remain stable across a retry and across edits. A delete must tombstone the target sync ID, and a paired transaction must create/update/delete the destination sync ID as well. If a batch endpoint returns an error or the active account changes during a request, surface the failure and retain pending work rather than reporting a successful sync.

The clients refresh their in-memory snapshots from the repositories; `finance-ui` receives a `FinMngrHostState` plus `FinMngrHostCallbacks` and stays unaware of whether a change is backed by Sheets, Drive, LAN, or local-only storage.

The Sheet remains an existing-schema backend: the UI's combined destination transaction is a projection over two stored rows, not a new database entity or an Apps Script destination column. Source and destination use ordinary row fields, and each card-impact record is attached to the row for that side.

### Finance calculation rules

- Dates are parsed as dates, normalized for the configured cycle start, and evaluated in IST. The owner Sheet workspace follows its 6th-to-5th cycle; non-Sheets workspaces may choose a start day from 1 to 28.
- A transaction's signed net is `credit - debit`. Balance and remainder calculations apply the signed debit/credit chronologically to the selected account or loan.
- A tagged credit-card loan can track either an unbilled purchase or a billed-statement payment. Source and destination each carry their own tag and impact choice.
- Mutual-fund transaction inputs and calculated holding values are distinct. Preserve the spreadsheet's formula-owned fields and use the established valuation/recalculation code when changing trade processing.

#### Transaction and balance invariants

| Rule | Behavior |
|---|---|
| Source | Exactly one of bank account or loan. The form clears the other selector when a source is chosen and validates again on submit. |
| Destination | Optional; when present, exactly one of destination account or destination loan. The sheet persists the destination as its own ordinary transaction row. |
| Expense | Uses debit, carries a negative signed debit in the ledger, and contributes to expense/category/cycle spend. |
| Income | Uses credit and raises the selected account/loan balance without adding to expense totals. |
| Do not Consider | Allows debit, credit, or both; affects balances and card rules, but is excluded from normal budget spend. |
| Signed net | `credit - debit`; destination counterpart stores the reverse value. |
| Card tag | A tag is valid only when that side's loan name is `CREDIT CARD` (case-insensitive). The tag is optional even for a credit-card loan. |
| Running balance | `Remainder` is recomputed chronologically for the associated account/loan after rows change. Do not copy a current balance into each transaction. |

For a source/destination UI transaction the destination row reverses source debit and credit and is always typed `Do not Consider`. This represents movement between ledgers without adding income or expense a second time and without introducing destination columns.

#### Cycle and budget behavior

For the default 6th-to-5th cycle, dates from the 1st through the 5th belong to the previous cycle month; dates on or after the 6th belong to the current cycle month. The active cycle is derived from the current IST date, not the latest transaction date. A configurable start day is sanitized to 1–28 for local workspaces.

The Cycle screen presents the active budget, spend, remainder, daily amount available, cycle history, a cycle comparison chart, daily trajectory, and subcategory tracker. Values shown as remainder/daily limit may be negative when spending exceeds the budget. The overview's "next 14 days" reminder list is derived from unpaid credit-card bills and eligible insurance policies.

#### Credit-card lifecycle

A credit card is linked to a loan ledger named `CREDIT CARD` plus a selected card in the Credit Cards data. The tag maps a transaction to that card:

- **Unbilled impact:** a purchase increases the card's unbilled amount.
- **Billed impact:** a payment/adjustment affects the billed statement amount and payment state.
- **Bill Generated:** moves the appropriate unbilled balance into billed state.
- **Mark Paid +1m:** records the payment and advances the next due date according to the card workflow.

The amount direction and `isEffectingUnbilled` flag are part of the persisted transaction. Editing/deleting a tagged transaction must reverse its previous card effect before applying or deleting it. A transaction with a destination can have a different card and billed/unbilled choice on each side.

#### Mutual-fund and planning models

- **Mutual-fund trade:** buy/redeem history records scheme, date, fund category, savings bucket/subcategory, platform, optional folio and scheme code, units, NAV, invested/redeemed amount, and actual invested amount where available. NAV and units are used in valuation/return calculations; deleting a trade must reverse the matching scheme/bucket/platform holding, not another holding that happens to share a scheme.
- **NAV refresh:** the Holdings screen may request a supported public NAV refresh. Current holding NAV/valuation and one-day changes are derived data; network failure should be visible rather than silently converted into a valid zero quote.
- **SIP:** each record tracks the fund, role, current and next amount/status, bank, and platform. Current/next paid markers and advancing a cycle are separate user actions.
- **Goals:** a goal can use a manual current balance or dynamic links to bank-account percentages and mutual-fund savings-bucket percentages. Goal progress is calculated from the selected contribution inputs, not merely the target amount.
- **Insurance:** policy records carry premium, provider/bucket, due/last-paid/maturity dates, sum assured, remaining installments, and notes. Mark-paid advances the due date but must not pass the maturity date.
- **Categories:** category/subcategory rows power transaction selection and category summaries. Treat subcategory names as belonging to their category; do not reintroduce a global list that exposes unrelated or orphaned categories.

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

For the Transactions sheet, Apps Script first recognizes headers by name/alias; if a header is missing, it falls back to the existing A–R layout:

| Column | Expected meaning |
|---|---|
| A–F | Date, Credit, signed Debit, NET, Remainder, Sub Category |
| G–L | Type, Loans, Bank Account, Category, Year, Month |
| M–R | Debit without sign, Tagged Credit Card, card offset/billed target, processed/status marker, Sync ID, Sync Updated At |

Preserve the header row and formulas when editing a live Sheet. `Tagged Credit Card` and the offset target are optional for older workbooks; client and script compatibility paths handle missing optional values. Never create destination-specific columns: the counterpart is stored as a normal transaction row with a `destination:` sync ID.

Mutual-fund holdings and many summary values are formula/calculation outputs. Keep Apps Script writes away from formula-owned cells; run the existing recalculation path rather than writing derived balances from a UI adapter.

#### Apps Script HTTP API

The client uses the deployed Apps Script Web App URL ending in `/exec`; configure that URL in the Android build or Windows user config. `doGet` and `doPost` are the public entry points. The Apps Script source file is not automatically deployed when code is pushed to Git.

| Request | Purpose |
|---|---|
| `GET ?action=all` | Load the workspace database. Supports `ifRevision`, `force=1`, and `sinceYear`; the response may be `not_modified` or include `revision`, `meta`, and `data`. |
| `GET ?action=resync` | Run recalculation scripts and return the full database. |
| `GET ?action=sips` | Refresh SIP records. |
| `GET ?action=transactions&limit=N` | Fetch recent transaction rows; the default limit is 500. |
| `GET ?action=summary` | Fetch account, loan, budget, and goal summaries. |
| `GET ?action=recalculateRemainders` | Recalculate running remainders and account/loan balances. |
| `POST` with `action=batchPushAndPull` | Apply queued transaction upserts, tombstones, and entity actions, then return an updated snapshot and push statistics. The script attempts to acquire a lock for up to 30 seconds. |
| `POST` with an entity action | Compatibility path for supported single actions such as transaction, card, SIP, goal, policy, category, and mutual-fund operations. Prefer the batch contract for queued changes. |

The batch request envelope is `action`, `dirtyTransactions`, `tombstones`, `rawActions`, and optional `ifRevision`, `force`, and `sinceYear`. Keep transaction `syncId` values stable; tombstones identify deletes; `rawActions` carry the existing action name and its payload. The `data` in the response is the server snapshot and may contain a partial transaction window when `meta.partialTransactions` is true. Clients merge that window with their local archived transactions rather than treating it as a complete history.

The script uses `PropertiesService` for its database revision and optional API secret, `CacheService` for cached database responses, and `LockService` to serialize POST writes. It flushes and recalculates dependent sheet values after applying a batch. A `not_modified` response means the client revision matched; it is not an empty database. Keep both batch and legacy paths compatible while older deployed clients may still call single-action endpoints.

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
- **Apps Script authorization boundary:** the configured-owner email check is performed in the clients; it is not proof of identity to the Apps Script endpoint. The script does not validate the user's Google OAuth identity. Configure Web App execution identity and allowed access deliberately, and restrict spreadsheet sharing independently. A public deployment can expose the owner's spreadsheet through its API.
- **Optional Apps Script secret:** if Script Property `API_SECRET` is set, Android/Windows requests must supply the matching `GAS_API_SECRET` / `FINMNGR_API_SECRET`; if unset, no shared-secret check is enforced. An Android value is compiled into the APK, and Windows configuration is stored on the device, so a distributed client secret can be extracted. This is a basic request gate, not strong user authentication. Do not rely on it instead of deployment access controls or Sheet permissions.
- **Android local storage:** the JSON cache is encrypted with AES-GCM using an Android Keystore key. Room stores transaction and sync queue state in app-private SQLite; the Room database does not use application-level database encryption. Android app-private storage is not a substitute for backing up unsynced work.
- **Windows local storage:** app data lives under `%USERPROFILE%\.financemanager`. Cache, queue, PIN, peer keys, and Google session data are encrypted with AES-GCM; on Windows, DPAPI protects the local AES key. `config.properties` and preferences are ordinary local files, so do not treat them as secret storage.
- **Google Drive sync:** uses the Drive `appDataFolder` scope and a private app data file, but the app does not encrypt the JSON bundle before writing it. This workspace sync is distinct from the stable public release-download files linked above.
- **LAN sync:** the JSON bundle is encrypted with AES-GCM using a pairing-derived key or a stored peer key. UDP discovery advertises device name, IP, TCP port, and whether a PIN is configured; it does not carry the finance database.
- **Credentials:** never commit `local.properties`, OAuth client secrets, API secrets, signing passwords, private signing keys, tokens, or real financial exports. Use local configuration or CI secrets.

Google identity is used for sign-in and to obtain the Drive `drive.appdata` scope for Drive sync. Apps Script calls use the configured Web App URL and optional shared API secret; they do not pass the signed-in user's Google OAuth token as proof of identity. The Drive bundle contains the local workspace JSON, pending changes, and sync/PIN metadata. LAN peer bundles exchange that workspace state directly between paired devices without writing it to Sheets.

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
.\gradlew.bat testDebugUnitTest :finance-ui:testAndroidHostTest lintDebug assembleDebug --no-daemon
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

### Making a feature change

1. **Find the owning layer** in the repository map. Keep calculations and wire-format rules in `finance-core`, shared screens/drafts in `finance-ui`, platform lifecycle and persistence in the Android/Windows hosts, and Sheet I/O in Apps Script.
2. **Add the contract before the wiring.** For a shared screen action, add or revise the state/draft/callback in `FinMngrUiModels.kt`, consume it in the shared screen, then implement the callback in `AndroidUiAdapter` and `DesktopUiAdapter`. Keep platform-only APIs out of `finance-ui`.
3. **Trace persistence end to end.** For a Sheet-backed field, update the domain/UI model, request/response serialization, each repository's mutation/sync path, Apps Script read/write mapping, and any recalculation code. Do not write a client-only spreadsheet column or overwrite formula-owned values.
4. **Preserve old data.** Decode absent optional fields safely, preserve stable sync IDs, keep transaction tombstones and paired destination IDs consistent, and handle account changes while asynchronous work is in flight.
5. **Add focused tests** at the narrowest applicable layer. Use shared-core tests for math/protocols, `finance-ui/src/commonTest` for UI-model/snapshot rules, Android tests for Room/repository/UI wiring, and Windows tests for desktop models/adapter behavior. Add cross-platform coverage when behavior is shared.
6. **Run targeted checks**, then the relevant module check and Apps Script syntax check. Apps Script source changes also require a separate Web App deployment; a Git push alone does not publish them.

Relevant existing test suites include `FinanceCoreMathTest`, `SyncProtocolTest`, `DriveSyncEngineTest`, `AppPinAndPeerSyncTest`, `UiSnapshotBuilderTest`, `FinMngrUiModelsTest`, `OptimisticDatabaseMutatorTest`, `OfflineSyncBridgeRoomTest`, `TransactionCycleTest`, and `DesktopModelsTest`.

## Versioning and publishing

Release version numbering follows a three-tier scheme:
- **Major (`X`):** major architectural or breaking milestone bumps (for example, `8.0.0`).
- **Medium (`X.XX`):** standard feature/UX releases (for example, `7.34` → `7.35`).
- **Minor (`X.XX.XXX`):** focused hotfixes and patch releases (for example, `7.34` → `7.34.1`).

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
