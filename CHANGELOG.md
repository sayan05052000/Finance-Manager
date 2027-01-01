# Changelog

All notable changes to the **Finance Manager (FinMngr)** project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [v26.0.0] - 2027-01-02

### Cashflow Calendar, What-If Simulator, Room KMP on Windows, JDK 21 & ProGuard (`versionCode 126`)
- **High-Value UX Pack (`CashflowCalendarEngine.kt`, `WhatIfSimulatorEngine.kt`, `CashflowCalendarSheet.kt`, `WhatIfSimulatorDialog.kt`, `SearchHighlight.kt`, `BudgetWidgetProvider.kt`, `ReminderNotificationManager.kt`, `TransactionDialogs.kt`):**
  - Added interactive **Cashflow & Bill Calendar** (Cycle vs Calendar month toggle, card dues, SIP auto-debits, insurance renewals, actual spend/income & rolling projected cash balance) reachable from Overview, Cycle & Command Palette.
  - Added read-only **What-If Simulator** (Cycle Spend cut slider with 25% top-category ideas + Goal Boost slider showing months saved & target completion date) reachable from Cycle & Accounts → Goals.
  - Upgraded the Android home-screen budget widget to **live theme-aware Aurora backdrops** across all 6 presets (instant refresh on theme switch) plus a direct **`+ Expense`** shortcut wired to `ACTION_ADD_TX`, and added daily **SIP debit reminders** (1st–6th of the month).
  - Added **search match highlighting** in Ledger rows & Command Palette, and mobile **swipe-down-to-dismiss + floating drag handle** on `TransactionFormDialog` (preserving the edge-to-edge `AppCalculatorKeyboard`).
- **Architecture & Modularization Pack (`FinMngrTheme.kt`, `CategoryIconRegistry.kt`, `PlayfulVisuals.kt`, `MainActivity.kt`, `Main.kt`):**
  - Introduced scoped `FinMngrUiPrefsController` (`LocalFinMngrUiPrefs`) and `CategoryIconController` (`LocalCategoryIconStore`) with nested `FinMngrTheme` inheritance and per-account email-scoped persistence (with seamless fallback to legacy keys).
  - Split 7 oversized UI files into cohesive sibling modules: `OverviewComponents.kt`, `FinMngrPickersAndSheets.kt`, `HoldingsCharts.kt`, `FinMngrDesktopChrome.kt`, `PeerSyncDialog.kt`, `ChatAssistantComponents.kt`, and `AccountsPlanningHelpers.kt`.
- **Storage, Toolchain & CI Pack (`DesktopRoomDatabase.kt`, `DesktopRoomStorage.kt`, `finance-windows/build.gradle.kts`, `proguard-rules.pro`, `UiVisualRegressionTest.kt`, `ci.yml`, `release.yml`):**
  - Migrated Windows local storage onto **Room KMP (`2.8.5`) + `sqlite-bundled:2.7.1`** with per-account DB isolation, indexed `transactions_index`, DPAPI/AES-256-GCM encrypted payload columns, and automatic one-time migration from legacy `.enc` caches.
  - Upgraded **all modules & CI to Temurin JDK 21 LTS** (`--compress=zip-6`, replaced JDK 21-deprecated `URL(...)` constructors with `URI.create(...).toURL()`).
  - Added **ProGuard `7.10.0` `shrinkAppJars`** desktop JAR shrinking (`3.44 MB -> 3.17 MB`), non-Windows `sqlite-bundled-jvm` native stripping (`3.61 MB -> 0.94 MB`), and permanent headless **`UiVisualRegressionTest`** (`ImageComposeScene`) with `.github/workflows/ci.yml` screenshot artifacts.

## [v25.0.0] - 2027-01-02

### Complete Dialog Cohesion, Forecasting, Accessibility & Widget Refresh (`versionCode 125`)
- **Unified Aurora Dialogs & Themed Account Modals (`FinMngrComponents.kt`, `AppUpdateDialog.kt`, `CardDialogs.kt`, `SipDialogs.kt`, `GoalDialogs.kt`, `InsuranceDialogs.kt`, `MfDialogs.kt`, `VitalTablesDialogs.kt`, `EntityAndUtilityDialogs.kt`, `MainActivity.kt`, `Main.kt`):** Added shared `AuroraDialogHeader` and upgraded all 14 remaining plain dialogs plus both platform Google Account modals (removing all hardcoded cyan/amber/rose hexes) onto `AdaptiveDialogSheet` with a seamless floating drag handle and real swipe-down-to-dismiss gesture on phones. Fixed `AppUpdateDialog` `Update Now` contrast (`p.onColor(p.accentCyan)`).
- **Cycle Forecasting, Chart Motion, Ledger Presets & Holdings Fast Scan (`CycleBudgetScreen.kt`, `FinMngrCharts.kt`, `LedgerScreen.kt`, `HoldingsScreen.kt`):** Added `"At this pace: ₹X under/over"` forecast inside the Cycle hero, a dotted projected spend trend line on `DailyTrajectoryChartCard`, animated bar/donut reveals, Ledger `Today / 7D / 30D` quick date presets & live top-3 filtered category chips, Holdings `Gainers / Losers` filter pills & `Compact` row density toggle, and a slim animated countdown bar on the `UNDO` toast (`FinMngrApp.kt`).
- **Accessibility, Desktop Shortcuts, Widget & Hardened Updater (`FinMngrTheme.kt`, `PlayfulVisuals.kt`, `Main.kt`, `FinMngrChrome.kt`, `BudgetWidgetProvider.kt`, `AppUpdateChecker.kt`, `MainActivity.kt`):** Added persisted **Reduced Motion** and **High Contrast Borders** toggles inside `Themes & Mood`, `Ctrl+1..5` desktop tab-switch shortcuts with subtle sidebar key hints, a refreshed Aurora gradient Android home-screen budget widget with live progress bar (`bg_widget_aurora.xml`, `widget_progress_bar.xml`), and shipped the `normalizeDirectDownloadUrl(...)` + browser chooser updater hardening (`2df2f84`).

## [v24.0.0] - 2027-01-02

### Delightful Polish, Holdings Alignment, Baseline Profile & Repo Hygiene (`versionCode 124`)
- **Unified Aurora Secondary Dialogs (`ChatAssistantDialog.kt`, `SecurityAndPeerDialogs.kt`, `UserGuideDialog.kt`, `FinMngrComponents.kt`):** Upgraded `ChatAssistantDialog` (with sky→indigo gradient user bubbles & sparkle assistant avatar), `PeerSyncDialog`, `ChangePinDialog`, and `UserGuideDialog` onto `AdaptiveDialogSheet` with full-color Aurora gradient headers and smooth animated entrances (slide-up on phones, gentle scale+fade on desktop). Added an Aurora glowing lock badge & halo on `PinLockGate`.
- **Holdings Alignment Fixes & Upgraded List Rows (`HoldingsScreen.kt`, `FinMngrCharts.kt`, `LedgerScreen.kt`, `CycleBudgetScreen.kt`):** Equalized the 3 Holdings hero stats (`Invested`, `Returns`, `Today`), fixed desktop search/sort bar spacing, upgraded `HoldingsAllocationCard` to fill wide screens evenly without truncating bucket names, eliminated the `Portfolio Trajectory` `140.dp → 196.dp` layout jump that briefly overlaid search on desktop, added bucket-colored left accent strips & bottom-aligned P&L bars on `HoldingItemCard`, upgraded Ledger sticky date headers to rounded pills with tinted net badges, fixed `ENTRIES` clipping on narrow mobile screens, and added **Best Win** / **Biggest Jump** callout badges on Cycle category rows.
- **Tactile Keypads (`AppCalculatorKeyboard.kt`, `SecurityAndPeerDialogs.kt`):** Color-tinted operator families (`+ − × ÷ % ÷2` sky, `( )` violet, `C ⌫` rose) with spring press-bounce scale and a soft `Live:` evaluated preview pill inside the calculator header.
- **Empty-State Art, Confetti Burst & Onboarding Hint (`PlayfulVisuals.kt`, `FinMngrComponents.kt`, `FinMngrApp.kt`, `LedgerScreen.kt`):** Added zero-bloat Compose `Canvas` spot illustrations in `EmptyStatePanel`, a non-blocking vector `ConfettiBurstOverlay` on marking a Credit Card **Paid** or hitting **100% Funded!** on a goal, and a one-time dismissible mobile swipe hint on Ledger (persisted locally).
- **6th Light Theme & Typography Vibe (`FinMngrTheme.kt`, `EntityAndUtilityDialogs.kt`, `MainActivity.kt`, `Main.kt`):** Added **Coral Pop** (`coral_pop`, bright pastel peach-coral light theme with contrast-safe plum, teal & berry tokens) and a live `Modern Clean` vs `Soft Friendly` **Text Style** toggle persisted across Android & Windows without bundling extra `.ttf` fonts.
- **Android Baseline Profile & Lightweight Git Repo (`baseline-prof.txt`, `.github/workflows/release.yml`, `version.json`):** Added an app-specific `baseline-prof.txt` covering startup, Compose shell/screens, core math, repository, and Room hot paths (merged by AGP into `assets/dexopt/baseline.prof`). Stopped tracking `FinanceManager.apk` in git (`git rm --cached`), updated `release.yml` to also publish `FinanceManager.apk` on tagged releases, and pointed `version.json`'s `androidUrl` to `releases/latest/download/FinanceManager.apk` (keeping Google Drive as `androidFallbackUrl`).

## [v23.0.0] - 2027-01-02

### Complete Aurora Cohesion (`versionCode 123`)
- **1-Tap Theme Switcher & Color-Morphing Transaction Header (`FinMngrChrome.kt`, `TransactionDialogs.kt`):** Added a glowing Palette button right in the top bar beside `Ask` and `Guide` so users can swap between all 5 themes in 1 tap. Added a smooth full-width gradient header band to `TransactionFormDialog` (Coral→Orange for `Expense`, Teal→Emerald for `Income`, Sky→Indigo for `Transfer`).
- **Complete Accounts & Planning Cohesion (`AccountsPlanningScreen.kt`):** Upgraded **Loans** with vivid Rose (`You owe`) / Emerald (`Owed to you`) / Slate header bands and crisp white `+ Entry` pills on dark mode; upgraded **SIPs** with Paid/Pending gradient headers and a clear 2-step monthly status timeline (`✓ Dec: Paid → ○ Jan: Pending`); upgraded **Annual Insurance Shield** to a full-color sparkling progress banner and added `Cover` sum-assured chips + tinted shield badges on policy cards.
- **Matching Cycle Pace, Past Cycle Bars & Holdings Bucket Cards (`CycleBudgetScreen.kt`, `FinMngrCharts.kt`):** Matched the right-side **Cycle Pace** card to the left mood hero gradient with white glowing ring & frosted `Safe today` pill, added spend-vs-budget progress bars + `Saved`/`Over` pills on **Past Cycle Budgets**, and upgraded **Holdings Allocation** chips into interactive mini-cards showing exact valuation, allocation %, and today's +/- move.

## [v22.0.0] - 2027-01-02

### Aurora Canvas — Full-Color Playful Redesign (`versionCode 122`)
- **Richer Theme Palettes & Zero-Bloat Vector Art (`FinMngrTheme.kt`, `PlayfulVisuals.kt`):** Shifted all 5 presets away from monotonous flat coal-gray to richer twilight-sapphire, deep-grape, and airy pastel surfaces. Added pure-Compose `Canvas` helpers (`DecorativeCardOrbs` with contactless waves, `VectorSparkles`, `heroNetWorthGradient`, `heroPortfolioGradient`, `cycleMoodGradient`, and vivid `creditCardGradient` decks) adding **0 KB** of image assets.
- **Overview Showpiece (`OverviewScreen.kt`, `FinMngrChrome.kt`):** Replaced dark bento rectangles with a full-color Aurora mesh Net Worth hero card + frosted glass stat pills, an expressive mood-colored Cycle Pulse card with white glowing pace arc (`CyclePaceGaugeRing(onColorHero = true)`) and plain-English delta verdict, vibrant solid gradient shortcut launcher tiles, a compact **"Where your money went"** rainbow bar with category chips, a sparkling All Clear banner, and multi-stop aurora gradients on `+ Quick Add` and the mobile `+` FAB.
- **Physical Wallet Cards (`AccountsPlanningScreen.kt`):** Transformed Bank Accounts into colorful mini debit-card tiles (brand gradients, contactless waves, high-contrast `+ Entry` pills, cash-share bars), Credit Cards into full physical metallic card faces (gold EMV chip, contactless waves, embossed white balance, crisp due status pill, labeled `Billed`/`Unbilled` tray), and Goals into vibrant milestone cards with celebratory sparkles on `100% Funded!` goals and distinct per-goal colors.
- **Vibrant Cycle, Holdings, Ledger & Receipt (`CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `LedgerScreen.kt`, `LedgerRowAndInspector.kt`):** Upgraded Cycle and Holdings to full-color mood/portfolio hero cards with frosted inner stats, turned Ledger summary KPIs into individually tinted pills (`ENTRIES`, `SPENT`, `EARNED`, `NET`), and topped `Transaction Receipt` with a full-color category-matched gradient header band.

## [v21.0.0] - 2027-01-02

### Soft Pop Fintech UI/UX Overhaul (`versionCode 121`)
- **Plush Tactile Surfaces & Friendly Hierarchy (`FinMngrTheme.kt`, `FinMngrComponents.kt`):** Raised card contrast on all dark presets, added luminous vertical-gradient rim borders and subtle light-mode drop shadows, softened corner radii (`20.dp` cards, `26.dp` heroes, `28.dp` sheets), switched `SectionEyebrow` from tiny ALL CAPS to crisp Title Case with optional accent dots, and fixed `EmptyStatePanel` CTA button contrast (`p.onColor(p.accentCyan)`).
- **Overview & Chrome Clarity (`OverviewScreen.kt`, `FinMngrChrome.kt`):** Removed duplicate net worth from the mobile Overview top bar (now shows cycle countdown), removed the redundant desktop `+ Add Entry` pill beside sidebar `+ Quick Add`, added left accent bar in the sidebar rail, turned Overview Bento wells into soft-tinted clickable mini-cards, added `Assets % / Owed %` labels, added plain-English `Day X of Y · Z% elapsed` readout under Cycle Pulse, upgraded Quick Actions to colorful icon pills, replaced raw `View →` with a `Check ›` pill, compacted `All Clear for 14 Days` into a balanced emerald banner, and limited Quick Log habits to repeating expenses only.
- **Tactile Wallet Cards & Plain English (`AccountsPlanningScreen.kt`):** Removed the full-width `Categories` bar (moved cleanly into the filter toolbar preserving `TourTarget.ACCOUNTS_CATEGORIES`), upgraded Bank Accounts & Loans to 2-column wallet cards with cash-share progress bars and rose/emerald loan badges, added labeled `Billed` vs `Unbilled` legend above Credit Card split bars, simplified card jargon (`Bill Generated` → `Mark Billed`, `Mark Paid +1m` → `Mark Paid`), and fixed wide-screen odd-card orphan stretching with balanced half-width spacers.
- **Streamlined Ledger, Unified Receipt & Smooth Charts (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `TransactionDetailsDialog.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `FinMngrCharts.kt`):** Compacted the mobile Ledger header (CSV accessible in `Filter`), added hover-reveal quiet quick-action icons on desktop Ledger rows, unified `Transaction Receipt` and `TransactionDetailsDialog` (monogram source/transfer strip, removed duplicate `Source`/`Sync Status` rows, renamed `Running Balance` → `Balance after entry`, matching emerald `Edit` button hierarchy), added elapsed-day context beneath the Cycle Pace ring, labeled the donut center honestly as `TRACKED`, and smoothed `HoldingsGrowthChartCard` into a cubic Bezier spline with a glowing tip dot.

## [v20.0.0] - 2026-12-31

### Cohesive Icons Everywhere, Smart Insights, Motion, Bottom Sheets & Custom Icon Picker (`versionCode 120`)
- **Contextual Icons & Bank Monograms Everywhere (`FinMngrComponents.kt`, `TransactionDialogs.kt`, `TransactionDetailsDialog.kt`, `EntityAndUtilityDialogs.kt`, `FinMngrCharts.kt`, `VitalTablesDialogs.kt`):** Extended `SearchablePickerField` with leading icons/monograms and rolled `CategoryBadgeSquircle` / `EntityMonogramBadge` across `TransactionFormDialog` quick chips & dropdowns, `TransactionDetailsDialog` (`From → To` strip), `EntityTransactionsDialog` (shared by Accounts, Loans, and Credit Cards), `CategoryDonutChartCard` legend, and `CategoryManagerDialog`.
- **Custom Sub-Category Icon & Color Picker (`CategoryIconRegistry.kt`, `VitalTablesDialogs.kt`, `MainActivity.kt`, `Main.kt`):** Tap any subcategory chip inside **Categories & Icons** to pick from **28 icons × 8 swatches** (pre-selected with the current auto icon) or reset to `Auto`. Persisted locally via Android `SharedPreferences` and Windows `Preferences` with instant reactive Compose updates across the whole app and zero Google Sheet schema changes.
- **Smart Local UX Helpers (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `FinMngrComponents.kt`):** Added the dynamic local **Money Story** insight strip (top spend vs last cycle / upcoming bills / budget praise), **Quick Log Habits** 1-tap chips pre-filling frequent transactions via `modal.openDuplicateTx(...)`, and a crisp vertical **Today pace marker** tick directly inside horizontal budget progress bars.
- **Motion & Tactile Polish (`FinMngrComponents.kt`, `OverviewScreen.kt`, `HoldingsScreen.kt`, `LedgerScreen.kt`, `AccountsPlanningScreen.kt`):** Added `AnimatedInrText` count-up roll animations on hero totals, `Modifier.animateItem()` across `Ledger`, `Holdings`, and `Accounts`, and a gentle pulsing halo around `100% Funded!` Goal rings.
- **Adaptive Mobile Bottom Sheets & Live Theme Thumbnails (`FinMngrComponents.kt`, `EntityAndUtilityDialogs.kt`, `SecurityAndPeerDialogs.kt`):** Added `AdaptiveDialogSheet` (centered modal on desktop/tablet, rounded bottom sheet with drag handle on `<600.dp` phones), upgraded `ThemePickerDialog` with rich live mini-card thumbnails, fixed disabled `+ Add SubCategory` text contrast, fixed singular/plural (`1 card` / `1 entry` / `1 bank`), removed unused `OutlinedTextField` imports, and swapped `p.onAccent` → `p.onColor(p.accentCyan)` on `PeerSyncDialog` spinner/button.

## [v19.1.0] - 2026-12-31

### Contextual Sub-Category Icons (`versionCode 119`)
- **20 Dedicated Material Vector Icons (`CategoryIcons.kt`):** Added crisp 24×24 icons (`Restaurant`, `LocalCafe`, `ShoppingCart`, `ShoppingBag`, `Home`, `Bolt`, `Wifi`, `Smartphone`, `DirectionsCar`, `LocalGasStation`, `Flight`, `Train`, `MedicalServices`, `FitnessCenter`, `Movie`, `CardGiftcard`, `ContentCut`, `AccountBalanceWallet`, `Work`, `Payments`) with zero external icon-pack bloat.
- **Word-Boundary Category Matching (`PlayfulVisuals.kt`):** Replaced substring `.contains(...)` matching with fast regex-split word-token matching and safe prefixes so every subcategory maps accurately—fixing collisions like `"Electronics / AI"`→`Bolt` (now `Devices`), `"Parents"`→`Rent`, `"Coffee"`→`Fee`, and `"Business"`→`Bus`. Also replaced generic fallback arrows with contextual `Payments` / `AccountBalanceWallet` icons.

## [v19.0.0] - 2026-12-31

### Aurora Play — Playful, Vibrant & Effortlessly Scannable UI/UX (`versionCode 118`)
- **Refreshed 5-Theme Jewel Palettes (`FinMngrTheme.kt`):** Elevated all 5 presets (*Aurora Emerald*, *Midnight Sapphire*, *Berry Amethyst*, *Daylight Pop*, *Sunlit Paper*) from flat grey/charcoal to richer midnight-teal, indigo, plum, airy sky-mint, and warm cream surfaces with stronger diagonal tonal card gradients (`tintWeight = 0.42f` dark / `0.30f` light) and luminous subtle borders.
- **Playful Visual Identity & Color-Coded Understanding (`PlayfulVisuals.kt`):** Added per-tab semantic accents (`Overview` emerald, `Cycle` amber, `Holdings` violet, `Ledger` sky, `Accounts` mint), smart `resolveCategoryVisual(...)` gradient icon squircles across Ledger rows, Overview Recent Activity, Digital Receipt Inspector, and Cycle breakdown, deterministic `EntityMonogramBadge` swatches for Banks (`HD`, `PN`, `SB`, `SL`, `PU`, etc.) / Mutual Funds / SIPs, unique deterministic `creditCardGradient` mini wallet card faces, multi-color Goal progress rings with `"Funded!"` pill badges, and encouraging `resolveCycleMood(...)` badges (`"Cruising nicely"`, `"Right on pace"`, `"Ease up a bit"`, `"Over pace"`, `"Set a budget"`).
- **Lively Navigation Chrome & Ambient Aurora Canvas (`FinMngrChrome.kt`, `FinMngrApp.kt`, `FinMngrComponents.kt`):** Added tab-reactive Aurora radial washes behind every screen, gradient `Quick Add` / mobile `+` FAB, tinted `Ask` pill, colored icon bubbles on the mobile bottom dock, tinted desktop sidebar icons & header badges, and bouncy spring press animations on `GlassCard` and `PillChip`.
- **Charts, Heroes & Mobile Polish (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `AccountsPlanningScreen.kt`, `LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `FinMngrCharts.kt`):** Upgraded Overview Wealth hero with dual emerald/violet/sky radial glows, thicker `8.dp` Assets vs Liabilities pill bar, and icon-badged Bento tiles; gave `Cycle Pace` a matching mood halo and `Brush.sweepGradient` ring arc; tinted Accounts KPI cards (`EMERALD`/`ROSE`/`AMBER`/`SKY`); replaced cold loan jargon with `"You owe"` / `"Owed to you"`; brightened `CycleSpendSparkline` with a glowing live tip; smoothly blended Ledger sticky date headers into the Aurora canvas; and fixed Net Worth figure truncation on `390px` mobile Overview.

## [v18.1.1] - 2026-12-29

### Zero-Warning Build, State-Based Text Fields & Cleanup (`versionCode 117`)
- **State-Based `BasicTextField` Migration (`ObsidianTextField.kt`, `FinMngrComponents.kt`, `ChatAssistantDialog.kt`):** Migrated all 4 remaining deprecated `BasicTextField(value, ...)` calls to Compose's modern `BasicTextField(state: TextFieldState, ...)` with `rememberTextFieldState`, `snapshotFlow`, and a `lastEmitted` race-guard for bidirectional text/cursor sync with `AppCalculatorKeyboard` (preserving exact cursor selection when inserting math chips). Removed ~60 leftover unused imports across `ObsidianTextField.kt` and `ChatAssistantDialog.kt`.
- **Mint Button Contrast Fix (`SecurityAndPeerDialogs.kt`):** Replaced `p.onAccent` with `p.onColor(p.mint)` on the `PeerSyncDialog` Google Drive toggle thumb and `Sync via Google Drive` button icon, spinner, and text so contrast stays crisp across all 5 themes.
- **Zero Compiler Warnings Across All 4 Modules (235 → 0):** Cleaned up all Kotlin 2.5 nullability/branch warnings across `FinanceRepository.kt` (62 warnings including 4 unused `runCatching` calls and unused `CurrentCycle` import), `PlanningRepositoryDelegate.kt` (46), `OptimisticDatabaseMutator.kt` (41), `FinanceRepositorySyncApplier.kt` (25), `CalculationEngine.kt` (23), `FinanceDatabase.kt` (17), `TransactionEntity.kt` (12), and `OfflineSyncBridge.kt` (5), and deleted the dead empty `checkJsonResponseForErrorSafe()` stub.

## [v18.1.0] - 2026-12-29

### Uniform Sizing & Full Alignment Pass (`versionCode 116`)
- **Unified Form Field Design System (`FinMngrComponents.kt`, `ObsidianTextField.kt`, `GoalDialogs.kt`, `TransactionDialogs.kt`):** Extracted shared `ObsidianFieldContainer` (`52.dp` height, `12.dp` radius, subtle `0.75.dp` hairline border, crisp inline top label, zero floating-label overhang) and moved `ObsidianTextField` (`String` & `TextFieldValue`), `ObsidianDateField`, and `SearchablePickerField` onto it so every single form row—including Goal `Account` + `%` + trash icon and MF `NAV` + `Amount`—aligns flush top and bottom. Matched `TransactionFormDialog` `+ Manage` button to `52.dp` / `12.dp` radius, replaced ragged math operator chips in `AmountKeyboardAccessoryBar` with 8 equal-width rounded keys (`weight(1f)`, `34.dp`), and matched `GoalFormDialog` row delete icons (`40.dp`).
- **Header, Toolbar & Section Header Scale (`FinMngrChrome.kt`, `OverviewScreen.kt`, `LedgerScreen.kt`, `HoldingsScreen.kt`, `AccountsPlanningScreen.kt`):** Standardized all header pills and icon buttons (`pending`, `Chat`, `Guide`, `⋮`, auth badge) to **`34.dp`**, locked all single-row desktop toolbars (Ledger, Accounts, Holdings) to exact **`40.dp`** height, matched Overview `Top Accounts` (`All (9) →`) and `Recent Activity` header pills to **`30.dp`**, locked Overview quick-action buttons and Holdings quick-action buttons to **`36.dp`** (with compact `Trades (N)` label on narrow mobile), and shortened mobile Accounts segmented labels (`Ins.`) with tighter padding.
- **Tables, Baseline-Aligned Grids & Charts (`OverviewScreen.kt`, `LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `FinMngrCharts.kt`):** Gave Overview `Upcoming Due` rows fixed-width rupee columns (`82.dp`, `TextAlign.End`) and uniform `96.dp` action buttons (`Mark Paid` / `Pay +1 Yr`); aligned Ledger sticky date-header totals pixel-flush above row amounts (`end = 110.dp` desktop / `14.dp` mobile), locked `TransactionLedgerRow` to `60.dp` minimum height with a compact `Pending` badge so rows stay uniform, and upgraded `InspectorLine` to wrap long values right-aligned. Fixed `AccountsPlanningScreen` Bank/Loan desktop buttons to uniform widths (`104`/`100`/`58`/`68.dp`, `30.dp` height), raised mobile row buttons to `30.dp`, and added `Spacer(Modifier.weight(1f))` above bottom card dividers across Cards, SIPs, Goals, and Insurance so action rows sit flush on the same baseline in 2-column grids. Made `CycleBudgetScreen` hero status pill match `Export CSV` (`30.dp`), shortened mobile budget stat labels (`BUDGET` / `SPENT` / `LEFT`) to avoid truncation at `360.dp`, equalized desktop bottom chart heights via `IntrinsicSize.Max`, switched `HoldingsAllocationCard` legend chips to `FlowRow` (no edge clipping), and rebuilt `CategoryDonutChartCard` with responsive stacked layout on narrow screens so bars and `₹` totals never clip on mobile.
- **Dialog Action Polish (`ChatAssistantDialog.kt`, `TransactionDetailsDialog.kt`, `UserGuideDialog.kt`):** Replaced `ChatAssistantDialog` `OutlinedTextField` with a `46.dp` capsule `BasicTextField` flush with the `46.dp` Send circle, fixed destructive `Confirm Delete` button contrast to `p.onColor(p.rose)`, locked `TransactionDetailsDialog` action buttons to `38.dp`, and locked `UserGuideDialog` `Start Tour` button to `36.dp` with compact `24.dp` badges.

## [v18.0.1] - 2026-12-29

### Functional & UI/UX Bug-Fix Pass (`versionCode 115`)
- **Goal Allocation `"100% free"` Fix (`FinanceCoreJson.kt`, `FinanceCoreRollup.kt`, `GoalDialogs.kt`, `CalculationEngine.kt`, `GoalItem.kt`):** Replaced strict `Json.parseToJsonElement` in `GoalDialogs` with a single shared lenient `FinanceCoreRollup.parseGoalContributions(...)` parser (handles trailing commas, comments, double-encoded JSON, `%` strings, trimmed keys, and default `100%` when MF `percentage` is omitted). `GoalFormDialog` now reflects **both** other goals **and** other rows inside the currently edited goal (`"50% here • 30% free"`, disabling duplicate 0%-left entries), supports `savingsCategory` buckets alongside `savingsType`, keys form state on `existing`, and validates inline so over-allocation errors never discard user edits. `GoalContributionsDialog` also matches `savingsCategory`, `savingsType`, and `schemeName` consistently.
- **Cross-Platform Data Parity (`DesktopUiAdapter.kt`, `PlanningRepositoryDelegate.kt`):** Passed missing `schemeId` on Windows `UiHolding` and `fundSubCategory` on Windows `UiMfTransaction`, made Windows `onMarkCardPaid` advance `dueDate` by `+1 month` (`nextDueDate`), and preserved/sent `role` in Android `PlanningRepositoryDelegate.updateSip`.
- **Calculation & Ledger Logic (`UiSnapshotBuilder.kt`, `LedgerScreen.kt`, `HoldingsScreen.kt`, `OverviewScreen.kt`, `CycleBudgetScreen.kt`):** Fixed Ledger `onPreviewKeyEvent` so `Delete`, `Enter`, and arrow keys never fire while typing in the search bar; excluded `Do not Consider` transfers from `totalCredits` (`EARNED`) and `dayNet` date headers; fixed Holdings `1D %` denominator (`current - 1D` instead of `current`) and scheme subtitle count; replaced hardcoded `30`-day cycle math with real cycle bounds (`28–31` days); and added `"No budget set"` on Overview Cycle Pulse when budget is `0`.
- **Dialog & Mobile UI/UX Polish (`TransactionDialogs.kt`, `MfDialogs.kt`, `CardDialogs.kt`, `SipDialogs.kt`, `InsuranceDialogs.kt`, `VitalTablesDialogs.kt`, `TransactionDetailsDialog.kt`, `EntityAndUtilityDialogs.kt`, `SecurityAndPeerDialogs.kt`, `AppUpdateDialog.kt`, `SpotlightOverlay.kt`, `FinMngrChrome.kt`):** Fixed desktop calculator icon toggle between Debit/Credit/Target Bal, removed duplicate import, recomputed linked MF Units/Amount on expression-preview apply, added empty state in `MfHistoryDialog`, added confirmation dialog before deleting subcategories, added inline validation and `remember(existing)` keys across Card/SIP/Policy/Loan/Budget/PeerSync forms, fixed Policy button text contrast (`p.onColor(p.mint)`), wired `Enter` on `ChangePinDialog`, converted `TransactionDetailsDialog` actions to `FlowRow` with wrapped `DetailRow` values, fixed `LoanTransactionsDialog` wording and `EntityTransactionsDialog` full matched totals/cap indicator, made `AppUpdateDialog` release notes and `SpotlightOverlay` card scrollable, fixed mobile cycle strip top spacing, and tuned 3-column mobile hero stat sizes to avoid clipping.

## [v18.0.0] - 2026-12-29

### Mercury / Linear Statement Overhaul (`versionCode 114`)
- **Aligned Hairline Tables for Banks & Loans (`AccountsPlanningScreen.kt`):** Replaced walls of individual bank/loan card boxes (tested on real 9-bank / long-name datasets) with compact full-width `GroupedCardContainer` hairline tables featuring right-aligned tabular balance rails (`TextAlign.End`) and aligned `Transactions` / `+ Add Entry` columns. Odd trailing items in `Cards`, `SIPs`, `Goals`, and `Insurance` now span cleanly full-width with zero orphan half-width voids.
- **Balanced Overview & Subtle Sparkline Grid (`OverviewScreen.kt`, `FinMngrCharts.kt`):** Added a sleek **`Top Accounts`** summary card directly beneath `Upcoming Due` on desktop to eliminate empty space below the left column, added subtle dashed reference lines on `CycleSpendSparkline`, and softened the `DailyTrajectoryChartCard` tooltip box.
- **Single-Row Toolbars & Fixed-Width Inspector (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `HoldingsScreen.kt`):** Collapsed desktop Ledger and Holdings search/filter/sort bars onto single `40.dp` horizontal toolbars, widened the Ledger list column against a fixed **`370.dp`** Digital Receipt Inspector, and added right-aligned decimal alignment (`TnumText(..., textAlign = TextAlign.End)`) across desktop ledger rows.
- **Unclipped Forms & Clean Guide Tabs (`TransactionDialogs.kt`, `UserGuideContent.kt`):** Switched `Log Transaction` title to crisp `textPrimary`, turned quick-pick chips into sleek single-line horizontal strips, raised desktop dialog scroll cap to `720.dp` so `Date (29/12/2026)` and quick presets render 100% unclipped, and shortened `UserGuideDialog` tab labels so all 7 fit on one row with zero mid-word clipping.

## [v17.0.0] - 2026-12-29

### Precision Grid — Full Alignment & Modern Polish (`versionCode 113`)
- **Uniform Control & Chrome Heights (`FinMngrComponents.kt`, `FinMngrChrome.kt`):** Migrated `FinMngrSearchField` from bloated `56.dp` Material `OutlinedTextField` to a non-deprecated `BasicTextField(state)` locked to exact **`40.dp`** height (matching `Filters` and `Non-Zero` pills on every screen). Locked `SearchablePickerField` to **`48.dp`** (matching `+ Manage`), desktop sidebar brand header and top bar to an unbroken **`58.dp` hairline**, top-bar pills to **`34.dp`**, and the mobile bottom dock & circular `+` FAB to an identical **`58.dp`** height.
- **Architectural Grid & Balanced Overview (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `AccountsPlanningScreen.kt`):** Standardized desktop outer gutters to **`24.dp`**, flush-aligned hero summary metrics with `Good morning · Net worth`, added crisp `2×2` hairline dividers on mobile Overview, locked `Upcoming Due` / `Recent Activity` headers to an identical `34.dp` baseline, moved `Mark Paid` / `Pay +1 Yr` inline beside amounts, removed repetitive `"Tap to view"` loan subtitles, and let single-item sections (`Insurance (1)`) span cleanly full-width.
- **Statement-Grade Ledger & Equal Inspector Actions (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`):** Scoped the `ENTRIES | SPENT | EARNED | NET` bar to the left list column on desktop so it lines up flush with rows (and aligns `Digital Receipt` with row #1), made transaction rows single-axis vertically centered with inline horizontal icons on desktop (and clean swipe-friendly spacing on mobile), and gave all 3 Inspector buttons (`Edit`, `Repeat`, `Delete`) equal `weight(1f)` widths.
- **Chart & Dialog Polish (`FinMngrCharts.kt`, `TransactionDialogs.kt`, `UserGuideDialog.kt`):** Replaced the diagonal needle piercing `CyclePaceGaugeRing` with a sleek outer dot, added proportional horizontal share bars across the `Top Spending Breakdown` donut legend, replaced the blue bar-chart focus rectangle with a subtle matte highlight, added a clean centered panel for single-point `Portfolio Trajectory`, converted remaining `Holdings` outlined buttons/chips and `UserGuideDialog` topics into a borderless horizontal strip, and raised desktop `TransactionFormDialog` scroll cap to `640.dp` so Bank Accounts and Date show immediately.

## [v16.0.0] - 2026-12-29

### Lumen — Modern Fintech Design System Overhaul (`versionCode 112`)
- **Bundled `Plus Jakarta Sans` Typeface (`BrandFont.kt`, `FinMngrTheme.kt`, `MainActivity.kt`):** Shipped the official SIL OFL `Plus Jakarta Sans` variable font (`176 KB`, verified `tnum` tabular numerals + `₹` glyph) across both Android (`res/font/plus_jakarta_sans.ttf`) and Windows Desktop (`resources/fonts/plus_jakarta_sans.ttf`), replacing blocky system fallback fonts and heavy `ExtraBold` defaults with refined `SemiBold`/`Medium` weight hierarchy and tighter negative tracking.
- **Matte Tonal Elevation & Architectural Hairlines (`FinMngrTheme.kt`, `FinMngrComponents.kt`, 11 UI files):** Eliminated glossy 2018-style white-grey top gradient sheens and rainbow wireframe box-soup by switching all 5 themes to 100% opaque tonal surfaces (`bgCanvas` → `bgCard` → `bgCardSecondary` → `bgPill`) with whisper-thin `rgba(255,255,255,0.08)`/`rgba(15,23,42,0.07)` hairlines and **borderless tonal pills** by default. Fixed the `.border.copy(alpha = 0.65–0.85f)` bug across 11 UI files that had rendered harsh solid-white dividers, borders, and scrollbars.
- **Calm Navigation Chrome (`FinMngrChrome.kt`):** Simplified desktop & mobile headers (removed redundant `Net Worth` pill from secondary desktop tabs, moved mobile pending badge off the cramped header, replaced outlined rainbow pills with soft tonal `Chat` & `Guide` controls), and upgraded the mobile bottom dock to a sleek emerald bar indicator.
- **Overview & Cycle Pulse Redesign (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `FinMngrCharts.kt`):** Collapsed the 4 nested rainbow-bordered mini-cards inside the Overview hero into one hairline-divided stat strip; removed the duplicate horizontal progress bar underneath the `Cycle Pulse` circular gauge (now a larger `104.dp` ring); aligned `Upcoming Due` and `Recent Activity` header baselines; and matched Cycle & Holdings heroes to the same matte tonal craft.
- **Statement-Grade Ledger & Realistic Cards (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `AccountsPlanningScreen.kt`):** Merged `Active Cycle ×` inline with the segmented filter bar on desktop, fixed mobile `All | Expense | Income | Transfer` tab clipping, replaced 4 colored summary boxes with a single hairline-divided stat strip, toned down repeating green/blue/red row action icons to quiet monochrome, removed redundant `"Tap to view transactions"` subtitles on bank cards, and replaced the flat credit card rectangle with a realistic dark metallic mini card emblem featuring a gold chip and overlapping contactless circles.
- **Luxury Lock Screen & Ergonomic Entry Form (`SecurityAndPeerDialogs.kt`, `TransactionDialogs.kt`, `ObsidianTextField.kt`, `AppCalculatorKeyboard.kt`):** Made `PinLockGate` a full-bleed borderless canvas with `66.dp` circular tonal keys, moved the `+ − × ÷ % ÷2 ( )` quick math bar **directly underneath the Amount field**, and dropped wireframe borders on inputs and dialog segmented capsules.

## [v15.0.0] - 2026-12-29

### Prism OS — Total UI/UX & System Overhaul (`versionCode 111`)
- **System Design Tokens & App Refactor (`FinMngrTheme.kt`, `FinMngrApp.kt`, `UiSnapshotBuilder.kt`):** Added `FinMngrSpace` and `FinMngrRadius` design tokens, deduplicated the 60-line repeated `OverviewScreen` call inside `FinMngrApp` into a single `renderOverview` lambda, and added cached `UiSnapshotBuilder.humanDateHeading()` (`TODAY • 29 DEC`, `YESTERDAY • 28 DEC`).
- **Overview Net-Worth Intelligence (`OverviewScreen.kt`):** Added live contextual greeting eyebrow (`GOOD MORNING` / `GOOD AFTERNOON` / `GOOD EVENING`) and a stacked **`Assets vs. Liabilities`** composition bar (`Cash + Holdings` vs `Cards + Loans`) right inside the Wealth Spotlight hero.
- **Modern Vault Lock Screen (`SecurityAndPeerDialogs.kt`):** Replaced the rectangular unlock text box with **animated glowing PIN indicator dots** (4 base slots expanding dynamically to 8 digits), **spring horizontal shake animation** on wrong PIN, direct desktop keyboard typing (`0–9`, `Backspace`, `Enter`, `Escape`), and tactile `50.dp` rounded squircle keys.
- **Smart Ledger & Digital Receipt Inspector (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`):** Upgraded sticky headers to human-friendly dates (`TODAY • 29 DEC`, `YESTERDAY • 28 DEC`), promoted 1-tap **`CSV`** right beside `Bulk Select`, and redesigned the desktop Inspector Pane into a **Digital Receipt** with a colored top accent bar, `Source ↔ Destination` transfer flow banner, dashed perforated divider, and semantic `Synced`/`Pending` badge pill.
- **Unified Accounts Wallet Language (`AccountsPlanningScreen.kt`):** Added metallic **EMV chip vector badges** on Credit Card faces, hairline dividers + consistent `Edit`/`Delete` pills on SIPs (replacing raw `IconButton`s), removed the redundant double progress bar on Goals (now a crisp `50.dp` ring + `"left to reach target"` milestone readout), and added live countdown/`Matured` pills + dividers on Insurance policies.
- **Cohesive Transaction Entry Sheet (`TransactionDialogs.kt`):** Replaced loose `Paid From:` chips with a matching animated 2-segment **`Bank Account | Loan / Card`** capsule and added tracked `CATEGORY` & `SOURCE ACCOUNT` eyebrows.

