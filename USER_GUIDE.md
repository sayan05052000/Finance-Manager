# Finance Manager — End-User Guide

This guide covers installing Finance Manager, signing in, using the main features, and safely resetting a workspace. It is written for app users; developer/build instructions are in [`README.md`](README.md).

**This guide is for users who do not have access to the owner's Google Sheet.** The app does not provide Google Sheets sync or the Holdings screen for these accounts. You do not need spreadsheet access: your workspace is stored locally and can optionally sync through your own Google Drive account or paired devices over LAN. Your data is separate from the owner's Sheet.

## Contents

- [Download and install](#download-and-install)
  - [Android](#android)
  - [Windows](#windows)
- [First sign-in and workspace types](#first-sign-in-and-workspace-types)
- [Using the app](#using-the-app)
- [Adding a transaction](#adding-a-transaction)
- [Syncing and offline work](#syncing-and-offline-work)
- [Reset and start-fresh guide](#reset-and-start-fresh-guide)
- [Privacy and safety](#privacy-and-safety)
- [Troubleshooting](#troubleshooting)

## Download and install

Download only from the links below. The links are stable: the release file is replaced in Drive without changing its file ID.

- [Android APK](https://drive.usercontent.google.com/download?id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ&export=download&confirm=t) — currently version 26.0.0 (version code 126), R8-minified release with app-specific Baseline Profile (debug-signed fallback for seamless upgrades).
- [Windows installer](https://drive.usercontent.google.com/download?id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr&export=download&confirm=t) — currently version 26.0.0, Room SQLite encrypted cache + ProGuard-shrunk JDK 21 bundled runtime.

> **In-App Help & Upfront 1-Tap Updates:** The first time you sign in with an account, the **Welcome User Guide & Interactive Tour** appears upfront automatically — featuring smooth step-by-step spotlight highlights (`~1 min`), plain-language cards covering the full-width built-in calculator (`%`, brackets, 4-dec math), `Target Bal ▾`, `More (Cycle / Transfer) ▾`, Ledger swipe gestures, Bank Accounts (`+ Account`), Loans & Receivables (`+ Loan / Ledger`), Categories, Credit Cards, SIPs, Savings Goals, Insurance policies, 6 animated themes & text style, and Previous/Next topic navigation. Afterward, reopen it anytime directly from the visible **Book (Guide)** button on the top bar (or **App Guide** on Overview). Whenever a newer version is published, a **New Update Available** dialog pops up upfront automatically with a 1-tap **Update Now** button.

### Android

Finance Manager supports Android 8.0 and newer. It is installed from an APK rather than the Play Store.

1. Open the [Android APK link](https://drive.google.com/uc?export=download&id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ) on your device and download `FinanceManager.apk`.
2. Open the downloaded file from the browser or Downloads/file manager.
3. If Android asks, allow that browser or file manager to install unknown apps. Return to the installer and continue.
4. Open Finance Manager and sign in with the Google account for the workspace you intend to use.

To update an existing installation, download and install the new APK over the existing app. If Android reports a signature or package conflict, do not uninstall immediately: uninstalling can remove local-only data and pending changes. First sync or otherwise secure anything you need, then confirm that the replacement APK is from the official link.

### Windows

Finance Manager supports Windows 10 and 11.

1. Download the [Windows installer](https://drive.usercontent.google.com/download?id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr&export=download&confirm=t) and run it.
2. Follow the installer prompts. If Windows shows a security warning, confirm that you downloaded the installer from the link above; cancel if the source or file is unexpected.
3. Launch **Finance Manager** from the Start Menu.
4. Sign in with the Google account for the workspace you intend to use.

The downloaded `FinanceManager.exe` is the installer, not the running app. After installation, the app launcher is normally:

```text
%LOCALAPPDATA%\Programs\FinanceManagerApp\FinanceManager.exe
```

Uninstalling and reinstalling is not a workspace reset. Local data or cloud-synced data may remain; use the reset guide below when you intend to clear a workspace.

## First sign-in and workspace types

Choose your Google account carefully. This guide assumes you sign in with an account that is **not** the configured Sheets owner. For this account, Google Sheets sync is disabled and the app does not grant access to the owner's spreadsheet. You do not need to request or configure Sheet access to use your workspace.

Your workspace is account-scoped local data. You can optionally sync it using your own Google Drive account or pair your devices over LAN. Drive sync is not Google Sheets sync and does not upload your data to the owner's Sheet. Sign out before handing your device to someone else.

For a new local workspace, open **Accounts** and set up categories/subcategories, bank accounts and opening balances, loans/receivables, and a budget. Add data gradually and check the account or loan selected before saving transactions.

## Using the app

The main navigation contains:

| Screen | What you can do |
|---|---|
| **Overview** | Review estimated net worth, inline cycle budget progress, bank balance, available holdings value, current-cycle spend, card dues, recent activity, and upcoming reminders. |
| **Cycle** | Review the budget, spend, remainder, daily amount available, past cycles, daily trajectory, and filterable subcategory comparisons. Tap any subcategory or past cycle card to inspect its transactions in Ledger. Local workspaces can configure the cycle start day and budget here. |
| **Holdings** | This screen is restricted to the configured Sheets account and is not available in the no-Sheet-access mode described in this guide. |
| **Ledger** | Search or quick-filter (`All / Expense / Income / Transfer`) transactions, view live Expense/In/Net totals and `↑ Top` jump, inspect details, add entries, **Repeat** an existing entry, and edit or delete entries. A transaction with a destination is shown as one item with both sides in its details. |
| **Accounts** | Manage **Banks** and **Loans** in separate tabs alongside Cards, SIPs, Goals, and Insurance, filter out ₹0 entries persistently with **Non-Zero**, search entity popups (**Open in Ledger →**), 1-tap **Pay Bill** on billed cards, and use tappable summary KPI cards. |

Use the search fields and pickers to find accounts, loans, cards, categories, and schemes. Privacy masking hides values on screen only; it does not change stored or synced data.

### Cards and tagged transactions

To tag a credit-card transaction, select the `CREDIT CARD` loan on the source or destination side, then select that side's card. The source and destination selectors work independently. Choose whether the transaction affects unbilled activity or a billed statement as appropriate.

From **Accounts → Cards**, review card details and transactions. **Bill Generated** moves eligible unbilled activity into billed state. **Mark Paid +1m** records the payment and advances the due date. Review the amount and date shown by the app before confirming.

### Other planning features

- **SIPs:** In **Accounts → SIPs**, review the fund, current/next amount and status, linked bank, and platform. Update payment status or advance the cycle after reviewing the record.
- **Goals:** In **Accounts → Goals**, create a goal with a manual balance or link it to selected bank-account and mutual-fund bucket percentages. Check allocations before saving.
- **Insurance:** In **Accounts → Insurance**, maintain policy and due-date details. **Mark Paid +1 Yr** records the payment and advances the due date, bounded by maturity.
- **Mutual-fund trades:** Use **MF Trade / Buy / Redeem** from Overview or Holdings. Review the scheme, NAV, amount, units, bucket, folio, and platform before submitting. Amount and units may be derived from one another using NAV.

## Adding a transaction

1. Open **Ledger** (or tap `+`) — the primary amount field auto-focuses immediately.
2. Choose your transaction type (`Expense`, `Income`, or `Transfer / DNC`), enter the amount directly or tap **`Target Bal ▾`** to enter a target Bank/Loan balance (calculator evaluates up to 4 decimals with inline math like `450+120` or `1000+18%`, while saved ledger amounts round cleanly to 2 decimals), optional notes, and sub-category (from quick chips or the searchable picker). **`Target Bal ▾`** always keeps your selected type and computes the exact Debit/Credit adjustment automatically (negative targets and negative Expense reversals supported).
3. Under **Paid From**, choose **Bank Account** or **Loan / Credit Pool** and tap a frequent source chip or pick from the list. A source is required.
4. Optionally expand **+ Add Destination / Transfer** and choose the destination **Bank Account** or **Loan / Credit Pool**.
5. If either side uses the `CREDIT CARD` loan, select its card and set its billed/unbilled impact independently.
6. Confirm the date (`Today` / `Yesterday` / calendar) and auto-selected billing cycle, then save. The app updates the local view immediately; syncing may happen automatically or when you choose Sync.

`Expense` records a debit and counts toward spending. `Income` records a credit. `Do not Consider` affects balances but is excluded from normal budget spend; it does not make the transaction disappear from balances.

A destination is stored in the Google Sheet as a second ordinary transaction row with reversed debit/credit and an associated sync ID. The source row keeps the selected type; the destination row is always `Do not Consider`, so it affects the destination balance but is not counted again as income or expense. No destination columns are required in the Sheet. The app combines the matched rows in the UI. If you have no destination, only the source row is saved.

## Syncing and offline work

- **Google Sheets:** unavailable for the account type covered by this guide. Your local edits are not sent to, and do not change, the owner's spreadsheet.
- **Google Drive:** optional for your local workspace. Enable it from the account/workspace controls and sign into the same Google account on each device. The Drive bundle is not encrypted by the app before upload; protect your Google account.
- **LAN peer sync:** pair devices that belong to you and use a network you trust.

Use the sync control to sync now. Windows also supports `F5`. Review the queue before discarding anything; clearing queued changes can permanently lose edits that have not reached your other devices or Drive workspace.

The default budget cycle runs from the 6th through the 5th of the following month. Local workspaces can choose a start day from 1 to 28. Date and cycle calculations use India Standard Time.

## Reset and start-fresh guide

> **Warning:** Reset removes workspace data from the current device and clears its pending changes. It is not an undo operation. Sync or copy any information you want to keep before resetting.

### Reset a local workspace

1. Confirm that you are signed into the Google account whose local workspace you intend to clear.
2. If you need any queued edits, sync them first and confirm synchronization completed.
3. Open the Google Account/workspace control in the app.
4. Choose **Reset Local Workspace (Start Fresh)**.
5. The reset happens on this device. Recreate your categories, accounts, loans, and budget if you want to use the workspace again.

The reset clears local workspace data and pending changes. It does not sign you out or reset your account credentials/PIN.

### Reset this device and its Google Drive workspace

This option appears for a local workspace when Google Drive sync is enabled.

1. Confirm the signed-in Google account is the one whose Drive workspace you intend to replace.
2. Sync any work you want to keep. Make sure other devices have finished syncing.
3. Open the Google Account/workspace control.
4. Choose **Reset Device & Drive Workspace (Start Fresh)** and allow the Drive sync to complete.
5. Start with a new workspace on this device. Devices using that same synced workspace may receive the reset when they next sync through Drive or LAN.

This replaces the Drive workspace bundle with a fresh workspace; it is not a way to delete data from a Google Sheet. If sync reports an error, check the account and sync status before using other devices.

### What a reset does not touch

The reset controls described here operate only on your account's local workspace and, if selected, your own Google Drive workspace. They do **not** erase, reset, or grant access to the configured owner's Google Sheet. Signing out, uninstalling, or clearing app data also does not delete your Drive workspace.

Your account cannot use the app to change or remove information in the Sheets-backed workspace. If you believe you need a change to that data, contact its owner/administrator rather than trying to work around the access restriction.

## Privacy and safety

- Check the signed-in account before viewing, syncing, resetting, or handing over a device.
- Drive sync stores a workspace bundle in the account's private Drive app-data area, but the app does not add client-side encryption to that bundle.
- Privacy masking only changes what is displayed in the app. It does not redact synced data, exports, or screenshots.
- Avoid sharing screenshots, exported files, or device backups containing financial information.
- A reset is separate from signing out, uninstalling, deleting a Google Drive file, and editing a Google Sheet. Choose the operation that matches what you intend to remove.

## Troubleshooting

| Problem | What to try |
|---|---|
| APK will not install | Confirm Android is version 8.0 or newer; allow installation for the browser/file manager if prompted; verify the download completed. Do not uninstall an existing copy until you have synced or secured local-only work. |
| Windows installer opens but the app does not | The downloaded EXE is an installer. Launch Finance Manager from the Start Menu or the installed-app path shown above. |
| Sign-in shows the wrong workspace | Open the account control, verify the Google email, and switch to the intended account. Do not reset a workspace just to switch accounts. |
| Changes remain queued | Check the network and signed-in account, then sync. Do not discard queued changes unless you intend to lose them. |
| Drive sync is unavailable | Enable Drive sync, approve the Drive app-data permission, and use the same Google account on both devices. |
| A destination appears as two Sheet rows | This is expected. The app displays a matched source/destination pair as one item; do not edit the `destination:` sync ID manually. |
| A reset did not finish | Check the displayed sync status and account. Do not reset again or start syncing other devices until you understand whether the Drive overwrite completed. |
| A date appears in a different budget cycle | Check the date and cycle start day. The default cycle is 6th–5th and dates use India Standard Time. |

For further help, include the app version, device/Windows version, and a short description of the issue. Do not include passwords, API secrets, access tokens, or real transaction details.