## [v14.0.0] - 2026-12-29

### Prism Craft — Rich Bento & UX Overhaul (`versionCode 110`)
- **Built on `v12.0.0` Crystal Craft Aesthetics:** Preserves the vibrant obsidian contrast, luminous emerald brand energy, color-coded scannability, prominent `Chat` / `Guide` header pills, and unmistakable card action buttons (`Transactions` + `+ Add Entry`) across all 5 rich themes.
- **Asymmetric Overview Bento (`OverviewScreen.kt`):** Pairs the **Wealth Spotlight** (`Net Worth`, sparkline, and 4 color-coded breakdown wells: `Cash`, `Holdings`, `Card Due`, `Loans`) side-by-side with a live **Cycle Pulse** card (`CyclePaceGaugeRing`, `Left to spend`, progress bar, and `Safe today` well) on desktop (stacked cleanly on mobile), eliminating the duplicate 4-card KPI row below and keeping more content above the fold.
- **Smart Navigation Chrome & Live Badges (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Adds a sleek inline Cycle Pulse pill (`Dec • 11d • ₹1.5k/d`) directly into the desktop top bar on secondary tabs (reclaiming 44px of vertical space on `Holdings`, `Ledger`, and `Accounts` while keeping `TourTarget.CYCLE_STRIP` mounted); adds live amber badge counts/dots for `Upcoming Due` and pending sync queue items; and adds a 1-click **`Themes`** shortcut in the expanded desktop sidebar footer (`220.dp`).
- **2-Column Cycle Bento & Inline Category Share Bars (`CycleBudgetScreen.kt`):** Splits the Cycle hero into a wide stats/actions card alongside a dedicated `CYCLE PACE` gauge card on desktop, and adds proportional inline horizontal share bars inside **Spending by Category** rows.
- **3-Column Holdings Hero & Weight Bars (`HoldingsScreen.kt`):** Upgrades the portfolio hero with **`INVESTED` | `TOTAL RETURNS` | `TODAY`** (showing live 1-day P&L and %), and adds inline portfolio weight bars inside every holding card.
- **Refined Accounts & Ledger UX (`AccountsPlanningScreen.kt`, `LedgerScreen.kt`):** Adds live due-date countdown pills (`7d` / `Xd late`) on Credit Cards and crisp hairline dividers above Bank/Loan action footers; upgrades the Ledger summary bar to a 4-well semantic bento strip (`ENTRIES`, `SPENT`, `EARNED`, `NET`).

## [v12.0.0] - 2026-12-26

### Crystal Craft Visual Overhaul — Screenshot-Verified (`versionCode 108`)
- **Integrated Mobile Dock `+` Action (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Moved the floating `+` quick-add button cleanly beside the mobile floating pill dock (`[ Dock | (+) ]`), completely eliminating FAB overlap over `Upcoming Due` / `Cash Wallet` / `Ledger` buttons across every mobile screen while keeping `TourTarget.ADD_BUTTON` mounted.
- **Overhauled Transaction Entry Sheet (`TransactionDialogs.kt`):** Added an animated 3-segment semantic control (`Expense` / `Income` / `Transfer`), moved `Target Bal ▾` beside the `AMOUNT & MATH` eyebrow, placed `+ Manage` inline beside `Sub-Category`, added specular `0.85.dp` gradient dialog border + `18.dp` elevation, top hairline footer divider, and full-pill `Save Entry` button (`p.onColor(p.accentCyan)`).
- **Overhauled Chat Assistant (`ChatAssistantDialog.kt`):** Added glowing gradient AI badge, open emerald-washed welcome card (`"Ask or log anything offline"`), asymmetric tail-rounded bubbles (`18/18/4/18` vs `18/18/18/4`), and a floating pill composer bar (`RoundedCornerShape(100.dp)`) with integrated circular Send button.
- **Live Theme Thumbnails & Guide Polish (`EntityAndUtilityDialogs.kt`, `UserGuideDialog.kt`):** Replaced plain overlapping color dots in `ThemePickerDialog` with mini live UI card previews showing each theme's real canvas, header, card, and accent bar; cleaned up remaining `+ Loan / Receivable` jargon in `UserGuideDialog`.
- **Pixel-Audited Fixes (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `LedgerScreen.kt`, `AccountsPlanningScreen.kt`):** Made Overview hero pills & Quick Actions single-line scrollable on mobile (zero orphan wraps) and shortened Card Due KPI subtitle (`Gross … • Paid …`); fixed Ledger desktop scrollbar overlapping date totals (`end = 12.dp`) and replaced `7 txs` / `Exp:` / `In:` with `entries` / `Spent:` / `Earned:`; merged Cycle hero badges/actions into one clean row with consistent precision; removed nested bordered KPI boxes inside the Holdings hero (`INVESTED | TOTAL RETURNS`); compacted Accounts desktop toolbar (eliminating the stretched full-width search bar); and tightened Bank/Loan action layout.

## [v11.0.0] - 2026-12-24

### Modern Vault, Wallet & Keypad Overhaul (`versionCode 107`)
- **Aurora Vault Lock Screen (`SecurityAndPeerDialogs.kt`):** Upgraded `PinLockGate` with a dual-corner ambient aurora backdrop, glowing gradient vault lock ring (`62.dp`), elevated frosted card surface, and specular border gradient.
- **Tactile Calculator Keypad (`AppCalculatorKeyboard.kt`):** Redesigned keycaps with elevated `p.bgCard` digit keys, tonal `p.bgPill` operator keys, `0.7.dp` hairline borders, `12.dp` dock shadow on mobile, and `p.onColor(p.accentCyan)` on the `=` submit key.
- **Accounts Wallet & Progress Rings (`AccountsPlanningScreen.kt`):** Wrapped section tabs inside an animated segmented capsule track, upgraded Credit Cards to metallic gradient wallet faces with radial accent sheen, and added animated `CompactProgressRing` gauges to **Financial Goals** (`46.dp`) and **Annual Insurance Shield** (`50.dp`).
- **Editorial Receipt Inspector & Charts (`LedgerRowAndInspector.kt`, `FinMngrCharts.kt`):** Redesigned the desktop Transaction Inspector with a `44.dp` header badge, `TRANSACTION DETAILS` eyebrow, `26.sp` hero amount, and `0.6.dp` divider; refined `RangePillRow` border (`0.8.dp`) and contrast (`p.onColor(p.accentCyan)`).

## [v10.0.0] - 2026-12-23

### Studio Glass & Spatial Precision Overhaul (`versionCode 106`)
- **Adaptive Expanded Desktop Sidebar (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Wide screens (`>= 960dp`) now render a sleek `214.dp` Linear/Mercury-style sidebar with brand header, full-width pill **`+ Quick Add`**, horizontal icon+label nav rows with an active left indicator bar, and a footer with **`Search  Ctrl+K`** keycap badge and **`Categories`**. Medium (`720–959dp`) keeps the compact `86.dp` rail.
- **Specular Glass Borders & Editorial KPI Cards (`FinMngrTheme.kt`, `FinMngrComponents.kt`):** Upgraded all card borders to subtle vertical specular gradients (`0.85.dp` top-lit glass sheen) and redesigned `MetricKpiCard` with uppercase tracked `10.sp` eyebrow labels and bolder `19.sp` figures.
- **Grouped Ledger Date-Stacks & Reminders (`LedgerScreen.kt`, `LedgerRowAndInspector.kt`, `OverviewScreen.kt`):** Grouped Ledger transactions by date using seamless stacked corners (`16.dp` outer / `4.dp` inner, `2.dp` hairline gap) while keeping full `SwipeToDismissBox` swipe-to-delete and swipe-to-repeat gestures intact; grouped `Upcoming Due` reminders into a single continuous `GroupedCardContainer(tone = CardTone.AMBER)` with `0.6.dp` inset hairlines.
- **Tonal Top Bar, Chat Contrast & Spatial Tab Transitions (`FinMngrChrome.kt`, `ChatAssistantDialog.kt`, `FinMngrApp.kt`):** Softened top-bar `Chat` and `Guide` pills to calm frosted `0.8.dp` borders, applied `p.onColor(p.accentCyan)` on the Chat draft `Save` button, and upgraded `Crossfade` to spatial `AnimatedContent` (`fadeIn + slideInVertically` / `fadeOut`).

## [v9.0.0] - 2026-12-23

### Flagship Visual Overhaul (`versionCode 105`)
- **Floating Pill Navigation Dock (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Replaced the flat full-width mobile bottom bar with a floating glass pill dock (`RoundedCornerShape(100.dp)`, hairline border, shadow elevation, animated active tab pill) while keeping every `TourTarget.*_TAB` anchor intact and increasing mobile list bottom padding to `108.dp`.
- **Signature Ambient Hero Cards (`OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`):** Added subtle radial mesh washes inside the 3 hero cards, bumped Overview Net Worth to `31.sp` (`displaySmall`, `-0.85.sp` tracking) with an embedded **`CycleSpendSparkline`** (`FinMngrCharts.kt`), added an animated **`CyclePaceGaugeRing`** (comparing `% spent` vs `% of cycle days elapsed`) on Cycle, and bumped Holdings valuation to `30.sp`.
- **Category Spending Donut Chart (`FinMngrCharts.kt`, `CycleBudgetScreen.kt`):** Added `CategoryDonutChartCard` showing the top 5 spending categories + *Other* with a center total readout and tap-to-filter legend.
- **Grouped Inset Lists & Editorial Eyebrows (`FinMngrComponents.kt`, `OverviewScreen.kt`, `CycleBudgetScreen.kt`, `LedgerScreen.kt`, `AccountsPlanningScreen.kt`):** Added `GroupedCardContainer`, `GroupedRowDivider` (`0.6.dp` inset hairlines), and tracked uppercase `SectionEyebrow` headings; grouped Recent Activity, Spending by Category, and Past Cycle Budgets into continuous rounded containers; and upgraded the canvas glow to a subtle dual-corner aurora (`FinMngrApp.kt`).

## [v8.11.0] - 2026-12-23

### Design System Polish: Hairline Borders, Tactile Chips & Cycle Spacing (`versionCode 104`)
- **Crisper Neutral Cards (`FinMngrTheme.kt`, `FinMngrComponents.kt`):** Switched neutral `GlassCard` borders from `1.dp borderLuminous` to whisper-thin `0.8.dp p.border` (keeping `borderLuminous` for hover/focus), tightened card corners from `20.dp` → `16.dp` (`EntityBadgeIcon` `11.dp` → `10.dp`), and softened callout tint/border alpha (`0.36f/0.34f` dark, `0.72f/0.26f` light).
- **Tactile `PillChip` Feedback (`FinMngrComponents.kt`):** Added `0.968f` press-scale animation on clickable `PillChip`s (matching `GlassCard`) and refined chip outlines to `0.8.dp`.
- **Cycle Budget Spacing & Plain Labels (`CycleBudgetScreen.kt`):** Added `10.dp` spacing between the 3 hero columns (`Monthly Budget`, `Total Spent`, `Left to Spend`) and updated `"Sub-Category Tracker (vs Past Cycle)"` → `"Spending by Category"` (`"Compared with last cycle"`) and `"Over Past Cycle"` → `"Higher than Last"`.

## [v8.10.0] - 2026-12-22

### Desktop Header, Overflow Menu, Holdings, Ledger & Accounts Polish (`versionCode 103`)
- **Wide Desktop Top Bar (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Replaced the duplicate brand shield, version badge, and Overview Net Worth readout on wide screens (`>= 720dp`) with the active tab title (`Overview`, `Cycle`, `Holdings`, `Ledger`, `Accounts & Planning`) plus a compact `NW` pill on non-Overview tabs.
- **Cleaner `⋮` Overflow Menu (`FinMngrChrome.kt`):** Grouped items with subtle `HorizontalDivider` separators (`Updates & Sync`, `Privacy / Categories / Security`, `Themes`) and removed the duplicate `User Guide & Examples` row (already pinned as the purple **Guide** pill next to `⋮`).
- **Holdings Polish (`HoldingsScreen.kt`):** Moved `Buy / Redeem`, `All MF Trades`, and `Refresh NAV` out of the hero card into a floating Quick Actions row matching `Overview`, and paired `Non-Zero` right beside the search bar so the chip row is purely for sorting.
- **Ledger Top Controls (`LedgerScreen.kt`):** Removed the redundant circular `+` button next to the Ledger search bar (FAB / rail `+ Quick Add` are already visible), matched `Filters ▾` height to the search bar (`40.dp`), and pinned `Bulk Select` cleanly at the right end of the type-filter row so it never scrolls off-screen.
- **Accounts & Planning Polish (`AccountsPlanningScreen.kt`):** Compacted the `Categories` banner into a sleek 1-line strip (preserving `TourTarget.ACCOUNTS_CATEGORIES` and scroll index), fixed the missing `8.dp` gap between `trailingText` and action pills in `SectionHeaderRow` with semantic colors (`rose` for Loans Debt, `amber` for Credit Card Due), added `EntityBadgeIcon(SwapHoriz)` to Loan cards to match all other sections, and aligned Credit Card `Edit` pill colors (`sky`/`blueBg`).
- **Plain-Language Jargon Cleanup (11 files):** Replaced remaining technical terms and abbreviations across `AccountsPlanningScreen`, `OverviewScreen`, `FinMngrChrome`, `HoldingsScreen`, `LedgerScreen`, `LedgerRowAndInspector`, `CardDialogs`, `EntityAndUtilityDialogs`, `TransactionDetailsDialog`, `SecurityAndPeerDialogs`, and `FinMngrDialogsHost`: `Vital Tables` → `Setup`, `Billed+Unb / Paid Pool` → `Billed + Unbilled / Paid`, `Loans & Receivables` → `Loans & Money Owed`, `Receivable` → `Owed to You`, `SIP Tracer` → `Monthly SIPs`, `Goal Corpus / Premiums` → `Saved / Yearly Cost`, `+ Add Tx` → `+ Add Entry`, `+ Loan / Ledger` → `+ Loan`, `LAN Peer Sync` → `Wi-Fi Sync` / `Wi-Fi Device Sync`, `NW` → `Net Worth`, `1D` → `Today`, `u @` → `units @`, `tx` → `entry`/`entries`, `Credit Card Offset` → `Card Impact`, `Balancing Out` → `Balance adjustment`, `Reversal Debit` → `Refund / Reversal`, and raw `#id • DIRTY` → `Waiting to sync` / `Synced`.

## [v8.9.0] - 2026-12-22

### Visual Polish, Cleaner Hierarchy & Calm Glass Cards (`versionCode 102`)
- **Focused Overview Hero & Quick Actions Row (`OverviewScreen.kt`):** Kept Estimated Net Worth (`27.sp`), cycle countdown, summary pills (`Cash`, `Cards`, `Loans`, `Cycle In`), and slim progress bar inside the hero card; moved primary actions (`+ Add Entry`, `MF Trade`, `SIPs`, `Categories`) into a floating Quick Actions row below; dropped the duplicate `App Guide` button; moved `Export CSV` into the `Recent Activity` header next to `Open Ledger →`; and removed the unused `onExportSummaryCsv` parameter on `ReminderRowCard`.
- **Smart Daily Spend Strip (`FinMngrChrome.kt`, `FinMngrApp.kt`):** Smoothly hid the top-bar Daily Spend strip with `AnimatedVisibility` on `Overview` and `Cycle` where the hero cards already display it, freeing vertical breathing room while keeping it mounted whenever `guidedTourActive` is true so tour stop #4 stays anchored.
- **Decluttered Desktop Rail (`FinMngrChrome.kt`):** Kept `BrandMark`, `v8.9.0`, and `+ Quick Add` at the top, placed the 5 primary tabs directly below for `720–800px` laptops, removed duplicate `Chat` and `Guide` buttons from the rail header, and anchored `Command Palette (Ctrl+K)` and `Categories` cleanly at the bottom footer.
- **Calm Flagship-Fintech Card Rhythm (`OverviewScreen.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `LedgerRowAndInspector.kt`):** Switched routine hero, KPI, credit card, SIP, goal, insurance, category-table, and inspector cards to `CardTone.NEUTRAL` glass while reserving glowing tinted borders strictly for real callouts (`Update Ready`, `Start From Scratch`, `ReminderRowCard`, overdue/due-soon credit cards, and over-budget Cycle hero / KPI).

## [v8.8.0] - 2026-12-22

### Full-Project Audit Fixes, Material3 1.13.0, Centralized Config & CI Signing (`versionCode 101`)
- **Centralized Defaults & Privacy (`AppDefaults.kt`, `DesktopSecurity.kt`, `DesktopRepository.kt`, `Main.kt`, `EncryptedCacheHelper.kt`, `SecurityAndPeerDialogs.kt`):** Extracted `DEFAULT_OWNER_EMAIL` and `DEFAULT_GAS_URL` to a single source of truth in `finance-core`, and stopped showing the owner's email address to non-owner users on the sign-in and account cards.
- **Final Jargon & Contrast Fixes (`EntityAndUtilityDialogs.kt`, `UserGuideDialog.kt`, `UserGuideContent.kt`, `GuidedTourTest.kt`, `FinMngrComponents.kt`):** Replaced `"Offline Mutation Queue"` → `"Pending Updates"`, `"orange Q badge"` → `"orange pending badge"`, `"Transfer / DNC"` → `"Transfer"`, `"Log Tx"` → `"Quick Add"`, and hardcoded destructive button `Color.White` → `p.onColor(p.rose)`.
- **Observability & Warning Cleanup (`DesktopSecurity.kt`, `AndroidUiAdapter.kt`):** Added `java.util.logging.Logger` warnings to DPAPI/cache/config catch blocks in `DesktopSecurity.kt` and eliminated all `4` Kotlin warnings in `AndroidUiAdapter.kt`.
- **Material3 `1.13.0` & CI Release Signing (`libs.versions.toml`, `.github/workflows/release.yml`):** Upgraded `org.jetbrains.compose.material3:material3` `1.9.0 → 1.13.0` and wired optional `RELEASE_KEYSTORE_BASE64`, `GOOGLE_WEB_CLIENT_ID`, and `GAS_API_SECRET` GitHub Secrets into `release.yml`.

## [v8.7.0] - 2026-12-22

### Plain-Language UX Clarity & Zero-Jargon Polish (`versionCode 100`)
- **Removed Remaining Jargon & Shorthand:** Replaced `"Optimistic instant save"` → `"Saves instantly on this device"`, `"Transfer / DNC"` → `"Transfer"` (with inline budget-exclusion note), `"Chat Log"` → `"Type in Chat"`, `"Log Tx"` → `"Add Entry"`, `"Unb+Bill / Pay"` → `"Billed+Unb / Paid Pool"`, `"Rem"` → `"Left"`, `"Daily /d"` → `"Safe today /day"`, `"Allocated Budget"` → `"Monthly Budget"`, `"Remainder"` → `"Left to Spend"` / `"Over Budget"`, `"Prev"` → `"Last cycle"`, `"Inv"` → `"Invested"`, `"Surplus"` → `"Saved"` / `"Over by"`, `"CSV"` / `"Summary CSV"` → `"Export CSV"`, `"Cycle: 6th"` → `"Starts: 6th"`, `"1Q"` → `"1 pending"`, `"Select"` → `"Bulk Select"`, and `"30s Tour →"` → `"~1 min Tour →"`.
- **Consistent Labels & Helpful States:** Unified `"Do not Consider"` display labels to `"Transfer / Excluded"` / `"Transfer"` across `LedgerScreen`, `TransactionDetailsDialog`, `LedgerRowAndInspector`, and `ChatAssistantDialog`; added plain-language subtitles to `CREDIT CARD` / `PAYMENT` rows in `AccountsPlanningScreen`; added empty-state cards when `CycleBudgetScreen` category filters return 0 rows; and kept the `OverviewScreen` setup checklist visible until Categories, Bank Account, and Budget are all set.

## [v8.6.0] - 2026-12-22

### Compose Multiplatform Coordinate Migration, Windows Config Cache, Baseline Profile & Warning Cleanup (`versionCode 99`)
- **Explicit Compose Maven Coordinates (`libs.versions.toml`, `build.gradle.kts`):** Replaced all deprecated `compose.*` Gradle DSL aliases across `finance-android/app`, `finance-ui`, and `finance-windows` with explicit `org.jetbrains.compose.*` coordinates (`runtime/foundation/ui/desktop:1.13.0`, `material3:1.9.0`, `desktop-jvm-windows-x64:1.13.0`).
- **Windows Gradle Configuration Cache (`finance-windows/gradle.properties`):** Enabled `org.gradle.configuration-cache=true`, `org.gradle.parallel=true`, and `org.gradle.caching=true` to match Android.
- **Expanded ART Baseline Profile (`baseline-prof.txt`):** Added `v8.x` hot paths (`FinMngrMainViewModel`, `FinanceRepositorySyncApplier`, `Money`, `DriveSyncEngine`, `OfflineChatEngine`, `FinMngrChromeKt`, `FinMngrIcons`).
- **Zero Warnings in Core / UI / Windows & Modern `tokenCred.email`:** Replaced deprecated `GoogleIdTokenCredential.id` with `email.ifBlank { uniqueId }` in `GoogleAuthManager.kt` and eliminated all Kotlin 2.5 warnings across `finance-core`, `finance-ui`, and `finance-windows` plus `GoogleAuthManager.kt`, `AutoSyncReceiver.kt`, `BackgroundSyncWorker.kt`, `BackgroundSyncManager.kt`, `FinMngrRoomDatabase.kt`, `InsurancePolicy.kt`, and `SipHelper.kt`.

## [v8.5.0] - 2026-12-22

### Toolchain Upgrade, Modern AuthorizationClient & Windows Taskbar Icon Refresh (`versionCode 98`)
- **Cleared All Remaining Lint Hints (`gradle-wrapper.properties`, `libs.versions.toml`):** Upgraded Gradle wrapper `9.6.0` → `9.9.4`, `androidx.biometric:biometric` `1.1.0` → `1.4.0`, and `com.google.android.gms:play-services-auth` `20.7.0` → `22.0.0`.
- **Modern Google Auth (`GoogleAuthManager.kt`, `MainActivity.kt`, `FinMngrMainViewModel.kt`, tests):** Completely removed legacy `GoogleSignIn` / `GoogleSignInAccount` / `GoogleSignInClient` (removed in `play-services-auth:22.0.0`). Now uses Credential Manager (`androidx.credentials` + `googleid`) when `GOOGLE_WEB_CLIENT_ID` is set in `local.properties`, Android's built-in `AccountManager.newChooseAccountIntent` picker when empty, and Play Services Identity `AuthorizationClient.authorize(...)` with `PendingIntent` consent handling (`StartIntentSenderForResult`) for Google Drive OAuth tokens.
- **Keystore Safety (`.gitignore`):** Added `*.jks` and `*.keystore` so personal release signing keys cannot be committed accidentally.
- **Windows Taskbar & Start Menu Icon Refresh (`package-windows.ps1`):** Fixed shortcut glob matching (`*Finance*Manager*.lnk` instead of `FinanceManager.lnk` without a space) across Start Menu, pinned Taskbar, and Desktop, and cleared stale Explorer icon cache so the new vault-shield `₹` icon displays immediately.

## [v8.4.1] - 2026-12-22

### New Contextual Brand Icon & Logo Across Android, Windows & In-App UI (`versionCode 97`)
- **Contextual Vault-Shield + `₹` Emblem:** Replaced the generic purple-cyan arrow icon with a minimalist obsidian (`#060B0F`) vault-shield emblem featuring an emerald-to-teal rim, subtle diagonal wealth facet, and crisp white-to-mint Indian Rupee (`₹`) symbol across every surface.
- **Android Adaptive, Monochrome & Notification Icons:** Regenerated all `15` `mipmap-*` WebP icons (`57,248` bytes total), updated `ic_launcher_background.xml` to `#060B0F`, added a dedicated vector `drawable/ic_finmngr_monochrome.xml` for Android 13+ Material You themed icons, and added `drawable/ic_stat_finmngr.xml` for crisp notification badges in `ReminderNotificationManager.kt`.
- **Windows Taskbar, Tray & Installer Icons:** Regenerated `finance-windows/src/main/resources/logo_finmngr.png` (`256×256`, `40,640` bytes) and multi-resolution `finmngr.ico` (`16, 24, 32, 48, 64, 128, 256` px, `71,843` bytes).
- **In-App `FinMngrBrandMark` (`FinMngrChrome.kt`):** Replaced the flat gradient `"₹"` square in `FinMngrTopBar` and `DesktopNavRail` with a crisp `Canvas`-drawn theme-aware matching shield + diagonal wealth facet + `₹` mark (`0 KB` asset overhead).

## [v8.4.0] - 2026-12-22

### Major Binary Size Reduction & Runtime Optimization (`versionCode 96`)
- **Removed `material-icons-extended` & `material-icons-core` (`36.86 MB` → `113 KB`):** Extracted the exact `51` Material Rounded vector definitions used by the app (`6` auto-mirrored + `45` regular) into `finance-ui/src/commonMain/kotlin/com/samiy/financemanager/ui/icons/FinMngrIcons.kt`, migrated `25` Kotlin files (`0` leftover `material.icons` references), and removed `compose.materialIconsExtended` from `finance-ui` and `finance-windows`.
- **Windows Installer Slimmed by `52%` (`149.9 MB` → `71.9 MB`, Installed `201.8 MB` → `83.1 MB`):** Stripped unused Linux, macOS, and Windows ARM64 binaries from `skiko-awt-runtime-all-0.156.1.jar` (`42.84 MB` → `7.85 MB`), narrowed `--add-modules` to `java.base,java.desktop,java.instrument,java.logging,jdk.crypto.ec,jdk.httpserver,jdk.unsupported`, and added `--compress=2` to JDK 17 `--jlink-options` (`runtime\lib\modules`: `66.69 MB` → `19.28 MB`) in both `package-windows.ps1` and `.github/workflows/release.yml`.
- **Android APK Slimmed by `86.8%` (`28.37 MB` → `3.75 MB`):** Switched published `FinanceManager.apk` to the R8-minified, resource-shrunk, Baseline-Profile-optimized `release` build (falling back to the existing debug keystore when `RELEASE_STORE_FILE` is absent so existing devices upgrade in place seamlessly), converted all `15` launcher `mipmap-*` PNGs to WebP (`-430.5 KB`), added `localeFilters += listOf("en")` and packaging excludes, and tightened `proguard-rules.pro` (`app-release.apk`: `4.68 MB` → `3.75 MB`; `app-debug.apk`: `28.37 MB` → `19.93 MB`).

## [v8.3.0] - 2026-12-22

### Theme Contrast Accessibility, Animated Motion & Refined User Guide / Interactive Tour (`versionCode 95`)
- **WCAG-Safe Dynamic Foreground Contrast (`FinMngrTheme.kt`, dialogs & Ledger):** Added `FinMngrPalette.onColor(fill)` using `Color.luminance()` and replaced `13` hardcoded `Color.Black` / `Color.White` button and chip foreground colors across `CardDialogs`, `EntityAndUtilityDialogs`, `GoalDialogs`, `InsuranceDialogs`, `MfDialogs`, `SipDialogs`, `TransactionDetailsDialog`, `VitalTablesDialogs`, `LedgerRowAndInspector`, and `LedgerScreen` so Light Mode themes (`Frosted Mist`, `Warm Paper`) display crisp white text on deep semantic accents while Dark Mode themes display dark ink on luminous accents.
- **Smooth Theme & Form Motion (`FinMngrTheme.kt`, `TransactionDialogs.kt`, `AccountsFilterAndThemeTest.kt`):** Added `220ms` `animateColorAsState` transitions across core palette tokens when switching theme presets, added `animateContentSize(tween(180))` to `TransactionFormDialog` so `Target Bal ▾`, Credit Card options, and `More (Cycle / Transfer) ▾` expand smoothly, and added unit tests verifying contrast selection across all 5 theme presets.
- **Refined User Guide & Interactive Spotlight Journey (`UserGuideContent.kt`, `UserGuideDialog.kt`, `SpotlightOverlay.kt`, `USER_GUIDE.md`):** Updated all guide topics and spotlight tour stops to cover `v8.x` features in plain language (full-width calculator with `%`/brackets/4-dec math, `Target Bal ▾` preserving user-selected type, `More (Cycle / Transfer) ▾`, Ledger swipe-to-Repeat / swipe-to-Delete with haptics, `Non-Zero` filter, 5 animated themes, secure PIN entry, and upfront 1-tap updates), added a dedicated `Built-in Calculator & Target Bal ▾` card, added end-to-end Previous/Next topic navigation inside the guide, refined `SpotlightOverlay` with `AnimatedContent` step transitions, `animateContentSize`, `All Topics` quick-access icon, segmented progress bar, and a `Finish Tour` final stop accent, and fixed a stale Windows installer link in `USER_GUIDE.md`.

## [v8.2.0] - 2026-12-21

### Transport Parity, Stability Audit & Warning Cleanup (`versionCode 94`)
- **Windows Transport Parity (`DesktopRepository.kt`, `OkHttpGasClient.kt`):** Unified all Windows and Android HTTP calls onto `HttpDefaults.NO_CACHE_HEADERS`, `HttpDefaults.JSON_CONTENT_TYPE`, and `HttpDefaults.HEADER_API_SECRET` on POSTs, and removed OkHttp 5 unnecessary `body?.string()` safe calls.
- **Compose Stability & Lazy List Audit (`FinMngrUiModels.kt`, `screens/*.kt`):** Verified all `17` `Ui*` snapshot models are `@Immutable`/`@Stable` and all `LazyColumn` feeds supply stable `key` + `contentType`.
- **Compiler & Test Warning Cleanup (`DriveSyncEngine.kt`, `DriveSyncEngineTest.kt`, `ReminderNotificationManager.kt`, `FinMngrUiRobolectricTest.kt`, `FinMngrFragmentsAndDialogsRobolectricTest.kt`, `LedgerScreen.kt`, `Main.kt`):** Cleared deprecated `Locale("en", "IN")`, unnecessary safe-call/non-null assertions, and unused `runCatching` return-value warnings.

## [v8.1.0] - 2026-12-21

### Data Safety, Concurrency, Universal Expressions, Tests, CI & Smaller Windows Runtime (`versionCode 93`)
- **Room Schema Export & Safe Migrations (`FinMngrRoomDatabase.kt`, `build.gradle.kts`):** Enabled `exportSchema = true` with KSP `room.schemaLocation` and replaced destructive blanket fallback with `fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2)` so `v3+` upgrades never wipe local data silently.
- **Thread-Safe Dates, Modern Locales & Observability (`OptimisticDatabaseMutator.kt`, `PlanningRepositoryDelegate.kt`, `ReminderNotificationManager.kt`, `BudgetWidgetProvider.kt`, `FinanceCoreMath.kt`, `EncryptedCacheHelper.kt`):** Replaced `SimpleDateFormat` with `FinanceCoreMath.todayIstString()`, replaced deprecated `Locale("en", "IN")` with `Locale.forLanguageTag("en-IN")`, and added `Log.w` logging to Keystore/SharedPreferences catch blocks.
- **Shared HTTP Defaults & Cancellable Lock Hook (`HttpDefaults.kt`, `OkHttpGasClient.kt`, `DesktopRepository.kt`, `DriveSyncEngine.kt`):** Unified connection pool, timeouts, no-cache headers, and `X-Api-Secret` POST header across Android and Windows; exposed `DriveSyncEngine.lockPollSleeper` for non-blocking/testable lock polling.
- **Universal Expression Previews & UTF-8 Repair:** Wired `AmountExpressionPreview` and `FinanceCoreMath.evaluateAmountExpression` into Card, SIP, Goal, Policy, Account, Loan, and Budget dialogs, and repaired Win-1252 UTF-8 encoding artifacts across the `v8.0.0` split files (`0` remaining).
- **Further Decompositions:** Split `TransactionDialogs.kt` → `ObsidianTextField.kt` + `TransactionDetailsDialog.kt`, and `LedgerScreen.kt` → `LedgerRowAndInspector.kt`.
- **Tests, CI & Trimmed Windows Installer:** Added `DesktopSecurityAndUpdaterTest.kt` and `QueueParityAndMoneyTest.kt`, added Windows `jpackage --type exe` installer publishing to `.github/workflows/release.yml`, added `.github/dependabot.yml`, and configured `jdeps`-backed `--add-modules` in `package-windows.ps1`.

## [v8.0.0] - 2026-12-21

### Major UI/UX, Architecture & Technology Modernization (`versionCode 92`)
- **Shared Calculator & Haptics (`AppCalculatorKeyboard.kt`, `TransactionDialogs.kt`, `MfDialogs.kt`, `LedgerScreen.kt`):** Extracted the cursor-tracked calculator keyboard, `AmountExpressionPreview`, and `AmountKeyboardAccessoryBar` into shared `finance-ui/components`, added haptic feedback across calculator keys, PIN pad, swipe gestures, and transaction saves, and wired expression evaluation/previews into Mutual Fund `NAV`, `Amount`, and `Units` inputs.
- **Progressive Disclosure & Modern Secure Fields (`TransactionDialogs.kt`, `SecurityAndPeerDialogs.kt`):** Tucked Destination Transfer and Cycle Override under a collapsible **`More (Cycle / Transfer) ▾`** section (auto-expanded when `Transfer / DNC` or a Destination is set), and replaced all deprecated `PasswordVisualTransformation` usages with `BasicSecureTextField` + `TextFieldState`.
- **Exact Paise `Money` Value Class (`Money.kt`, `FinanceCoreMath.kt`):** Added `Money` (`Long` paise) and migrated `resolveTransactionAmounts` and `resolveTargetBalanceForType` to exact integer arithmetic (100% backward compatible with Room, Drive JSON, and Google Sheets).
- **Modularized Monoliths (excluding `androidscript.gs`):** Split `PlanningDialogs.kt` → `SipDialogs.kt`, `CardDialogs.kt`, `GoalDialogs.kt`, `InsuranceDialogs.kt`, `EntityAndUtilityDialogs.kt`; `UserGuideDialog.kt` → `UserGuideContent.kt`, `SpotlightOverlay.kt`, `UserGuideDialog.kt`; `FinMngrApp.kt` → `FinMngrAppState.kt`, `FinMngrDialogsHost.kt`, `FinMngrApp.kt`; `FinanceRepository.kt` → `FinanceRepositorySyncApplier.kt`; and `Main.kt` → `DesktopAppUpdater.kt`.
- **Lint, Build & Packaging Optimizations:** Fixed Android lint warnings across `EncryptedCacheHelper.kt`, `GoogleAuthManager.kt`, `MainActivity.kt`, `ReminderNotificationManager.kt`, `ThemeManager.kt`, `FinMngrMainViewModel.kt`, and `AndroidManifest.xml` (`UseKtx`, `CredentialManagerMisuse`, `ObsoleteSdkInt`, `AutoboxingStateCreation`, `EmptySuperCall`, `UnusedAttribute`), updated stable AndroidX dependencies in `libs.versions.toml`, enabled `org.gradle.configuration-cache=true`, and added `--jlink-options "--strip-debug --no-header-files --no-man-pages --strip-native-commands"` to `package-windows.ps1`.

## [v7.35.1] - 2026-12-21

### Target Balance Respects User-Selected Transaction Type (`versionCode 91`)
- **User-Selected Transaction Type (`TransactionDialogs.kt`, `FinanceCoreMath.kt`):** Kept the transaction type selector strictly as **`Expense` | `Income` | `Transfer / DNC`** chosen by the user (instead of overriding or auto-switching type), and moved Target Balance into an optional **`Target Bal ▾`** toggle/field right below the type bar.
- **`resolveTargetBalanceForType` (`FinanceCoreMath.kt`, `FinanceCoreMathTest.kt`):** Live-syncs `Debit` / `Credit` amounts from any `Target Balance (₹)` input under your selected type — supporting `Expense` deductions and negative `Expense` debit reversals (when target > current), `Income` additions (validating against negative credits), and `Transfer / DNC` (with full destination transfer support preserved).

## [v7.35] - 2026-12-21

### Target Balance Mode & 4-Decimal Calculator / 2-Decimal Ledger Precision (`versionCode 90`)
- **Target Balance Transaction Mode (`TransactionDialogs.kt`, `FinanceCoreMath.kt`):** Added a **Target Bal** transaction mode in `Log Transaction`. Selecting a Source Bank Account or Loan and entering a target balance (including negative values and inline math expressions) displays the live delta preview (`Deduct ₹… (Auto: Expense)` or `Add ₹… (Auto: Income)`) plus a 1-tap `Current` prefill pill and saves the exact adjustment automatically.
- **4-Decimal Calculator & Editable Inputs (`FinanceCoreMath.kt`, `FinMngrComponents.kt`, `MfDialogs.kt`):** Upgraded `FinanceCoreMath.evaluateAmountExpression` and `formatEditableNumber` to preserve up to **4 decimal places** (`round(x * 10_000) / 10_000`, trailing zeros stripped without scientific notation), and wired expression evaluation into Mutual Fund `NAV`, `Amount`, and `Units` inputs.
- **2-Decimal Ledger Rounding & Negative Allowance Preserved (`FinanceCoreMath.kt`, `FinanceCoreMathTest.kt`):** `resolveTransactionAmounts` and `resolveTargetBalanceTransaction` round final Ledger debit/credit amounts to **up to 2 decimal places**, while keeping negative `Expense` reversals/adjustments allowed (`Income` and `Do not Consider` still reject negative inputs).

## [v7.34.4] - 2026-12-21

### Edge-to-Edge Full-Width Mobile Calculator, Cursor Movement & Percentage (`%`) Math (`versionCode 89`)
- **Full-Width Docked App Calculator (`TransactionDialogs.kt`):** On mobile touch devices, the In-App Calculator Keyboard now docks full screen width across the bottom edge (`C ( ) % ⌫`, `7 8 9 ÷ ÷2`, `4 5 6 × 00`, `1 2 3 − +`, `0 . = / Done →`), without needing or showing a Phone Keyboard option for amount inputs (`Description / Notes` still opens the standard phone keyboard cleanly).
- **Live Cursor Tracking (`TransactionDialogs.kt`, `FinMngrUiModelsTest.kt`):** Upgraded Debit/Credit inputs to `TextFieldValue` (`applyAmountMathTokenWithCursor`) so typing, inserting mid-expression, backspacing, or evaluating moves the cursor cleanly at every keystroke.
- **Brackets, Implicit Multiplication & Percentage (`%`) Math (`FinanceCoreMath.kt`, `FinanceCoreMathTest.kt`):** Added `%` support (`50% = 0.5`, `1000+18% = 1180`, `1000-20% = 800`, `(500+500)*18% = 180`) and implicit bracket multiplication (`2(450+50) = 1000`).

## [v7.34.3] - 2026-12-21

### Ergonomic 50dp Calculator Keys & Simplified `Calculator | Phone KB` Switch (`versionCode 88`)
- **Streamlined `Calculator | Phone KB` Switcher (`TransactionDialogs.kt`):** Replaced multiple scattered `fx` / `123` / `Calc Pad` / `App Calc KB` / `System KB` pills with one clear two-tab `Calculator | Phone KB` toggle bar (plus a single matching field toggle icon) so users never see confusing duplicate labels.
- **Full-Sized Mobile Calculator Keys (`TransactionDialogs.kt`):** Enlarged `InlineCalcPad` keys from `36.dp` (`13.sp`) to comfortable thumb-sized `50.dp` keys (`18.sp` bold) with `12.dp` rounded keycaps, `6.dp` spacing, wider `0.96f` mobile dialog width, and a `46.dp` glowing `= Apply` button.

## [v7.34.2] - 2026-12-21

### In-App Calculator Keyboard Mode Without Opening System Keyboard (`versionCode 87`)
- **In-App Calculator Keyboard (`TransactionDialogs.kt`, `PlatformInteractions.kt`):** Added `InterceptPlatformTextInput` support (`isMobileTouchPlatform`) on Debit/Credit inputs so tapping the Calculator icon or **App Calc KB** hides the mobile system keyboard and keeps it suppressed when tapping or switching between Debit and Credit, while displaying the built-in calculator pad (`0–9`, `.`, `+`, `−`, `×`, `÷`, `÷2`, `(`, `)`, `⌫`, `C`, `=`) and a 1-tap **System KB** button to switch back anytime. Focusing `Description / Notes` automatically re-enables the standard system keyboard.

## [v7.34.1] - 2026-12-21

### Windows JVM Launch Fix, Ledger Swipe Overlap Fix & Cycle Header Wrap (`versionCode 86`)
- **Windows Compose `1.13.0` Runtime JAR Fix (`finance-windows/build.gradle.kts`, `package-windows.ps1`):** Prevented the 4.9 KB `org.jetbrains.compose.runtime` wrapper JARs (`runtime-desktop-1.13.0.jar`, `runtime-saveable-desktop-1.13.0.jar`) from colliding with and overwriting the real `androidx.compose.runtime` JARs during `installDist` by prefixing JetBrains runtime wrappers as `jb-*`, and cleared `$InstallDir` before installing fresh `app-image` binaries so `FinanceManager.exe` launches cleanly with zero `NoClassDefFoundError`.
- **Ledger Swipe Overlap & Cycle Header Wrap (`LedgerScreen.kt`, `CycleBudgetScreen.kt`):** Gated `SwipeToDismissBox`'s `backgroundContent` to render only when `dismissDirection != SwipeToDismissBoxValue.Settled` so "Repeat Today" / "Delete" backgrounds never bleed behind translucent ledger cards at rest, and moved Cycle Budget action pills into a wrapping `FlowRow` below the cycle title so narrow mobile screens never squeeze or overlap text.

## [v7.34] - 2026-12-21

### Keyboard Math Accessory + Calc Pad, Ledger Swipe/Batch Mode, CSV Exports, Conditional Drive Skip & Major Toolchain Upgrade (`versionCode 85`)
- **Keyboard Math Bar (`+ − × ÷ ÷2 ( ) =`), `123 ↔ fx` Mode & Collapsible Calc Pad (`TransactionDialogs.kt`):** Added a pinned keyboard accessory math strip (`+`, `−`, `×`, `÷`, `÷2`, `(`, `)`, `=`) above the mobile keyboard via `imePadding()`, a `123 ↔ fx` keyboard switcher (`KeyboardType.Decimal` ↔ `KeyboardType.Ascii`), and a collapsible 4×5 **Calc Pad** for 1-handed calculations directly inside Debit/Credit inputs. Added unit tests in `FinMngrUiModelsTest`.
- **Ledger Swipe Gestures & Batch Selection (`LedgerScreen.kt`, `FinMngrUiModels.kt`, `AndroidUiAdapter.kt`, `DesktopUiAdapter.kt`, `FinMngrApp.kt`):** Wrapped ledger rows in Material 3 `SwipeToDismissBox` (swipe right to Repeat Today, swipe left to Delete with instant UNDO) plus a `Select` multi-select batch toolbar (`All`, `Clear`, `CSV`, and 2-step `Delete (N)` via `onBatchDeleteTransactions`).
- **Cycle & Overview 1-Tap CSV Export (`CycleBudgetScreen.kt`, `OverviewScreen.kt`, `FinMngrApp.kt`):** Added 1-tap `CSV` export in Cycle & Budget (active cycle + sub-category comparisons + historical cycles) and `Summary CSV` on Overview (Net Worth, accounts, loans, credit cards, and holdings).
- **Drive Conditional Skip Optimization (`DriveSyncEngine.kt`, `EncryptedCacheHelper.kt`, `FinanceRepository.kt`, `DesktopSecurity.kt`, `DesktopRepository.kt`, `DriveSyncEngineTest.kt`):** Added `lastKnownRemoteModifiedTime` + `lastKnownBundleDigest` short-circuiting so background/poll syncs (`forceUpload = false`) skip distributed lock files and full bundle downloads whenever both local and remote states are unchanged.
- **Project Cleanup & Major Stack Upgrades (`libs.versions.toml`, `gradle-wrapper.properties`, `finance-windows/settings.gradle.kts`, `finance-ui/build.gradle.kts`, `finance-android/*`):** Upgraded to Gradle `9.6.0`, AGP `9.5.3` (built-in Kotlin on `:app`, `com.android.kotlin.multiplatform.library` on `:finance-ui`), Kotlin `2.5.0`, Compose Multiplatform `1.13.0`, KSP `2.3.16`, Hilt `2.61`, Room `2.8.5`, OkHttp `5.5.1`, Kotlinx Serialization `1.13.0`, Kotlinx Coroutines `1.11.0`, JNA `5.19.1`, Robolectric `4.18.1`, `compileSdk = release(37) { minorApiLevel = 1 }`, and `targetSdk = 36`. Removed dead `finance-android/variables.gradle` and `finance-ui/android-config.gradle`, unified Windows/Core/UI onto the shared `libs.versions.toml` catalog, and auto-redirected OneDrive build directories to `%LOCALAPPDATA%`.

## [v7.33] - 2026-12-21

### Fast 1-Handed Transaction Entry, Pay Card Bill Shortcut, Searchable Popups & Persistent Non-Zero Filter (`versionCode 84`)
- **Inline Math & Frequent Sources in `TransactionFormDialog` (`FinanceCoreMath.kt`, `TransactionDialogs.kt`):** Added recursive-descent arithmetic parsing (`FinanceCoreMath.evaluateAmountExpression`, wired into `resolveTransactionAmounts`) with quick `+ − × ÷ ÷2` operator chips and live `= ₹X (Apply)` badges, 1-tap top-4 frequent Bank & Loan source pills, and `Ctrl+Enter` / IME `Done` keyboard submission.
- **1-Tap `Pay Bill` Card Shortcut (`AccountsPlanningScreen.kt`, `FinMngrApp.kt`):** Added a **Pay Bill** pill on billed credit cards (`billedAmount > 0`) that pre-fills a `Transfer / DNC` draft from the top-balance bank to `CREDIT CARD` tagged with that card and **Billed** (`offsetUnbilled = false`) impact.
- **Searchable Entity Transaction Popups (`PlanningDialogs.kt`, `LedgerScreen.kt`, `FinMngrApp.kt`):** Removed the 80-row slice limit in `AccountTransactionsDialog`, `LoanTransactionsDialog`, and `CardTransactionsDialog`, added live inline transaction filtering (`150` visible rows), `Out` / `In` totals strips, and 1-tap **Open in Ledger →** deep linking (`requestedSourceFilter` / card search).
- **Persisted `Non-Zero` Filter & Row-Level `Repeat` (`AccountsPlanningScreen.kt`, `LedgerScreen.kt`, `ThemeManager.kt`, `DesktopSecurity.kt`):** Persisted `nonZeroAccountsOnly` across restarts on Android and Windows (`Accounts`), and added a 1-tap **Repeat** icon right on each `TransactionLedgerRow`.
- **Dynamic Context Starters (`ChatAssistantDialog.kt`):** Offline Chat now surfaces upcoming due cards and insurance policy reminders right in the initial starter chips alongside `"Choose theme"`.
- **Versioning & Docs:** Bumped Android (`7.33`, `versionCode 84`) and Windows (`7.33`) across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`51`, including new `FinanceCoreMathTest` expression tests), `finance-ui` (`15` desktop + `:finance-ui:testDebugUnitTest`), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 84`, `versionName "7.33"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,528,734` bytes) and [Windows installer (`FinanceManager.exe`)](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,559,616` bytes) updated in place.

---

## [v7.32] - 2026-12-21

### Non-Zero Filter & Search Across Accounts/Loans/Cards, 5-Theme Appearance Studio & UI/UX Modernization (`versionCode 83`)
- **Non-Zero Filter & Live Quick Search in Accounts (`AccountsPlanningScreen.kt`):** Added a persistent **Non-Zero** filter toggle pill (hiding `₹0` Bank Accounts, Loans & Receivables, and Credit Cards with `≤ ₹0.01` balance), live `filtered/total` count badges, a clickable `"Hiding X banks, Y loans, Z cards with ₹0 • Show all ×"` status pill, interactive filtered empty states, and a debounced inline search bar filtering across Banks, Loans, Cards, SIPs, Goals, and Insurance while preserving Guided Tour scroll targets.
- **Curated 5-Theme Appearance Studio (`FinMngrTheme.kt`, `PlanningDialogs.kt`, `FinMngrChrome.kt`, `ThemeManager.kt`, `DesktopSecurity.kt`, `WindowsTitleBarTheme.kt`):** Added 5 full palettes—**AMOLED Obsidian**, **Midnight Sapphire**, **Carbon Amethyst** (Dark), **Frosted Mist**, and **Warm Paper** (Light)—with prebuilt `FinMngrCardStyles`, smooth `animateColorAsState` canvas & header transitions, visual swatch `ThemePickerDialog` via **`⋮` → Themes**, Command Palette (`Ctrl+K`), or Chat (`"choose theme"`), per-polarity persistence on Android & Windows, palette-matched Google Account modals, and native Windows DWM titlebar RGB matching.
- **Holdings, Ledger & Overview Enhancements (`HoldingsScreen.kt`, `LedgerScreen.kt`, `OverviewScreen.kt`, `UserGuideDialog.kt`):** Added a **Non-Zero** active-only filter in Holdings, live **Net cashflow** (`Net: +/-₹...`) and floating 1-tap **`↑ Top`** scroll jump in Ledger, a **Cycle Income (`Cycle In +₹...`)** pill on Overview linking to Ledger, plus updated User Guide tips.
- **Versioning & Docs:** Bumped Android (`7.32`, `versionCode 83`) and Windows (`7.32`) across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md` (linking to public Drive installer `1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr`).
- **Verification:** `finance-core` (`50`), `finance-ui` (`15` desktop + `:finance-ui:testDebugUnitTest`, including new `AccountsFilterAndThemeTest`), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 83`, `versionName "7.32"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,508,254` bytes) and [Windows installer (`FinanceManager.exe`)](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,518,656` bytes) updated in place.

---

## [v7.28] - 2026-12-15

### Scrollable Guide Layout, Exact Button-Level Tour Pointers & Refined Themes (`versionCode 79`)
- **Fixed Clipping & Scrollability in User Guide (`UserGuideDialog.kt`):** Constrained dialog height cleanly with `BoxWithConstraints`, replaced the horizontally clipped `LazyRow` of topic chips with a wrapping `FlowRow` so every topic tab stays visible, reset list scroll to top (`scrollToItem(0)`) on topic changes, gave cards flexible height (`Modifier.weight(1f, fill = false)`), added a `HorizontalDivider` and `PlatformLazyListScrollbar`, and tightened `GuidedTourOverlay` cutout padding (`4.dp`).
- **Exact Button-Level Spotlight Pointers (`TourAnchors.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `FinMngrApp.kt`):** Added `ACCOUNTS_BANK_TX`, `ACCOUNTS_LOAN_TX`, and `ACCOUNTS_CARD_TX` targets and attached tour anchors directly onto the exact interactive buttons—`Manage Categories`, `+ Account`, `+ Loan / Ledger`, `+ Add Card`, `+ Add SIP`, `+ Add Goal`, `+ Add Policy`, `Set Budget` (`% used` for owners), and `+ Add Tx` on the first Bank/Loan/Card row—instead of pointing to full-width section headers.
- **Theme Modernization (`FinMngrTheme.kt`):** Deepened `ObsidianDarkPalette` (`#050508` canvas, `#0E0F14` cards, `#161822` elevated secondary surface, `#353A50` luminous border, `#00E6A8` Aurora Emerald) and `MistLightPalette` (`#F3F7FC` frosted slate canvas), with richer `buildCardStyles` directional washes and `1.dp` luminous borders.
- Bump Android (`7.28`, `versionCode 79`) and Windows (`7.28`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`50`), `finance-ui` (`13` desktop + `:finance-ui:testDebugUnitTest`, including `GuidedTourTest`), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 79`, `versionName "7.28"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,459,102` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,408,064` bytes) updated in place.

---

## [v7.27] - 2026-12-15

### Full Section-Level Spotlight Tour Launched Upfront Once Per User (`versionCode 78`)
- **Upfront Spotlight Tour Once Per User (`FinMngrApp.kt`, `UserGuideDialog.kt`):** First-time signed-in users (`!hasSeenUserGuide`) now automatically launch into the live interactive **Spotlight Tour** (`modal.startTour(..., guideMandatoryPending = true)`) upfront instead of only a static dialog, stepping across every real button and screen section (`Got It!` completion saves `hasSeenUserGuide` per user account), while **All Topics** / the visible purple **Guide** book button open `UserGuideDialog` with dedicated plain-language guides and 1-tap **Try in Chat** examples.
- **Full Section-Level Anchors Across Accounts & Cycle (`TourAnchors.kt`, `FinMngrChrome.kt`, `CycleBudgetScreen.kt`, `AccountsPlanningScreen.kt`):** Added `GUIDE_BUTTON`, `CYCLE_ACTIONS`, `ACCOUNTS_CATEGORIES`, `ACCOUNTS_BANKS`, `ACCOUNTS_LOANS`, `ACCOUNTS_CARDS`, `ACCOUNTS_SIPS`, `ACCOUNTS_GOALS`, and `ACCOUNTS_INSURANCE` targets with automatic `PlanningSection` switching and `LazyColumn` scroll-into-view (`requestedScrollTarget`) so the tour expands to **`16` stops** for standalone/non-owner users (`17` with `Holdings`) highlighting **Categories**, **Bank Accounts (`+ Account`)**, **Loans & Receivables (`+ Loan / Ledger`)**, **Credit Cards (`+ Add Card`)**, **SIP Tracer (`+ Add SIP`)**, **Financial Goals (`+ Add Goal`)**, and **Insurance Policies (`+ Add Policy`)**, alongside **Cycle Date & Budget**, **Overview**, **Chat**, **Quick `+`**, **Ledger**, **Account Pill**, **Visible Guide Button**, and **`⋮` Menu**.
- Bump Android (`7.27`, `versionCode 78`) and Windows (`7.27`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`50`), `finance-ui` (`13` desktop + `:finance-ui:testDebugUnitTest`, including `GuidedTourTest`), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 78`, `versionName "7.27"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,455,006` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,403,968` bytes) updated in place.

---

## [v7.26] - 2026-12-15

### GitHub API Update Fallback & Honest Network Error Reporting (`versionCode 77`)
- **GitHub API Fallback & Honest Error Surfacing (`AppUpdateChecker.kt`, `MainActivity.kt`, `Main.kt`):** Added `DEFAULT_API_MANIFEST_URL` (`api.github.com/repos/.../contents/version.json?ref=master` with `Accept: application/vnd.github.raw`) as an automatic fallback whenever `raw.githubusercontent.com` hits Fastly CDN cache lag (`max-age=300`) or mobile carrier blocks; replaced `.getOrNull()` exception swallowing in `MainActivity` and `Main` so manual update checks report the actual connection error instead of falsely displaying `"You're on the latest version"`.
- Bump Android (`7.26`, `versionCode 77`) and Windows (`7.26`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md` (with `v7.26` EXE installer uploaded to Drive so existing `v7.25` installs can test live auto-update).
- **Verification:** `finance-core` (`50`), `finance-ui` (`13` desktop + `:finance-ui:testDebugUnitTest`), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 77`, `versionName "7.26"`) and Windows `.exe` installer (`FinanceManager-7.26.exe`) built.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,446,814` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,395,776` bytes) updated in place.

---

## [v7.25] - 2026-12-15

### Automatic Upfront App Update Popup & Foreground Resume/Retry Checks (`versionCode 76`)
- **Upfront App Update Dialog Across All Tabs (`AppUpdateDialog.kt`, `FinMngrApp.kt`):** Instead of only showing an inline banner inside the scrollable Overview tab (and waiting for manual `Check for Updates`), a **New Update Available** dialog (`AppUpdateDialog`) now automatically pops upfront on top of whichever tab the user is on as soon as an update is detected (waiting cleanly if a mandatory first-time welcome guide is still open), featuring release notes, live download `%` progress bar, Windows SmartScreen note, **Open Download Page** fallback on error, and 1-tap **Update Now** install (tapping **Later** closes the popup while keeping the Overview card & `⋮` dot active).
- **Reliable Auto-Check on Launch, Retry & Foreground Resume (`AppUpdateChecker.kt`, `MainActivity.kt`, `Main.kt`):** Disabled HTTP cache reuse (`useCaches = false`, `Pragma: no-cache`), added a 5-second cold-start retry if the first check finds nothing (handles slow network startup), added Android `Lifecycle.Event.ON_RESUME` foreground checks (throttled to 10-minute intervals when no update is queued), and added 15-minute periodic background checks on Windows.
- Bump Android (`7.25`, `versionCode 76`) and Windows (`7.25`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`50`), `finance-ui` (`13` desktop + Android debug suite), `finance-windows` (`16`), and `finance-android` (`40`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 76`, `versionName "7.25"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,446,814` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,395,776` bytes) updated in place.

---

## [v7.24] - 2026-12-15

### Mandatory Per-User Upfront Guide, Visible Android Guide Button & Full Personalized Tour (`versionCode 75`)
- **Full Account-Personalized Spotlight Tour & Guide (`TourAnchors.kt`, `UserGuideDialog.kt`, `FinMngrApp.kt`):** Added `OVERVIEW_TAB`, `AUTH_BUTTON`, `CYCLE_STRIP`, and `HOLDINGS_TAB` anchors alongside `CHAT_BUTTON`, `ADD_BUTTON`, `CYCLE_TAB`, `LEDGER_TAB`, `ACCOUNTS_TAB`, and `MENU_BUTTON`, and replaced the static 6-step tour with `buildGuidedTourSteps(...)` covering every visible feature tailored to the user's mode (`10` stops including `Holdings` & Master Sheet/Queue guidance for `sheetSyncEnabled` owners; `9` stops without `Holdings` featuring in-app `+ Bank Account`/`+ Loan`, customizable Cycle Date, and optional Drive Backup vs LAN Peer Sync guidance for standalone users), interactive step-jump dots, `TourTarget`-based guide deep links, and dynamic `Holdings` topic visibility.
- **Mandatory Once-Per-User Upfront Welcome (`EncryptedCacheHelper.kt`, `FinMngrMainViewModel.kt`, `MainActivity.kt`, `DesktopSecurity.kt`, `Main.kt`, `FinMngrUiModels.kt`, `FinMngrApp.kt`):** First-time signed-in users automatically receive `UserGuideDialog` upfront in mandatory welcome mode (`isMandatoryWelcome = true` / `hasSeenUserGuide` scoped per-account by email hash) with an explicit `"I Understand, Open App →"` completion action or full step-by-step tour completion; afterward it never auto-interrupts that account again while new accounts on the same device still see it once.
- **Direct Visible Top-Bar Guide Button (`FinMngrChrome.kt`):** Surfaced a dedicated **Guide** book pill directly on `FinMngrTopBar` next to **Chat** across Android phones (`compactHeader`) and desktop/tablets so the guide is immediately accessible in one tap rather than tucked inside `⋮`.
- Bump Android (`7.24`, `versionCode 75`) and Windows (`7.24`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`50`), `finance-ui` (`13` desktop + Android debug suite including `GuidedTourTest`), `finance-windows` (`16`), and `finance-android` (`40`, including `userGuideSeen` Robolectric account-isolation test) passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`:app`: `0` errors / `30` warnings) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 75`, `versionName "7.24"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,501,633` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,363,008` bytes) updated in place.

---

## [v7.23] - 2026-12-15

### 1-Tap In-App Self-Updater & Element-Pointing Spotlight Tour (`versionCode 74`)
- **1-Tap In-App Self-Updater (`AppUpdateChecker.kt`, `version.json`, `MainActivity.kt`, `Main.kt`, `OverviewScreen.kt`, `FinMngrChrome.kt`, `FinMngrApp.kt`):** Checks `version.json` on startup and on demand (`Check for Updates` in the `⋮` top-bar menu) to notify users with an actionable update banner when a newer release is live, then downloads and installs the update in one tap—streaming the APK via `FileProvider` + `REQUEST_INSTALL_PACKAGES` (`installPermissionLauncher`) on Android and streaming + verifying the `MZ` `.exe` installer and exiting cleanly on Windows.
- **Coordinate-Based Spotlight Tour & Plain-Language User Guide (`TourAnchors.kt`, `UserGuideDialog.kt`):** Replaced the card-only tour with `GuidedTourOverlay` using `BlendMode.Clear` cutouts and triangular pointer arrows anchored directly to live UI controls (`CHAT_BUTTON`, `ADD_BUTTON`, `CYCLE_TAB`, `LEDGER_TAB`, `ACCOUNTS_TAB`, `MENU_BUTTON`), paired with everyday non-technical walkthrough copy across both the tour and `UserGuideDialog`.
- Bump Android (`7.23`, `versionCode 74`) and Windows (`7.23`) versions across `build.gradle.kts`, `package-windows.ps1`, `DesktopUiAdapter.kt`, `DesktopModelsTest.kt`, `version.json`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`50`), `finance-ui` (`10` desktop + `10` Android debug), `finance-windows` (`16`), and `finance-android` (`39`) tests passed (`0` failures, `0` errors, `0` skipped); `lintDebug` (`0` errors in `:app` and `:finance-ui`) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 74`, `versionName "7.23"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,414,046` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,334,336` bytes) updated in place.

---

## [v7.22] - 2026-12-15

### Aurora Obsidian Theme, Continuous Chat Suggestions & In-App User Guide (`versionCode 73`)
- **Whole-Theme Redesign & UI/UX Modernization (`FinMngrTheme.kt`, `FinMngrComponents.kt`, `OverviewScreen.kt`):** Introduced the **Aurora Obsidian** dark palette (`#060608` OLED canvas, `#101015` cards, `#17171F` secondary surfaces, `#333344` luminous borders) and **Alabaster Emerald** light palette (`#F3F6FA` canvas, `#FFFFFF` cards), switching the signature primary accent to high-contrast Aurora Mint/Emerald (`#00E5A3` dark / `#059669` light); refined `buildCardStyles` directional glass washes, `20.dp` `GlassCard` shape, `MetricKpiCard` semantic indicator dots, and `OverviewScreen` Hero Net Worth card with interactive Cash/Cards/Loans pills and an **App Guide** shortcut.
- **Persistent Follow-Up Chat Suggestions (`OfflineChatEngine.kt`, `OfflineChatCommands.kt`, `ChatAssistantDialog.kt`):** Added `OfflineChatEngine.followUpSuggestions` and a scrollable `"Suggested next"` chip strip above the input box after every bot response, keeping tailored 1-tap actions and follow-up queries visible throughout the conversation (plus `"open user guide"` and `"start tour"` voice/text commands).
- **In-App User Guide Center & 6-Step Interactive Tour (`UserGuideDialog.kt`, `FinMngrChrome.kt`, `FinMngrApp.kt`):** Added a tabbed Help Center (`Quick Start`, `Transactions`, `Offline Chat`, `Cycle & Budget`, `Cards, SIPs & Goals`, `Sync & Security`) featuring 1-tap **Try in Offline Chat** pills and **Open <Tab> →** deep links, plus `GuidedTourOverlay` stepping across live screens—accessible from **Overview**, the **`⋮`** top-bar menu, Desktop Nav Rail, and Chat.
- Bump Android (`7.22`, `versionCode 73`) and Windows (`7.22`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`47`, including new `followUpSuggestions` and guide/tour command tests in `OfflineChatEngineTest`), `finance-ui` (`10` desktop / `10` Android tests passed), `finance-android` (`39`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors) and `lintVitalRelease` passed; Android Debug/Release APKs (`versionCode 73`, `versionName "7.22"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,360,314` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,227,840` bytes) updated in place.

---

## [v7.21] - 2026-12-15

### Top Bar Chat Access, Queue Flush Reliability & Expanded Offline Chat (`versionCode 72`)
- **Direct Top-Bar Chat & Triple-Dot Action Menu (`FinMngrChrome.kt`):** Surfaced a direct **Chat** pill button (`Icons.Rounded.AutoAwesome`) on `FinMngrTopBar` across both mobile and desktop viewports, and consolidated Sync Sheet/Drive, Drive & LAN Peer Sync, Privacy Mask, Categories & Vital Tables, Lock App / PIN setup, and Dark/Light Theme into the triple-dot (`MoreVert`) dropdown menu.
- **Queue Flush-Token & Mid-Sync Race Fixes (`SyncProtocol.kt`, `PeerSyncEngine.kt`, `OfflineSyncBridge.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`):**
  - Stamped each staged `dirtyTransactions`, `tombstones`, and `rawActions` item with a unique `mutationId` (`txFlushToken`, `tombstoneFlushToken`, `rawActionFlushToken`) so re-editing an already-synced transaction or repeating identical raw actions (`updateSipStatus`, `markCreditCardPaid`, `upsertBudget`, `updatePolicy`, etc.) is never dropped by prior `flushedSyncIds` during Drive or LAN peer merges.
  - Replaced full-queue wipes (`savePendingState(PendingSyncState())` on desktop and strict state equality rejection on Android `commitFlushedState`) with atomic `SyncProtocol.removeSentItems` and `DesktopRepository.pendingQueueLock` synchronization so tasks staged while a Sheet request is in flight are preserved, and re-applied remaining local pending deltas onto fresh Sheet responses in `FinanceRepository.applyFreshDatabase`, `DesktopRepository.syncAll`, and `DesktopRepository.fetchGetSync`. Also fixed `updateSipStatus` (`targetMonth`/`status`) in `DesktopRepository.applyRawActionToDatabase`.
- **Expanded 100% Offline Chat Capabilities (`OfflineChatModels.kt`, `OfflineChatCommands.kt`, `OfflineChatQueries.kt`, `OfflineChatEngine.kt`, `ChatAssistantDialog.kt`, `FinMngrApp.kt`):** Expanded zero-network on-device chat with confirmation cards (`ChatActionConfirmCard`) covering Delete Transaction, SIP status/advance/add/delete, Credit Card paid/billed/add/update, Goal add/update/progress/delete, Insurance Policy paid (+1 yr)/add, Category add/delete, Bank Account & Loan setup/delete (non-master accounts), Cycle Budget & Start Day, Mutual Fund trade staging (owner account), app controls/navigation (`sync`, `privacy`, `theme`, `lock`, `open <tab/queue/categories/peer sync>`), plus rich local Q&A for holdings, SIPs, goals, insurance, top spending, and recent transactions.
- Bump Android (`7.21`, `versionCode 72`) and Windows (`7.21`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`46`, including new `SyncProtocolTest` & `OfflineChatEngineTest` cases), `finance-ui` (`10` desktop / Android tests passed), `finance-android` (`39`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs (`versionCode 72`, `versionName "7.21"`) and Windows `app-image` + `.exe` installer built and installed.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,302,974` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`128,092,672` bytes) updated in place.

---

## [v7.20] - 2026-12-14

### Queue Discard Persistence & Drive Peer Lock Waiting (`versionCode 71`)
- **Prevent Queue Discard Resurrection & Orphaned Tombstones:** Added `SyncProtocol.removeQueuedItemWithId` (`SyncProtocol.kt`), updated `OfflineSyncBridge` (`discardQueuedItem`, `clearAllQueued`, `stageDeleteTransaction`) and `DesktopRepository` (`discardQueuedItem`, `clearAllQueued`, `stageEditTransaction`, `stageDeleteTransaction`) to record discarded/canceled item IDs (`tx:...`, `tomb:...`, `act:...`) in `flushedSyncIds` so Drive/LAN peer merges never re-insert them; preserved `op = "add"` on edited local desktop transactions (`id <= 1L`); avoided emitting negative-ID tombstones for unsynced local rows; and triggered `scheduleDebouncedDrivePush()` from `FinMngrMainViewModel.bumpQueueVersion()`.
- **Wait Cleanly for Active Peer Drive Updates:** Raised `GoogleDriveSyncClient.DEFAULT_LOCK_WAIT_TIMEOUT_MS` to `55_000L` (`> 45_000L` lock TTL) and `DEFAULT_LOCK_POLL_INTERVAL_MS` to `900L` (`DriveSyncEngine.kt`) so peers wait for an active Drive update to finish before reading and merging/uploading; serialized Android manual Drive sync waiting via `driveSyncInFlight` (`FinMngrMainViewModel.kt`); and exposed `lockWaitTimeoutMs` on `FinanceRepository.syncWithGoogleDriveBlocking` so `AutoSyncReceiver` stays bounded at `5_000L` ms.
- Bump Android (`7.20`, `versionCode 71`) and Windows (`7.20`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`42`, including new `SyncProtocolTest` & `DriveSyncEngineTest` cases), `finance-ui` (`10` desktop / `10` Android), `finance-android` (`39`, including 2 new `OfflineSyncBridgeRoomTest` cases), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs (`versionCode 71`, `versionName "7.20"`) and Windows `app-image` + `.exe` installer built, installed, and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,233,342` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,961,600` bytes) updated in place.

---

## [v7.19] - 2026-12-14

### 100% Offline Private Chat Assistant (`versionCode 70`)
- **Pure On-Device Chat Parser & Local Q&A (`OfflineChatEngine.kt`):** Added zero-network natural-language parsing in `finance-core` supporting amounts (`k`/`lakh`/inline `1800/2` splits and `+` sums), flexible/relative dates (`today`, `yesterday`, `dd/MM`), `Expense` / `Income` / `Do not Consider` classification, credit-card billed vs unbilled tagging, transfer destination pairing, and `FinanceCoreMath.suggestSubCategory` inference—plus read-only local Q&A for cycle budget, bank balances, card dues, net worth, and category spend (respecting Privacy Mode).
- **Private Chat UI & Entry Points (`ChatAssistantDialog.kt`, `FinMngrApp.kt`, `FinMngrChrome.kt`, `TransactionDialogs.kt`, `PlanningDialogs.kt`):** Added a shared `100% Offline • Zero data leaves device` chat assistant dialog across Android and Windows with starter prompt chips, inline `TxDraft` confirmation cards (**Save**, **Edit in Form** with full draft pre-fill, **Dismiss**), 1-tap source disambiguation chips, volatile session history cleared on lock/sign-out, and quick access from Top Bar, Desktop Rail, Command Palette, and Log Transaction.
- Bump Android (`7.19`, `versionCode 70`) and Windows (`7.19`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`40`, including `8` new `OfflineChatEngineTest` cases), `finance-ui` (`10` desktop / `10` Android), `finance-android` (`37`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs (`versionCode 70`, `versionName "7.19"`) and Windows `app-image` + `.exe` installer built, installed, and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,229,242` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,961,600` bytes) updated in place.

---

## [v7.18] - 2026-12-14

### True Carbon-Black Dark Mode & Cross-Platform Chrome Alignment (`versionCode 69`)
- **Pure Neutral Carbon-Black Dark Theme (`FinMngrTheme.kt`):** Replaced navy-tinted dark slate surfaces with neutral matte carbon black (`#09090B` `bgCanvas`, `#0E0E11` `bgSidebar`, `#141418` `bgCard`, `#1B1B21` `bgCardSecondary`, `#222229` `bgPill`), crisp zinc dividers/text (`#24242B` `border`, `#32323C` `borderLuminous`, `#F4F4F6` `textPrimary`, `#A1A1AA` `textSecondary`), and refined `buildCardStyles` top sheen + restrained dark KPI washes (`tintAlpha = 0.42f`).
- **UI Chrome, Search & Ambient Polish:** Removed `FinMngrTopBar` 4-sided border in favor of a seamless bottom hairline divider (`FinMngrChrome.kt`), dialed back dark ambient radial glow (`FinMngrApp.kt`), updated `FinMngrSearchField` (`bgCardSecondary` + `borderLuminous`) and resting `PillChip` hairline borders (`FinMngrComponents.kt`).
- **Native Platform Theme Sync:** Aligned Android `values-night/colors.xml` + `MainActivity.kt` account dialog and Windows `WindowsTitleBarTheme.kt` + `Main.kt` account dialog to pure carbon-black colors (`#09090B` / `#0D0D10` / `#141418`).
- Bump Android (`7.18`, `versionCode 69`) and Windows (`7.18`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`32`), `finance-ui` (`10` desktop / `10` Android), `finance-android` (`37`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs (`versionCode 69`, `versionName "7.18"`) and Windows `app-image` + `.exe` installer built, installed, and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,155,514` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,805,952` bytes) updated in place.

---

## [v7.17] - 2026-12-14

### Theme Refresh, Chrome Polish & Responsive Accounts Grid (`versionCode 68`)
- **Midnight Slate & Clean Mist Palettes (`FinMngrTheme.kt`):** Refreshed `ObsidianDarkPalette` surfaces (`#0A0E16` canvas, `#0D121D` sidebar, `#131926` cards) and `MistLightPalette` (`#FFFFFF` cards over `#EEF2F8` canvas with `#4F46E5` Indigo accent), strengthened `buildCardStyles` sheen, and tightened `FinMngrTypography` hierarchy.
- **Navigation Chrome, Backdrop Glow & Toast/Empty-State Polish:** Added horizontal gradient backdrop to `FinMngrTopBar`, hairline dividers on `MobileBottomBar` and `p.bgSidebar`-backed `DesktopNavRail` (`FinMngrChrome.kt`), centered `EmptyStatePanel` typography (`FinMngrComponents.kt`), and added a cached `drawWithCache` radial glow backdrop plus semantic Toast/Undo icons in `FinMngrApp.kt`.
- **Responsive 2-Column Accounts & Planning Grid (`AccountsPlanningScreen.kt`):** Extracted `LazyListScope.adaptiveSectionItems` to arrange Bank Accounts, Loans, Credit Cards, SIPs, Goals, and Insurance cards in height-matched (`IntrinsicSize.Max`) 2-column grids on wide screens (`maxWidth >= 860.dp`) while preserving single-column layout on mobile.
- Bump Android (`7.17`, `versionCode 68`) and Windows (`7.17`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`32`), `finance-ui` (`10` desktop / `10` Android), `finance-android` (`37`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs (`versionCode 68`, `versionName "7.17"`) and Windows `app-image` + `.exe` installer built, installed, and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,155,514` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,805,952` bytes) updated in place.

---

## [v7.16] - 2026-12-14

### Interactive UI Modernizations & Off-Thread Chart Optimization (`versionCode 67`)
- **Modernized Interactive Primitives:** Added hover border illumination and spring press scale feedback (`0.992f`) on clickable `GlassCard`s, replaced `AnimatedLinearProgressBar` with a pill-rounded gradient fill bar, and added smooth color/border animations to `PillChip`.
- **Chart Off-Thread Math & Zero-Allocation Scrubbing:** Moved `DailyTrajectoryChartCard` transaction aggregation onto `produceState` + `Dispatchers.Default`, extracted shared `Modifier.chartScrubGestures`, and pre-measured chart tooltips outside `onDrawBehind`.
- **Holdings, Overview & Accounts Upgrades:** Added debounced search, sort chips (`Value ↓ | Returns ↓ | ROI % ↓ | 1D ↓ | Default`), `ROI %` badges, portfolio weight (`% wt`), and `1D %` on `HoldingsScreen`; added an inline active-cycle progress bar in `OverviewScreen`'s Net Worth card; and added live pill counts, Credit Card Billed vs Unbilled utilization bars + status badges, and empty-state prompts across `AccountsPlanningScreen`.
- Bump Android (`7.16`, `versionCode 67`) and Windows (`7.16`) versions across Gradle, packaging script, `DesktopUiMapper`, `DesktopModelsTest`, `README.md`, and `USER_GUIDE.md`.
- **Verification:** `finance-core` (`32`), `finance-ui` (`10` desktop/Android shared), `finance-android` (`37`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors); Android Debug/Release APKs and Windows `app-image` + `.exe` installer built and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,151,418` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,822,336` bytes) updated in place.

---

## [v7.15] - 2026-12-14

### Streamlined UX, Smart Auto-Focus & Ledger Deep-Linking (`versionCode 66`)
- **Shared Auto-Focus & Keyboard Ergonomics:** Added a shared `withFrameNanos`-timed `rememberAutoFocusRequester` helper across forms, pickers, and dialogs so users can type immediately upon opening without polling delays. Updated `SearchablePickerField` and `CommandPaletteDialog` to auto-focus search and select/run the top match on `Enter`.
- **Streamlined Log Transaction & Repeat Support:** Auto-focused the primary amount field (`Debit` or `Credit`), added 1-tap frequent sub-category chips, combined `Paid From` (`Bank Account | Loan / Card`), collapsed `Destination / Transfer` (`Transfer To`) and `Cycle` overrides by default, and added a **Repeat** action in Transaction Details and the Ledger Inspector.
- **Cycle → Ledger Deep-Linking:** Added `All | Non-Zero | Over Past Cycle` tracker filters on the Cycle screen and tap-through from any Sub-Category Tracker or Historical Cycle Budget card straight into a pre-filtered Ledger view.
- **Ledger Quick Pills & Keyboard Scroll-Follow:** Added 1-tap `All | Expense | Income | Transfer` filter pills below search and auto-scrolled the Ledger list to follow `Up`/`Down` arrow selection on desktop.
- **Mobile Top Bar & Onboarding Copy:** Moved secondary mobile header actions (`Lock / Set PIN`, `Categories`, `Theme`) into a compact overflow menu (restoring 1-tap PIN access on narrow screens), refined the mobile account badge, and updated the Start From Scratch copy to reflect optional Google Drive backup.
- Bump Android (`7.15`, `versionCode 66`) and Windows (`7.15`) versions across Gradle, packaging script, `DesktopUiMapper`, README, and User Guide.
- **Verification:** `finance-core` (`32`), `finance-ui` (`10` desktop/Android shared), `finance-android` (`37`), `finance-windows` (`16`) tests passed (`0` failures); `lintDebug` (`0` errors, `28` warnings); Android Debug/Release APKs and Windows `app-image` + `.exe` installer built and launch-verified.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,135,034` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,789,568` bytes) updated in place.

---

## [v7.14] - 2026-12-11

### Destination Rows Use Do Not Consider (`versionCode 65`)
- Always save the destination-side row as `Do not Consider`, with reversed credit/debit, so destination movements do not count as a second income or expense.
- Display the destination-side transaction type in transaction details and the Ledger inspector.
- Add a standalone end-user guide with restricted Sheets-access, installation, sync, and reset instructions.
- Bump Android and Windows app versions to `7.14` (`versionCode 65`).
- **Verification:** Android unit tests and lint; Windows/shared UI checks and installer packaging.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) (`23,094,074` bytes) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) (`127,711,744` bytes) are replaced in place.

---

## [v7.13] - 2026-12-11

### Source/Destination Transactions and Independent Credit-Card Tagging (`versionCode 64`)
- Require exactly one transaction source (bank account or loan); allow an optional destination with the same account/loan exclusivity.
- Save a selected destination as a second ordinary transaction row, reversing the debit/credit and Expense/Income sides without changing the Google Sheet schema.
- Pair the rows by sync ID and present them as one transaction in Android and Windows; paired edits, deletes, undo, and restore operate on both rows.
- Apply tagged-credit-card selection and billed/unbilled impact independently to source and destination when that side uses the `CREDIT CARD` loan.
- Bump Android and Windows app versions to `7.13` (`versionCode 64`).
- **Verification:** Android unit tests and lint; Windows/shared UI checks and packaging.
- **Artifacts:** Stable public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) files are replaced in place.

---

## [v7.12] - 2026-12-10

### Reverse MF Trade Effects on the Correct Holding (`versionCode 63`)
- Select the matching scheme, savings bucket, and platform when reversing a deleted trade, even when other holdings share the scheme.
- Process valid trades when Folio Number is blank, matching the add-trade form's optional folio behavior.
- Normalize the processed marker case-insensitively so completed trades are consistently reversed.
- Restore the spreadsheet menu action for recalculating mutual-fund invested values.
- Align Android and Windows versions at `7.12`.
- **Verification:** Android app tests, Windows/shared UI tests, and Apps Script matcher check.
- **Artifacts:** Public [Android APK](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) and [Windows installer](https://drive.google.com/uc?export=download&id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr) downloads; the same Drive files are replaced for future releases.

---

## [v7.11] - 2026-12-10

### Preserve Savings Bucket When Adding MF Trades (`versionCode 62`)
- Carry the selected savings bucket from holding-filtered history into the add-trade form.
- Match a scheme holding using that bucket when possible, instead of defaulting to another holding for the same scheme.
- Preserve a bucket selected by the user when changing the scheme.
- Align Android and Windows versions at `7.11`.
- **Verification:** Android shared UI/app tests and Windows/shared UI tests.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,085,882` bytes); Windows installer `Finance Manager-7.11.exe` (`127,699,456` bytes) stored beside the APK.

---

## [v7.10] - 2026-12-10

### Preselect Holding Filters in MF History (`versionCode 61`)
- Opening trade history from a holding now preselects its fund category, savings-bucket subcategory, and scheme.
- Lock those filters in the holding-specific history view; the general MF history view remains editable.
- Keep the holding filter context in the shared UI across Android and Windows.
- **Verification:** Android shared UI/app tests and Windows/shared UI tests.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,454,726` bytes); Windows installer `Finance Manager-7.10.exe` (`127,695,360` bytes) stored beside the APK.

---

## [v7.9] - 2026-12-10

### Make Scheme-Opened MF History Filters Editable (`versionCode 60`)
- Reset category, savings-bucket subcategory, and transaction-type filters when the selected holding scheme changes, preventing stale filters from carrying over.
- Add a visible **Clear filters** action that also clears the preselected scheme; the scheme picker remains editable.
- Constrain the history dialog to the available viewport width to avoid clipped filter controls on narrow windows.
- Align Android and Windows package/header versions at `7.9`.
- **Verification:** Android shared UI/app tests and Windows/shared UI tests.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,081,782` bytes); Windows installer `Finance Manager-7.9.exe` (`127,691,264` bytes).

---

## [v7.8] - 2026-12-10

### Correct MF Savings-Bucket Filtering and Compact Filter Layout (`versionCode 59`)
- Filter mutual fund transaction subcategories by the transaction's savings-bucket `subCategory` values (for example, Emergency Mutual Fund and Credit Mutual Fund), not the fund's Small Cap/Large Cap classification.
- Keep category and subcategory filters editable when transaction history is opened with a scheme preselected; use a compact three-column filter row on wider dialogs and a responsive stacked layout on narrow screens.
- Align Android and Windows package/header versions at `7.8`.
- **Verification:** Android shared UI/app tests and Windows/shared UI tests and packaging.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,081,782` bytes); Windows installer `Finance Manager-7.8.exe` (`127,691,264` bytes).

---

## [v7.7] - 2026-12-10

### Mutual Fund Trade Filters and Synchronized Release Artifacts (`versionCode 58`)
- Added mutual fund trade-history filters for fund category, fund subcategory, scheme, and buy/redeem type.
- Kept Android and Windows package/app-header versions aligned at `7.7`.
- **Verification:** Android app and shared UI tests; shared UI and Windows desktop unit tests; Windows installer packaging.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,077,686` bytes); Windows installer `Finance Manager-7.7.exe` (`127,687,168` bytes).

---

## [v7.6] - 2026-12-09

### Aligned Android & Windows Version and Category-Bound Subcategories (`versionCode 57`)
- Removed the Android-only global subcategory fallback, which exposed Google-Sheet-specific options to accounts without configured categories.
- The Add Transaction picker now receives subcategories only from actual category groups, preserving each subcategory's parent category; users with no categories can create one instead of seeing orphaned defaults.
- Added mutual fund trade-history filters for fund category, fund subcategory, and scheme, alongside the existing buy/redeem filter.
- Aligned the Windows package and in-app version display with Android `7.6`; both apps show their version in the header.
- **Verification:** Focused Android UI and transaction dialog Robolectric tests, shared UI and Windows desktop unit tests, and Windows packaging checks passed.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,069,494` bytes; Android `7.6`, version code `57`); Windows installer `Finance Manager-7.6.exe`.

---

## [v7.5] - 2026-12-09

### Account-Safe Switching & Stale Sync Isolation (`v7.5` / `versionCode 56`)
- Bound the active Android repository database to its Google account; account changes and sign-out replace or clear the in-memory state, and the budget widget is refreshed to avoid displaying the previous account's values.
- Added active-account checks around asynchronous cache hydration, Sheet/Drive/peer sync application, local mutation staging, UI callbacks, and Room queue/cache writes so results from a prior account cannot be displayed or persisted for the newly selected account.
- Protected in-flight batch flushes from clearing mutations staged while the network request was running.
- **Verification:** Android `assembleDebug` and `assembleRelease`, the focused account-switch queue test, and Windows `check`, `installDist`, `jpackage --type app-image`, and `jpackage --type exe` completed successfully.
- **Artifacts:** Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,069,498` bytes), R8 release APK (`5,083,972` bytes), Windows installer `Finance Manager-7.5.exe` (`127,674,880` bytes), installed launcher (`549,376` bytes).

---

## [v7.4] - 2026-12-08

### Optional Google Drive Sync, Non-Owner Queue UI Cleanup & Drive Delta Compaction (`v7.4` / `versionCode 55`)
- **Non-Owner Sheet Queue UI Removal (`FinMngrChrome.kt`, `FinMngrApp.kt`, `MainActivity.kt`, `Main.kt`, `AndroidUiAdapter.kt`):**
  - Hid the amber `"XQ"` queue badge in `FinMngrTopBar` and `QueueInspectorDialog` when `!sheetSyncEnabled`, passed empty displayed queue items for non-Sheet accounts, and updated Android save/update toasts from `"(queued)"` to `"Added transaction"` / `"Updated transaction"`.
- **Optional Google Drive Sync Toggle for Non-`samiyasti@gmail.com` Users (`EncryptedCacheHelper.kt`, `DesktopSecurity.kt`, `FinMngrMainViewModel.kt`, `MainActivity.kt`, `Main.kt`, `BackgroundSyncWorker.kt`, `AutoSyncReceiver.kt`, `SecurityAndPeerDialogs.kt`, `PlanningDialogs.kt`):**
  - Added per-account `isDriveSyncEnabled` / `setDriveSyncEnabled` defaulting to **`false` (OFF)** for all non-owner accounts and **`true` (ON)** for `samiyasti@gmail.com`.
  - Exposed an interactive **Google Drive Backup & Sync** `Switch` inside both the Google Account modal and `PeerSyncDialog`; when OFF, launch, 45s periodic, 1.5s debounced, `BackgroundSyncWorker`, and `AutoSyncReceiver` Drive syncs do not run, tray/command-palette/top-bar Drive Sync triggers stay hidden, and local workspace reset completes offline without contacting Drive. When toggled ON, the top-bar Sync icon & `F5` / `"Sync Google Drive"` trigger Drive Sync with spinner feedback.
- **Safe Drive Delta Compaction (`SyncProtocol.kt`, `PeerSyncEngine.kt`, `DriveSyncEngine.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`):**
  - Added `SyncProtocol.compactSyncedPendingState` (redistribution across `dirtyTransactions`, `tombstones`, and `rawActions` above `maxTotalPending = 60`, keeping newest `20` items) and `PeerSyncBundle.lastCompactedAtMs` + `onPrepareUploadBundle` in `GoogleDriveSyncClient.syncWithGoogleDrive` so active non-Sheet Drive sync accounts keep bounded delta logs without losing multi-device merges (`shouldAdoptPeerBaseDb` adopts newer compacted base snapshots while replaying `localOnlyPendingState`).
- **Verification (`v7.4` / `versionCode 55`):**
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `32` `:finance-core` + `6` `:finance-ui` + `33` `:app` (`71` total, `0` failures, `0` errors, `0` skipped); `lintDebug` reported `0` errors, `28` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `32` `:finance-core` + `6` `:finance-ui` + `14` `finance-windows` (`52` total, `0` failures, `0` errors, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,065,402` bytes), Release R8 APK `app-release-unsigned.apk` (`5,079,876` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v7.3] - 2026-12-08

### Customizable Budget Cycle Start Date for Non-Owner Accounts (`v7.3` / `versionCode 54`)
- **Parameterized Core Cycle & Transaction Bucketing (`FinanceCoreMath.kt`, `OptimisticActionReducer.kt`):**
  - Added `DEFAULT_CYCLE_START_DAY = 6`, `sanitizeCycleStartDay`, `ordinalDay`, `formatCycleWindowLabel`, and `cycleBounds(cycleYear, cycleMonth, cycleStartDay)` supporting custom billing/salary start days `1–28` (`1st` = full calendar month; safely clamped at `28` for February compatibility).
  - Updated `cycleForDate`, `currentIstCycleYear`, `currentIstCycleMonth`, `correctCycleDate`, `computeCycleDaysLeft`, and `isTransactionInCycle` with optional `@JvmOverloads cycleStartDay` so non-Sheet accounts automatically re-bucket previously logged transactions when their cycle start date changes, while keeping `samiyasti@gmail.com` pinned to the `6th-to-5th` live Google Sheet schedule.
  - Added `OptimisticActionParser.parseCycleStartDay` for cross-platform queued/Drive/LAN sync replay.
- **Cross-Platform Budget Cycle Picker & Live Chart/Dialog Sync (`FinMngrUiModels.kt`, `UiSnapshotBuilder.kt`, `VitalTablesDialogs.kt`, `CycleBudgetScreen.kt`, `FinMngrCharts.kt`, `TransactionDialogs.kt`, `FinMngrApp.kt`):**
  - Extended `UiCycleSummary` (`cycleStartDay: Int = 6`) and `BudgetDraft` (`cycleStartDay: Int? = null`).
  - Enhanced `BudgetFormDialog` for non-Sheet accounts (`allowCycleDayChange = allowVitalTableManagement`) with quick presets (`1st (Cal)`, `5th`, `6th`, `10th`, `15th`, `20th`, `25th`), a custom numeric `1–28` input, and a live preview of the resolved cycle window and `dd/MM/yyyy` boundaries.
  - Added an interactive `"Cycle: <day>"` pill chip in `CycleBudgetScreen`, parameterized `DailyTrajectoryChartCard` (`cycleBounds` + window subtitle), and updated `TransactionFormDialog` date auto-tagging to follow `snapshot.currentCycle.cycleStartDay`.
- **Android & Windows Persistence & Calculation Wiring (`FinanceDatabase.kt`, `Transaction.kt`, `CalculationEngine.kt`, `FinanceRepository.kt`, `AndroidUiAdapter.kt`, `DesktopModels.kt`, `DesktopRepository.kt`, `DesktopUiAdapter.kt`):**
  - Added `cycleStartDay` to `FinanceDatabase` and `DesktopDatabase` (persisted via per-account encrypted caches, Drive sync, and LAN Peer Sync) and wired `upsertBudget` / `setCycleBudget` to store and replay `cycleStartDay` for non-`samiyasti@gmail.com` accounts while guarding `isSheetAuthorized` / `isSheetSyncAllowed()`.
  - Updated `CalculationEngine.updateCurrentCycle`, `DesktopUiMapper.toSnapshot`, and Android/Desktop transaction staging to recalculate cycle dates, `daysLeft`, `totalSpend`, `remainder`, and `canSpendPerDay` from `cycleStartDay`.
- **Verification (`v7.3` / `versionCode 54`):**
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `30` `:finance-core` + `6` `:finance-ui` + `32` `:app` (`68` total, `0` failures, `0` errors, `0` skipped); `lintDebug` reported `0` errors, `28` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `30` `:finance-core` + `6` `:finance-ui` + `13` `finance-windows` (`49` total, `0` failures, `0` errors, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,053,110` bytes), Release R8 APK `app-release-unsigned.apk` (`5,071,684` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v7.2] - 2026-12-08

### Category Management Enabled for `samiyasti@gmail.com` (`v7.2` / `versionCode 53`)
- **Unlocked Categories UI Across All Entrypoints (`FinMngrChrome.kt`, `OverviewScreen.kt`, `AccountsPlanningScreen.kt`, `TransactionDialogs.kt`, `PlanningDialogs.kt`):**
  - Enabled the **Categories** button in `FinMngrTopBar`, `DesktopNavRail`, `OverviewScreen`, `AccountsPlanningScreen` (`Category Tables` quick card), `TransactionFormDialog` (`+ Manage Categories` / `+ Create Category` chip), and `CommandPaletteDialog` for **all** signed-in users including `samiyasti@gmail.com` (keeping `+ Add Bank Account`, `+ Add Loan`, and `Set Cycle Budget` vital table structure creation gated to non-Sheet users).
- **Google Apps Script `Category Tables` Sync (`google-apps-script/androidscript.gs`):**
  - Added `addCategory` and `deleteCategory` handlers inside `dispatchDoPostAction(ss, action, data)` writing directly to the `'Category Tables'` sheet (`Category Name`, `SubCategory`) and flushing DB revision state when `samiyasti@gmail.com` syncs queued category changes.
- **Verification (`v7.2` / `versionCode 53`):**
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `29` `:finance-core` + `6` `:finance-ui` + `31` `:app` (`66` total, `0` failures, `0` skipped); `lintDebug` reported `0` errors, `28` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `29` `:finance-core` + `6` `:finance-ui` + `12` `finance-windows` (`47` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,044,922` bytes), Release R8 APK `app-release-unsigned.apk` (`5,067,588` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v7.1] - 2026-12-08

### Account-Gated Holdings Removal for Non-Owner Accounts (`v7.1` / `versionCode 52`)
- **UI & Navigation Gating (`FinMngrChrome.kt`, `FinMngrApp.kt`, `OverviewScreen.kt`, `PlanningDialogs.kt`):**
  - Removed the `Holdings` tab from `MobileBottomBar` and `DesktopNavRail` whenever `sheetSyncEnabled` is `false` (all accounts other than `samiyasti@gmail.com`), and auto-redirected `FinMngrTab.HOLDINGS` to `OVERVIEW`.
  - Hid `"Holdings Value"` KPI card and `"MF Trade"` hero button in `OverviewScreen`, `"Add MF Trade"` / `"Holding: ..."` shortcuts in `CommandPaletteDialog`, empty `"Linked Mutual Fund Buckets"` section in `GoalFormDialog`, and guarded `AddMfTransactionDialog` / `MfHistoryDialog` / `ACTION_ADD_MF` triggers.
- **Snapshot, Repository & Tray Hardening (`AndroidUiAdapter.kt`, `FinanceRepository.kt`, `FinMngrMainViewModel.kt`, `MainActivity.kt`, `DesktopUiAdapter.kt`, `DesktopRepository.kt`, `Main.kt`):**
  - Added `holdingsEnabled` flag to `AndroidUiMapper.toSnapshot` and `DesktopUiMapper.toSnapshot` (passed from `isSheetSyncEnabled` / `sheetSyncEnabled`) to zero out holdings, mutual fund transactions, and savings breakdowns and exclude holdings valuation from `estimatedNetWorth` and goal balances for non-owner accounts.
  - Guarded `addMutualFundTransaction`, `deleteMutualFundTransaction`, and `refreshHoldingsNav` on both Android and Windows (`!isSheetAuthorized` / `!isSheetSyncAllowed()`) and hid `"Refresh Holdings NAV"` in the Windows `Tray` menu for non-owner accounts.
- **Verification (`v7.1` / `versionCode 52`):**
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `29` `:finance-core` + `6` `:finance-ui` + `31` `:app` (`66` total, `0` failures, `0` skipped); `lintDebug` reported `0` errors, `28` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `29` `:finance-core` + `6` `:finance-ui` + `12` `finance-windows` (`47` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,044,922` bytes), Release R8 APK `app-release-unsigned.apk` (`5,067,588` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v7.0] - 2026-12-08

### Architecture Modernization, Security Hardening, Client-Side AMFI NAV Refresh & Lint Cleanup (`v7.0` / `versionCode 51`)
- **Direct Client-Side AMFI / `mfapi.in` Live NAV Valuation (`AmfiNavEngine.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`, `HoldingsScreen.kt`, `MfDialogs.kt`):**
  - Added pure-JVM `AmfiNavEngine` (`NAVOpen.txt` / `NAVAll.txt` parser + `api.mfapi.in` fallback, `recomputeValuation` snapshotting `previousValue` and computing `currentValue`, `returns`, `absReturn`, `oneDayChange`, `oneDayChangePercent`).
  - Added `schemeCode` & `previousValue` fields on `DesktopHolding`, an optional AMFI Scheme Code field in `AddMfTransactionDialog`, and a **`Refresh NAV`** action button on `HoldingsScreen` (via `OkHttpGasClient.getPublicRaw` on Android and `OkHttp` on Windows) so **holdings NAV valuation updates work for non-Sheet / non-GAS accounts without needing Google Apps Script**.
- **Shared Reducer & Compose Stability (`OptimisticActionReducer.kt`, `FinMngrApp.kt`, `FinMngrUiModels.kt`, `compose_stability.conf`):**
  - Extracted `OptimisticActionParser` into `finance-core` to share goal, policy, category, account, loan, budget, SIP, and MF transaction parsing across `FinanceRepository` and `DesktopRepository`, clearing compiler dead-check warnings in `FinanceRepository`.
  - Bundled `FinMngrApp` props into `@Immutable FinMngrHostState` + `@Stable FinMngrHostCallbacks` and added `compose_stability.conf` in `finance-ui` and `finance-android`.
- **Android Modernization, ViewModel & Lint Cleanup (`FinMngrMainViewModel.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `res/`):**
  - Migrated `MainActivity` state, `Handler(Looper)` tickers, biometric prompt checks, inactivity auto-lock, and Google Drive push scheduling into `@HiltViewModel` `FinMngrMainViewModel` with `collectAsStateWithLifecycle()`.
  - Enabled `enableEdgeToEdge()`, dynamic `WindowManager.LayoutParams.FLAG_SECURE` when privacy mask or PIN lock is configured, `android:enableOnBackInvokedCallback="true"`, `data_extraction_rules.xml` / `backup_rules.xml`, and `<monochrome>` adaptive launcher icon layers.
  - Cleared 46 lint warnings (from `74` down to `28`, `0` errors) by removing `37` unused resources, fixing `ManifestOrder`, merging `drawable-v24`/`mipmap-anydpi-v26` (`ObsoleteSdkInt`), removing hardcoded text in `widget_budget.xml`, and enabling `org.gradle.parallel=true` + `org.gradle.caching=true` (`-Xmx3072m`).
- **Windows DPAPI, Metadata Scoping & System Tray (`DesktopSecurity.kt`, `DesktopModels.kt`, `Main.kt`, `package-windows.ps1`):**
  - Wrapped `~/.financemanager/.key` using Windows DPAPI (`Crypt32Util.cryptProtectData` / `cryptUnprotectData` via `jna-platform:5.14.0`) with transparent migration from legacy keys, and scoped `dbRevision`, `lastSheetSyncAtMs`, and `flushedSyncIds` per normalized Google account email hash.
  - Removed redundant `@Transient` annotations on `DesktopTransaction` lazy properties, added Compose Desktop `Tray` menu controls (`Hide to Tray`/`Open`, `Sync Google Drive Now`, `Refresh Holdings NAV`, `Lock Workspace`, `Exit`), and added `-PackageType app-image|msi|exe` parameter to `package-windows.ps1`.
- **Verification (`v7.0` / `versionCode 51`):**
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `29` `:finance-core` + `6` `:finance-ui` + `30` `:app` (`65` total, `0` failures, `0` skipped); `lintDebug` reported `0` errors, `28` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `29` `:finance-core` + `6` `:finance-ui` + `11` `finance-windows` (`46` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,040,826` bytes), Release R8 APK `app-release-unsigned.apk` (`5,063,492` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.9] - 2026-12-08

### Permanent Cross-Device Reset Propagation & Pre-v6.8 Drive Contamination Fix (`v6.9` / `versionCode 50`)
- **Reset-Epoch Propagation (`PeerSyncEngine.kt`, `DriveSyncEngine.kt`, `AppPinAndPeerSyncTest.kt`, `DriveSyncEngineTest.kt`)**:
  - Added `workspaceResetAtMs: SafeLong = 0L` to `PeerSyncBundle` and `resolvedWorkspaceResetAtMs: Long = 0L` to `PeerSyncMergeResult`.
  - Updated `PeerSyncProtocol.mergeBundles` so a newer `workspaceResetAtMs` on either peer adopts the clean reset state and discards older pre-reset database records and pending mutations rather than re-importing them.
  - Added `overwriteRemote: Boolean = false` to `GoogleDriveSyncClient.syncWithGoogleDrive` (preserving account ownership validation) so device + Drive workspace resets overwrite `finmngr_sync_v1.json` directly under lock without calling `applyRemoteAndRebuildLocal`, and updated `shouldUploadMergedBundle` to upload when `rebuilt.workspaceResetAtMs > remoteBundle.workspaceResetAtMs`.
- **Automatic Pre-v6.8 Contamination Sanitizer & Device+Drive Reset (`EncryptedCacheHelper.kt`, `FinanceRepository.kt`, `MainActivity.kt`, `DesktopSecurity.kt`, `DesktopRepository.kt`, `Main.kt`)**:
  - Persisted per-account reset epoch timestamps via `readWorkspaceResetAtMs` / `writeWorkspaceResetAtMs` on Android and Windows (`clearWorkspaceForAccount` bumps and returns the reset timestamp).
  - Added `sanitizeContaminatedPreV68IfNeeded` on Android (`FinanceRepository`) and Windows (`DesktopRepository`) for non-Sheet Google accounts (`!isSheetSyncAllowed`): when `accounts`, `transactions`, `holdings`, and `creditCards` are empty, legacy pre-v6.8 fallback data (legacy policy IDs `438739536`, `2856101499307900`, `C321850816`, `403779399`, `403779398`; `"Health And Life Insurance"` goal at `60000.0`; `"Ishita Loan Repayment"`; or contaminated `385139.11`/`24340.28`/`54550.0` summary totals) is automatically scrubbed and `workspaceResetAtMs` is bumped so clean state pushes cleanly to Drive.
  - Updated `"Reset Device & Drive Workspace (Start Fresh)"` in both Android (`MainActivity.kt`) and Windows (`Main.kt`) account dialogs for non-Sheet users to clear local workspace data and sync with `forceUpload = true, overwriteRemote = true`.
- **Verification (`v6.9` / `versionCode 50`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `26` `:finance-core` (including `8` in `AppPinAndPeerSyncTest` and `7` in `DriveSyncEngineTest`) + `6` `:finance-ui` + `30` `:app` (`62` total, `0` failures, `0` skipped); `lintDebug` reported `0` errors, `74` warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `26` `:finance-core` + `6` `:finance-ui` + `10` `finance-windows` (`42` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,995,653` bytes), Release R8 APK `app-release-unsigned.apk` (`5,040,865` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.8] - 2026-12-08

### Clean Zero-State Isolation, Start-From-Scratch Setup UX & UI Modernizations (`v6.8` / `versionCode 49`)
- **Fixed Legacy Hardcoded Defaults & Cross-Account Cache Bleed (`PortfolioSummary.kt`, `CurrentCycle.kt`, `CalculationEngine.kt`, `EncryptedCacheHelper.kt`, `FinanceRepository.kt`, `OfflineSyncBridge.kt`, `DesktopSecurity.kt`)**:
  - Removed hardcoded personal defaults from `PortfolioSummary` (`385139.11`, `383027.82`, `7303.16`), `CurrentCycle` (`24340.28`, `54550.0`, `"November 2026"`), and `CalculationEngine` (`24340.28` cycle fallback, `54550.0` default budget, hardcoded `createDefaultExpenseTrackerItems`, `createDefaultGoals`, `createDefaultInsurance`).
  - Scoped encrypted cache (`finance_cache_<sha256_24>.enc.json` on Android; `cache_<sha256_24>.enc` & `pending_mutations_<sha256_24>.enc` on Windows) strictly per normalized Google email and cleared Room `TransactionDao` + queues on account switch (`OfflineSyncBridge.clearAllAccountData`).
  - Added `"Reset Local Workspace (Start Fresh)"` in both Android and Windows account dialogs for non-`samiyasti@gmail.com` accounts.
- **Prominent From-Scratch Categories & Workspace Setup (`OverviewScreen.kt`, `FinMngrChrome.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `TransactionDialogs.kt`)**:
  - Added `Categories` quick-action icon button in `FinMngrTopBar` and `DesktopNavRail`, **`Categories`** + **`Start From Scratch — Build Your Workspace`** setup card (`Categories`, `+ Bank Account`, `+ Loan`, `Set Budget`) on `OverviewScreen`, **`Categories`** pill on `CycleBudgetScreen`, elevated **`Categories & Vital Tables`** above filter chips on `AccountsPlanningScreen`, and inline **`+ Create Category`** / **`+ Add Bank Account`** / **`+ Add Loan / Pool`** shortcuts inside `TransactionFormDialog`.
- **UI Optimizations & Modernizations (`finance-ui`)**:
  - Added `LazyColumn` `contentType` parameters across all 5 screens (`OverviewScreen`, `CycleBudgetScreen`, `HoldingsScreen`, `LedgerScreen`, `AccountsPlanningScreen`).
  - Extracted chrome into `FinMngrChrome.kt` and added `PlatformInteractions` (`TooltipArea` + `PointerIcon.Hand` on Windows Desktop), `Crossfade` tab transitions, Material 3 `PullToRefreshBox`, grouped date `stickyHeader` rows in `LedgerScreen`, and desktop keyboard triage (`Up`/`Down`/`Enter`/`Delete`).
- **Verification (`v6.8` / `versionCode 49`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `23` `:finance-core` + `6` `:finance-ui` + `30` `:app` (`59` total, `0` failures, `0` skipped), `lintDebug` passed.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `23` `:finance-core` + `6` `:finance-ui` + `9` `finance-windows` (`38` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,991,557` bytes), Release R8 APK `app-release-unsigned.apk` (`5,040,865` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.7] - 2026-12-08

### Automatic Background Google Drive Sync & Mutual-Exclusion Locking (`v6.7` / `versionCode 48`)
- **Prevent Simultaneous Read/Write Races Across Devices & Threads (`DriveSyncEngine.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`)**:
  - Added per-account in-process `ReentrantLock` serialization in `GoogleDriveSyncClient` plus `driveSyncMutex` in both `FinanceRepository` and `DesktopRepository` so background workers, timers, and UI actions cannot read or write Drive concurrently within the same app process.
  - Implemented cooperative Google Drive `appDataFolder` lease locking (`finmngr_sync_lock_v1.json`, `DriveSyncLock`, `45s` TTL) with deterministic simultaneous creation tie-breaking (`createdTime asc, id asc`), jittered backoff retries, and guaranteed lock cleanup in `finally`, throwing `DriveLockBusyException` if another device still holds an active lock at timeout.
  - Added `If-Match` ETag compare-and-swap on `finmngr_sync_v1.json` updates (`uploadAppDataFile`, `DriveHttpResponse`) with automatic `HTTP 412 Precondition Failed` re-read and re-merge retry (up to 3 attempts), and skipped redundant `PATCH` uploads during periodic background polls when no pending mutations, PIN changes, or DB revisions differ.
- **Automatic Background Drive Sync on Android & Windows (`MainActivity.kt`, `BackgroundSyncWorker.kt`, `AutoSyncReceiver.kt`, `Main.kt`)**:
  - **Android**: Added initial launch silent Drive sync, 60-second foreground polling (`autoDriveSyncHandler`), `1.5s` debounced push after local edits/PIN updates (`databaseVersionFlow` / `onSetPin`), and background WorkManager/AlarmManager sync (`BackgroundSyncWorker`, `AutoSyncReceiver`) for **all signed-in Google accounts** (while keeping Google Sheet sync strictly scoped to `samiyasti@gmail.com`).
  - **Windows Desktop**: Added initial sign-in silent Drive sync, 45-second background polling (`LaunchedEffect(isSignedIn)`), and `1.5s` debounced background push whenever `localWriteSeq` increments (`applyDb`, `onUndoDeleteTx`, `onSetPin`).
- **Dead Resource & Workspace Cleanup (`v6.7`)**:
  - Removed unreferenced legacy pre-Compose View assets (`SearchablePickerHelper.kt` + `SearchablePickerHelperTest.kt`, `40` unused drawables/splash PNGs across `res/drawable*`, `res/color/nav_item_tint.xml`, `res/xml/file_paths.xml`, unused `FileProvider` manifest block, legacy XML view styles, `.vscode/`, and stale in-repo `build/` directories).
- **Verification (`v6.7` / `versionCode 48`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `23` `:finance-core` (including `6` tests in `DriveSyncEngineTest`) + `6` `:finance-ui` + `29` `:app` (`58` total, `0` failures, `0` skipped), `lintDebug` passed.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `23` `:finance-core` + `6` `:finance-ui` + `9` `finance-windows` (`38` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,318,797` bytes), Release R8 APK `app-release-unsigned.apk` (`5,020,385` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.6] - 2026-12-08

### Strict Login-Before-Data Gate & Account-Scoped Security PIN (`v6.6` / `versionCode 47`)
- **Mandatory Google Sign-In Gate on Both Platforms (`finance-windows/.../Main.kt`, `MainActivity.kt`, `FinanceRepository.kt`)**:
  - Updated Windows `Main.kt` to enforce `isAuthorized = isSignedIn` (`signedInEmail.isNotBlank()`), displaying the `Sign In Required` gate before any `PinLockGate` or financial dashboard renders when signed out.
  - Cleared in-memory database snapshots, PIN credentials, unlock state, undo buffers, and keyboard shortcuts on sign-out and account switch across both Windows and Android.
  - Guarded `PeerSyncProtocol.HostServer` (`onBundleExchange` and `setPreviewProvider`) on both platforms so signed-out instances cannot serve or ingest peer sync bundles.
- **Per-Account Encrypted PIN Storage (`EncryptedCacheHelper.kt`, `DesktopSecurity.kt`, `SyncProtocol.kt`, `DesktopRepository.kt`, `FinanceRepository.kt`)**:
  - Exposed `SyncProtocol.sha256Hex` in `:finance-core` and scoped encrypted PIN files by normalized lowercase Google email (`pin_<sha256_24>.enc.json` on Android; `pin_<sha256_24>.enc` on Windows).
  - Blocked `readPinCredential` / `writePinCredential`, `onVerifyPin`, `onSetPin`, and Android `onRequestFingerprintUnlock` when signed out.
  - Added legacy PIN migration (`pin_cred.enc.json` / `pin.enc`) only when `lastAuthEmail` matches the signed-in email, migrating and removing the unscoped legacy file before clearing cache on account switch.
- **Verification (`v6.6` / `versionCode 47`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `20` `:finance-core` + `6` `:finance-ui` + `32` `:app` (`58` total, `0` failures, `0` skipped), `lintDebug` passed.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `20` `:finance-core` + `6` `:finance-ui` + `9` `finance-windows` (`35` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,327,716` bytes), Release R8 APK `app-release-unsigned.apk` (`5,044,208` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.5] - 2026-12-08

### Zero-Config End-User Google Sign-In on Windows (`v6.5` / `versionCode 46`)
- **Build-Time Desktop OAuth Bundling (`finance-windows/build.gradle.kts`, `DesktopSecurity.kt`)**:
  - Reads `WINDOWS_GOOGLE_CLIENT_ID` and `WINDOWS_GOOGLE_CLIENT_SECRET` from git-ignored `finance-android/local.properties` (or `FINMNGR_GOOGLE_CLIENT_*` env vars) into a generated classpath resource (`finmngr-oauth-defaults.properties`) packaged inside `FinanceManagerWindows.jar` / `Finance Manager.exe`.
  - Updated `DesktopSecurity.readGoogleOAuthClientId()` / `readGoogleOAuthClientSecret()` to resolve built-in bundled OAuth defaults seamlessly without requiring end users to configure developer files.
- **Consumer-Friendly Google Account Dialog (`finance-windows/.../Main.kt`)**:
  - Removed the `Desktop OAuth Client ID` and `Client Secret` text fields from the Windows UI so end users simply click **Sign In with Google** (or **Switch Google Account** / **Sync Now via Google Drive**) directly via browser PKCE.
- **Verification (`v6.5` / `versionCode 46`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `20` `:finance-core` + `6` `:finance-ui` + `31` `:app` (`57` total, `0` failures, `0` skipped), `lintDebug` clean.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `20` `:finance-core` + `6` `:finance-ui` + `8` `finance-windows` (`34` total, `0` failures, `0` skipped); `finmngr-oauth-defaults.properties` verified bundled cleanly.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,327,720` bytes), Release R8 APK `app-release-unsigned.apk` (`5,044,204` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.4] - 2026-12-08

### Same-Account Google Drive Sync, Multi-Account Sheet Gating & Vital Tables UI (`v6.4` / `versionCode 45`)
- **Cross-Platform Google Drive `appDataFolder` Sync (`DriveSyncEngine.kt`, `PeerSyncEngine.kt`, `DesktopGoogleAuthManager.kt`, `GoogleAuthManager.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`)**:
  - Built `GoogleDriveSyncClient` in `finance-core` syncing encrypted `PeerSyncBundle` + `PinCredential` via Google Drive's private `appDataFolder` (`finmngr_sync_v1.json`) without touching Google Sheets.
  - Enforces strict same-account identity: checks `/oauth2/v3/userinfo` against the signed-in Google email on both devices and validates `DriveSyncEnvelope.accountEmail` and `PeerSyncBundle.googleAccountEmail` before merging any data.
  - Added browser-based OAuth 2.0 + PKCE loopback login (`127.0.0.1:<port>/callback`) on Windows (`DesktopGoogleAuthManager.kt`, `google_auth.enc`, and `Google Account & Drive Sync` modal in `Main.kt`) and `drive.appdata` OAuth scope / token resolution in Android `GoogleAuthManager.kt`.
- **Multi-Account Isolation & Strict Google Sheet Gating (`MainActivity.kt`, `Main.kt`, `GoogleAuthManager.kt`, `EncryptedCacheHelper.kt`, `DesktopSecurity.kt`)**:
  - Unlocked full app functionality (Transactions, MF, SIPs, Cards, Goals, Policies, PIN/Fingerprint security, LAN P2P sync, and same-account Google Drive sync) for **any signed-in Google email**.
  - Kept Google Sheets sync (`performSyncInternal`, `syncWithGoogleSheets`, `syncSips`, `BackgroundSyncWorker`, `AutoSyncReceiver`, Windows `syncAll`) strictly enabled **only for `samiyasti@gmail.com`**.
  - Added account-switch cache/queue isolation (`resetAccountDataIfEmailChanged` / `resetAccountCacheIfEmailChanged`) so switching emails clears local cached balances/pending mutations from the prior account.
- **Vital `Finance Report` Tables Setup for Non-Sheet Accounts (`VitalTablesDialogs.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `PlanningDialogs.kt`, `FinMngrApp.kt`, `FinMngrUiModels.kt`)**:
  - Kept `samiyasti@gmail.com` limited to its existing Google Sheet operations, while non-`samiyasti@gmail.com` accounts (where Sheet sync is disabled) also gain full CRUD for:
    - **Category Tables** (`Category Name` → `SubCategory` manager dialog)
    - **Bank Accounts** (`Account Opening Balance` structure: Add/Edit/Delete Accounts)
    - **Loans & Receivables** (`Loans Opening Balance` / `Current Loan OutStanding` structure: Name, Opening Balance, Interest Rate %, `IsDebt`)
    - **Monthly Cycle Budget** (`Budget` structure: Year, Month, Budget INR amount via `"Set Budget"` on `CycleBudgetScreen`)
- **Verification (`v6.4` / `versionCode 45`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `20` `:finance-core` (including `3` new tests in `DriveSyncEngineTest`) + `6` `:finance-ui` + `31` `:app` (`57` total, `0` failures, `0` skipped), `lintDebug` clean.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `20` `:finance-core` + `6` `:finance-ui` + `8` `finance-windows` (`34` total, `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,327,720` bytes), Release R8 APK `app-release-unsigned.apk` (`5,044,208` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.3] - 2026-12-08

### Cross-Platform Security (Shared PIN + Fingerprint) & Direct LAN Peer-to-Peer Sync (`v6.3` / `versionCode 44`)
- **Shared App Security PIN & Android Fingerprint Unlock (`AppPinSecurity.kt`, `SecurityAndPeerDialogs.kt`, `BiometricLockHelper.kt`, `MainActivity.kt`, `finance-windows/Main.kt`, `DesktopSecurity.kt`, `EncryptedCacheHelper.kt`)**:
  - Added PBKDF2-HMAC-SHA256 (`65,536` iterations, 16-byte random salt) 4–8 digit `PinCredential` synchronized automatically between Android and Windows via `updatedAtMs` timestamps so changing the PIN on either device updates the peer on next sync.
  - Added a unified fullscreen `PinLockGate` (PIN creation + `"Sync PIN & Data from Peer"` onboarding, keypad + keyboard PIN entry, `"Change PIN"`, manual Lock icon + Command Palette actions) locking both Windows and Android on launch and automatically after **2 minutes** (`120,000 ms`) of inactivity or backgrounding.
  - Updated `BiometricLockHelper.kt` (`canUseFingerprint`, `authenticateFingerprint` with `BIOMETRIC_STRONG` + `"Use PIN"` negative button) so Android unlocks with either Fingerprint or the shared PIN while Windows requires the shared PIN.
- **Direct LAN / Wi-Fi Peer-to-Peer Sync Without Google Sheets (`PeerSyncEngine.kt`, `SyncProtocol.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`, `OfflineSyncBridge.kt`)**:
  - Built `PeerSyncProtocol` (`PeerSyncProtocol.HostServer` over TCP `45890` + UDP LAN broadcast discovery over `45891`) with AES-256-GCM authenticated frames (`FM2P` / `FMP2P1`), 6-digit pairing-code onboarding (`PBKDF2` pairing key), and stored persistent per-device AES-256 shared keys (`peer_keys.enc.json` / `peer_keys.enc`) for 1-click repeat syncs without touching Google Sheets.
  - Added `PeerSyncProtocol.mergeBundles` to merge offline `dirtyTransactions`, `tombstones`, `rawActions`, `flushedSyncIds` suppression (preventing already-pushed Sheet mutations from re-applying across peers), `PinCredential` updates, and local/remote `databaseJson` snapshots via `lastSheetSyncAtMs` without double-applying pending deltas.
  - Added `ACCESS_NETWORK_STATE` and `ACCESS_WIFI_STATE` permissions in `AndroidManifest.xml`, exposed `OfflineSyncBridge.getPendingStateSnapshot` / `replacePendingState`, and added `Peer Sync` (`Icons.Rounded.Devices`) toolbar and Command Palette shortcuts.
- **Clean Hilt DI & Robolectric Sandbox Isolation (`MainActivity.kt`, `FinanceRepository.kt`)**:
  - Replaced manual `FinanceRepository.getInstance(this)` in `MainActivity.kt` with `@Inject lateinit var repository: FinanceRepository` so Hilt's `ApplicationContextModule` is actively consumed, eliminating `Hilt_FinMngrApplication.java` deprecation notes on both Debug and Release builds.
  - Bound `FinanceRepository.getInstance(context)` to `context.applicationContext` identity (matching `FinMngrRoomDatabase.getInstance`) to eliminate cross-test Robolectric singleton leakage.
- **Verification (`v6.3` / `versionCode 44`)**:
  - Android (`:finance-core:test`, `:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `17` `:finance-core` (including `6` new tests in `AppPinAndPeerSyncTest`) + `6` `:finance-ui` + `31` `:app` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, zero Hilt deprecation warnings.
  - Windows (`package-windows.ps1` running `check`, `installDist`, `jpackage`): `17` `:finance-core` + `6` `:finance-ui` + `8` `finance-windows` (`31` total) unit tests passed (`0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,588,941` bytes), Release R8 APK `app-release-unsigned.apk` (`4,974,576` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.2] - 2026-12-08

### 1–144 Hz LTPO/VRR Frame-Budget Optimization & Android Lag Elimination (`v6.2` / `versionCode 43`)
- **Eliminated Tab-Switch & Scroll Jank (`FinMngrApp.kt`, `FinMngrTheme.kt`, `FinMngrComponents.kt`, `LedgerScreen.kt`, all 5 screens)**:
  - Removed `Crossfade` double-screen alpha compositing on tab switches and removed `AnimatedVisibility` height resizing inside `FinMngrTopBar` so `Scaffold` never triggers full-screen `LazyColumn` relayouts when switching tabs.
  - Precomputed and cached `FinMngrCardStyles` (`Brush` + `BorderStroke`) once per theme (`ObsidianDarkCardStyles` / `MistLightCardStyles`), flattened `GlassCard` to a single `Column`, and removed per-card `shadowElevation` RenderNode layers.
  - Removed per-row `SwipeToDismissBox` (`AnchoredDraggableState` + hidden background trees), mass `Modifier.animateItem()` placement animations, `AnimatedContent` net-worth layout churn, and 1-frame `ShimmerPlaceholderCard` flashes on `LedgerScreen` tab switches so active scrolling stays within the `1–144 Hz` (`<= 6.9 ms/frame`) budget while idle states issue zero frame invalidations (allowing LTPO panels to drop cleanly to `1 Hz`).
- **Zero-Allocation Search, Chart Caching & Snapshot Mapping (`FinMngrUiModels.kt`, `UiSnapshotBuilder.kt`, `FinMngrCharts.kt`, `AndroidUiAdapter.kt`, `MainActivity.kt`)**:
  - Replaced per-transaction `by lazy` `searchIndex` wrappers (`2,700+` wrapper allocations per snapshot) with zero-allocation `UiTransaction.matchesQuery(q)` (`String.contains(..., ignoreCase = true)`).
  - Upgraded `CycleBarChartCard` to `Modifier.drawWithCache` + `onDrawBehind` (caching month `TextLayoutResult`s and eliminating per-drag allocations) and switched `DailyTrajectoryChartCard` to single-pass `remember(...)` aggregation to avoid double-draw flicker.
  - Precomputed MF transaction epoch days once before sorting in `AndroidUiMapper.toSnapshot` (`O(N)` date parsing instead of `O(N log N)`), guarded redundant `dbState` / `queueVersionState` updates in `MainActivity.kt`, and left native `1–144 Hz` VRR/LTPO display mode selection unrestricted (`preferredDisplayModeId` unpinned).
- **Deterministic Robolectric Async Test Timing (`FinMngrFragmentsAndDialogsRobolectricTest.kt`)**:
  - Replaced the fixed `250ms` sleep with a bounded callback-completion wait loop before `OfflineSyncBridge.clearAllQueued` so background Room queue writes never bleed into subsequent tests.
- **Verification (`v6.2` / `versionCode 43`)**:
  - Android (`:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `31` `:app` + `6` `:finance-ui` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean.
  - Windows (`package-windows.ps1`): `25` unit tests passed (`11` `:finance-core` + `6` `:finance-ui` + `8` `finance-windows`; `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,114,704` bytes), Release R8 APK `app-release-unsigned.apk` (`4,921,300` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.1] - 2026-12-07

### Shared Compose UI Optimization & Modernization (`v6.1` / `versionCode 42`)
- **Compose Performance & Runtime Optimizations (`FinMngrComponents.kt`, `FinMngrCharts.kt`, `FinMngrUiModels.kt`, `UiSnapshotBuilder.kt`, `FinMngrApp.kt`, all 5 screens & dialogs)**:
  - Replaced index-dependent `LazyColumn` keys with `stableUniqueKeys(...)` (preserving domain identity while safely disambiguating duplicates) and added `Modifier.animateItem()` across `OverviewScreen`, `CycleBudgetScreen`, `HoldingsScreen`, `LedgerScreen`, and `AccountsPlanningScreen`.
  - Moved `DailyTrajectoryChartCard` transaction aggregation onto `produceState` + `Dispatchers.Default`, and upgraded `DailyTrajectoryChartCard` and `HoldingsGrowthChartCard` to `Modifier.drawWithCache` (with cached `TextStyle`s and static axis measurements in `CycleBarChartCard`) for smooth 60–120Hz chart scrubbing.
  - Added lazily computed `UiTransaction.searchIndex` for faster `UiSnapshotBuilder.filterLedgerTransactions` matching and removed the redundant initial synchronous filter pass in `LedgerScreen`.
  - Marked `FinMngrUiActions` `@Stable`, isolated dialog/modal state into `FinMngrModalState` and `FinMngrDialogsHost` in `FinMngrApp.kt`, and removed `IntrinsicSize.Max` around `Canvas` charts in `CycleBudgetScreen.kt`.
- **UI & UX Modernization (`FinMngrTheme.kt`, `FinMngrApp.kt`, `FinMngrCharts.kt`, `OverviewScreen.kt`, `HoldingsScreen.kt`, `LedgerScreen.kt`, `AccountsPlanningScreen.kt`)**:
  - Added `accentBg` and `onAccent` semantic tokens to `FinMngrPalette` (`ObsidianDarkPalette` / `MistLightPalette`) and expanded `FinMngrTypography`, resolving light-mode active indicator/chip contrast.
  - Preserved per-tab scroll and filter state via `rememberSaveableStateHolder()` + `Crossfade` transitions and `rememberSaveable` filters across `HoldingsScreen`, `LedgerScreen`, and `AccountsPlanningScreen`.
  - Collapsed `FinMngrTopBar`'s cycle card into a slim `AnimatedLinearProgressBar` outside `Overview`/`Cycle` tabs, added a 1-click quick-add `SmallFloatingActionButton` to `DesktopNavRail`, and added `FocusRequester` wiring for `Ctrl+F` Ledger search focus.
  - Added `HoldingsAllocationCard` stacked portfolio bucket bar in `HoldingsScreen`, `SwipeToDismissBox` edit/delete gestures on mobile `LedgerScreen` rows, `ShimmerPlaceholderCard` first-sync loading skeletons, `AnimatedContent` net worth privacy transitions, `AnimatedLinearProgressBar` fills, clipped rounded ripples, `minTouchHeight` on interactive `PillChip`s, and `navigationBarsPadding()` across overlays and dialogs.
- **Test Isolation & New Coverage (`FinMngrUiModelsTest.kt`, `FinMngrUiRobolectricTest.kt`)**:
  - Added `stableUniqueKeysPreservesIdentityAndDisambiguatesDuplicates` in `FinMngrUiModelsTest.kt` and cleared `OfflineSyncBridge` before `applyFreshDatabase` in `FinMngrUiRobolectricTest.kt` to prevent cross-test queue leakage.
- **Verification (`v6.1` / `versionCode 42`)**:
  - Android (`:finance-ui:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `31` `:app` + `6` `:finance-ui` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean.
  - Windows (`package-windows.ps1`): `25` unit tests passed (`11` `:finance-core` + `6` `:finance-ui` + `8` `finance-windows`; `0` failures, `0` skipped).
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,118,800` bytes), Release R8 APK `app-release-unsigned.apk` (`4,941,780` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v6.0] - 2026-12-07

### Zero-Gson Modernization, Room Batch Queue, Shared Snapshot Engine & Incremental GAS Append (`v6.0` / `versionCode 41`)
- **Removed Gson Entirely Across `:finance-core`, `:finance-windows`, and `:finance-android`**:
  - Replaced all `Gson`, `GsonBuilder`, `JsonParser`, `@SerializedName`, and `gson:2.11.0` dependencies with compile-time reflection-free `FinanceCoreJson` / `kotlinx.serialization.json` (`1.7.3`) across `SyncProtocol.kt`, `FinanceCoreMath.kt`, `FinanceCoreRollup.kt`, `DesktopRepository.kt`, `OfflineSyncBridge.kt`, `OkHttpGasClient.kt`, `OptimisticDatabaseMutator.kt`, `PlanningRepositoryDelegate.kt`, `CalculationEngine.kt`, `FinanceRepository.kt`, and all `data/model/*.kt` classes.
  - Added `toJsonElement` / `toJsonObject` / `encodeMap` and typed `JsonObject` helpers in `FinanceCoreJson.kt` and removed legacy Gson ProGuard rules.
- **Trimmed Unused Android View Dependencies & Added Jetpack Credential Manager Auth (`libs.versions.toml`, `app/build.gradle.kts`, `GoogleAuthManager.kt`, `MainActivity.kt`)**:
  - Removed unused XML View dependencies (`androidx-recyclerview`, `androidx-cardview`, `androidx-coordinatorlayout`, `androidx-swiperefreshlayout`), while preserving `appcompat`, `material` (`Theme.Material3.DayNight.NoActionBar`), `BiometricPrompt`, and `RELEASE_STORE_*` signing configuration.
  - Added Jetpack Credential Manager (`credentials:1.3.0`, `credentials-play-services-auth:1.3.0`, `googleid:1.1.1`) and optional `GOOGLE_WEB_CLIENT_ID` BuildConfig integration in `GoogleAuthManager` and `MainActivity` (using Credential Manager when `GOOGLE_WEB_CLIENT_ID` is configured and falling back to legacy `GoogleSignIn` otherwise).
- **Consolidated Offline Batch Queue into Room v3 (`FinMngrRoomDatabase.kt`, `BatchSyncStateEntity.kt`, `BatchSyncStateDao.kt`, `OfflineSyncBridge.kt`)**:
  - Migrated `PendingSyncState` storage into Room (`FinMngrRoomDatabase` version `3` with application-scoped instance isolation) on a dedicated single-thread `FinMngr-Room-IO` executor (`runOnRoomThread`), with automatic one-time migration from legacy `EncryptedCacheHelper.readPendingSyncJson`.
- **Shared Cross-Platform Snapshot Builder & Debounced Off-Thread Ledger Search (`UiSnapshotBuilder.kt`, `AndroidUiAdapter.kt`, `DesktopUiAdapter.kt`, `LedgerScreen.kt`)**:
  - Extracted `UiSnapshotBuilder` in `:finance-ui` (`commonMain`) so Android and Windows share `PAYMENT` balance injection, reminder building, cycle resolution, subcategory indexing, and ledger filtering/totals.
  - Added `130ms` search debouncing and background `Dispatchers.Default` filtering/totaling in `LedgerScreen.kt` for smooth typing across 2,700+ transactions.
- **Incremental Chronological Append Fast-Path & Dual-Entity Remainders (`google-apps-script/androidscript.gs`)**:
  - Added `tryPrepareIncrementalAppendRow_` in `addTransaction` for chronological bottom appends outside batch deferrals, populating Debit, NET, Remainder, Category, 6th-to-5th Year/Month, Scanned (`Done`), and Budget row checks in one append without batch-rewriting all rows.
  - Updated `calculateRemainders()` so dual-entity rows (`Account` + `Loans`) maintain counterparty `runningBalances[loan]` alongside primary `runningBalances[account]`.
- **Verification (`v6.0` / `versionCode 41`)**:
  - Added new tests in `SyncProtocolTest.kt`, `UiSnapshotBuilderTest.kt`, and `OfflineSyncBridgeRoomTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `31` `:app` + `5` `:finance-ui` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `GSON_REFS=0`, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `24` unit tests passed (`11` `:finance-core` + `5` `:finance-ui` + `8` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`23,116,780` bytes), Release R8 APK `app-release-unsigned.apk` (`4,904,916` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.9] - 2026-12-07

### Unsynced `PAYMENT` Recovery, CC Due Alignment & Frame Lag Elimination (`v5.9` / `versionCode 40`)
- **Fixed `PAYMENT` Balance & Credit Card Due (`FinanceCoreRollup.kt`, `FinanceDatabase.kt`, `DesktopModels.kt`, `OptimisticDatabaseMutator.kt`, `DesktopRepository.kt`, `AndroidUiAdapter.kt`, `DesktopUiAdapter.kt`, `androidscript.gs`)**:
  - Added `CoreTransactionLike` and `FinanceCoreRollup.paymentBalanceFromTransactions` fallback so whenever `Current Loan OutStanding` returns `0` for `PAYMENT` (while `PAYMENT`-owned ledger transactions hold a non-zero running balance or unsynced net delta), both `creditCardPaymentBalance`, `creditCardDueAmount`, and the `PAYMENT` card in `Accounts` reflect the real coverage balance without inflating genuinely settled-to-zero accounts.
  - Fixed counterparty delta direction when a single transaction specifies both a Bank `Account` and a `Loan` (`Account += netDelta`, `Loan -= netDelta`) across Android `OptimisticDatabaseMutator` and Windows `DesktopRepository`, and preserved optimistic pending deltas when `mergeRecentLocalTransactions` merges over remote refreshes.
  - Added `toCleanNumber_` in `androidscript.gs` for `getAccounts` and `getLoans` to safely parse formatted numeric cells instead of defaulting to `0`.
- **Eliminated UI Thread Blocking & Compose Frame Lag (`MainActivity.kt`, `Main.kt`, `FinMngrApp.kt`, `Transaction.kt`, `DesktopModels.kt`, `FinMngrComponents.kt`, `AccountsPlanningScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `OverviewScreen.kt`)**:
  - Moved `AndroidUiMapper.toSnapshot` / `OfflineSyncBridge.getQueuedItems` and Windows `DesktopUiMapper.toSnapshot` onto `Dispatchers.Default` (`LaunchedEffect` + `withContext`), and moved `ReminderNotificationManager.checkAndSendReminders` off the Android main thread onto `Dispatchers.IO`.
  - Scoped `rememberInfiniteTransition` inside `SyncSpinningIcon` in `FinMngrTopBar` so it only animates while `isSyncing == true`, stopping idle frame invalidations.
  - Added `@Transient` memoization for `formattedDate` and `epochDay` on `Transaction` and `DesktopTransaction`, skipped redundant `parseFlexibleDate` calls in `AndroidUiMapper`, cached `GlassCard` gradient brushes/borders/shapes, and wrapped `CycleBudgetScreen`, `HoldingsScreen`, and `OverviewScreen` list sorts/slices in `remember(...)`.
- **Verification (`v5.9` / `versionCode 40`)**:
  - Added regression tests in `FinanceCoreRollupTest.kt`, `FinanceDatabaseTest.kt`, and `DesktopModelsTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `29` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `20` unit tests passed (`9` `:finance-core` + `3` `:finance-ui` + `8` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,972,729` bytes), Release R8 APK `app-release-unsigned.apk` (`4,896,123` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.8] - 2026-12-07

### Calendar Date Picker Across All Forms & Unsynced Payment Balance Fix (`v5.8` / `versionCode 39`)
- **Material 3 Calendar Picker (`ObsidianDateField`) Across Shared Compose UI**:
  - Added `ObsidianDateField` (using `DatePickerDialog` + `rememberDatePickerState`) in `FinMngrComponents.kt` and timezone-safe `dateToPickerMillis` / `pickerMillisToFormattedDate` UTC helpers in `FinMngrFormat` (`FinMngrUiModels.kt`), giving every date input a clickable calendar icon alongside manual `dd/MM/yyyy` input.
  - Wired `ObsidianDateField` into `TransactionFormDialog` (`TransactionDialogs.kt` — auto-updating billing cycle year/month), `AddMfTransactionDialog` (`MfDialogs.kt`), `CardFormDialog`, and `PolicyFormDialog` (`PlanningDialogs.kt`).
- **Offline & Unsynced `PAYMENT` Balance Safeguards (`FinanceCoreRollup.kt`, `OptimisticDatabaseMutator.kt`, `FinanceRepository.kt`, `DesktopRepository.kt`, `MainActivity.kt`, `Main.kt`)**:
  - Added `OptimisticDatabaseMutator.applyTransactionEntityBalances` and updated `FinanceRepository` (`addTransaction`, `editTransaction`, `deleteTransaction`) so offline mutations referencing both an Account and a Loan (`PAYMENT` or `CREDIT CARD`) update both entities immediately before Sheets sync.
  - Trimmed `PAYMENT` / `CREDIT CARD` names across `FinanceCoreRollup.kt`, `FinanceDatabase.kt`, and `DesktopRepository.applyBalanceDelta`, updated `MainActivity.onResume` to recover `repository.database` cleanly when non-null, and updated `Main.kt` cache hydration to load whenever cached `loans` or `creditCards` are non-empty.
- **Verification (`v5.8` / `versionCode 39`)**:
  - Added unit tests for `FinMngrFormat.dateToPickerMillis` / `pickerMillisToFormattedDate` in `FinMngrUiModelsTest.kt` and whitespace-trimmed `PAYMENT` lookup in `FinanceCoreRollupTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,964,537` bytes), Release R8 APK `app-release-unsigned.apk` (`4,892,027` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.7] - 2026-12-03

### Softer Dark-Mode Foreground Text (`#BFC7D6`) (`v5.7` / `versionCode 38`)
- **Reduced Bright White Glare in Dark Mode (`FinMngrTheme.kt`, `WindowsTitleBarTheme.kt`)**:
  - Softened `ObsidianDarkPalette.textPrimary` (`#DCE3F0` -> `#BFC7D6`), `textSecondary` (`#98A4BE` -> `#8C97B0`), and `textMuted` (`#707D99` -> `#68748F`) across shared Compose UI (`Android` & `Windows`), plus matched Windows native DWM title bar `DWMWA_TEXT_COLOR` (`0xBFC7D6`) for consistent low-glare readability.
- **Verification (`v5.7` / `versionCode 38`)**:
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,960,441` bytes), Release R8 APK `app-release-unsigned.apk` (`4,818,295` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.6] - 2026-12-03

### Native Dark Windows Title Bar & Toned-Down Cross-Platform Contrast (`v5.6` / `versionCode 37`)
- **Native Windows DWM Dark/Light Title Bar (`WindowsTitleBarTheme.kt`, `Main.kt`)**:
  - Added `WindowsTitleBarTheme.apply(awtWindow, darkTheme)` via JNA (`net.java.dev.jna:jna:5.14.0` -> `dwmapi.dll` `DwmSetWindowAttribute`), setting `DWMWA_USE_IMMERSIVE_DARK_MODE`, `DWMWA_CAPTION_COLOR`, `DWMWA_TEXT_COLOR`, and `DWMWA_BORDER_COLOR` live whenever Dark or Light theme is toggled, while matching AWT window background colors to avoid startup glare.
- **Toned-Down Contrast Across Dark & Light Themes (`FinMngrTheme.kt`, `FinMngrComponents.kt`)**:
  - Softened `ObsidianDarkPalette` from stark pitch-black (`#05070B` -> `#0E1219` slate canvas, `#151B26` cards, `#DCE3F0` softer primary text, calmer cyan/mint/rose/amber accents) and refined `MistLightPalette` (`#ECEFF5` mist canvas, `#F6F8FC` cards, `#2A3447` text) for comfortable everyday readability on both Windows and Android.
  - Toned `GlassCard` gradient tint and border accent alphas down (`0.62f` / `0.65f` tint, `0.30f` / `0.26f` borders).
- **Verification (`v5.6` / `versionCode 37`)**:
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,960,441` bytes), Release R8 APK `app-release-unsigned.apk` (`4,818,299` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.5] - 2026-12-02

### Tagged Credit Card Rule Gating (`Loan = CREDIT CARD` Only) (`v5.5` / `versionCode 36`)
- **Enforced `Tagged Credit Card` Domain Constraint (`FinanceCoreMath.kt`, `TransactionDialogs.kt`, `FinMngrApp.kt`)**:
  - Added `FinanceCoreMath.resolveTaggedCreditCard(loan, taggedCard)` so a `Tagged Credit Card` can only be selected and submitted when the selected Loan is `CREDIT CARD` (case-insensitive), while `CREDIT CARD` loan transactions may still be submitted without a tagged card (`(None)`).
  - Updated `TransactionFormDialog` to hide/disable `Tagged Credit Card (Optional)` whenever `Loan / Credit Pool` is not `CREDIT CARD`, clear `taggedCard` automatically when switching away from `CREDIT CARD`, and default `Loan` to `CREDIT CARD` when logging directly from a Credit Card card (`+ Add Tx`).
- **Verification (`v5.5` / `versionCode 36`)**:
  - Added `resolveTaggedCreditCard` unit assertions in `FinanceCoreMathTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,960,441` bytes), Release R8 APK `app-release-unsigned.apk` (`4,818,299` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.4] - 2026-12-02

### Tagged Credit Card Transactions Inspector & Card `+ Add Tx` Actions (`v5.4` / `versionCode 35`)
- **Tagged Credit Card Transactions Modal (`CardTransactionsDialog`)**:
  - Added `FinMngrLookups.transactionsForCreditCard(transactions, cardName)` in `FinMngrUiModels.kt` matching transactions tagged to that credit card (plus matching `account`/`loans` entries).
  - Added `CardTransactionsDialog` in `PlanningDialogs.kt` showing card `Billed`, `Unbilled`, `Billed + Unbilled` total, and all tagged transactions (with running balance and tap-to-inspect details/edit/delete).
  - Updated Credit Card cards in `AccountsPlanningScreen.kt` so tapping a card or its `Transactions` chip opens `CardTransactionsDialog`, and added `+ Add Tx` to log a transaction pre-tagged to that card via `initialTaggedCard` in `TransactionFormDialog` (`TransactionDialogs.kt`) and `FinMngrApp.kt`.
- **Verification (`v5.4` / `versionCode 35`)**:
  - Extended `FinMngrUiModelsTest.kt` to cover `FinMngrLookups.transactionsForCreditCard(...)`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,956,345` bytes), Release R8 APK `app-release-unsigned.apk` (`4,818,299` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.3] - 2026-12-02

### Loan/Receivable/Ledger Transaction Inspector, Card `+ Add Tx` Actions & Fund-Specific MF Folio Suggestions (`v5.3` / `versionCode 34`)
- **Clickable Loans, Receivables & Ledgers + `+ Add Tx` on Account/Loan Cards**:
  - Refactored `AccountTransactionsDialog` into a shared `EntityTransactionsDialog` and added `LoanTransactionsDialog` in `PlanningDialogs.kt`, allowing tapping any Bank Account, Loan, Receivable, or Ledger card on `AccountsPlanningScreen.kt` to view all matching transactions (including running balance and empty-state prompt), inspect/edit/delete individual entries, or log a new prefilled transaction.
  - Added `Transactions` and `+ Add Tx` pills directly inside every Bank Account and Loan/Receivable/Ledger card in `AccountsPlanningScreen.kt`.
  - Added `initialLoan` support to `TransactionFormDialog` (`TransactionDialogs.kt`) and wired `onOpenLoanTx`, `onAddTxForAccount`, and `onAddTxForLoan` in `FinMngrApp.kt`.
- **Fund-Specific MF Folio Suggestions + Free Custom Input (`MfDialogs.kt`, `FinMngrUiModels.kt`)**:
  - Added `FinMngrLookups.foliosForFund(snapshot, schemeName)` to match fund folios by scheme name, `schemeId`, or `schemeCode`, deduplicated newest-first.
  - Updated `AddMfTransactionDialog` so changing the selected Scheme Name refreshes the scheme's `folio`, includes past-traded schemes in `Scheme Name`, displays selectable `PillChip` suggestions for all previously used folios of that fund plus `+ New Folio`, and allows typing any custom folio number directly.
- **Verification (`v5.3` / `versionCode 34`)**:
  - Added `FinMngrLookups` unit tests in `FinMngrUiModelsTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `18` unit tests passed (`8` `:finance-core` + `3` `:finance-ui` + `7` `finance-windows`; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,952,245` bytes), Release R8 APK `app-release-unsigned.apk` (`4,814,199` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.2] - 2026-12-02

### Equal-Height Card Rows, Unbilled + Billed CC Due Math & Desktop Running Balances (`v5.2` / `versionCode 33`)
- **Fixed Side-by-Side Card Alignment (`IntrinsicSize.Max` + `.fillMaxHeight()`)**:
  - Updated `MetricKpiCard` in `FinMngrComponents.kt` to always reserve a consistent subtitle baseline, and added `Modifier.height(IntrinsicSize.Max)` + `.fillMaxHeight()` on side-by-side KPI/chart/holding rows across `OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt` (including 2-column holdings pairs), and `AccountsPlanningScreen.kt` so cards on the same row match heights cleanly.
- **Fixed Credit Card Due Formula (`(Unbilled + Billed) - PAYMENT Balance`)**:
  - Added `CoreCreditCardLike` and updated `FinanceCoreRollup.creditCardDueAmount(creditCards, loans, fallback)` in `FinanceCoreRollup.kt`, `CreditCard.kt`, `FinanceDatabase.kt`, and `DesktopModels.kt` so Credit Card Due equals `(totalCardUnbilled + totalCardBilled) - creditCardPaymentBalance` (clamped at `>= 0`), falling back to the legacy `CREDIT CARD` loan row when tracked card records are absent.
  - Updated `OverviewScreen.kt` and `AccountsPlanningScreen.kt` to display `Credit Card Due`, `Unb+Bill` gross obligation vs `Pay` (`PAYMENT` balance), per-card `Billed + Unbilled` totals, and `Covers CC Due` badge on the `PAYMENT` ledger entry.
- **Fixed ₹0.00 Running Balances on Windows Desktop (`DesktopModels.kt`, `DesktopUiAdapter.kt`, `DesktopRepository.kt`, `Main.kt`)**:
  - Added `@SerialName("remainder") val remainder: SafeDouble = 0.0` to `DesktopTransaction`, replaced hardcoded `0.0` mappings in `DesktopUiAdapter.kt` and `Main.kt` with the actual `remainder`, and computed optimistic running balances in `DesktopRepository.kt` (`computeOptimisticRemainder`) for locally added and edited transactions before sync.
- **Verification (`v5.2` / `versionCode 33`)**:
  - Added regression assertions in `FinanceCoreRollupTest.kt`, `FinanceDatabaseTest.kt`, and `DesktopModelsTest.kt`.
  - Android (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1`): `17` unit tests passed (`8` core + `2` UI + `7` desktop; `0` failures, `0` skipped).
  - Google Apps Script (`androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,935,865` bytes), Release R8 APK `app-release-unsigned.apk` (`4,810,107` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.1] - 2026-12-02

### Obsidian Glass UI Polish, Live State Bug Fixes & Cross-Platform Hardening (`v5.1` / `versionCode 32`)
- **Fixed Critical Live UI Stale-State Bug on Android (`FinanceRepository.kt`, `AndroidUiAdapter.kt`, `MainActivity.kt`)**:
  - `FinanceRepository.kt`: Added `databaseVersionStateFlow` (`val databaseVersionFlow: StateFlow<Long>`) updated inside `notifySyncListeners()` so in-place `FinanceDatabase` mutations always re-emit to Compose even when instance identity doesn't change.
  - `AndroidUiAdapter.kt`: Added `onDatabaseMutated: (FinanceDatabase?) -> Unit` invoked inside `AndroidUiActions.cb(...)`, plus combined `(cYear, cMonth)` fallback via `FinanceCoreMath.cycleForDate` when transaction cycle year/month are invalid.
  - `MainActivity.kt`: Wired `onDatabaseMutated`, collected `repository.databaseVersionFlow`, and stacked Google Account `AlertDialog` buttons cleanly for narrow `360dp` screens.
- **Fixed Compose Stability & Data-Binding Bugs Across `:finance-ui` & Windows Desktop**:
  - Replaced `items(...)` calls across `OverviewScreen.kt`, `CycleBudgetScreen.kt`, `HoldingsScreen.kt`, `LedgerScreen.kt`, `AccountsPlanningScreen.kt`, `FinMngrComponents.kt` (`SearchablePickerField`), and dialogs with `itemsIndexed(..., key = ...)` to eliminate duplicate-key Compose crashes.
  - Removed bogus `"Transfer"` option in `TransactionDialogs.kt` (matching strict GAS `"Expense"`, `"Income"`, `"Do not Consider"` types), added `"Today"`/`"Yesterday"` quick-date chips, auto-suggested category chip, automatic credit-card `offsetUnbilled` switch on debit/credit, numeric keyboards, and live goal allocation capacity indicators in `GoalFormDialog`.
  - Fixed Windows `DesktopRepository.kt` to parse GAS responses with `FinanceCoreJson.LENIENT_JSON.parseToJsonElement(respBody)`.
- **Obsidian Glass UI & Chart Polish**:
  - Added cross-platform `PlatformLazyListScrollbar` (`VerticalScrollbar` on Desktop, no-op on Android) across scrollable screens, fixed double top/bottom system bar insets in `FinMngrApp.kt`, redesigned `FinMngrTopBar` into a spacious 2-row Obsidian Glass Header + Active Cycle strip, added `EntityBadgeIcon`, `FlowRow` chips, and `92.dp` bottom clearance above the mobile FAB.
  - Upgraded `FinMngrCharts.kt` gesture handling (`detectTapGestures` + `detectHorizontalDragGestures` so chart scrubbing no longer blocks `LazyColumn` scrolling), suppressed `0.0` stub bars, fixed `"D30"`/`"D31"` label collision in `DailyTrajectoryChartCard`, and added Valuation/Invested legend pills + start/mid/end X-axis ticks in `HoldingsGrowthChartCard`.
  - Upgraded all modal sheets/dialogs to `DialogProperties(usePlatformDefaultWidth = false)` with `.widthIn(max = 480.dp).fillMaxWidth(0.92f).imePadding()`.
- **Verification (`v5.1` / `versionCode 32`)**:
  - Android (`-Pproject.buildDir=C:/build/FinanceManager` -> `testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`): `28` unit tests passed (`0` failures, `0` skipped), `lintDebug` clean, `SRC_JAVA_COUNT=0`.
  - Windows (`package-windows.ps1` -> `:finance-core`, `:finance-ui`, `finance-windows` `test` + `check` + `jpackage`): `17` unit tests passed (`8` core + `2` UI + `7` desktop; `0` failures, `0` skipped).
  - Google Apps Script (`node -e` `vm.Script` syntax check on `google-apps-script/androidscript.gs`): `GAS_SYNTAX_OK`.
  - Artifacts: Debug APK [`FinanceManager.apk`](FinanceManager.apk) (`22,931,769` bytes), Release R8 APK `app-release-unsigned.apk` (`4,806,011` bytes), Windows `%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe` (`549,376` bytes).

---

## [v5.0] - 2026-12-02

### Full Compose Multiplatform Architecture (`:finance-ui`), Reflection-Free Serialization & ART Baseline Profiles (`v5.0` / `versionCode 31`)
- **Shared Compose Multiplatform UI Module (`:finance-ui` on Kotlin `2.0.21` K2 + Compose `1.7.0`)**:
  - Replaced both Android XML Views/Fragments/RecyclerView/BottomSheets (`viewBinding = false`) and Windows Swing/FlatLaf UI (`flatlaf` removed) with a single `@Immutable` Compose Multiplatform UI in `finance-ui/src/commonMain`.
  - Features Deep Obsidian Dark (`#05070B` canvas, `#0B0F17` cards, `#1E273B` borders, `#22D3EE` cyan, `#4CC9A4` mint) + Mist Light Material 3 theme, tabular numeric typography (`tnum`), interactive touch/mouse-scrubbing Compose `Canvas` charts (`CycleBarChartCard`, `DailyTrajectoryChartCard`, `HoldingsGrowthChartCard`), `360dp`-safe top bar without right-edge clipping, bottom navigation (mobile) / collapsible `NavigationRail` sidebar (`>= 720.dp` tablets & Windows Desktop), and Master-Detail Ledger split view (`>= 760.dp`).
  - Integrated complete shared screens (`OverviewScreen`, `CycleBudgetScreen`, `HoldingsScreen`, `LedgerScreen`, `AccountsPlanningScreen`) and modal workflows (`TransactionFormDialog`, `TransactionDetailsDialog`, `AddMfTransactionDialog`, `MfHistoryDialog`, `SipFormDialog`, `CardFormDialog`, `GoalFormDialog`, `GoalContributionsDialog`, `PolicyFormDialog`, `AccountTransactionsDialog`, `QueueInspectorDialog`, `CommandPaletteDialog`, `ShortcutsHelpDialog`).
- **Platform Hosts (`finance-android` & `finance-windows`)**:
  - **Android Host (`MainActivity.kt`, `AndroidUiAdapter.kt`)**: Preserves Google OAuth (`samiyasti@gmail.com`), Biometric Lock, WorkManager background sync, AES-256-GCM local cache, Room SQLite mirror & offline mutation queue, home-screen widget (`BudgetWidgetProvider`), app shortcuts (`ACTION_ADD_TX`, `ACTION_ADD_MF`, `ACTION_OPEN_LEDGER`), CSV SAF export, Undo delete banner, and daily due-date reminder notifications (`InsurancePolicy.isFullyPaidOrMatured()`).
  - **Windows Host (`Main.kt`, `DesktopUiAdapter.kt`, `package-windows.ps1`, `FinanceManager-Windows.bat`)**: Compose Desktop Skiko/Direct3D window with saved bounds/maximized state, persisted dark/light & privacy toggles, `Ctrl+K` Command Palette, `Ctrl+N` / `Ctrl+F` / `Ctrl+H` / `Ctrl+T` / `F5` / `F1` hotkeys, CSV `JFileChooser` export, Undo delete banner, and OneDrive-safe external build directory support (`-Pproject.buildDir=C:\build\FinanceManagerWindows`).
- **Zero-Reflection `kotlinx.serialization` (`1.7.3`) & ART Baseline Profile**:
  - Migrated Android encrypted local cache, Windows encrypted local cache, pending queue serialization, and GAS response decoding across all `finance-android` and `finance-windows` domain models (`SafeDouble`, `SafeInt`, `SafeLong`, `SafeBool`, `SafeNullableBool`, `SafeString`, `CategoryItemSerializer`, `DesktopCategorySerializer`) to compile-time `FinanceCoreJson.LENIENT_JSON` with updated R8 ProGuard keep rules.
  - Added Android ART Baseline Profile (`finance-android/app/src/main/baseline-prof.txt`) + `androidx.profileinstaller:1.3.1` to pre-AOT hot startup, Compose UI, OkHttp, and serialization paths on install.
- **Preserved Google Sheets & Apps Script Architecture**:
  - Zero changes to `google-apps-script/androidscript.gs` data schema, 6th-to-5th IST cycle rules, `batchPushAndPull`, `ifRevision`, or Google Sheets tabs (`0%` data loss).
- **Verification (`v5.0` / `versionCode 31`)**:
  - `8` `:finance-core` tests, `2` `:finance-ui` `desktopTest` tests, `7` `:finance-windows` tests, and `28` `:finance-android` tests (`45/45` passing), `lintDebug`, `assembleDebug` (`FinanceManager.apk` `22,894,905` bytes, SHA256 `12C1D0F5B51E31A36A514E15E53D9329880A127105521669A0516065DFCD07B2`), `assembleRelease` (R8 + ART Baseline Profile `4,785,531` bytes, SHA256 `5220AE3D1F1B70E6BE8173EC9D2D783A534FB02468A58E532BFEF068C013A928`), `androidscript.gs` Node `vm.Script` syntax check (`GAS_SYNTAX_OK`), and `package-windows.ps1` (`v5.0`, `Finance Manager.exe` `549,376` bytes, SHA256 `F6F38E508050A2F5E6CE0611944B2AD9BF82EF2F05EF3CB8C30DCBCCC11541B5`) verified passing (`0` `.java` files in `src/`).

---

## [v4.1] - 2026-12-02

### 100% Pure-Kotlin Codebase (`0` Java Files) & Warm Apps Script Batch Caching (`v4.1` / `versionCode 30`)
- **Zero-Java Monorepo (`finance-core`, `finance-windows`, `finance-android`)**:
  - Migrated `GoogleAuthManager`, `FinanceRepository`, all `16` domain models (`Account`, `BudgetItem`, `CategoryItem`, `CreditCard`, `CurrentCycle`, `ExpenseTrackerItem`, `FinanceDatabase`, `GoalItem`, `Holding`, `InsurancePolicy`, `Loan`, `MutualFundTransaction`, `PortfolioSummary`, `SavingsTypeSummary`, `SipItem`, `Transaction`), and all `5` remaining Java unit test suites (`CalculationEngineGoalTest`, `FinanceDatabaseTest`, `OptimisticDatabaseMutatorTest`, `SearchablePickerHelperTest`, `TransactionCycleTest`) to pure Kotlin, deleting all `.java` sources (`Total .java files: 0`).
  - Replaced Kotlin property/Java getter bridging with direct `:finance-core` Kotlin `val` overrides (`CoreAccountLike`, `CoreLoanLike`, `CoreGoalLike`, `CoreHoldingLike`) and `@JvmName` interop properties.
- **Google Apps Script Sync Protocol Optimization (`google-apps-script/androidscript.gs`)**:
  - Extracted `writeDatabaseCache_(rev, db)` cleanly from `getCachedOrFreshDatabase` and wired `batchPushAndPull` to pre-warm `ScriptCache` (GZIP-compressed chunked cache) right after writes.
  - Skipped redundant `ensureSheetSyncIds(ss)` sheet reads on warm `batchPushAndPull` cache-hit pulls and added `DB_CACHE_PREFIX + 'rev'` to `invalidateDbCacheAndBumpRevision()`.
- **Verification (`v4.1` / `versionCode 30`)**:
  - All `7` `:finance-core` tests, `9` `:finance-windows` tests, and `29` `:finance-android` tests (`45/45` passing), `lintDebug`, `assembleDebug` (`9,081,128` bytes, SHA256 `07C630EDAC26406D1DD44462726A5A10E5514C5D8D524FE7C97B161257E43F48`), `assembleRelease` (R8 `3,686,656` bytes, SHA256 `1F58BFC7D548EA17079E8D03F5D093548EC114D9058DF33B93C32A847AA5CACC`), `androidscript.gs` Node `vm.Script` syntax check (`GAS syntax OK`), and `package-windows.ps1` (`v4.1`, `Finance Manager.exe` `549,376` bytes) verified passing.

---

## [v4.0] - 2026-12-02

### Startup Latency Elimination, Single-Pass Engine, Full Kotlin Core Utils & Desktop Table/Thread Optimization (`v4.0` / `versionCode 29`)
- **Zero-Blocking Android Cold Start & Connection Pooling (`FinanceRepository.java`, `OkHttpGasClient.kt`, `BackgroundSyncWorker.kt`)**:
  - Moved AES-GCM encrypted cache deserialization off `FinanceRepository`'s constructor onto its background single-thread `executor`, guarded by `hasLiveDatabase` (`AtomicBoolean`), `initialCacheLatch` (`CountDownLatch`), `awaitInitialCache(timeoutMs)`, and monotonic `databaseVersion`.
  - Added `repo.awaitInitialCache(3000L)` in `BackgroundSyncWorker` so background reminders never miss cached state.
  - Configured a shared OkHttp `ConnectionPool(5, 5, TimeUnit.MINUTES)` in `OkHttpGasClient.kt` to reuse TLS connections across rapid GAS sync & mutation calls.
- **Single-Pass Calculation Engine & 100% Kotlin Domain Utilities (`CalculationEngine.kt`, `DateTimeHelper.kt`, `SipHelper.kt`, `KeyboardHelper.kt`, `ReminderNotificationManager.kt`, `BackgroundSyncManager.kt`, `AutoSyncReceiver.kt`)**:
  - Migrated `CalculationEngine` and 7 remaining Java utility/receiver/worker classes to Kotlin (deleting all 8 `.java` counterparts), keeping `@JvmStatic` interoperability for Java callers.
  - Merged current-cycle and previous-cycle sub-category aggregation into a single pass over `db.transactions` in `CalculationEngine.kt`.
  - Replaced per-call `SimpleDateFormat` allocations in `DateTimeHelper.kt` with thread-safe `java.time.format.DateTimeFormatter` (`UTC` -> `Asia/Kolkata` conversion and fast `LocalDate` arithmetic).
- **UI Memoization & Off-Thread Chart Aggregation (`MainActivity.kt`, All 5 Fragments)**:
  - Eliminated duplicate back-to-back `notifyActiveFragment()` calls across `MainActivity.databaseFlow.collect` and `onResume()`.
  - Added `(databaseVersion, isPrivacy)` render memoization across `OverviewFragment`, `CycleFragment`, `AccountsFragment`, `LedgerFragment`, and `HoldingsFragment`, skipped redundant `O(N log N)` sorting in `LedgerFragment` when already ordered descending, and offloaded `HoldingsFragment` MF growth curve aggregation onto `Dispatchers.Default` with `(databaseVersion, savingsType, rangeMode)` caching.
- **Windows Desktop Startup, Batched Table Refreshes & Form Modularization (`Main.kt`, `DesktopRepository.kt`, `DesktopUiHelpers.kt`, `DesktopForms.kt`, `DesktopEntityForms.kt`)**:
  - Moved initial Windows encrypted cache load off the Swing EDT onto `Dispatchers.IO` (`hasFreshSync`-guarded) and added a shared `ConnectionPool(5, 5, TimeUnit.MINUTES)` in `DesktopRepository.kt`.
  - Added `DesktopUiHelpers.replaceTableRows(...)` across all main desktop tables (detaching `TableRowSorter` cleanly with `DefaultRowSorter.allRowsChanged()` + restoring sort keys) and replaced slow cell-renderer width probing with fast `FontMetrics.stringWidth` column sizing.
  - Split SIP, Credit Card, Financial Goal, and Insurance Policy dialogs out of `DesktopForms.kt` into `DesktopEntityForms.kt` with delegator entrypoints.
- **Verification (`v4.0` / `versionCode 29`)**:
  - All `7` `:finance-core` tests, `9` Windows tests (including `replaceTableRows` sort-key preservation), and `29` Android tests (`45/45` passing — including `FinanceRepository.awaitInitialCache` + `databaseVersion`, `DateTimeHelper` ISO-IST conversion, and `CalculationEngine` single-pass aggregation), `lintDebug`, `assembleDebug` (`9,067,756` bytes, SHA256 `33A22C5F2E16AA2FC06D8111BE6F151E33444B218AF242103A90FB46296E9D1D`), `assembleRelease` (R8 `3,686,484` bytes, SHA256 `2373382AFCCFC8F070F73E465206A8F28E87324E0680C46700A66105FFF64E54`), `androidscript.gs` Node `vm.Script` syntax check, and `package-windows.ps1` (`v4.0`, `Finance Manager.exe` `549,376` bytes) verified passing.

---

## [v3.9] - 2026-12-02

### Full Kotlin UI Migration, App Shortcuts, Undo Snackbar, Complete Tablet Layouts & Desktop Power UX (`v3.9` / `versionCode 28`)
- **100% Kotlin UI & Widget Layer (`0` Java files in `ui/` and `widget/`)**:
  - **Privacy-Aware Charts & Home Widget**: Converted `BudgetWidgetProvider`, `CycleChartView`, `CycleDailyExpenseChartView`, and `HoldingsGrowthChartView` to Kotlin; masked Y-axis currency ticks (`"₹ •••"`), scrubbers, and widget values via `ThemeManager.isPrivacyMode(context)` / `ThemeManager.formatInr(...)`, plus live widget refresh (`BudgetWidgetProvider.requestWidgetUpdate`) when toggling Privacy Mode.
  - **Remaining 13 Dialogs Converted to Kotlin + ViewBinding**: Migrated `GoalContributionBottomSheet`, `SipTracerBottomSheet`, `AccountTransactionsBottomSheet`, `EditPolicyBottomSheet`, `ViewMfTransactionsBottomSheet`, `AddSipBottomSheet`, `EditSipBottomSheet`, `FinMngrDialog`, `CustomCalendarDialog`, `AddGoalBottomSheet`, `EditGoalBottomSheet`, `AddMutualFundTransactionBottomSheet`, and `AddTransactionBottomSheet` to Kotlin + ViewBinding; extracted shared `GoalAllocationFormController` to deduplicate linked account/MF allocation forms and added inline `EditText.error` validation + `HapticHelper` feedback.
- **Android Navigation, First-Launch Skeletons & Undo UX (`finance-android`)**:
  - **Static App Shortcuts (`res/xml/shortcuts.xml`)**: Added long-press launcher shortcuts (`+ Log Transaction`, `+ Add MF Trade`, `Open Ledger`) wired via `MainActivity.ACTION_ADD_TX` / `ACTION_ADD_MF` / `ACTION_OPEN_LEDGER` across cold launch, `onNewIntent`, and biometric unlock.
  - **Smooth Cross-Fade Tabs, Re-Tap `scrollToTop()` & Overview Skeleton**: Added `FragmentTransaction.TRANSIT_FRAGMENT_FADE` transitions, `setOnItemReselectedListener` scrolling all 5 fragments back to top, and a `layoutOverviewSkeleton` loading card in `OverviewFragment` while initial data loads.
  - **Swipe-Left Undo Snackbar (`LedgerFragment.kt`)**: Swipe-left delete stages an undo window with a 4-second `Snackbar` (`"UNDO"`) before committing the deletion.
  - **Complete `res/layout-w600dp/` Tablet Support**: Added 2-column responsive tablet layouts for `fragment_cycle.xml`, `item_holdings_header.xml`, and `fragment_accounts.xml` alongside `fragment_overview.xml` and `fragment_ledger.xml`.
- **Windows Desktop Power Features (`finance-windows` & `:finance-core`)**:
  - **Smart Numeric & Chronological Table Sorting (`FinanceCoreMath`, `DesktopUiHelpers`)**: Added `parseSortableNumber` / `parseSortableDateEpoch` and custom `TableRowSorter` comparators so `₹`, `%`, signed numbers, and `dd/MM/yyyy` dates sort naturally instead of lexicographically.
  - **Right-Click Context Menus (`Main.kt`, `DesktopUiHelpers`)**: Added `JPopupMenu` row actions (`Inspect`, `Edit`, `Delete`, `Mark Bill Generated`, `Mark Paid`, `Toggle SIP Status`, `Copy Cell Value`, `Export CSV`) across Ledger, Credit Cards, Holdings, SIPs, Goals, and Insurance tables.
  - **`Ctrl + K` Quick Command Palette (`DesktopCommandPalette.kt`, `Main.kt`)**: Added an instant fuzzy-searchable palette for switching tabs, triggering dialogs/sync/theme/privacy toggles, and jumping straight to matching cards, mutual funds, or goals.
- **Verification**: All `7` `:finance-core` tests, `8` Windows tests, and `26` Android unit/Robolectric tests (`41/41` — including `FinMngrFragmentsAndDialogsRobolectricTest` covering `HoldingsFragment` phone/tablet rendering & clicks, `CycleFragment`/`AccountsFragment`/`OverviewFragment` `w600dp` layouts, and all 18 Kotlin dialogs), `lintDebug`, `assembleDebug` (`9,199,999` bytes), `assembleRelease` (R8 `3,681,496` bytes), `androidscript.gs` syntax check, and `package-windows.ps1` (`v3.9`) verified passing. Also fixed `HoldingsFragment.onCreateView` to assign `LinearLayoutManager` before inflating `ItemHoldingsHeaderBinding`/`ItemHoldingsFooterBinding` against `rvHoldings` (preventing `RecyclerView has no LayoutManager` `InflateException` when opening the Holdings tab).

---

## [v3.8] - 2026-12-02

### Cross-Platform UI/UX Modernization & Full Kotlin UI Migration (`v3.8` / `versionCode 27`)
- **Cross-Platform One-Tap Privacy Mode ("Hide Balances")**:
  - Added `FinanceCoreMath.MASKED_CURRENCY` / `maskCurrency` (`:finance-core`), Android header toggle (`btnPrivacyToggle` -> `ThemeManager.togglePrivacyMode` / `formatInr`), and Windows Desktop header toggle (`btnPrivacy` / `Ctrl+H` -> `DesktopSecurity.setPrivacyMode`) that instantly masks all displayed rupee figures (`₹ ••••••`) across tabs, adapters, and desktop charts with zero network reload.
- **Android UI/UX Upgrades (`finance-android`)**:
  - **100% Kotlin Utilities & `ListAdapter` Migration (`43` Java / `35` Kotlin files)**: Replaced `ThemeManager.java`, `SwipeRefreshHelper.java`, `FinMngrToast.java`, `SearchablePickerHelper.java`, `AllocationSourceAdapter.java`, `TransactionsAdapter.java`, `HoldingsAdapter.java`, `MfTransactionsAdapter.java`, and `SipAdapter.java` with Kotlin implementations, creating `HapticHelper.kt` (`tick`, `confirm`, `reject`, `expandTouchTarget` for `>= 48dp` accessibility hit targets). Switched RecyclerView adapters to background-thread `ListAdapter` / `AsyncListDiffer`.
  - **Material 3 (`Theme.Material3`), Tabular Numerals (`tnum`) & Accessibility**: Migrated Light and Night themes (`values/styles.xml`, `values-night/styles.xml`) to `Theme.Material3.DayNight.NoActionBar` + Material 3 dialog/bottom-sheet styles, applied `android:fontFeatureSettings="tnum"` across monetary readouts, and padded/expanded interactive buttons (`btnRefresh`, `btnPrivacyToggle`, `btnThemeToggle`, `btnGoogleAuth`, `>= 48dp` targets).
  - **Collapsible Ledger Filters, Active Filter Pills, Swipe Actions & Empty States (`fragment_ledger.xml`, `LedgerFragment.kt`)**: Collapsed the 6-Spinner filter grid inside `layoutLedgerFilterPanel` toggled by `btnToggleFiltersLedger` (`Filters (N) ▾`), added horizontally scrollable dismissible filter pills (`layoutActiveFilterChips`), added an empty-state card (`Reset Filters` + `+ Add Transaction`), and attached `ItemTouchHelper` swipe-right-to-edit / swipe-left-to-delete gestures with haptic feedback.
  - **Holdings Scroll Flattening (`ConcatAdapter`)**: Flattened `fragment_holdings.xml` into a single top-level `RecyclerView` (`rvHoldings`) composed in `HoldingsFragment.kt` via `ConcatAdapter(header, holdingsAdapter, footer)` (`item_holdings_header.xml`, `item_holdings_footer.xml`).
  - **Responsive Tablet / Wide-Screen Layouts (`res/layout-w600dp/`)**: Added 4-column KPI strip + 2-column content layout in `layout-w600dp/fragment_overview.xml` and side-by-side Ledger + live Transaction Inspector pane in `layout-w600dp/fragment_ledger.xml`.
- **Windows Desktop Upgrades (`finance-windows`, Kotlin)**:
  - **Interactive Chart Crosshairs & Tooltips (`DesktopCharts.kt`)**: Added live vertical dashed crosshairs, glowing focal markers, and formatted/privacy-aware tooltips on hover to `DailyExpenseTrajectoryPanel` and `HoldingsGrowthChartPanel` (plus `mouseExited` cleanup across all 3 charts).
  - **Uniform Double-Click Actions, Shortcuts Help & Workspace Persistence (`Main.kt`, `DesktopSecurity.kt`, `VectorIcons.kt`)**: Added double-click-to-edit on **Credit Cards**, **SIPs**, and **Goals** tables (matching **Insurance**), persistent window bounds (`x, y, width, height, maximized`) + last active tab restoration, and an in-app **`? Shortcuts` (`F1`)** reference modal.
- **Verification**: All `7` `:finance-core` tests, `7` Windows tests, and `21` Android Robolectric/unit tests (`35/35`), `lintDebug`, `assembleDebug` (`9,009,150` bytes), `assembleRelease` (R8 `3,656,035` bytes), and `package-windows.ps1` (`v3.8`) verified passing.

---

## [v3.7] - 2026-12-01

### Release Highlights
- **Cross-Platform Modernization, Automated GitHub Release Pipeline (`.github/workflows/release.yml`), and Version Bump (`v3.7` / `versionCode 26`)**:
  - Updated Android (`versionCode 26`, `versionName "3.7"`), Windows desktop (`Finance Manager — Desktop v3.7`, `package-windows.ps1`), and GAS deploy metadata (`clasp-deploy.ps1`) to `v3.7`.
  - Added tag-driven GitHub Release automation (`.github/workflows/release.yml`) publishing Android debug + R8-minified APKs, portable Windows distribution ZIP, and `androidscript.gs`.
  - Verified [`FinanceManager.apk`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/FinanceManager.apk) (`8.55 MB` debug signed / `3.42 MB` R8-minified release) and packaged Windows `v3.7` app-image to `%LOCALAPPDATA%\Programs\FinanceManagerApp`.

### Architectural Upgrades & Modernizations Included in `v3.7`
- **End-to-End `batchPushAndPull` `sinceYear` Slicing, `LedgerViewModel` + Room SQL Flow, Kotlin `MainActivity` + Core Dialogs, Modular Windows Panels & R8 Release Verification**:
  - **`batchPushAndPull` `sinceYear` Support (`SyncProtocol`, `OfflineSyncBridge`, `FinanceRepository`, `DesktopRepository`, `androidscript.gs`)**: Unified `sliceDatabaseSinceYear_(db, sinceYear)` across both `action=all` GET and `batchPushAndPull` POST in Google Apps Script, passed `sinceYear` inside `SyncProtocol.buildBatchPushAndPullPayload`, and wired client merge (`SyncProtocol.mergeSinceYearTransactions`) on both Android and Windows batch syncs.
  - **`LedgerViewModel` + Indexed Room SQL Search in `LedgerFragment`**: Marked `LedgerFragment` with `@AndroidEntryPoint`, wired `LedgerViewModel` (`combine(databaseFlow, filterState).flowOn(Dispatchers.IO)`), and delegated debounced text search to `TransactionDao.queryFilteredSync(...)`.
  - **Repository Split + Kotlin/ViewBinding Migration (`PlanningRepositoryDelegate`, `MainActivity`, Core Dialogs)**: Extracted SIP/Policy/CreditCard/Goal mutation builders (~640 lines) from `FinanceRepository.java` into `PlanningRepositoryDelegate.kt`; migrated `MainActivity`, `GoogleAuthManager` (`ActivityResultContracts.StartActivityForResult` & `RequestPermission`), `BaseBottomSheetDialogFragment`, `AddCreditCardBottomSheet`, `EditCreditCardBottomSheet`, `TransactionDetailsBottomSheet`, and `AddPolicyBottomSheet` to Kotlin + ViewBinding (`52` Java / `25` Kotlin files in `app/src/main/java`).
  - **Modular Windows Tab Panels (`finance-windows/.../desktop/panels/`) & Shared Amount Math (`FinanceCoreMath.resolveEffectiveTransactionAmount`)**: Extracted `OverviewPanel`, `LedgerPanel`, `CycleBudgetPanel`, `AccountsPanel`, `HoldingsPanel`, and `GoalsInsurancePanel` cleanly out of `Main.kt`.
  - **R8 Release Shrinking & Optional Keystore Config (`proguard-rules.pro`, `build.gradle.kts`, `ci.yml`)**: Hardened ProGuard/R8 rules for Gson, `:finance-core`, Room, Hilt, and OkHttp; added `FINMNGR_TARGET_SDK` Gradle property toggle (`34` default locally, `35` ready), env/`local.properties` `release` signing config, and `./gradlew assembleRelease` in `.github/workflows/ci.yml` (`3.42 MB` R8 release APK).
- **Kotlin + ViewBinding + Reactive `StateFlow` UI Modernization, Unified `:finance-core` Rollups, Indexed Room Recovery, Robolectric UI Tests & Edge-to-Edge Readiness**:
  - **All 5 Tab Fragments Converted to Kotlin + ViewBinding + `StateFlow`**: Replaced `OverviewFragment.java`, `CycleFragment.java`, `HoldingsFragment.java`, `LedgerFragment.java`, and `AccountsFragment.java` with Kotlin equivalents using generated `Fragment*Binding` / `Item*Binding` classes (`_binding` lifecycle cleanup) and `viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED)` collecting `FinanceRepository.databaseFlow` (`58` Java / `18` Kotlin files in `app/src/main/java`).
  - **Shared Rollups & Contracts in `:finance-core` (`FinanceCoreRollup.kt`)**: Unified `CoreAccountLike`, `CoreLoanLike`, `CoreHoldingLike`, `CoreGoalLike`, `summarizePortfolio`, `totalBankBalance`, `totalLoanDebt`, `totalReceivables`, `totalLedgers`, `creditCardPaymentBalance`, `creditCardDueAmount`, `estimatedNetWorth`, `calculateGoalBalance`, `formatGoalContributionSummary`, `getAccountAllocatedPercentage`, `getMutualFundAllocatedPercentage`, and `validateGoalAllocations` across Android (`CalculationEngine`, `FinanceDatabase`, Java DTOs) and Windows (`DesktopModels`).
  - **Indexed Room `TransactionDao` Search & Cache Recovery (`FinMngrRoomDatabase` v2)**: Added Room SQLite indices (`epochDay`, `(year, month)`, `category`, `type`, `account`), `countSync()`, `queryFilteredSync(year, month, typeFilter, query)`, full sync-metadata preservation (`syncId`, `syncUpdatedAt`, `syncState`), and automatic fallback loading in `FinanceRepository.loadLocalCache()` via `OfflineSyncBridge.loadTransactionsFromRoom()`.
  - **Robolectric UI & Room Regression Tests (`FinMngrUiRobolectricTest.kt`)**: Configured `org.robolectric:robolectric:4.13` and `androidx.test:core:1.5.0` with `isIncludeAndroidResources = true` testing searchable single-choice filtering/selection, `QueueInspector` staging/discarding, `SearchablePickerHelper.attachSpinner`, and `Room` indexed `TransactionDao.queryFilteredSync` (`20/20` Android unit tests passing).
  - **Android 15 Edge-to-Edge WindowInsets Readiness (`MainActivity.java`)**: Enabled `WindowCompat.setDecorFitsSystemWindows(getWindow(), false)` and `ViewCompat.setOnApplyWindowInsetsListener` for system bars and display cutouts across `headerLayout`, `bottomNavigation`, and `layoutUnauthorized` (keeping `compileSdk`/`targetSdk = 34` locally until Android SDK Platform 35 is installed).
- **Architecture Cleanup, Gzip `ScriptCache` & Client `sinceYear` Fast Sync (`OptimisticDatabaseMutator`, `FinanceCoreMath`, `SyncProtocol`, `androidscript.gs`, `clasp-deploy.ps1`)**:
  - Removed plaintext `1.12 MB` `assets/finance-db.json` seed snapshot and dead `Retrofit`/`GasApiService` dependencies, updated `AppModule.kt` to provide `OkHttpGasClient` and `FinanceRepository`, extracted `OptimisticDatabaseMutator.kt` (~250 lines out of `FinanceRepository.java`), exposed reactive `databaseStateFlow` (`StateFlow<FinanceDatabase>`) wired into `LedgerViewModel.kt`, and reduced `FinanceManager.apk` to `8.5 MB`.
  - Unified `computeMfHoldingDelta` and `computeCycleDaysLeft` into `:finance-core` (`FinanceCoreMath.kt`) across Android and Windows.
  - Upgraded Google Apps Script `ScriptCache` serialization with `GZIP:` compression (`Utilities.gzip`), added client `sinceYear` incremental archival merging (`SyncProtocol.mergeSinceYearTransactions`), added `google-apps-script/clasp-deploy.ps1` + `.clasp.json.example`, and added Node `vm.Script` GAS syntax checking to `.github/workflows/ci.yml`.
- **Queue Inspector & Discard Drawer (`SyncProtocol`, `OfflineSyncBridge`, `FinMngrDialog`, `MainActivity`, `DesktopRepository`, `Main.kt`)**:
  - Added `QueuedMutationItem`, `SyncProtocol.describePendingState`, and `SyncProtocol.removeQueuedItem` in `:finance-core`.
  - Tapping the header `⬆N queued` cycle pill on Android or `Queue (N)` pill on Windows opens an interactive **Queued Local Changes** modal with per-item **Discard**, **Clear All**, and **Sync Now** controls.
- **Shared Core Formatters & Goal Allocation Deduplication (`FinanceCoreMath`, `AllocationSourceAdapter`)**:
  - Consolidated `formatInrCompact`, `formatUnitsCompact`, `formatBankAccountLabel`, `formatCreditCardLabel`, and `formatHoldingLabel` into `FinanceCoreMath.kt` (consumed by both Android `SearchablePickerHelper` and Windows `DesktopUiHelpers`).
  - Consolidated duplicate Goal allocation option builders out of `AddGoalBottomSheet` & `EditGoalBottomSheet` into `AllocationSourceAdapter.buildAccountAllocationOptions` / `buildMfAllocationOptions`.
- **Debounced Search, One-Tap Filter Reset, Windows Holdings Search & Picker Auto-Focus**:
  - Debounced (`120 ms`) Ledger search on both Android (`LedgerFragment`) and Windows (`Main.kt`), added **`↺ Reset`** / **`Reset`** filter buttons on both platforms, added **`txtHoldingsSearch`** on Windows Holdings, and enabled auto-focus search input in `FinMngrDialog.showSingleChoiceOptions` for pickers with 6+ items.
- **Security, Config & Backend Hardening (`EncryptedCacheHelper`, `OkHttpGasClient`, `DesktopSecurity`, `androidscript.gs`)**:
  - Migrated Android encrypted local cache directly to Android Keystore `KeyGenParameterSpec` (`AES/GCM/NoPadding`, `FMGCM1`), removing deprecated `androidx-security-crypto:1.1.0-alpha06` and reducing `FinanceManager.apk` from `9.52 MB` to `8.64 MB`.
  - Added optional `GAS_API_SECRET` injection (`local.properties` on Android, `FINMNGR_API_SECRET` / `~/.financemanager/config.properties` on Windows), externalized Windows `gasUrl` override, and added optional `?sinceYear=YYYY` transaction slicing on `action=all` in `androidscript.gs`.
- **Contextual Balances Across All Selectors (Android + Windows)**:
  - Displayed live balances beside entity names across every dropdown, picker, and filter while preserving clean underlying keys on submission:
    - **Bank Accounts:** `<Name> • ₹<balance>` (including Transaction forms, SIP Bank pickers, Goal allocations, and Ledger source filters).
    - **Loan Accounts:** `<Name> • <+/-₹balance>` and `CREDIT CARD • Due: ₹<due> • Pay: ₹<pay>`.
    - **Credit Cards:** `<Card Name> • Billed: ₹<billed> • Unbilled: ₹<unbilled>` in Transaction credit-card tagging (`AddTransactionBottomSheet` & `DesktopForms.showTransactionForm`).
    - **Holdings / Mutual Funds:** `<Scheme Name> • <units>u • ₹<currentValue>` (or `NAV: ₹<nav>`) in MF Transaction, SIP Fund suggestions, MF History Scheme filters, and Goal MF bucket allocations.
- **Universal Live Type-to-Search Filtering (`DesktopUiHelpers`, `SearchablePickerHelper`, `FinMngrDialog`, `KeyboardHelper`)**:
  - Upgraded **all** Windows `JComboBox` dropdowns (`DesktopForms.kt`, `Main.kt`) with `SelectOption(key, label)` and `DesktopUiHelpers.makeSearchable(...)` for case-insensitive substring filtering on type while preserving clean keys.
  - Added `SearchablePickerHelper.attachSpinner(...)`, upgraded `FinMngrDialog.showSingleChoice` / `showSingleChoiceOptions` (`dialog_finmngr_single_choice.xml`) with live substring search, and updated `KeyboardHelper.setupAutoComplete` with `createSubstringAdapter` across all Android spinners and pickers (respecting locked/disabled states).
- **Unit Tests**: Added `SearchablePickerHelperTest.java`, expanded `DesktopModelsTest.kt`, `CalculationEngineGoalTest.java`, and `TransactionCycleTest.java`.

### Fixed (2026-12-01)
- **Immediate Android UI Refresh & Same-Date Local Ordering (`AccountsFragment`, `OverviewFragment`, `AccountTransactionsBottomSheet`, `SipTracerBottomSheet`, `TransactionsAdapter`, `CalculationEngine`, `Transaction`, `DesktopModels.kt`)**:
  - Replaced premature network pulls after local-first CRUDs in Android fragments/sheets with immediate `onLocalDataUpdated()` UI updates, wired edit/dismiss callbacks in `AccountTransactionsBottomSheet`, guarded `SipTracerBottomSheet` against wiping pending queued SIP edits, completed `TransactionsAdapter` `DiffUtil` field comparisons, reset empty holding/goal/spend summaries accurately, and ranked unsynced local negative IDs (`id < 0`) above older entries on the same date.
- **IST Midnight `daysLeft` Auto-Refresh & Manual Sheet Edit Sync (`CalculationEngine`, `FinanceRepository`, `MainActivity`, `BudgetWidgetProvider`, `androidscript.gs`)**:
  - Switched `CalculationEngine.updateCurrentCycle` to exact `java.time.LocalDate` IST day math (`ChronoUnit.DAYS.between(todayIst, cycleEnd) + 1`) and added `refreshLocalClockIfNeeded()` on app resume, `not_modified` sync responses, and home widget updates.
  - Added `&force=1` bypass on manual Sync / swipe-to-refresh; updated `androidscript.gs` `calculateDailyInterest()`, `processTransactionsRows()`, `processMutualFunds()`, and added `onEdit(e)` to invalidate `ScriptCache` and bump `DB_REVISION` automatically whenever rows or daily interest are added/edited directly in Google Sheets, plus applied 6th-to-5th cycle resolution when `Year`/`Month` columns are left blank.

### Added & Enhanced (2026-11-30)
- **100% Free Local-First Batch Sync Across All CRUDs (`SyncProtocol.kt`, Android + Windows + `androidscript.gs`)**:
  - Added UUID `Sync ID` and `Sync Updated At` tracking across `Transactions`, `Credit Cards`, `Goals`, `SIP Tracer`, `LIC AND TATA AIA`, and `Mutual Fund Transactions` (with `ensureSheetSyncIds()` auto-backfill on sync).
  - Converted **every** CRUD action on both Android (`OfflineSyncBridge.stageRawAction` + `FinanceRepository.stageLocalRawMutation`) and Windows (`DesktopRepository.stageRawAction` / `stageAddMfTransaction`) — covering ledger transactions, mutual fund buys/redemptions/deletions, SIPs, policies, credit cards, and goals — to instant `< 10 ms` local-first optimistic staging (`dirtyTransactions`, `tombstones`, `rawActions`) with `⬆N queued` badges so nothing pushes to Google Sheets until **Sync** (`batchPushAndPull`).
  - Added `findSheetRowBySyncId_` server-side idempotent deduplication in `androidscript.gs` across `addTransaction`, `addMutualFundTransaction`, `addSip`, `addPolicy`, `addCreditCard`, and `addGoal`, and disabled silent OkHttp transport retries (`retryOnConnectionFailure(false)`) on non-idempotent POST clients (`OkHttpGasClient.kt`, `DesktopRepository.kt`).
  - Added automatic **Sync on Launch** in `MainActivity.java` and `Main.kt`, plus automatic `needsMfActualRefresh` schema cache invalidation when `actualInvested` is newly introduced.
- **Delete Mutual Fund Transaction & Automatic Holding Reversal (Android + Windows + `androidscript.gs`)**:
  - Added **`🗑️ Delete`** action in Android (`ViewMfTransactionsBottomSheet.java`, `MfTransactionsAdapter.java`, `item_mf_transaction.xml`, `FinanceRepository.deleteMutualFundTransaction`) and **`Delete Selected`** toolbar action in Windows (`Main.createMfTransactionsPanel`, `DesktopRepository.stageDeleteMfTransaction`).
  - Both clients cancel unsynced local `addMutualFundTransaction` entries in-queue cleanly or stage `deleteMutualFundTransaction` until Sync while optimistically reversing unit and invested deltas in `Mutual Investment Holdings`.
  - Server-side `deleteMutualFundTransaction` (`reverseMfTransactionOnHoldings_` + `deleteMfTransactionRowPreservingMap_`) matches by `Sync ID` idempotently, reverses processed Buy/Redeem holding effects (restoring holdings on full-redemption deletes and skipping unprocessed rows), preserves Row 2 `=MAP(...)` array formulas across both `Mutual Fund Transactions` and `Mutual Investment Holdings`, and recalculates Goals.
- **Full Insurance UI Parity on Windows (`Main.kt`, `DesktopForms.kt`, `DesktopModels.kt`)**:
  - Added the **Health & Life Insurance Goal Financing** summary card with `% Funded` progress bar and remaining coverage calculation matching Android's `AccountsFragment`.
  - Added matured/stopped policy detection (`isFullyPaidOrMatured()`), `"Stopped / Fully Paid"` status badge, Maturity Date & Notes columns, `⚡ Mark Paid` quick action (+1 year due shift capped at maturity), aligned `Add Policy` fields, and `0..14` day reminder filtering matching Android.
- **Modern Punch-Color App Icon (Android + Windows)**:
  - Replaced legacy icons with a modern violet-to-cyan-to-mint growth ribbon & amber-gold orb emblem on `#090E24` across all Android mipmaps (`mdpi`–`xxxhdpi`), adaptive foreground/background, header logo, and multi-resolution Windows `finmngr.ico` (`16`–`256` px) + taskbar `iconImages`.
- **Windows Desktop UI Polish (`FluidComponents.kt`, `DesktopUiHelpers.kt`, `Main.kt`)**:
  - Replaced low-contrast `JProgressBar` with custom `FluidProgressBar` featuring luminance-aware split text contrast and dynamic `Rose` / `Amber` / `Mint` budget threshold coloring.
  - Aligned all table values and headers cleanly (**right-aligned** for currency/numeric/percentage columns, **center-aligned** for text/date/status columns; zero left-aligned column values).
  - Removed unsupported emoji glyphs causing tofu boxes in Windows Swing (`Mark Paid`, `Stopped / Fully Paid / Matured`), and updated Android header version badge to read `BuildConfig.VERSION_NAME` dynamically.

### Fixed
- **Google Apps Script Pipeline (`androidscript.gs`)**:
  - Exposed `actualInvested` (Column J) and `cost` in `getMutualFundTransactions()`, keeping `Amount` strictly as Column I (`Invested / Redeemed Amount`) and `Actual Inv` strictly as Column J (`—` when blank on redemptions).
  - Protected Row 2 `=MAP(...)` array formulas in `Mutual Investment Holdings` (Cols `A`, `C`, `G`, `L:Q`) and `Mutual Fund Transactions` (Cols `A`, `I`, `K`, `O`, `P`) during `processMutualFunds()` and `addMutualFundTransaction`.
  - Fixed `resolveTransactionOffsetTarget` so explicit `isEffectingUnbilled: false` is respected even when `ccOffsetTarget` is omitted, fixed `applyXlookupFormula` fallback preservation, hardened `doesHoldingMatchMfTx_` against mismatched scheme codes, and expanded `updateGoalsOccurredTillDate()` column alias mapping.
- **Android `updatePolicy` & MF BottomSheet Fixes (`FinanceRepository.java`, `AddMutualFundTransactionBottomSheet.java`)**: Included `installmentsRemaining: "0"` when marking the final installment paid, and prevented `AddMutualFundTransactionBottomSheet.onError` from triggering spurious extra syncs on error.
- **Windows MF Transaction Payload & Optimistic UI (`DesktopForms.kt`, `DesktopRepository.kt`, `Main.kt`)**: Fixed `DesktopForms.showAddMfTransaction` to populate `schemeName`, resolved `schemeId`/`schemeCode`, `fundSubCategory`, `actualInvested`, and signed `units`, and added immediate optimistic updates for MF buys/redemptions/deletes, SIPs, Credit Cards, and Goals.

---

## [v3.5] - 2026-11-30

### Added & Modernized
- **Windows Desktop Companion App (`finance-windows`, `v3.5`)**:
  - Built full-parity native Windows Desktop application using Kotlin JVM 17, Swing + FlatLaf `3.4`, OkHttp, Gson, and `kotlinx-coroutines-swing`.
  - **Custom Desktop Charts (`DesktopCharts.kt`) & Crisp Vector Icons (`VectorIcons.kt`)**: Interactive Cycle Bar Chart, Daily Trajectory Chart, Holdings Growth Chart, and DPI-crisp `Graphics2D` vector icons.
  - **Colorful Aurora Glassmorphic UI (`FluidComponents.kt`, `DesktopUiHelpers.kt`)**: Theme-reactive Dark/Light Aurora styling, soft-contrast surfaces, color-coded KPI cards, and wrap toolbars.
  - **AES-256-GCM Encrypted Storage & Offline Queue (`DesktopSecurity.kt`, `DesktopRepository.kt`)**: Encrypts `~/.financemanager/cache.enc` and `~/.financemanager/pending_mutations.enc`; offline writes queue cleanly and auto-flush on sync.
  - **Keyboard Shortcuts & Native EXE Packaging**: Added `Ctrl+N` (Add Tx), `Ctrl+F` (Search), `Ctrl+E` (Export CSV), `Ctrl+T` (Toggle Theme), `F5` / `Ctrl+R` (Force Sync), plus `package-windows.ps1` and `jpackage` native installer output (`%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe`).
- **Shared Cross-Platform Domain Module (`:finance-core`)**:
  - Added pure-JVM Kotlin module ([`FinanceCoreMath.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-core/src/main/kotlin/com/samiy/financemanager/core/FinanceCoreMath.kt)) unifying `java.time` 6th-to-5th cycle boundary rules, credit card due offsets, goal balance allocation math, `Expense`/`Income`/`Do not Consider` amount validation, and smart sub-category matching across both Android and Windows.
- **In-Place Edit Transaction & Smart Sub-Category Suggestions (Android + Windows + Apps Script)**:
  - Added `editTransaction` endpoint in `androidscript.gs` (with automatic reversal of previous credit card unbilled/billed effect and re-application of the updated tag).
  - Added **Edit** flow in Android ([`TransactionDetailsBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/TransactionDetailsBottomSheet.java), [`AddTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddTransactionBottomSheet.java)) and Windows ([`Main.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/Main.kt), [`DesktopForms.kt`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-windows/src/main/kotlin/com/samiy/financemanager/desktop/DesktopForms.kt)).
  - Added `FinanceCoreMath.suggestSubCategory` keyword & historical notes auto-suggestions.
- **Google Apps Script Performance & Revision Sync (`androidscript.gs`)**:
  - Added chunked `CacheService.getScriptCache()` caching (`getCachedOrFreshDatabase`), monotonic `DB_REVISION` property tracking (`invalidateDbCacheAndBumpRevision`), and `action=all&ifRevision=<rev>` conditional sync returning `not_modified` without re-reading sheets when unchanged.
  - Hardened concurrent writes with `LockService.getScriptLock()` and optional `API_SECRET` property verification (`verifyApiSecret`).
- **Android Platform Modernization (`finance-android`, `v3.5`, `versionCode 24`)**:
  - Migrated Gradle configuration to Kotlin DSL (`build.gradle.kts`, `gradle/libs.versions.toml`), Kotlin `1.9.22`, **KSP** (`1.9.22-1.0.17`), Hilt `2.51.1`, Room `2.6.1`, `EncryptedCacheHelper` (Android Keystore AES-256-GCM), `BiometricLockHelper`, `WorkManager` `BackgroundSyncWorker`, `BudgetWidgetProvider`, Ledger Search & CSV Export.
  - Bumped `minSdk` from `22` → `26` and removed unused Compose dependencies, shrinking `FinanceManager.apk` from **15.88 MB** → **9.67 MB**.
  - Upgraded UI drawables (`bg_card_*.xml`, `bg_header_aurora.xml`, `bg_pill_violet.xml`) and Light/Dark palettes (`colors.xml`, `values-night/colors.xml`) with balanced, low-glare Aurora gradients.
- **GitHub Actions CI (`.github/workflows/ci.yml`)**:
  - Automated `testDebugUnitTest lintDebug` (Android) and `:finance-core:test check` (Windows) workflows on `master` / `main`.

### Fixed
- **Windows `Do not Consider` Dual Debit/Credit Input & Type Alignment**: Replaced the single `Amount (₹)` field in `DesktopForms.kt` with dynamic `Debit Amount (₹)` and `Credit Amount (₹)` fields (showing both for `Do not Consider`), enabled `CC Offset Target` only when a credit card is targeted, and removed unused `"Transfer"`/`"Investment"` dropdown entries to match Android and Google Sheets.
- **Android Lint Compliance**: Fixed all 8 pre-existing `lintDebug` errors (`RestrictedApi` in `KeyboardHelper.java` and `UseAppTint` across dialog XML layouts).
- **Windows Shadowed Variable Warning**: Eliminated `Name shadowed: pct` warning in `Main.kt`.

---

## [v3.4] - 2026-11-24

### Added & Enhanced
- **Holdings Latest NAV Date Display**:
  - **Individual Holding Item Cards (`item_holding.xml`, `HoldingsAdapter.java`)**:
    - Added dedicated NAV and NAV Date metrics into each holding details card (`tvHoldingNav` and `tvHoldingNavDate`), providing a clean, balanced 3-row layout:
      - Current Value (`₹...`) | 1-Day Gain (`+₹...`)
      - Invested (`Inv: ₹...`) | Total Returns (`Tot: +₹...`)
      - Current NAV (`NAV: ₹...`) | NAV Date (`NAV Date: DD/MM/YYYY`)
    - Added units held indicator into the card's metadata strip (`tvHoldingTxCount` -> e.g. `5 txs • 917.012 units`).
  - **Portfolio Overview & Section Header (`fragment_holdings.xml`, `HoldingsFragment.java`, `CalculationEngine.java`)**:
    - Added `tvMarketValueNavDate` directly under the Market Value KPI card ("MARKET VALUE BASED ON NAV"), displaying `Latest NAV: DD/MM/YYYY` to balance the top metric cards.
    - Updated `tvHoldingsHeader` to show the portfolio count along with the latest NAV date (`Holdings Portfolio (N) • DD/MM/YYYY`).
    - Added `NAV Date` sort option to the Holdings sort dropdown to allow sorting schemes from newest to oldest NAV date.
  - **Data Models & Google Apps Script (`Holding.java`, `PortfolioSummary.java`, `androidscript.gs`)**:
    - Added `getFormattedNavDate()`, `getNavEpochDay()`, and `getFormattedNav()` helpers in `Holding.java`.
    - Automatically computes portfolio-level `latestNavDate` across holdings inside `CalculationEngine.java`.
    - Robustly extracts, checks casing, and formats `navDate` in `androidscript.gs`.

### Fixed
- **Ledger Sorting & Sort Lockout Fix**:
  - **Watchdog & Resilient State Management (`LedgerFragment.java`)**:
    - Eliminated permanent `"Sorting is already in progress..."` lockup by moving `isSorting` cleanup outside of fragment lifecycle gates (`isAdded()`).
    - Added a 60-second watchdog handler (`sortTimeoutHandler`) that automatically clears sorting state if network or Apps Script calls hang.
    - Wired `setSortingUi(false, null)` into `onStop()`, `onDestroyView()`, `onResume()`, and `syncStatusListener.onSyncFinished()`.
    - Added a confirmation fallback dialog allowing the user to reset state and retry immediately if an in-progress flag is ever detected.
  - **Client-Side Chronological Sorting (`Transaction.DATE_DESC_COMPARATOR`)**:
    - Created `Transaction.DATE_DESC_COMPARATOR` leveraging numeric `getEpochDay()` (`yyyyMMdd`) with row ID tiebreakers.
    - Automatically sorts transactions reverse-chronologically in memory upon cache load, full sync, filter application, and before remote Apps Script dispatch.
    - Ensured newest dates (e.g. `06/12/2026` or `24/11/2026`) are immediately and always placed above older dates, independent of spreadsheet cell string formats.
  - **Google Apps Script Chronological Date Sorting (`androidscript.gs`)**:
    - Replaced raw spreadsheet alphabetical sort in `fallbackSortTransactionsByDateASC` with date string parsing into epoch millisecond timestamps, ensuring accurate ordering in the underlying Google Sheet.
- **Ledger Swipe-To-Refresh Stuck Spinner Fix**:
  - **`fragment_ledger.xml`**: Re-scoped `SwipeRefreshLayout` from wrapping the entire screen down to wrapping only `RecyclerView` (`rvLedger`), keeping filter spinners and summary statistics card fixed at the top with zero touch conflicts.
  - **Indicator Placement**: The refresh spinner indicator now appears cleanly over the transaction list (under "Recent Transactions") rather than floating over or obscuring the filter spinners.
  - **Touch & Scroll Conflict Resolution**: Fixed scroll gesture interception where scrolling up through transactions was falsely detected as pull-to-refresh due to intermediate `LinearLayout` failing `canChildScrollUp()`.
  - **`LedgerFragment.java` Resilient Dismissal**: Added `stopRefreshing()` helper executing on view queue (`post()`) to guarantee `setRefreshing(false)` and `clearAnimation()` run without interruption from immediate layout invalidation during `populateUI()`.
  - **Lifecycle & Sync Status Listeners**: Wired `stopRefreshing()` into `syncStatusListener.onSyncFinished()`, `onResume()`, `onStop()`, and `onDestroyView()` so any sync completion (header button, auto-sync, or pull-to-refresh) dismisses the spinner immediately, even across tab switches.
  - **Version Bump**: Bumped to `v3.4` (`versionCode 23`).

---

## [v3.3] - 2026-11-23

### Added & Enhanced
- **Pure Cumulative Cycle Expense Trajectory Curve**:
  - **`CycleDailyExpenseChartView.java` ([`CycleDailyExpenseChartView.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/view/CycleDailyExpenseChartView.java), [`fragment_cycle.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_cycle.xml), [`CycleFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/CycleFragment.java))**:
    - **Removed Bar Graph Stems**: Streamlined the Daily Cycle Expense Curve card to focus exclusively on the smooth, radiant cubic Bezier cumulative spending trajectory curve with glowing teal/mint translucent fill and benchmark linear pacing line (`(cycleBudget / totalDays) * dayNum`).
    - **Cleaned Status Badge**: Replaced the previous daily/cumulative toggle chips with a clean `Cumulative Trajectory` status badge indicator.
    - **Interactive Touch Scrubber & Tooltip**: Dragging across the curve provides haptic feedback while displaying a floating tooltip pill and updating the bottom inspector strip (`Day N (DD/MM)`, `Spent: ₹...`, `Cum: ₹...`).

- **Holdings Portfolio & Savings Type Sub-Category Growth Against Time**:
  - **`HoldingsGrowthChartView.java` ([`HoldingsGrowthChartView.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/view/HoldingsGrowthChartView.java), [`fragment_holdings.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_holdings.xml), [`HoldingsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/HoldingsFragment.java))**:
    - **Dual Trajectory Curves**: Plots portfolio market valuation (solid mint green curve with glowing gradient fill) alongside cumulative invested capital (dashed azure reference curve).
    - **Dynamic Savings Type Sub-Category Filter**: Interactive horizontal scroll filter chips allowing instantaneous switching between `All`, `Mutual Fund`, `Kuvera Surplus(Family)`, `Family Mutual Fund`, `Credit Mutual Fund`, `Emergency Mutual Fund`, etc.
    - **Time Range Selector**: Preset period buttons for `3M` (90 days), `6M` (180 days), `1Y` (365 days), and `All` (complete history).
    - **Chronological Timeline Engine**: Accurately aggregates units, purchase NAV, and capital invested chronologically across transactions, anchored to live portfolio valuation at the terminal point.
    - **Interactive Scrubber & Return ROI Badge**: Touch scrubber tracks valuation, capital invested, absolute profit/loss (`+₹...` / `-₹...`), and percentage ROI.

### Fixed
- **Cleaned Currency Symbol Formatting Across All Custom Charts & Fragments**:
  - Fixed duplicate currency symbol (`₹₹`) appearing in chart tooltips and fragments by standardizing currency formatting and stripping redundant locale-prefixed rupee symbols.

- **Version Bump**:
  - Bumped to `v3.3` (`versionCode 22`) with updated header indicator and screen footers.

---

## [v3.2] - 2026-11-23

### Fixed & Enhanced
- **Visible App Version in Header & Footers**:
  - **Top Sticky Header ([`activity_main.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/activity_main.xml), [`MainActivity.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/MainActivity.java))**:
    - Added a sleek version indicator (`v3.2`) right next to the "FinMngr" app logo pill, permanently visible across all bottom navigation tabs.
    - Dynamically retrieved from `packageInfo.versionName`.
  - **Bottom Screen Footers**:
    - Added subtle, clean version footer text (`FinMngr v3.2`) at the bottom of [`Overview`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_overview.xml), [`Accounts`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_accounts.xml), [`Cycle`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_cycle.xml), and [`Holdings`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_holdings.xml) screens.
- **Credit Card Balance vs Due Amount Display**:
  - **Item Outstanding Amount**: In [`AccountsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/AccountsFragment.java), the primary amount displayed on the right of the `CREDIT CARD` row now shows the actual credit card balance (`formatCurrency(ccAmount)`) styled in [`@color/red_rose`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/values/colors.xml).
  - **Due Amount Computation**: The badge explicitly displays the computed due amount as `Credit Card balance - Payment balance` (`Due: <Credit Card - PAYMENT> • Payment Bal: <PAYMENT>`).
  - **Loan Debt Total**: In [`FinanceDatabase.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/model/FinanceDatabase.java), `getTotalLoanDebt()` sums all debt loan balances (`Math.abs(l.outstanding)`), ensuring total debt headers and portfolio debt metrics consistently reflect the debt balance.

---

## [v3.1] - 2026-11-23

### Added & Enhanced
- **Glassmorphic & Fluent Fluid Design Theme**:
  - **Fluid Acrylic Surfaces & Borders**:
    - Translucent glass card backgrounds with 18dp squircle curvature, dual-tone vertical gradients, and luminous 1dp border outlines ([`bg_card.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_card.xml)).
    - Bottom sheets upgraded with fluid 28dp top curvature and subtle glass borders ([`bg_bottom_sheet.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_bottom_sheet.xml)).
    - Floating translucent bottom navigation bar with 24dp top curvature and acrylic gradient ([`bg_nav_glass.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_nav_glass.xml), [`activity_main.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/activity_main.xml)).
  - **Fluid Pill Shapes & Badges**:
    - Converted pills, chips, badges, and interactive controls to 100dp fluid curvature ([`bg_pill_dark.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_pill_dark.xml), [`bg_chip_green.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_chip_green.xml), [`bg_chip_blue.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_chip_blue.xml), [`bg_badge_*.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/)).
  - **Radiant Color Palette**:
    - High-legibility modern radiant teal (`#2DD4BF`), azure (`#38BDF8`), mint green, and gentle coral rose (`#FB7185`) across [`colors.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/values/colors.xml) and [`values-night/colors.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/values-night/colors.xml).

- **Bank and Loan Accounting & Tri-Section Division**:
  - **Dynamic Sign-Based Tinting**:
    - In Bank Accounts: Positive balances styled in **Mint Green** (`@color/green_mint`), overdrafts/negative balances in **Coral Rose** (`@color/red_rose`).
    - In Overview: Total bank balance, net worth, and loan debt dynamically tinted by positive/negative status.
  - **Separation of Loans into Debt, Receivables, and Ledgers ([`AccountsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/AccountsFragment.java), [`fragment_accounts.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_accounts.xml))**:
    - **1. Actual Loans & Debt (`isDebt == true`)**: Only genuine debts (such as `CREDIT CARD` net due `Credit Card - PAYMENT`, or loans marked `isDebt: true`) are displayed here, with total loan debt in **Coral Rose**.
    - **2. Receivables (`!isDebt && outstanding > 0`)**: Positive balances where money is owed to the user (e.g., `SBI CREDIT`, `SLICE CREDIT`, `Kuvera Surplus`) are placed into a dedicated Receivables section with green "Receivable" badges, positive values (`+₹...`), and total header in **Mint Green**.
    - **3. Ledgers (`!isDebt && outstanding <= 0`)**: Negative tracking/payable balances (e.g., `ISHITA LOAN`, `FAMILY CREDIT`) are placed into a dedicated Ledgers section with "Ledger (Owed)" badges, negative values (`-₹...`), and total header in **Coral Rose**.
  - **Database Helpers**:
    - Added `getTotalReceivables()` and `getTotalLedgers()` in [`FinanceDatabase.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/model/FinanceDatabase.java).

---

## [v3.0] - 2026-11-23

### Fixed & Enhanced
- **Credit Card Due Amount Calculation in Loans**:
  - **Accurate Due Amount Computation (`Credit Card - PAYMENT`)**:
    - Updated [`AccountsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/AccountsFragment.java) and [`FinanceDatabase.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/model/FinanceDatabase.java) so that for `CREDIT CARD` in loans, the Due Amount is computed as `Credit Card - PAYMENT` (`Math.abs(creditCardOutstanding) - paymentBalance`).
    - The outstanding amount and badge in [`item_loan.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_loan.xml) now display the net Due Amount (`formatCurrency(due)`) with dynamic tinting (`@color/green_mint` when fully paid / 0, `@color/red_rose` when outstanding due remains).
    - Updated `getTotalLoanDebt()` in [`FinanceDatabase.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/model/FinanceDatabase.java) so that overall portfolio loan debt reflects net credit card due (`Credit Card - PAYMENT`).
    - Updated source selector in [`AddTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddTransactionBottomSheet.java) to display net Due (`Due: ₹<CC - PAYMENT> • Pay: ₹<PAYMENT>`).

---

## [v2.9] - 2026-11-22

### Changed & Enhanced
- **Optional Credit Card Tagging**:
  - **Add Transaction Dialog ([`AddTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddTransactionBottomSheet.java), [`dialog_add_transaction.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_add_transaction.xml))**:
    - Tagging a credit card when choosing `CREDIT CARD` loan is now completely optional.
    - Updated section header to `Tag to Credit Card (Optional):`.
    - Added `"None (Optional)"` as the primary default option in the credit card spinner, allowing users to record credit card transactions without linking them to a specific physical card.
    - Removed mandatory error blocking (`"Please select a Credit Card."`).
    - Dynamically hides the "Offset Unbilled Amount" container whenever `"None (Optional)"` or no card is selected, and reveals it with contextual card-specific details when a card is selected.
  - **Untagged Transaction Persistence & Isolation**:
    - Removed implicit auto-tagging fallbacks across [`FinanceRepository.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/FinanceRepository.java), [`androidscript.gs`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/google-apps-script/androidscript.gs), [`TransactionsAdapter.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/adapter/TransactionsAdapter.java), [`TransactionDetailsBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/TransactionDetailsBottomSheet.java), [`LedgerFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/LedgerFragment.java), and [`AccountTransactionsBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AccountTransactionsBottomSheet.java).
    - Untagged transactions do not alter any credit card unbilled/billed balance, display cleanly without card badges, and only tagged transactions appear in card-specific transaction histories.

---

## [v2.8] - 2026-11-20

### Fixed & Enhanced
- **Holdings Loss & Negative 1-Day Change Dynamic Styling**:
  - **Individual Holding Cards ([`HoldingsAdapter.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/adapter/HoldingsAdapter.java))**:
    - **Total Returns & Current Value**: If a holding is in loss (`returns < 0`, `absReturn < 0`, or `currentValue < investedValue`), both `tvReturns` and `tvCurrentValue` are dynamically tinted with [`@color/red_rose`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/values/colors.xml) rather than static green.
    - **1-Day Change & Label**: When 1-day change is negative (`oneDayChange < 0`), `tv1DChange` renders in `@color/red_rose` with explicit negative formatting (`-₹X`), and `tvHolding1DChangeLabel` updates to **"1-Day Loss"** (versus **"1-Day Gain"** for positive days).
  - **Portfolio Summary & KPI Cards ([`HoldingsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/HoldingsFragment.java))**:
    - `tvMarketValue`, `tvOneDayChange`, `tvOneDayChangePercent`, `tvTotalReturns`, `tvTotalReturnsRoi`, and `tvPostTaxEstimate` dynamically switch to `@color/red_rose` when overall returns or 1-day change are negative.
    - `tvSavingsType1DChange` in Savings Type Breakdown dynamically switches to `@color/red_rose` when negative.

---

## [v2.7] - 2026-11-20

### Added
- **Ledger Chronological Sort Option (`sortByDateASC`)**:
  - Added an interactive **"⇅ Sort Date"** action button in the Ledger screen header row ([`fragment_ledger.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_ledger.xml)).
  - Includes user confirmation dialog ([`FinMngrDialog.showConfirmation`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/FinMngrDialog.java)) before executing remote sheet reordering.
  - Calls `sortByDateASC` in Google Apps Script via a dedicated queued mutation (`FinanceRepository.sortTransactionsByDate`), which executes `sortByDateASC()` in the Google Sheet's Apps Script project, runs `runCalculationScriptsAndFlush()`, and resyncs the updated database.
- **Real-Time Progress Feedback in UI**:
  - **Ledger Screen Progress Banner**: Added `layoutSortProgressLedger` with an indeterminate ProgressBar and dynamic status message (`tvSortProgressMessage`) that reports phase-by-phase execution ("Calling sortByDateASC in Google Sheet...", "Syncing with live Google Sheet...").
  - **Button State Management**: The sort button switches to `"⏳ Sorting..."`, is disabled, and dimmed during processing to prevent concurrent requests.
  - **Global Sync Coordination**: Integrated with `SwipeRefreshLayout`, the global top progress bar (`progressBarGlobalSync`), and in-app toasts (`FinMngrToast.showUpdating` / `showSuccess`).
- **Google Apps Script Backend Support (`androidscript.gs`)**:
  - Implemented `action === 'sortByDateASC'` (and alias `'sortByDate'`) across both `doGet` and `doPost`.
  - Invokes `sortByDateASC()` if declared in the Apps Script project, with fallback to `fallbackSortTransactionsByDateASC()` if not defined.
  - Automatically runs `runCalculationScriptsAndFlush()` to recalculate remainders, running balances, and mutual fund calculations, and flushes spreadsheet modifications before returning the synchronized database.

---

## [v2.5] - 2026-11-19

### Fixed & Hardened
- **Credit Card Billed vs. Unbilled Offset Accounting Guardrails**:
  - Enforced strict debit-to-unbilled routing: In `addTransaction`, `deleteTransaction`, and `getTransactions`, all debit and expense transactions (`creditAmount === 0` with `debitWithoutSign > 0` or `txNet < 0`) are guaranteed to have `isEffectingUnbilled = true` and `ccOffsetTarget = 'unbilled'`.
  - Fixed an edge case in `addTransaction` where logging an expense or zero-credit transaction on a card with `Billed Amount = 0` would evaluate `newBilled <= 0` to true and prematurely trigger `applyMarkCreditCardPaid()`, advancing the Due Date by 1 month.
  - Fixed an inverse edge case in `deleteTransaction` where deleting an expense row (`cr === 0`) on an already-paid card would roll back the Due Date by 1 month.

### Performance & Optimizations
- **Google Apps Script Backend Overhaul (`androidscript.gs`)**:
  - **`getSheetValues`**: Pre-computed column header lookups once per sheet, eliminating thousands of closures and redundant string operations per API sync.
  - **`calculateRemainders`**: Pre-allocated fixed-size array buffers for calculating running balances, reducing memory pressure on large transaction ledgers.
  - **`deleteTransaction`**: Switched from querying the full sheet data range to single-row targeted reads.
  - **Batch Updates**: Grouped multi-cell writes into contiguous range calls in `updatePolicy`, `updateSip`, and `updateGoal`.
  - **Crash Prevention**: Handled range dimension edge cases in `updateSip` (protecting against sheets with empty trailing columns) and safe row allocations in `addCreditCard`.
  - **Execution Resiliency**: Added an automatic fallback to `calculateRemainders()` within `runCalculationScriptsAndFlush()` in case `processTransactionsRows()` encounters an unhandled exception.

---

## [v2.4] - 2026-11-19

### Fixed
- **Current Calendar Date-Based Active Cycle Resolution**:
  - Removed the `latestTxYear` / `latestTxMonth` / `latestTxDay` override logic in [`CalculationEngine.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/CalculationEngine.java) that was prematurely pushing the active billing cycle forward whenever future-dated transactions existed in the database.
  - The active cycle period (`cycleMonth`, `cycleStart`, `cycleEnd`), days left countdown (`daysLeft`), and daily spending limit (`canSpendPerDay`) are now strictly determined by the real-world current date in `Asia/Kolkata` timezone following the 6th-to-5th monthly cycle rule.
  - Fixed an issue where the current month was incorrectly displayed as "Completed Cycle" while a future month was marked as "Active Cycle ★".

### Added
- **Credit Card Unbilled vs. Billed Offset Target Option in Add Transaction Sheet**:
  - Added an interactive checkbox option `cbOffsetUnbilled` ("Offset Unbilled Amount") when tagging a transaction to a Credit Card in [`AddTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddTransactionBottomSheet.java):
    - **Net Debit Transactions (`net <= 0` / expenses)**: Checkbox is **checked by default and locked/disabled** (cannot be unchecked), guaranteeing that all debit spends affect the card's unbilled balance.
    - **Credit Transactions (`net > 0` / inflows / bill payments)**: Checkbox is **unchecked by default**, allowing the payment to offset the card's **billed amount** directly. Users can manually check it if they wish to offset the unbilled balance instead.
    - Updates dynamically in real-time as debit/credit amounts or transaction types (`Expense`, `Income`, `Do not Consider`) change.
  - **Google Sheets `Is Effecting Unbilled Amount` Column Integration**:
    - Persists the state to Google Sheets under column **`Is Effecting Unbilled Amount`** as boolean **`TRUE`** (offsets unbilled) or **`FALSE`** (offsets billed).
    - Fully resilient dynamic header matching in `findTransactionsColumnIndices` (`androidscript.gs`) automatically detects the column anywhere in the sheet.
  - **Billed Amount Settlement & Automatic Paid Status**:
    - When offsetting the billed amount (`ccOffsetTarget == "billed"`), the payment reduces `billedAmount`. If the billed amount is fully cleared, the card is automatically marked as `'Paid'`, advancing the due date by `+1 month` via [`advanceDateByOneMonth`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/util/DateTimeHelper.java) and recording today as the last paid date. Unbilled balance remains completely untouched.
- **Exact Credit Card Reversal on Transaction Deletion**:
  - Deleting a transaction now inspects its target offset (`ccOffsetTarget`):
    - If it previously affected **Unbilled**: reverses the exact net delta from the card's unbilled balance ($\text{Unbilled} \leftarrow \max(0, \text{Unbilled} - \text{Delta})$).
    - If it previously affected **Billed**: restores the billed amount ($\text{Billed} \leftarrow \text{Billed} + \text{Credit}$). If the transaction had cleared the card to `'Paid'`, deletion rolls back the due date by `-1 month` via `rollbackDateByOneMonth` and restores the card's status to `'Unpaid'`.
    - Implemented with instant in-memory optimistic updates in [`FinanceRepository.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/FinanceRepository.java) and atomic sheet synchronization in [`androidscript.gs`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/google-apps-script/androidscript.gs).
- **Automatic Credit Card Bill Payment & Status Resolution via Tagged Credit Transactions**:
  - When recording a credit transaction (`net > 0`) tagged to a credit card whose unbilled amount is `0`:
    - The unbilled balance is protected and left unchanged (remains `0`).
    - If the credit transaction amount equals the card's current billed amount, the card is automatically marked as paid:
      - Billed amount is reset to `₹0`.
      - Next due date is automatically advanced by `+1 month`.
      - Last paid date is set to today's date (`dd/MM/yyyy`).
      - Card status is updated to `'Paid'`.
    - Applied across both the backend Google Apps Script ([`androidscript.gs`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/google-apps-script/androidscript.gs)) and the Android repository client ([`FinanceRepository.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/FinanceRepository.java)).
- **Cycle Analytics Chart Active Bar Focus**:
  - In [`CycleChartView.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/view/CycleChartView.java), enhanced initial dataset binding (`setData`) to automatically focus and highlight the bar corresponding to the active cycle (`isActiveCycle`) rather than merely defaulting to the last bar in the dataset.

---

## [v2.3] - 2026-11-10

### Added
- **Sequential Queue & Atomic Revalidation Architecture for Concurrent Updates Across the Entire Project**:
  - **Single-Threaded FIFO Mutation Queue**:
    - Centralized all 16 write mutations (`addTransaction`, `deleteTransaction`, `updateSipStatus`, `updateSip`, `addSip`, `deleteSip`, `addMutualFundTransaction`, `updatePolicy`, `addPolicy`, `addCreditCard`, `updateCreditCard`, `markCreditCardBillGenerated`, `markCreditCardPaid`, `addGoal`, `updateGoal`, `deleteGoal`) in [`FinanceRepository.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/FinanceRepository.java) via a unified `QueuedMutation` interface and `enqueueMutation()` worker pipeline.
    - If two or more updates are initiated simultaneously or in rapid succession, Request 1 executes to completion, posts to Google Sheets, triggers formula recalculations, flushes, and executes a full resync before Request 2 begins.
  - **Pre-Execution Atomic Revalidation**:
    - Every queued operation implements `revalidate(FinanceDatabase currentDb)` which evaluates against the freshly resynced database right before execution.
    - If a concurrent change rendered Request 2 invalid (e.g. goal allocation exceeding 100%, deleting an already removed transaction/SIP, duplicate entries, generating bills with zero unbilled balance, or paying an already cleared card/SIP), Request 2 safely rejects with a descriptive user-facing error message without making corrupted writes to Google Sheets.
    - Dynamic calculations (such as entity running remainders, max transaction IDs, and credit card unbilled reversals) are calculated against the fresh post-sync state.
  - **Atomic Google Apps Script Concurrency Locking (`androidscript.gs`)**:
    - Integrated `LockService.getScriptLock()` with `waitLock(30000)` and a `finally { lock.releaseLock(); }` block at the entry point of `doPost(e)`.
    - Serializes concurrent network requests at the server level, preventing parallel Google Sheets write races and ensuring complete atomic recalculation on the backend.
- **Universal Automatic Sheet Post Mutation Resync Across the Entire Project**:
  - **Google Apps Script Backend (`androidscript.gs`)**:
    - Centralized `runCalculationScriptsAndFlush()` executing `calculateRemainders()`, `processTransactionsRows()`, `processMutualFunds()`, and `SpreadsheetApp.flush()`.
    - Every single POST mutation (`addTransaction`, `deleteTransaction`, `updateSipStatus`, `updateSip`, `addSip`, `deleteSip`, `addMutualFundTransaction`, `updatePolicy`, `addPolicy`, `addCreditCard`, `updateCreditCard`, `markCreditCardBillGenerated`, `markCreditCardPaid`, `addGoal`, `updateGoal`, `deleteGoal`) triggers full calculation and sheet flushing before responding.
    - Added `getFullDatabase(ss)` into all 16 POST responses returning the fresh, fully calculated data payload directly.
  - **Android Architecture (`FinanceRepository.java`)**:
    - Implemented `executePostAndSync(jsonBody)` helper that verifies the POST response, extracts returned fresh database objects, guarantees a fresh GET sync with cache-busting timestamp and nonce via `performSyncInternal()`, recalculates balances with `CalculationEngine`, saves to local persistent cache, and triggers `notifySyncListeners()`.
    - Integrated `notifySyncStarted` and `notifySyncFinished` across all 16 repository mutations, ensuring `MainActivity` displays the global progress bar, rotating sync icon, and in-app status toasts consistently across the entire project.
    - All active fragments (`Overview`, `Holdings`, `Ledger`, `Cycle`, `Accounts`) and bottom sheets immediately reflect the updated sheet calculations.
- **Live Updating Indicators & Progress States in SIP Tracer**:
  - **Item-Level Real-Time Feedback**: When a SIP is marked as `Paid`, `Not Paid`, or cycle-advanced, the clicked action pill immediately transforms into an active `⏳ Updating...` or `⏳ Advancing...` state with disabled interaction, preventing double-clicks and reassuring the user that the operation was received.
  - **Modal Top Progress Bar & Sync Banner**: Added a horizontal progress bar (`pbSipLoading`) and a live status pill (`layoutSipUpdatingBanner`) in [`dialog_sip_tracer.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_sip_tracer.xml) displaying the exact operation in progress (e.g., `"Updating ICICI PRU SILVER FOF to Not Paid in Google Sheets..."`).
  - **Delete & Edit Progress Tracking**: When deleting, the target SIP card dims to `35%` opacity with a `⏳ Deleting...` indicator. Save and Add buttons in [`EditSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditSipBottomSheet.java) and [`AddSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddSipBottomSheet.java) reflect `⏳ Saving to Google Sheet...` and `⏳ Adding to Google Sheet...` during backend synchronization.
- **Full In-App SIP Management (Add & Delete Options in SIP Tracer)**:
  - **Add SIP Directly from App**: Added a `＋ Add SIP` action button to the SIP Tracer header in [`dialog_sip_tracer.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_sip_tracer.xml) and launched [`AddSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddSipBottomSheet.java) with [`dialog_add_sip.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_add_sip.xml). Supports mutual fund auto-complete suggestions from existing holdings, automatic amount mirroring, cycle month defaults, touch-to-dismiss keyboard, and mandatory field validation.
  - **Delete SIP Option**: Added direct `🗑️ Delete` actions to both the SIP item card in [`item_sip.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_sip.xml) and the header/action buttons of [`EditSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditSipBottomSheet.java). Guarded with branded destructive confirmation dialogs (`FinMngrDialog.showDestructiveConfirmation`).
  - **Backend Support in Google Apps Script**: Added `action === 'addSip'` (appends new SIP row to `SIP Tracer` sheet) and `action === 'deleteSip'` (locates fund row, removes row, and flushes) in [`androidscript.gs`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/google-apps-script/androidscript.gs), backed by `FinanceRepository.addSip` and `FinanceRepository.deleteSip`.
- **Automatic SIP Cycle Advancement & Confirmation Dialogs on Status Toggles**:
  - **Cycle Advance on Paid**: When marking a SIP as `Paid` (from either [`SipAdapter.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/adapter/SipAdapter.java) or [`EditSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditSipBottomSheet.java)), the app automatically advances the cycle via [`SipHelper.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/util/SipHelper.java):
    - Current Month is updated to the previous Next Month value.
    - Current Month SIP amount takes the Next Month SIP amount.
    - Current Month Payment Status resets to `Not Paid` (unpaid for the new cycle).
    - Next Month is dynamically calculated as the subsequent calendar month (e.g., Nov & Dec &rarr; Dec & Jan; Dec & Jan 2026 &rarr; Jan & Feb 2027).
    - Next Month Payment Status is initialized to `Not Paid`.
  - **Universal Confirmation Dialogs**: Every click on `Paid` or `Not Paid` (for current or next month) now prompts a confirmation modal (`FinMngrDialog.showConfirmation`) detailing the exact changes and cycle preview before committing.
- **Universal UI Consistency, Dropdown Background Fixes & Autocomplete Theming Across Whole Project**:
  - **Exact Space Allocation for Selection Options**: Enforced `wrap_content` sizing across all select options, autocomplete views, and dialog lists so dropdown popups only allocate the vertical space required by matched items without large blank voids. Removed hardcoded fixed heights (`dropDownHeight="220dp"` in [`dialog_add_sip.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_add_sip.xml) and `dropDownHeight="240dp"` in [`dialog_add_transaction.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_add_transaction.xml)).
  - **Dynamic Item-Measured Single-Choice Dialog Height**: Updated [`FinMngrDialog.showSingleChoice`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/FinMngrDialog.java) and [`dialog_finmngr_single_choice.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_finmngr_single_choice.xml) to measure child items dynamically: compact lists (2-3 options) wrap tightly with zero wasted height, while long lists (e.g. 12 months) cap smoothly at 50% screen height with vertical scrolling.
  - **Clickable Down Arrow Selection Opener**: Added interactive `btnFundNameDropdown` with `@drawable/ic_chevron_down` in `dialog_add_sip.xml` and enhanced `KeyboardHelper.setupAutoComplete` so clicking the down arrow opens or toggles the full selection list even when the text field is empty. Also attached touch edge listeners to any `AutoCompleteTextView` chevron area.
  - **Cleaned Non-Selection Input Backgrounds**: Removed fake dropdown arrows from arbitrary text and numeric fields (`etAddSipRole`, `etAddSipCurrentAmount`, `etAddSipNextAmount`) by replacing `bg_spinner_dark` with `bg_pill_dark`, and eliminated duplicated double-chevron artifacts in `dialog_add_sip.xml` and `dialog_edit_sip.xml`.
  - **Opaque Autocomplete Popups**: Resolved transparent, floating dropdown suggestions in `AutoCompleteTextView` (e.g. typing fund names in `AddSipBottomSheet`, searching sub-categories in `AddTransactionBottomSheet`, or typing folios in `AddMutualFundTransactionBottomSheet`). Created [`bg_dropdown_popup.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_dropdown_popup.xml) (`@color/bg_card` solid white background with 12dp rounded corners and `@color/border_dark` stroke), [`bg_autocomplete_item.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/drawable/bg_autocomplete_item.xml) (state-list with `@color/bg_card_secondary` pressed feedback), and [`item_autocomplete_dropdown.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_autocomplete_dropdown.xml) with `@color/text_primary` font styling and 16dp horizontal padding.
  - **App-Wide Theme Styles**: Configured `FinMngrAutoCompleteTextView` in [`styles.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/values/styles.xml) and injected it globally into `AppTheme` and `FinMngrBottomSheetDialogTheme`, setting `colorSurface` to `@color/bg_card` to prevent popup windows inside modal bottom sheets from inheriting transparent window backgrounds.
  - **Auto-Dismiss & Focus Clearing**: Enhanced `KeyboardHelper.setupAutoComplete` and `KeyboardHelper.hideKeyboard` to immediately dismiss dropdown popups and clear view focus when an item is selected or when the user taps outside an input field.
  - **Design Language Alignment**: Replaced legacy system `AlertDialog.Builder` in `AccountsFragment` goal removal with custom [`FinMngrDialog.showDestructiveConfirmation`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/FinMngrDialog.java), enforcing consistent modal dialog design language and destructive styling across the entire project.
  - **Client-Side Duplicate SIP Guard**: Added real-time client validation in `AddSipBottomSheet` to prevent adding duplicate fund names already tracked in SIP Tracer.
  - **SIP Tracer Header Polish**: Replaced hardcoded placeholder text in `dialog_sip_tracer.xml` with dynamic count labels, and added dedicated `🔄 Sync` action button with live background sync listener.

- **Fixed Dialog Single-Choice Option Label Visibility**:
  - Resolved theme-level invisible/white-on-white text issues in option selection dialogs ("Select Current Month", "Select Next Month", "Select Platform", "Select Linked Bank Account", and "Select Policy Provider").
  - Created [`FinMngrDialog.showSingleChoice`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/FinMngrDialog.java), [`dialog_finmngr_single_choice.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_finmngr_single_choice.xml), and [`item_dialog_single_choice.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_dialog_single_choice.xml) enforcing deep slate `#0F172A` item text, custom radio indicators with `@color/colorPrimary` tint, and consistent modal framing across both light and dark modes.
  - Hardened `CustomDarkDialog` in `styles.xml` and `styles-night.xml` with explicit `textColorAlertDialogListItem` attributes.
- **Automated Resync Preprocessing in Google Apps Script (`androidscript.gs`)**:
  - Enhanced `doGet` (`action === 'all'` and `action === 'resync'`) and `doPost` to automatically invoke backend preprocessing functions `processTransactionsRows()` and `processMutualFunds()` located in separate `.gs` files prior to fetching sheet datasets.
  - Added safe function existence guards (`typeof ... === 'function'`) and isolated try-catch wrappers so scripts execute reliably across environments.
  - Embedded `SpreadsheetApp.flush()` to ensure all calculated transaction rows, balance derivations, and mutual fund valuation formulas are fully computed and committed before reading `accounts`, `holdings`, `transactions`, and `budget` data.
  - Linked post-mutation actions (`addTransaction`, `deleteTransaction` to `processTransactionsRows`; `addMutualFundTransaction` to `processMutualFunds`) for instant calculation updates.
- **Multi-Criteria Sorting in Holdings Portfolio**:
  - Implemented an interactive sort dropdown selector in [`HoldingsFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/HoldingsFragment.java) and [`fragment_holdings.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_holdings.xml) next to the holdings header.
  - **Default**: **Current Value** (highest valuation to lowest descending).
  - **Other Sort Criteria**:
    - **Invested Amount**: sorts by `investedValue` descending (highest invested capital first).
    - **Day Change**: sorts by `oneDayChange` descending (highest 1-day profit to lowest/loss).
    - **Name**: sorts alphabetically (A to Z) by `schemeName`.
  - Selected sort criteria is remembered across data re-syncs and tab switches.
  - Dynamically updates the header count to reflect active assets (e.g. `Holdings Portfolio (N)`).
- **Universal Dropdown Option Selection Keyboard Auto-Dismissal**:
  - Integrated `KeyboardHelper.setupAutoComplete` and `setOnItemClickListener` across all searchable `AutoCompleteTextView` dropdowns (e.g. `actvSubCategory` in [`AddTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddTransactionBottomSheet.java), `etMfFolio` in [`AddMutualFundTransactionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddMutualFundTransactionBottomSheet.java)) and modal selection dialogs ([`dialog_select_subcategory.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_select_subcategory.xml), [`dialog_select_folio.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_select_folio.xml)). Selecting any option immediately closes the soft keyboard and clears focus.
  - Selecting any item in Spinners across all bottom sheets (`spSourceSelector`, `spCreditCardSelector`, `spMfFund`, `spMfCategory`, etc.) also automatically hides the keyboard.
- **Universal Touch-to-Dismiss Soft Keyboard Across the Entire Project**:
  - Overrode `dispatchTouchEvent` in [`MainActivity.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/MainActivity.java) and [`BaseBottomSheetDialogFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/BaseBottomSheetDialogFragment.java) (governing all 14 bottom sheets), automatically detecting any tap outside the active `EditText`'s bounding box to immediately hide the keyboard and clear focus.
  - Implemented `KeyboardHelper.setupOutsideTouchDismiss(dialog)` utilizing `WindowCallbackWrapper` for custom and alert dialogs ([`dialog_select_subcategory`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_select_subcategory.xml), [`dialog_select_folio`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_select_folio.xml), and single-choice dialogs in [`EditSipBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditSipBottomSheet.java)).
  - Attached recursive scroll listeners (`setupScrollToDismissKeyboard`) to all `NestedScrollView`, `ScrollView`, and `RecyclerView` components to dismiss the soft keyboard as soon as the user drags or scrolls.
- **Universal Keyboard Done / Close Option Across Every Input Field**:
  - Standardized `EditorInfo.IME_ACTION_DONE` and `KeyboardHelper.setupDoneAction` across every input field throughout all dialogs and bottom sheets (Debit, Credit, Sub-Category, Folio, Target Amounts, Allocation Percentages, Due Dates, Card Names, Billed Amounts, Policy fields, SIP amounts), providing an explicit Done/Checkmark keyboard button to dismiss the soft keyboard from any input field.
  - Added an inline quick-clear/dismiss icon (`btnClearSearchSubCategory`) in [`dialog_select_subcategory.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_select_subcategory.xml).
- **Strict Mandatory Field & Option Match Enforcement (Prevent Invalid Posting)**:
  - Added real-time typing feedback (`TextWatcher`) on searchable fields like `actvSubCategory` that flags `"No matching option found"` when user input does not match any available option.
  - When submitting/posting (e.g. `Add to Google Sheet` in `AddTransactionBottomSheet` or `AddPolicyBottomSheet`), the app verifies that the entered value strictly matches an available option from the valid options list.
  - If the user typed an invalid option, did not get any select option, or left mandatory fields unselected, posting is strictly blocked, the field is highlighted with `setError(...)`, focus is requested, and an informative toast explains the requirement.
  - Fixed policy provider selection in [`AddPolicyBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddPolicyBottomSheet.java) and enforced mandatory provider selection before saving.

## [v2.2] - 2026-11-09

### Added
- **Dynamic Exclusive Dropdown Source Filtering**:
  - In both [`AddGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddGoalBottomSheet.java) and [`EditGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditGoalBottomSheet.java), any bank account or mutual fund holding that has already been linked in one row is dynamically excluded from the dropdown options of all other rows and new row additions.
  - Changing an item's selection or removing a row (`✕`) immediately releases that asset and restores it to the selection pool across all other rows.
  - When all available assets are linked, tapping `[＋ Add]` gracefully notifies the user that all available sources are already added.
- **Universal Touch-to-Dismiss Soft Keyboard on Outside Tap**:
  - Implemented `KeyboardHelper.setupAutoDismissKeyboard(root)` and integrated it directly into [`BaseBottomSheetDialogFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/BaseBottomSheetDialogFragment.java), automatically dismissing the soft keyboard and clearing focus whenever the user taps anywhere outside an `EditText` (empty space, cards, backgrounds, or labels) or scrolls the modal view.
- **Simultaneous Multi-Account & Multi-Holding Goal Contribution Architecture**:
  - Re-architected both [`EditGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditGoalBottomSheet.java) and [`AddGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddGoalBottomSheet.java) to allow a single financial goal to be simultaneously funded by **multiple bank accounts** (e.g. `PNB 100%`, `HDFC SAVINGS 100%`, `PURSE 100%`) and **multiple mutual fund categories/holdings** (e.g. `Emergency Mutual Fund 100%`, `Mutual Fund 30%`).
  - Implemented dynamic row builders [`item_goal_account_row.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_goal_account_row.xml) and [`item_goal_mf_row.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_goal_mf_row.xml) enabling users to add, configure, and remove individual asset rows on the fly with live capacity status badges.
- **Auto-Config Pre-population on Edit Goal**:
  - Opening `EditGoalBottomSheet` automatically inspects `currentGoal.contributionJson`, parses all contributing accounts and mutual funds, and populates the dynamic rows with their exact configured allocation percentages.
  - Users can seamlessly adjust percentages, add new accounts or holdings, or delete existing rows.
- **Strict Mutual Exclusivity (Manual Tracking vs. Linked Assets)**:
  - When **Manual Tracking** is selected, the linked assets section (both bank accounts and mutual funds) is completely disabled and collapsed, and the initial/manual saved amount field is enabled.
  - When **Link Assets** is selected, manual saved amount input is disabled/cleared, and multi-asset account & holding configuration rows are activated.
- **Google Sheet Column 4 Formula Preservation (`androidscript.gs`)**:
  - Refined `addGoal` and `updateGoal` in `google-apps-script/androidscript.gs` to prevent overwriting Google Sheet Column 4 (`Achived Till Date`), keeping automated `=MAP(...)` sheet formulas intact.
- **Interactive Goal Contribution Breakdown Modal (`GoalContributionBottomSheet`)**:
  - Added full-width interactive `[📊 View Contribution Breakdown]` action button to every financial goal card in [`item_goal.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_goal.xml) and made `tvGoalSavingAllocation` clickable.
  - Implemented [`GoalContributionBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/GoalContributionBottomSheet.java) and [`dialog_goal_contribution.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_goal_contribution.xml) displaying:
    - Target amount, accumulated balance, visual progress bar, percentage achieved, and exact remaining amount required to reach target.
    - Itemized breakdown of all contributing sources (Bank Accounts, Mutual Fund categories/types, or Initial/Manual savings) with live balance, percentage allocation, and net contributed rupee value.
    - Underlying Mutual Fund holdings drill-down showing individual fund scheme names, current market valuations, and their respective rupee contributions to the goal.
    - Quick action shortcuts: `[✏️ Edit Goal]` to directly modify target/allocations and `[Done]` to dismiss.
  - Added `getGoalContributionBreakdown(GoalItem g, FinanceDatabase db)` and `HoldingContributionDetail` in [`CalculationEngine.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/CalculationEngine.java).
- **Interactive Edit Goal Workflow (`EditGoalBottomSheet`)**:
  - Added dedicated `[✏️ Edit]` button on each goal card in [`item_goal.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_goal.xml).
  - Designed [`dialog_edit_goal.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/dialog_edit_goal.xml) and implemented [`EditGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/EditGoalBottomSheet.java) pre-populating goal targets, accumulated balances, and linked sources.
  - Dynamically exempts the goal's own consumed percentage during edit evaluation (`excludeGoalName`), allowing seamless percentage adjustments without false over-allocation warnings.
  - Added `updateGoal` API endpoint in `androidscript.gs` and `FinanceRepository.java` with instant optimistic UI cache persistence.
- **Remaining Consumption Display & Zero-Allocation Selection Prevention (`AllocationSourceAdapter`)**:
  - Implemented [`AllocationSourceAdapter.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/adapter/AllocationSourceAdapter.java) showing exact remaining percentage next to each source (e.g. `Mutual Fund • 70% available`).
  - Sources with 0% available are clearly labeled `• 0% available (Fully Allocated 🔒)`, dimmed with 45% opacity, and strictly disabled from selection via `isEnabled(position) == false`.
- **Strict Multi-Goal Source Allocation Cap (x + y ≤ 100% Rule)**:
  - Enforced mathematical constraint across all goals: the sum of allocation percentages for any individual Bank Account or Mutual Fund Category across multiple goals must always be $\le 100\%$.
  - Added `getAccountAllocatedPercentage` and `getMutualFundAllocatedPercentage` in [`CalculationEngine.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/CalculationEngine.java) calculating live consumption across existing goals.
  - Integrated dynamic real-time status banners (`tvAccountAllocationInfo`, `tvMfAllocationInfo`) in [`AddGoalBottomSheet.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddGoalBottomSheet.java) displaying exact remaining available percentage, pre-filling the ceiling value, and disabling input if 100% is already consumed.
  - Added pre-submission validation in `AddGoalBottomSheet`, optimistic write validation in `FinanceRepository.addGoal()`, and backend enforcement in `androidscript.gs` (`action === 'addGoal'`).
- **Financial Goals Dynamic Schema & Contribution JSON Integration**:
  - Adapted to the user's updated Google Sheet `Goals` schema: `[Goals Name, Goal Amount, Occured Till Date, Achived Till Date, Contribution JSON]`.
  - Added JSON contribution mapping in [`GoalItem.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/model/GoalItem.java) linking goals to specific Bank Accounts (`HDFC SAVINGS`, `PNB`, `SBI`, etc.) and Mutual Fund categories (`Mutual Fund`, `Family Savings`, etc.) with individual allocation weights.
  - Engineered local spreadsheet-parity formula evaluation in [`CalculationEngine.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/data/CalculationEngine.java), dynamically aggregating real-time account balances and mutual fund portfolio valuations.
  - Added human-readable contribution summaries to goal cards via `getContributionSummary()` (e.g., `Linked: HDFC SAVINGS, PNB • MF (30%)`).
- **Interactive Add Goal Workflow (`AddGoalBottomSheet`)**:
  - Added `[＋ Add Goal]` action pill in `fragment_accounts.xml` launching [`AddGoalBottomSheet`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddGoalBottomSheet.java).
  - Supports Goal Name, Target Amount, Initial Amount, and Contribution Asset Linker (Manual Allocation, Bank Account Link, or Mutual Fund Category Link with percentage).
  - Appends new rows to Google Sheets via `action === 'addGoal'` in `androidscript.gs` with instant optimistic UI update.
- **Goal Removal Workflow (`[🗑️ Remove]`)**:
  - Replaced legacy view-only labels with interactive `[🗑️ Remove]` action pill on each goal card in [`item_goal.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_goal.xml).
  - Prompts with safety confirmation dialog before permanently removing the goal from Google Sheets (`action === 'deleteGoal'`) and local cache.
- **Google Apps Script Goals Sync Endpoints (`androidscript.gs`)**:
  - Added `addGoal` POST action appending `[name, targetAmount, occuredTillDate, "=MAP(...)", contributionJson]`.
  - Added `deleteGoal` POST action searching by Goal Name and deleting the corresponding row.
  - Updated `getGoals(ss)` to read `Achived Till Date` and `Contribution JSON`.

### Fixed
- **Bottom Sheet Modal Corner Artifacts Elimination (Hardening)**:
  - Enforced `onStart()` background stripping on both `design_bottom_sheet` and view parent in [`BaseBottomSheetDialogFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/BaseBottomSheetDialogFragment.java).
  - Set `shapeAppearance="@null"`, `shapeAppearanceOverlay="@null"`, and `elevation="0dp"` in `FinMngrBottomSheetModal` style, completely eliminating grey rectangular corner artifacts behind curved modals.

---

## [v2.1] - 2026-11-09

### Added
- **Holdings Card Direct Add MF Transaction & Locked Auto-Selection**:
  - Added dedicated `[＋ Add MF Tx]` action button and `[📜 Transactions]` history button directly on every Mutual Fund holding card in the **Holdings** screen ([`item_holding.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_holding.xml) and [`HoldingsAdapter.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/adapter/HoldingsAdapter.java)).
  - Launches [`AddMutualFundTransactionBottomSheet`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/AddMutualFundTransactionBottomSheet.java) via `newInstanceForHolding(Holding)` with the fund scheme name and sub-category strictly auto-selected.
  - Both Fund Scheme and Sub-Category (Savings Type & Fund Sub-Category) are completely locked: disabled with touch rejection (`setOnTouchListener((v, e) -> true)`), preventing any manual changes.
  - Displays a high-contrast amber lock banner at the top of the modal: `🔒 Auto-selected Fund: [SchemeName] • Sub-Category: [SubCat] (Cannot be changed)`.
  - Auto-fills the latest holding NAV and dynamically loads existing folios used specifically for that fund.
- **Account & Loan Direct Transaction Ledger & Management (`AccountTransactionsBottomSheet`)**:
  - Added dedicated interactive bottom sheet modal accessible directly from any Bank Account, Loan Account, or Credit Card item in the **Accounts** screen.
  - Displays filtered transaction history, entry count, total inflows (`+₹...`), total outflows (`-₹...`), and quick shortcuts.
  - Supports all ledger capabilities: tap or long-press to view full transaction details (`TransactionDetailsBottomSheet`), delete transaction with permanent cloud removal, spend reversal confirmation, and direct "Full Ledger ↗" filter redirection.
  - Added `[📜 Transactions]` action pill and real-time transaction count badge directly on each Bank Account and Loan item.
- **Strictly Locked Auto-Selection in Transaction Addition**:
  - When opening Add Transaction from a Bank Account: Loan/Account radio is pre-selected and locked to **Bank Account**, spinner is auto-selected to that specific account, disabled with touch rejection (`setOnTouchListener((v, e) -> true)`), and displays a prominent visual lock banner (`🔒 Auto-selected Account: [Name] (Cannot be changed)`).
  - When opening Add Transaction from a Loan item: Loan/Account radio is pre-selected and locked to **Loan / Card**, spinner is auto-selected to that loan and touch-disabled, and displays `🔒 Auto-selected Loan: [Name] (Cannot be changed)`.
  - When opening Add Transaction from a Credit Card: Loan/Account radio is locked to **Loan / Card**, spinner is locked to `CREDIT CARD`, Credit Card tag section is displayed and locked to that specific credit card with touch rejection, inline card creation is hidden, and displays `🔒 Auto-selected Loan: CREDIT CARD • Card: [CardName] (Cannot be changed)`.
- **Tagged Credit Card Transactions & Lifecycle Restructuring**:
  - Added `[📜 Tagged Transactions (N)]` button to every Credit Card card on the Credit Cards section, allowing immediate review of all expenses tagged to that specific card.
  - Added direct `[＋ Add Tx]` action button on each credit card.
  - Structured card actions into two distinct, balanced rows (Row 1: Transactions & Add Tx; Row 2: Bill Generated, Mark as Paid, Update Bill) completely eliminating horizontal overflow.

### Fixed
- **Cycle Screen Text Invisibility in Light Mode**:
  - Resolved invisible category title text on Cycle Tracker comparison cards (`media_1794194739050_6cb7688d.jpg`), where category names (e.g. *General Household Debit Card Monthly*, *Food*, *Transit*) were hardcoded to `#FFFFFFFF`, making them invisible against light card backgrounds.
  - Replaced hardcoded color with theme-aware `ContextCompat.getColor(requireContext(), R.color.text_primary)` (`#0F172A` in light mode, `#F1F5F9` in dark mode).
  - Unified card styling in [`CycleFragment.java`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/fragment/CycleFragment.java) using `@drawable/bg_card` for consistent 14dp corner radiuses and subtle borders across all screens.
- **10-Minute Periodic Foreground & Standing Background Sync Engine**:
  - Reconfigured auto-sync cadence to exactly 10 minutes (`AUTO_SYNC_INTERVAL_MS = 600,000 ms`).
  - Added standing background synchronization capability using [`BackgroundSyncManager`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/util/BackgroundSyncManager.java) and [`AutoSyncReceiver`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/receiver/AutoSyncReceiver.java).
  - Utilizes `AlarmManager.setExactAndAllowWhileIdle` (RTC_WAKEUP) to reliably sync data with Google Sheets in the background even during Doze mode and when the application is closed or in the background.
  - Automatically reschedules periodic background sync upon device reboot via `RECEIVE_BOOT_COMPLETED`.
  - Automatically evaluates and posts upcoming due date notifications upon background data updates.
- **Bottom Sheet Modal Corner Artifacts Elimination (`BaseBottomSheetDialogFragment`)**:
  - Resolved sharp square black/dark container corners protruding behind curved bottom sheets (`media_1794166006615_ffcbe952.png`).
  - Created [`BaseBottomSheetDialogFragment`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/java/com/samiy/financemanager/ui/dialog/BaseBottomSheetDialogFragment.java) enforcing `android.R.color.transparent` on both the window and the internal `design_bottom_sheet` container across all 11 modal subclasses (`AccountTransactionsBottomSheet`, `AddTransactionBottomSheet`, `TransactionDetailsBottomSheet`, `AddCreditCardBottomSheet`, `EditCreditCardBottomSheet`, `AddPolicyBottomSheet`, `EditPolicyBottomSheet`, `EditSipBottomSheet`, `AddMutualFundTransactionBottomSheet`, `SipTracerBottomSheet`, `ViewMfTransactionsBottomSheet`).
  - Updated `FinMngrBottomSheetDialogTheme` in both `values/styles.xml` and `values-night/styles.xml` with transparent backgrounds and `backgroundTint="@android:color/transparent"`.
- **Single-Row Edge-to-Edge Segmented Section Filter Bar**:
  - Completely eliminated excessive empty white/dark space and awkward multi-row wrapping (`media_1794167232755_70c0037f.png`).
  - Engineered a sleek, modern single-line segmented control spanning 100% of the screen width (`match_parent`, 38dp height) with 5 concise, weighted tabs: `All` | `Banks` | `Cards` | `Insurance` | `Goals`.
  - Housed inside a unified rounded track container (`bg_pill_dark`), active filters smoothly transition into an emerald pill (`bg_pill_emerald`) with high-contrast text (`text_on_primary`), saving over 60dp of vertical space for account balances while completely eliminating horizontal scrolling.
- **Stopped & Fully Paid Policy Due Date Status**:
  - Fixed design inconsistency where stopped/matured policies displayed active amber due date badges (`media_1794166074155_f3e8b7b8.jpg`).
  - Added `tvPolicyDueDateLabel` to [`item_policy.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_policy.xml); when `isPolicyFullyPaidOrMatured(p)` is true, the label automatically displays "Policy Status" with a soft sage green badge (`bg_badge_good`) reading "Stopped / Fully Paid" instead of an amber future payment due prompt.
- **Ledger Filter Spinners Alignment & Touch Target**:
  - Updated [`item_spinner_selected.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/item_spinner_selected.xml) to center text vertically with `layout_height="match_parent"` and balanced internal padding, preventing text cropping.
  - Increased Ledger filter spinner heights to 42dp in [`fragment_ledger.xml`](file:///c:/Users/samiy/OneDrive/Documents/projects/android/Finance-Manager/finance-android/app/src/main/res/layout/fragment_ledger.xml) for optimal touch targets and spacing.
- **Complete Elimination of Horizontal Scrolling Across the Entire Application**:
  - Replaced all 5 legacy `HorizontalScrollView` widgets with responsive, screen-bounded multi-row grid layouts:
    1. `fragment_accounts.xml`: Converted top section filter pills into a sleek single-line segmented control with zero horizontal scroll.
    2. `dialog_select_month_year.xml`: Converted month selector and year selector from horizontal carousels into structured 4-column responsive grids.
    3. `dialog_sip_tracer.xml`: Converted month buttons into a 4-column calendar grid.
    4. `item_credit_card.xml`: Restructured actions into two vertical rows of action chips with zero horizontal scrolling.
- **Bottom Navigation Bar Number Overflow**:
  - Completely eliminated overflowing numerical badge indicators (`5`, `13`) over bottom navigation icon labels (`media_1794164409861_76e5a574.jpg`), establishing a sleek, un-cluttered bottom navigation bar.

---

## [v2.0] - 2026-11-08

### Fixed
- **Instant Theme Switching Reflection on Current Screen**:
  - Removed `uiMode` from `android:configChanges` in `AndroidManifest.xml`, which was previously preventing Android from recreating `MainActivity` and forcing the user to switch screens to view theme changes.
  - Implemented synchronous preference commitment (`.commit()`) in `ThemeManager.java` and explicit `recreate()` dispatch upon theme toggle.
  - Added active tab state preservation in `MainActivity` (`saved_tab_id` bundle persistence + `selectTabById()`), ensuring that the application reopens seamlessly on the exact screen/fragment the user was viewing, fully re-rendered with the new theme colors.
  - Added queued floating toast notification (`hasPendingThemeToast()` / `consumePendingThemeToast()`) displayed cleanly on resume of the newly themed activity.
- **Pastel Light Theme Overhaul & Contrast Restoration**:
  - Replaced flat `#F8FAFC` background with soothing porcelain cool slate (`#F1F5F9`), providing crisp visual definition and tactile card separation for pure white cards (`#FFFFFF`) with `@color/border_dark` (`#E2E8F0`).
  - Fixed washed-out text and numbers by upgrading `green_mint` from low-contrast `#10B981` (2.04:1 ratio) to deep forest sage `#047857` (5.5:1 WCAG AAA compliance), ensuring that Net Worth, active status chips, credits, and balance indicators are crisp and legible.
  - Added semantic `text_on_primary` attribute (`#FFFFFF` in light mode, `#0B0F19` in dark mode) ensuring optimal contrast across all primary pill buttons and active filter pills.
  - Harmonized pastel accent washes: `green_bg` (`#ECFDF5`), `red_bg` (`#FFF1F2`), `amber_bg` (`#FEF3C7`), `blue_bg` (`#F0F9FF`), and `red_rose` (`#E05263`).
  - Fixed wordmark letter "F" in "FinMngr" by migrating from hardcoded `#FFFFFF` to dynamic `@color/text_primary`, making it visible in both themes.

### Added
- **Design Language System Harmonization & Unification**:
  - Eliminated legacy unstyled flat `<Button>` tags across all modals (`dialog_edit_credit_card`, `dialog_add_credit_card`, `dialog_add_transaction`, `dialog_add_mf_transaction`, `dialog_edit_sip`, `dialog_select_folio`, `dialog_select_subcategory`, `fragment_holdings`), replacing them with cohesive `com.google.android.material.button.MaterialButton` pill elements with standard 21-25dp radii and `textAllCaps="false"`.
  - Added dedicated `@drawable/bg_bottom_sheet` (24dp top corner radius with clean subtle borders) paired with `FinMngrBottomSheetDialogTheme` in `styles.xml` to eliminate harsh square container edges and background clipping.
  - Standardized all modal date inputs with calendar pickers (`@drawable/ic_calendar` tinted with `@color/colorPrimary`).
  - Removed inconsistent emoji headers ("✏️ Update Credit Card", "💳 Add Credit Card", "💳 Credit Cards") in favor of clean typography and unified subtitle hierarchy across the entire app.
- **Instant Optimistic UI Updates & Global Sync Feedback Engine**:
  - Local state in `FinanceRepository` (such as Credit Card bill generation, payment recording, and transaction mutations) updates in-memory immediately with zero wait time ($0\text{ ms}$ UI latency) and invokes `notifySyncListeners()`. The UI recalculates balances and renders updated cards instantly without waiting for Google Apps Script roundtrips (which take 8–15 seconds).
  - Added global visual syncing indicators to keep user informed of ongoing cloud background sync:
    - A slim indeterminate progress bar (`progressBarGlobalSync`) docked at the top of the screen in `activity_main.xml`.
    - Continuous smooth 360-degree rotational animation on the header refresh button (`btnRefresh`) while any background sync or mutation is active.
  - Added `SyncStatusListener` in `FinanceRepository` so any network operation triggers global syncing indicators and reports completion or errors reliably.
- **Universal In-App Floating Toaster HUD (`FinMngrToast`)**:
  - Replaced native unstyled Android OS toasts across all fragments and dialogs with `FinMngrToast`.
  - Floating pill HUD (`layoutInAppToast`) anchored gracefully above the bottom navigation bar with pastel styling (Sage Mint for success, Honey Amber for warnings, Rose Coral for errors/destructive actions).
  - Smooth slide-up fade animations with auto-dismissal.
- **Universal Modal & Confirmation Dialog Engine (`FinMngrDialog`)**:
  - Replaced unstyled system `AlertDialog` dialogs (Bill Generated, Mark Paid, Delete Transaction, Google Account switcher) with unified `FinMngrDialog` modal engine (`dialog_finmngr_modal.xml`).
  - Features 24dp rounded corners, app branding icon, distinct titles and descriptions, and matching `MaterialButton` action pills (Cancel and Pastel Accent Confirm/Delete).
- **Bug Fix in Bill Generated Amount**:
  - Fixed credit card bill generation toast display bug: previously evaluated post-mutation `card.unbilledAmount` showing "₹0 billed"; now accurately caches `amountToBill` before mutation and reports the exact billed amount (e.g., "₹6,102.33 billed").
- **Pastel Color Design System & Dynamic Theme Switcher**:
  - Implemented cohesive pastel visual design with dual palettes:
    - **Pastel Dark (Obsidian / Sage)**: Soothing desaturated pastel tones engineered for low light and OLED displays.
      - Background: Obsidian Slate (`#0B0F19`)
      - Surface / Cards: Dark Navy Slate (`#131B26`)
      - Primary / Sage Mint: (`#6EE7B7`)
      - Secondary / Rose / Expense: (`#FDA4AF`)
      - Warning / Honey Amber: (`#FDE68A`)
      - Info / Powder Sky: (`#BAE6FD`)
      - Card Strokes & Dividers: Muted Charcoal (`#1E293B`)
    - **Pastel Light (Porcelain / Mint)**: Crisp, high-clarity daylight theme with gentle pastel accents.
      - Background: Soft Porcelain (`#F8FAFC`)
      - Surface / Cards: Pure White (`#FFFFFF`)
      - Primary / Forest Mint: (`#059669`)
      - Secondary / Rose Coral: (`#E11D48`)
      - Warning / Amber: (`#D97706`)
      - Info / Sky Blue: (`#0284C7`)
      - Card Strokes & Dividers: Clean Slate (`#E2E8F0`)
  - **1-Tap Dynamic Theme Toggle (`btnThemeToggle`)**:
    - Added theme switcher action icon with vector glyph (`ic_theme_toggle.xml`) directly to the top app header in `activity_main.xml`.
    - Features smooth 360-degree rotation animation upon toggling.
    - Displays instant user feedback toast confirming active theme ("Switched to Pastel Light" / "Switched to Pastel Dark").
  - **`ThemeManager` Persistent State Engine**:
    - New `ThemeManager.java` utility persisting user theme selection in `SharedPreferences` (`finmngr_theme_prefs`).
    - Applies user preference synchronously at startup via `AppCompatDelegate.setDefaultNightMode()`.
    - Supports `toggleTheme()`, `applyTheme()`, `isLightPastel()`, and `getSelectedTheme()`.
  - **Dynamic Theme-Aware Custom Views & Drawables**:
    - `CycleChartView`: All canvas paint colors (budget lines, expense bars, investment fills, axis grid, selection cursor, highlight badges) now resolve dynamically at runtime via `ContextCompat.getColor()` responding immediately to theme changes.
    - Bottom Navigation: Added state-aware `nav_item_tint.xml` selector making the active tab glow with the pastel primary color while inactive tabs stay muted.
    - Badge Drawables: Converted all badge backgrounds (`bg_badge_amber.xml`, `bg_badge_good.xml`, `bg_badge_red.xml`, `bg_badge_warning.xml`, `bg_badge_loan.xml`) to use semantic color attributes.
    - Vector Icons: Updated `ic_calendar.xml`, `ic_refresh.xml`, and dialog dividers to adapt dynamically.
    - Status Bar Light Mode: Automatically manages `windowLightStatusBar` in `values/styles.xml` (true for light theme, false for dark theme).

### Changed
- Bumped application version to **v2.0** (`versionCode 11`, `versionName "2.0"`).
- Updated `README.md` with complete documentation of the Pastel Design System and dynamic theme switcher.

---

## [v1.9] - 2026-11-08

### Added
- **100% Dynamic Column Order Resilience in Google Apps Script (`androidscript.gs`)**:
  - Implemented `findTransactionsColumnIndices(headers)` to dynamically scan row 1 headers at runtime and resolve column indices for all 15 transaction attributes: `Date`, `Credit`, `Debit`, `Net`, `Remainder`, `Sub Category`, `Type`, `Loans`, `Account`, `Category`, `Year`, `Month`, `Debit Without Sign`, `Tagged Credit Card`, and `Scanned / Processed Flag`.
  - Reordered columns in the Google Sheet (e.g. moving `Tagged Credit Card` to Column 14 and `Status / Scanned` to Column 15) no longer break read (`getTransactions`), create (`addTransaction`), edit (`updateTransaction`), delete (`deleteTransaction`), or remainder calculations (`calculateRemainders`).
  - `calculateRemainders()` now dynamically detects the target `Remainder` column and batch-writes balances directly to that column instead of assuming hardcoded Column E.
- **Credit Cards Management Engine (`AccountsFragment` & `Credit Cards` Sheet)**:
  - Added dedicated `Credit Cards` sheet integration with 6 core columns: `Card Name`, `Billed Amount`, `Unbilled Amount`, `Due Date`, `Last Paid`, `Status`.
  - Displayed credit card cards in `AccountsFragment` under the Policies section alongside insurance policies.
  - Added **`+ Add Card`** modal (`AddCreditCardBottomSheet`) with mandatory unique card name verification, optional due date picker, optional billed amount, and initialized zero unbilled amount.
  - Added **`✓ Mark as Paid`** 1-tap action that automatically advances the due date by exactly 1 calendar month ($m \rightarrow m + 1$), resets billed amount to ₹0.00, sets status to `Paid`, and sets last paid date to today without requiring manual calendar input.
  - Added **`⚡ Bill Generated`** 1-tap action that atomically converts `Unbilled Amount` into active `Billed Amount` and resets `Unbilled Amount` to ₹0.00.
  - Added **`✏️ Update Due / Bill`** modal (`EditCreditCardBottomSheet`) strictly isolating metadata edits from the payment workflow to prevent accidental mark-as-paid invocations.
- **Credit Card Transaction Tagging & Spend Reversals**:
  - Added **"Tag to Credit Card"** dropdown in `AddTransactionBottomSheet` when the loan account is selected as `CREDIT CARD`.
  - Allows inline credit card registration directly from the transaction creation flow via `＋ Add Card`.
  - Tagging a transaction to a credit card automatically increments that card's unbilled balance in both local memory and Google Sheets:
    $$\text{Unbilled Amount}_{\text{new}} = \text{Unbilled Amount}_{\text{current}} + \text{Transaction Net}$$
  - Added **Automatic Spend Reversal on Delete**: Deleting a transaction tagged to a credit card immediately decrements its contribution from the card's unbilled balance ($\max(0, \text{Unbilled} - \text{Delta})$).
  - Added single-credit-card fallback so existing transactions created prior to explicit tagging automatically resolve to the user's active credit card.
- **Transaction Details BottomSheet Modal (`TransactionDetailsBottomSheet`)**:
  - Tapping any transaction item in `LedgerFragment` opens a comprehensive inspection modal displaying:
    - Signed hero amount with color coding (emerald for credit, rose for debit).
    - Transaction type badge (`EXPENSE`, `INCOME`, `INVESTMENT`).
    - Balancing out indicator badge (`Balancing Out`).
    - Tagged credit card badge (`[💳 Card Name]`).
    - Date and effective billing cycle badge.
    - Category & Sub-Category breadcrumbs.
    - Source account or loan account.
    - Chronological running balance remainder.
    - Google Sheets row ID reference.
  - **Accidental Deletion Prevention**: Deleting a transaction now requires explicitly tapping the prominent `"🗑️ Delete Transaction"` button within the details modal or confirmation dialog, eliminating accidental swipes or card-tap deletions.
- **Ledger UI Enhancements for Credit Cards**:
  - Added Sky Blue `[💳 Card Name]` chip badge (`tvTxCardBadge`) in Row 1 of transaction cards in `LedgerFragment`.
  - Appended credit card metadata to Row 2 category description (e.g., `Shopping • Personal • 💳 Tata Neu Infinity`).
- **Proactive Upcoming Due Date Reminders & Daily Notifications**:
  - Added Overview screen countdown toasters (`item_due_reminder.xml`) displaying active alerts for:
    - LIC & Tata AIA policies with due dates within 14 days.
    - Credit cards with billed amount > 0 and due dates within 14 days.
  - Displays dynamic countdown pills (`Due in X days`, `Due Today`, `Overdue by X days`) that decrement daily.
  - Scheduled daily system background notification via Android `WorkManager` (`DueReminderWorker`) delivering exactly 1 notification per qualifying entity per day.

### Changed
- Configured default fallback index for `Tagged Credit Card` to Column 14 (Column N) and `Scanned For Budget Analysis / Processed` to Column 15 (Column O) in `androidscript.gs`.
- Updated `README.md` to document dynamic column header order resilience across both `Transactions` and `Credit Cards` sheets.
- Updated `FinanceRepository.java` to support unbilled amount mutations, credit card bill generation, due date rollovers, and transaction deletion reversals.

### Removed
- **Removed Deprecated & Dead Posting Actions (`androidscript.gs`)**:
  - Eliminated `action === 'updateTransaction'` and `action === 'addHolding'` endpoints from the Google Apps Script Web App gateway to strictly align with the add-and-delete-only transaction accounting model and active UI capabilities.
- **Removed Dead Code & Deprecated Components from Android Client**:
  - Removed unused `FinanceRepository.updateTransaction()` method.
  - Deleted orphaned `EditTransactionBottomSheet.java` dialog and `dialog_edit_transaction.xml` layout, fully standardizing transaction inspection on `TransactionDetailsBottomSheet`.

---

## [v1.8] - 2026-11-07

### Added
- **1-Tap 'Mark as Paid' for Insurance Policies (`AccountsFragment`)**:
  - Automatically advances due date by +1 year ($y \rightarrow y + 1$), capped by policy maturity date.
  - Updates last paid date to today, sets status to `Active`, and flushes immediately to Google Sheets.
- **Transaction Add & Delete Only Architecture**:
  - Removed transaction editing to maintain financial audit integrity and prevent historical balance corruption.
- **Universal Custom Calendar Dialog V2 (`CustomCalendarDialog.java`)**:
  - Dark-themed dialog matching FinMngr design system with custom header, day grid, and year pickers.

### Changed
- **Zero-Latency Dynamic Cache-Busting Engine**:
  - Appended high-resolution timestamps and cryptographically unique nonces to all GET requests to bypass ISP and Google Front End (GFE) intermediate caches.
  - Implemented optimistic in-memory transaction preservation (`mergeRecentLocalTransactions`) to eliminate UI flicker while Google Sheets replica propagation occurs.
- **Server-Side Flush Pipeline**:
  - Added `SpreadsheetApp.flush()` before and after running balance calculations in `androidscript.gs` to guarantee immediate persistence.

---

## [v1.0.0] - [v1.7.0] - Baseline Core Architecture

### Added
- **Core Financial Tracking**:
  - Income, Expense, and Investment tracking with 6th-to-5th monthly billing cycles.
  - Chronological running balances per bank account and loan account via `calculateRemainders()`.
  - Mutual fund portfolio tracker with live NAV updates and Buy/Redeem transaction logging.
  - SIP Tracer for monthly outlay tracking and execution verification.
  - Interactive Cycle Analytics charts comparing Budget vs. Actual Spends vs. Investments.
  - Google Account OAuth 2.0 integration with strict access control and email whitelisting.
- **Google Apps Script REST Gateway**:
  - Serverless Google Apps Script Web App providing bidirectional synchronization between Google Sheets and Android client.
- **Custom Build & Packaging System**:
  - Out-of-tree NVMe temporary build directory routing to avoid OneDrive file-locking thrashing.
  - Automatic signed APK mirroring to `FinanceManager.apk` at the repository root.
