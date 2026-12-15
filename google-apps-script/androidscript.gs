// ============================================================================
// SECTION 1: Core Automation & Transactions Processing
// ============================================================================

const MONTH_NAMES = [
  "January", "February", "March", "April",
  "May", "June", "July", "August",
  "September", "October", "November", "December"
];

function processTransactionsRows() {
  SpreadsheetApp.flush();
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = ss.getSheetByName('Transactions');
  const budgetSheet = ss.getSheetByName('Budget');
  if (!sheet || !budgetSheet) {
    console.warn('processTransactionsRows: "Transactions" or "Budget" sheet not found.');
    return;
  }

  const lastRow = sheet.getLastRow();
  const lastCol = sheet.getLastColumn();
  if (lastRow < 2 || lastCol < 13) return;

  const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0];
  let markerCol = headers.findIndex(h => {
    const s = String(h || '').toLowerCase().trim();
    return s.includes('scanned') || s.includes('budget analisys') || s.includes('budget analysis');
  }) + 1;
  if (markerCol < 1) {
    markerCol = lastCol;
  }

  const dateColIdx = 0; // Column A (1-based: 1)
  const creditColIdx = 1; // Column B (1-based: 2)
  const debitColIdx = 2; // Column C (1-based: 3)
  const netColIdx = 3; // Column D (1-based: 4)
  const subCategoryColIdx = 5; // Column F (1-based: 6)
  const categoryColIdx = 9; // Column J (1-based: 10)
  const yearColIdx = 10; // Column K (1-based: 11)
  const monthColIdx = 11; // Column L (1-based: 12)
  const debitNoSignColIdx = 12; // Column M (1-based: 13)
  const markerColIdx = markerCol - 1;

  const transactions = sheet.getRange(1, 1, lastRow, Math.max(13, markerCol)).getValues();
  const budgetData = budgetSheet.getDataRange().getValues();

  // Build O(1) lookup map of SubCategory -> Category Name from 'Category Tables'
  const categoryMap = new Map();
  const categorySheet = ss.getSheetByName('Category Tables');
  if (categorySheet && categorySheet.getLastRow() >= 2) {
    const catData = categorySheet.getRange(2, 1, categorySheet.getLastRow() - 1, 2).getValues();
    for (let c = 0; c < catData.length; c++) {
      const catName = String(catData[c][0] || '').trim();
      const subCatName = String(catData[c][1] || '').trim().toLowerCase();
      if (catName && subCatName && !categoryMap.has(subCatName)) {
        categoryMap.set(subCatName, catName);
      }
    }
  }

  // Build O(1) lookup set of existing Year-Month keys in Budget
  const existingBudgetKeys = new Set();
  for (let j = 1; j < budgetData.length; j++) {
    const bYear = budgetData[j][0];
    const bMonth = budgetData[j][2];
    if (bYear !== "" && bMonth !== "") {
      existingBudgetKeys.add(bYear + "-" + bMonth);
    }
  }

  const yearUpdates = [];
  const monthUpdates = [];
  const markerUpdates = [];
  const creditUpdates = [];
  const debitColUpdates = [];
  const netUpdates = [];
  const categoryUpdates = [];
  const debitUpdates = [];
  const newBudgetRows = [];
  const transactionKeys = new Set();

  let hasProcessedUpdates = false;
  let hasCreditUpdates = false;
  let hasDebitColUpdates = false;
  let hasNetUpdates = false;
  let hasCategoryUpdates = false;
  let hasDebitUpdates = false;

  for (let i = 1; i < transactions.length; i++) {
    const row = transactions[i];
    const dateValue = row[dateColIdx];
    const processed = row[markerColIdx];

    if (dateValue && !processed) {
      const date = dateValue instanceof Date ? dateValue : new Date(dateValue);
      if (!isNaN(date.getTime())) {
        let monthFinal = date.getMonth() + 1;
        let yearFinal = date.getFullYear();

        if (date.getDate() <= 5) {
          if (monthFinal === 1) {
            monthFinal = 12;
            yearFinal -= 1;
          } else {
            monthFinal -= 1;
          }
        }

        const key = yearFinal + "-" + monthFinal;
        if (!existingBudgetKeys.has(key)) {
          existingBudgetKeys.add(key);
          newBudgetRows.push([yearFinal, getMonthName(monthFinal), monthFinal, ""]);
        }

        row[yearColIdx] = yearFinal;
        row[monthColIdx] = monthFinal;
        row[markerColIdx] = "Done";
        hasProcessedUpdates = true;
      }
    }

    if (dateValue && row[yearColIdx] !== "" && row[monthColIdx] !== "") {
      transactionKeys.add(row[yearColIdx] + "-" + row[monthColIdx]);
    }

    yearUpdates.push([row[yearColIdx]]);
    monthUpdates.push([row[monthColIdx]]);
    markerUpdates.push([row[markerColIdx]]);

    let creditVal = row[creditColIdx];
    if (creditVal === "" || creditVal == null) {
      creditVal = 0;
      hasCreditUpdates = true;
    }
    creditUpdates.push([creditVal]);

    let debitVal = row[debitNoSignColIdx];
    if (debitVal === "" || debitVal == null) {
      debitVal = 0;
      hasDebitUpdates = true;
    }
    debitUpdates.push([debitVal]);

    const numDebit = Number(debitVal);
    const debitSigned = (debitVal === "" || debitVal === null || isNaN(numDebit))
      ? ""
      : (numDebit === 0 ? 0 : -numDebit);
    if (row[debitColIdx] !== debitSigned) {
      hasDebitColUpdates = true;
  }
    debitColUpdates.push([debitSigned]);

    const netVal = (creditVal === "" && debitSigned === "")
      ? ""
      : Math.round((Number(creditVal || 0) + Number(debitSigned || 0)) * 100) / 100;
    if (row[netColIdx] !== netVal) {
      hasNetUpdates = true;
    }
    netUpdates.push([netVal]);

    const subCatKey = String(row[subCategoryColIdx] || '').trim().toLowerCase();
    let categoryVal = row[categoryColIdx];
    if (subCatKey && categoryMap.has(subCatKey)) {
      const mappedCategory = categoryMap.get(subCatKey);
      if (categoryVal !== mappedCategory) {
        categoryVal = mappedCategory;
        hasCategoryUpdates = true;
      }
    }
    categoryUpdates.push([categoryVal]);
  }

  const numDataRows = transactions.length - 1;
  if (hasProcessedUpdates) {
    sheet.getRange(2, 11, numDataRows, 1).setValues(yearUpdates);
    sheet.getRange(2, 12, numDataRows, 1).setValues(monthUpdates);
    sheet.getRange(2, markerCol, numDataRows, 1).setValues(markerUpdates);
  }
  if (hasCreditUpdates) {
    sheet.getRange(2, 2, numDataRows, 1).setValues(creditUpdates);
  }
  if (hasDebitColUpdates) {
    sheet.getRange(2, 3, numDataRows, 1).setValues(debitColUpdates);
  }
  if (hasNetUpdates) {
    sheet.getRange(2, 4, numDataRows, 1).setValues(netUpdates);
  }
  if (hasCategoryUpdates) {
    sheet.getRange(2, 10, numDataRows, 1).setValues(categoryUpdates);
  }
  if (hasDebitUpdates) {
    sheet.getRange(2, 13, numDataRows, 1).setValues(debitUpdates);
  }

  if (newBudgetRows.length > 0) {
    const budgetLastRow = budgetSheet.getLastRow();
    budgetSheet.getRange(budgetLastRow + 1, 1, newBudgetRows.length, 4).setValues(newBudgetRows);
  }

  // Delete orphaned Budget rows backwards to avoid row-index shifting
  for (let i = budgetData.length - 1; i >= 1; i--) {
    const key = budgetData[i][0] + "-" + budgetData[i][2];
    if (!transactionKeys.has(key)) {
      budgetSheet.deleteRow(i + 1);
    }
  }

  calculateRemainders();
  updateGoalsOccurredTillDate();
  SpreadsheetApp.flush();
  invalidateDbCacheAndBumpRevision();
}

function onEdit(e) {
  try {
    invalidateDbCacheAndBumpRevision();
  } catch (ignored) {}
}

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('Finance Automation')
    .addItem('Recalculate Remainder', 'calculateRemainders')
    .addItem('Process All Transactions', 'processTransactionsRows')
    .addItem('Sort Transactions', 'sortTransactionsByDateAsc')
    .addItem('Update Goals Occurred Till Date', 'updateGoalsOccurredTillDate')
    .addItem('Process All Mututal FUnd Transactions', 'processMutualFunds')
    .addItem('Update Mutual Fund Holdings', 'updateMutualFundHoldings')
    .addToUi();
}

function updateCosting() {
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName('Expense Tracker');
  if (!sheet) return;
  updateCurrentMonthCosting(sheet);
  if (new Date().getDate() === 5) {
    updatePreviousMonthsCost(sheet);
  }
}

function updateCurrentMonthCosting(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return;
  const amountValues = sheet.getRange(2, 4, lastRow - 1, 1).getValues();
  sheet.getRange(2, 10, lastRow - 1, 1).setValues(amountValues);
}

function updatePreviousMonthsCost(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return;
  const currMonthValues = sheet.getRange(2, 10, lastRow - 1, 1).getValues();
  sheet.getRange(2, 8, lastRow - 1, 1).setValues(currMonthValues);
}

function updateMonthYearColumn() {
  if (new Date().getDate() !== 6) return;
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName('Expense Tracker');
  if (!sheet) return;

  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return;

  const currMonthYearValues = sheet.getRange(2, 5, lastRow - 1, 2).getValues();
  const monthArray = [];
  const yearArray = [];

  for (let i = 0; i < currMonthYearValues.length; i++) {
    const currYear = currMonthYearValues[i][0];
    const currMonth = currMonthYearValues[i][1];
    if (currMonth != 12) {
      monthArray.push([currMonth + 1]);
      yearArray.push([currYear]);
    } else {
      monthArray.push([1]);
      yearArray.push([currYear + 1]);
    }
  }

  sheet.getRange(2, 5, lastRow - 1, 1).setValues(yearArray);
  sheet.getRange(2, 6, lastRow - 1, 1).setValues(monthArray);
}

function createExactTimeTrigger() {
  const existingHandlers = new Set(
    ScriptApp.getProjectTriggers().map(t => t.getHandlerFunction())
  );

  if (!existingHandlers.has('updateCosting')) {
    ScriptApp.newTrigger('updateCosting')
      .timeBased()
      .atHour(23)
      .nearMinute(59)
      .everyDays(1)
      .create();
  }

  if (!existingHandlers.has('updateMonthYearColumn')) {
    ScriptApp.newTrigger('updateMonthYearColumn')
      .timeBased()
      .atHour(0)
      .nearMinute(1)
      .everyDays(1)
      .create();
  }
}

function getMonthName(monthNumber) {
  return MONTH_NAMES[monthNumber - 1];
}

function sortTransactionsByDateAsc() {
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName("Transactions");
  if (!sheet) return;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return;
  const range = sheet.getRange(2, 1, lastRow - 1, sheet.getLastColumn());
  range.sort({ column: 1, ascending: true });
  invalidateDbCacheAndBumpRevision();
}

function calculateDailyInterest() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const loanSheet = ss.getSheetByName('Current Loan OutStanding');
  const transSheet = ss.getSheetByName('Transactions');

  if (!loanSheet || !transSheet) {
    console.warn("One or more sheets not found.");
    return;
  }

  const loanData = loanSheet.getDataRange().getValues();
  const now = new Date();
  const dateStr = Utilities.formatDate(now, 'Asia/Kolkata', 'dd/MM/yyyy');
  const syncTimestamp = now.toISOString().split('.')[0] + 'Z';
  const newRows = [];

  for (let i = 1; i < loanData.length; i++) {
    const accountName = loanData[i][0];
    const balance = loanData[i][1];
    const interestRate = loanData[i][2] / 100;

    if (balance < 0 && interestRate > 0) {
      const interestAmount = +(Math.abs(balance) * interestRate / 365).toFixed(2);
      if(balance<0){
      newRows.push([
        dateStr,           // Date
        "",                // Credit
        "",                // Debit
        "",                // NET
        "",                // Remainder
        "Interest",        // Sub Category
        "Do not Consider", // Type
        accountName,       // Loans
        "",                // Account
        "",                // Category
        "",                // Year
        "",                // Month
        interestAmount,    // Debit without Sign
        "",                // Tagged Credit Card
        "FALSE",           // Is effecting unbilled amount
        "",                // Scanned For Budget Analisys
        Utilities.getUuid(), // Sync ID
        syncTimestamp      // Sync Updated At
      ]);}else if(balance>0){
        newRows.push([
        dateStr,           // Date
        interestAmount,                // Credit
        "",                // Debit
        "",                // NET
        "",                // Remainder
        "Interest",        // Sub Category
        "Do not Consider", // Type
        accountName,       // Loans
        "",                // Account
        "",                // Category
        "",                // Year
        "",                // Month
        "",                // Debit without Sign
        "",                // Tagged Credit Card
        "FALSE",           // Is effecting unbilled amount
        "",                // Scanned For Budget Analisys
        Utilities.getUuid(), // Sync ID
        syncTimestamp      // Sync Updated At
      ]);
      }
      console.log("Queued interest for " + accountName + ": " + interestAmount);
    }
  }

  if (newRows.length > 0) {
    const startRow = transSheet.getLastRow() + 1;
    transSheet.getRange(startRow, 1, newRows.length, newRows[0].length).setValues(newRows);
    if (typeof processTransactionsRows === 'function') {
      try {
        processTransactionsRows();
      } catch (eProc) {
        console.warn('calculateDailyInterest processTransactionsRows error: ' + eProc);
      }
    }
    invalidateDbCacheAndBumpRevision();
  }
}

// ============================================================================
// SECTION 2: Mutual Funds & AMFI NAV Processing
// ============================================================================

function normalizeMfKey_(val) {
  return String(val === null || val === undefined ? '' : val).trim().toLowerCase();
}

function doesHoldingMatchMfTx_(holdingRow, txRow, overrideSchemeName) {
  const hCode = normalizeMfKey_(holdingRow[1]);
  const tCode = normalizeMfKey_(txRow[17]);
  if (hCode !== '' && tCode !== '' && hCode !== tCode) return false;
  const hName = normalizeMfKey_(overrideSchemeName !== undefined ? overrideSchemeName : holdingRow[0]);
  const tName = normalizeMfKey_(txRow[0]);
  // Match by scheme code (preferred) or by scheme name (fallback when code is missing on either side)
  const matchByCode = hCode !== '' && tCode !== '' && hCode === tCode;
  const matchByName = hName !== '' && tName !== '' && hName === tName;
  if (!matchByCode && !matchByName) return false;
  // Remaining fields must agree regardless of which identity matched
  return normalizeMfKey_(holdingRow[2]) === normalizeMfKey_(txRow[1]) &&
    normalizeMfKey_(holdingRow[3]) === normalizeMfKey_(txRow[3]) &&
    normalizeMfKey_(holdingRow[4]) === normalizeMfKey_(txRow[4]) &&
    normalizeMfKey_(holdingRow[5]) === normalizeMfKey_(txRow[6]) &&
    normalizeMfKey_(holdingRow[7]) === normalizeMfKey_(txRow[5]);
}

function findHoldingRowForMfTxReversal_(holdingsValues, txRow) {
  const txCode = normalizeMfKey_(txRow[17]);
  const txId = normalizeMfKey_(txRow[1]);
  const txName = normalizeMfKey_(txRow[0]);
  const txCategory = normalizeMfKey_(txRow[3]);
  const txFundSubCategory = normalizeMfKey_(txRow[4]);
  const txSavingsType = normalizeMfKey_(txRow[6]);
  const txPlatform = normalizeMfKey_(txRow[5]);
  let bestIndex = -1;
  let bestScore = -Infinity;

  for (let i = 1; i < holdingsValues.length; i++) {
    const holding = holdingsValues[i];
    const holdingCode = normalizeMfKey_(holding[1]);
    const holdingId = normalizeMfKey_(holding[2]);
    const holdingName = normalizeMfKey_(holding[0]);
    const codeMatches = txCode !== '' && holdingCode !== '' && txCode === holdingCode;
    const idMatches = txId !== '' && holdingId !== '' && txId === holdingId;
    const nameMatches = txName !== '' && holdingName === txName;

    if (txCode !== '' && holdingCode !== '' && !codeMatches) continue;
    if (!codeMatches && !idMatches && !nameMatches) continue;

    let score = 0;
    const holdingCategory = normalizeMfKey_(holding[3]);
    const holdingFundSubCategory = normalizeMfKey_(holding[4]);
    const holdingSavingsType = normalizeMfKey_(holding[5]);
    const holdingPlatform = normalizeMfKey_(holding[7]);

    if (txSavingsType !== '' && holdingSavingsType !== '') score += txSavingsType === holdingSavingsType ? 8 : -8;
    if (txPlatform !== '' && holdingPlatform !== '') score += txPlatform === holdingPlatform ? 4 : -4;
    if (txCategory !== '' && holdingCategory !== txCategory) score--;
    if (txFundSubCategory !== '' && holdingFundSubCategory !== txFundSubCategory) score--;

    if (score > bestScore) {
      bestIndex = i;
      bestScore = score;
    }
  }
  return bestIndex;
}

function deleteMfTransactionRowPreservingMap_(sheet, rowToDelete, lastRow, lastCol) {
  if (rowToDelete === 2) {
    const row2Formulas = sheet.getRange(2, 1, 1, lastCol).getFormulas()[0];
    if (lastRow <= 2) {
      // Clear only manual input columns so Row 2 =MAP(...) formulas in A(1), I(9), K(11), O(15), P(16) survive
      sheet.getRange(2, 2, 1, 7).clearContent();
      sheet.getRange(2, 10, 1, 1).clearContent();
      sheet.getRange(2, 12, 1, 3).clearContent();
      if (lastCol >= 17) {
        sheet.getRange(2, 17, 1, lastCol - 16).clearContent();
      }
    } else {
      sheet.deleteRow(2);
      for (let c = 0; c < row2Formulas.length; c++) {
        if (row2Formulas[c]) {
          sheet.getRange(2, c + 1).setFormula(row2Formulas[c]);
        }
      }
    }
  } else {
    sheet.deleteRow(rowToDelete);
  }
}

function reverseMfTransactionOnHoldings_(ss, txRow, processedColIdx, fallbackTx) {
  if (!txRow) return;
  if (processedColIdx >= 0 && !normalizeMfKey_(txRow[processedColIdx]).includes('done')) {
    // Transaction was never applied to Mutual Investment Holdings by processMutualFunds()
    return;
  }
  const txUnits = Number(txRow[11]) || 0;
  if (Math.abs(txUnits) <= 0.00001) return;

  const mutualFundHoldings = ss.getSheetByName('Mutual Investment Holdings');
  if (!mutualFundHoldings) return;

  const txNav = Number(txRow[12]) || 0;
  const rawActual = Number(txRow[9]);
  const rawAmount = Number(txRow[8]);
  const fallbackActual = fallbackTx ? Number(fallbackTx.actualInvested) : NaN;
  const fallbackAmount = fallbackTx ? Number(fallbackTx.amount) : NaN;

  const txInvestedAmt = (!isNaN(rawActual) && rawActual > 0)
    ? rawActual
    : ((!isNaN(rawAmount) && Math.abs(rawAmount) > 0)
      ? Math.abs(rawAmount)
      : ((!isNaN(fallbackActual) && fallbackActual > 0)
        ? fallbackActual
        : ((!isNaN(fallbackAmount) && Math.abs(fallbackAmount) > 0)
          ? Math.abs(fallbackAmount)
          : (Math.abs(txUnits) * txNav))));

  const holdingsValues = mutualFundHoldings.getDataRange().getValues();
  const effectiveTxRow = txRow.slice();
  if (!effectiveTxRow[0] && fallbackTx && fallbackTx.schemeName) {
    effectiveTxRow[0] = fallbackTx.schemeName;
  }

  const matchIdx = findHoldingRowForMfTxReversal_(holdingsValues, effectiveTxRow);

  if (matchIdx >= 1) {
    const hRow = holdingsValues[matchIdx];
    const curUnits = Number(hRow[8]) || 0;
    const curAvgNav = Number(hRow[9]) || 0;
    const curInvested = Number(hRow[10]) || 0;

    // Reverse Buy (txUnits > 0): subtract units and invested amount.
    // Reverse Redeem (txUnits < 0): add redeemed units back and restore cost at holding avg NAV (or txNav).
    const newUnits = curUnits - txUnits;
    const newInvested = txUnits > 0
      ? Math.max(0, curInvested - txInvestedAmt)
      : curInvested + Math.abs(txUnits) * (curAvgNav > 0 ? curAvgNav : txNav);

    if (newUnits > 0.0001) {
      const avgNav = newInvested / newUnits;
      mutualFundHoldings.getRange(matchIdx + 1, 9, 1, 3).setValues([[
        Number(newUnits.toFixed(4)),
        Number(avgNav.toFixed(4)),
        Number(newInvested.toFixed(4))
      ]]);
    } else {
      const sheetRow = matchIdx + 1;
      const holdingsLastCol = Math.max(1, mutualFundHoldings.getLastColumn());
      if (sheetRow === 2) {
        const row2Formulas = mutualFundHoldings.getRange(2, 1, 1, holdingsLastCol).getFormulas()[0];
        if (holdingsValues.length <= 2) {
          mutualFundHoldings.getRange(2, 2).clearContent();
          mutualFundHoldings.getRange(2, 4, 1, 3).clearContent();
          mutualFundHoldings.getRange(2, 8, 1, 4).clearContent();
          if (holdingsLastCol >= 18) mutualFundHoldings.getRange(2, 18).clearContent();
        } else {
          mutualFundHoldings.deleteRow(2);
          for (let c = 0; c < row2Formulas.length; c++) {
            if (row2Formulas[c]) {
              mutualFundHoldings.getRange(2, c + 1).setFormula(row2Formulas[c]);
            }
          }
        }
      } else {
        mutualFundHoldings.deleteRow(sheetRow);
      }
    }
  } else if (txUnits < -0.0001) {
    // Reversing a full redemption that exhausted & removed the holding
    const restoreUnits = Math.abs(txUnits);
    const restoreNav = txNav > 0 ? txNav : (txInvestedAmt > 0 ? txInvestedAmt / restoreUnits : 0);
    const restoreInvested = restoreUnits * restoreNav;
    const restoredRow = [
      '',
      effectiveTxRow[17],
      effectiveTxRow[1],
      effectiveTxRow[3],
      effectiveTxRow[4],
      effectiveTxRow[6],
      '',
      effectiveTxRow[5],
      Number(restoreUnits.toFixed(4)),
      Number(restoreNav.toFixed(4)),
      Number(restoreInvested.toFixed(4))
    ];
    const row2Empty = holdingsValues.length === 2
      && !holdingsValues[1][1]
      && !holdingsValues[1][3]
      && !(Number(holdingsValues[1][8]) > 0);
    const targetRow = row2Empty ? 2 : Math.max(2, mutualFundHoldings.getLastRow() + 1);
    writeMfHoldingValueColumns_(mutualFundHoldings, targetRow, [restoredRow]);
  }
}

function writeMfHoldingValueColumns_(sheet, startRow, rows) {
  if (!rows || rows.length === 0) return;
  // Skip formula columns: A (1), C (3, Scheme Id =MAP), G (7, Savings Catgory =MAP), L:Q (12:17)
  const colB = rows.map(r => [r[1]]);
  const colsDtoF = rows.map(r => [r[3], r[4], r[5]]);
  const colsHtoK = rows.map(r => [r[7], r[8], r[9], r[10]]);
  sheet.getRange(startRow, 2, rows.length, 1).setValues(colB);
  sheet.getRange(startRow, 4, rows.length, 3).setValues(colsDtoF);
  sheet.getRange(startRow, 8, rows.length, 4).setValues(colsHtoK);
}

function processMutualFunds() {
  SpreadsheetApp.flush();
  applyXlookupFormula();

  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const mutualFundTransactions = ss.getSheetByName('Mutual Fund Transactions');
  const mutualFundHoldings = ss.getSheetByName('Mutual Investment Holdings');
  if (!mutualFundTransactions || !mutualFundHoldings) {
    console.warn('processMutualFunds: Required sheet(s) not found.');
    return;
  }

  const txValues = mutualFundTransactions.getDataRange().getValues();
  if (txValues.length < 2) {
    updateGoalsOccurredTillDate();
    SpreadsheetApp.flush();
    return;
  }

  const processedCol = txValues[0].findIndex(h => {
    const lower = String(h || '').toLowerCase().trim();
    return lower === 'processed' || lower === 'processed at sheet';
  }) + 1;
  if (processedCol < 1) {
    console.warn('processMutualFunds: "Processed" header column not found; aborting to avoid overwriting Sync ID.');
    return;
  }
  const processedColIdx = processedCol - 1;
  const holdingsValues = mutualFundHoldings.getDataRange().getValues();

  const existingHoldings = [];
  for (let j = 1; j < holdingsValues.length; j++) {
    existingHoldings.push({
      row: holdingsValues[j],
      sheetRow: j + 1,
      modified: false,
      deleted: false
    });
  }

  const newHoldings = [];
  let hasTxUpdates = false;
  let hasHoldingsModified = false;

  for (let i = 1; i < txValues.length; i++) {
    const data = txValues[i];
    const txUnits = Number(data[11]);
    const txNav = Number(data[12]);
    if (
      data[11] !== '' &&
      !isNaN(txUnits) &&
      Math.abs(txUnits) > 0.00001 &&
      data[12] !== '' &&
      !normalizeMfKey_(data[processedColIdx]).includes('done')
    ) {
      data[processedColIdx] = 'Done';
      hasTxUpdates = true;

      const rawActual = Number(data[9]);
      const rawAmount = Number(data[8]);
      const txInvestedAmt = (!isNaN(rawActual) && rawActual > 0)
        ? rawActual
        : ((!isNaN(rawAmount) && rawAmount > 0) ? rawAmount : (txUnits * (!isNaN(txNav) ? txNav : 0)));

      let matchedHolding = null;
      for (let j = 0; j < existingHoldings.length; j++) {
        const h = existingHoldings[j];
        if (h.deleted) continue;
        if (doesHoldingMatchMfTx_(h.row, data)) {
          matchedHolding = h;
          break;
        }
      }

      if (!matchedHolding) {
        for (let k = 0; k < newHoldings.length; k++) {
          const nh = newHoldings[k];
          if (nh.deleted) continue;
          if (doesHoldingMatchMfTx_(nh.row, data, nh.schemeName)) {
            matchedHolding = nh;
            break;
          }
        }
      }

      if (matchedHolding) {
        const holdingData = matchedHolding.row;
        const holdingsToUpdate = (Number(holdingData[8]) || 0) + txUnits;
        const investmentsToUpdate = txUnits > 0
          ? (Number(holdingData[10]) || 0) + txInvestedAmt
          : (Number(holdingData[10]) || 0) + txUnits * (Number(holdingData[9]) || 0);
        const avgNavToUpdate = holdingsToUpdate > 0.0001 ? investmentsToUpdate / holdingsToUpdate : 0;

        if (holdingsToUpdate > 0.0001) {
          holdingData[8] = Number(holdingsToUpdate.toFixed(4));
          holdingData[9] = Number(avgNavToUpdate.toFixed(4));
          holdingData[10] = Number(investmentsToUpdate.toFixed(4));
          matchedHolding.modified = true;
          hasHoldingsModified = true;
        } else {
          matchedHolding.deleted = true;
        }
      } else if (txUnits > 0.0001) {
        const avgNav = txInvestedAmt / txUnits;
        newHoldings.push({
          schemeName: data[0],
          deleted: false,
          modified: false,
          row: [
            '', data[17], data[1], data[3], data[4], data[6], '',
            data[5],
            Number(txUnits.toFixed(4)),
            Number(avgNav.toFixed(4)),
            Number(txInvestedAmt.toFixed(4))
          ]
        });
      }
    }
  }

  if (hasTxUpdates) {
    const processedUpdates = txValues.slice(1).map(row => [row[processedColIdx]]);
    mutualFundTransactions.getRange(2, processedCol, processedUpdates.length, 1).setValues(processedUpdates);
  }

  if (hasHoldingsModified && existingHoldings.length > 0) {
    const holdingsUpdates = existingHoldings.map(h => [h.row[8], h.row[9], h.row[10]]);
    mutualFundHoldings.getRange(2, 9, holdingsUpdates.length, 3).setValues(holdingsUpdates);
  }

  // Preserve Row 2 =MAP(...) formulas if Row 2 is among the exhausted holdings
  const activeExistingCount = existingHoldings.filter(h => !h.deleted).length;
  const row2MarkedDeleted = existingHoldings.length > 0 && existingHoldings[0].deleted;
  const holdingsLastCol = Math.max(1, mutualFundHoldings.getLastColumn());
  const row2Formulas = row2MarkedDeleted
    ? mutualFundHoldings.getRange(2, 1, 1, holdingsLastCol).getFormulas()[0]
    : null;

  const activeNewRows = newHoldings.filter(h => !h.deleted).map(h => h.row);

  if (activeExistingCount === 0 && existingHoldings.length > 0) {
    // Delete rows 3..N backwards, keep Row 2 intact so =MAP(...) formulas survive
    for (let j = existingHoldings.length - 1; j >= 1; j--) {
      mutualFundHoldings.deleteRow(existingHoldings[j].sheetRow);
    }
    if (activeNewRows.length > 0) {
      writeMfHoldingValueColumns_(mutualFundHoldings, 2, [activeNewRows[0]]);
      if (holdingsLastCol >= 18) mutualFundHoldings.getRange(2, 18).clearContent();
      if (activeNewRows.length > 1) {
        writeMfHoldingValueColumns_(mutualFundHoldings, 3, activeNewRows.slice(1));
      }
    } else {
      mutualFundHoldings.getRange(2, 2).clearContent();
      mutualFundHoldings.getRange(2, 4, 1, 3).clearContent();
      mutualFundHoldings.getRange(2, 8, 1, 4).clearContent();
      if (holdingsLastCol >= 18) mutualFundHoldings.getRange(2, 18).clearContent();
    }
  } else {
    // Delete exhausted holdings backwards to avoid row-index shifting
    for (let j = existingHoldings.length - 1; j >= 0; j--) {
      if (existingHoldings[j].deleted) {
        mutualFundHoldings.deleteRow(existingHoldings[j].sheetRow);
      }
    }
    if (row2MarkedDeleted && row2Formulas) {
      for (let c = 0; c < row2Formulas.length; c++) {
        if (row2Formulas[c]) {
          mutualFundHoldings.getRange(2, c + 1).setFormula(row2Formulas[c]);
        }
      }
    }
    if (activeNewRows.length > 0) {
      const startRow = Math.max(2, mutualFundHoldings.getLastRow() + 1);
      writeMfHoldingValueColumns_(mutualFundHoldings, startRow, activeNewRows);
    }
  }

  updateGoalsOccurredTillDate();
  SpreadsheetApp.flush();
  invalidateDbCacheAndBumpRevision();
}

function applyXlookupFormula() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const transactionsSheet = ss.getSheetByName("Mutual Fund Transactions");
  const navsSheet = ss.getSheetByName("All Nav");
  if (!transactionsSheet || !navsSheet) return;

  const lastTxRow = transactionsSheet.getLastRow();
  const lastNavRow = navsSheet.getLastRow();
  if (lastTxRow < 2 || lastNavRow < 2) return;

  const lookupArrayCol = 1;
  const returnArrayISINCol = 2;
  const returnArrayNavCol = 3;
  const outputISINCol = 2;
  const outputNAVCol = 14;

  const navsValues = navsSheet.getRange(2, 1, lastNavRow - 1, 3).getValues();
  const navLookupMap = new Map();
  const navLookupLowerMap = new Map();

  for (let i = 0; i < navsValues.length; i++) {
    const rawName = String(navsValues[i][lookupArrayCol - 1] || '').trim();
    if (!rawName) continue;
    const entry = {
      isin: navsValues[i][returnArrayISINCol - 1],
      nav: navsValues[i][returnArrayNavCol - 1]
    };
    if (!navLookupMap.has(rawName)) navLookupMap.set(rawName, entry);
    const lowerName = rawName.toLowerCase();
    if (!navLookupLowerMap.has(lowerName)) navLookupLowerMap.set(lowerName, entry);
  }

  const numTxRows = lastTxRow - 1;
  const transactionSchemes = transactionsSheet.getRange(2, 1, numTxRows, 1).getValues();
  const existingIsins = transactionsSheet.getRange(2, outputISINCol, numTxRows, 1).getValues();
  const existingNavs = transactionsSheet.getRange(2, outputNAVCol, numTxRows, 1).getValues();
  const isinResults = new Array(numTxRows);
  const navResults = new Array(numTxRows);

  for (let i = 0; i < numTxRows; i++) {
    const schemeName = String(transactionSchemes[i][0] || '').trim();
    const match = schemeName
      ? (navLookupMap.get(schemeName) || navLookupLowerMap.get(schemeName.toLowerCase()))
      : null;
    isinResults[i] = [match && match.isin ? match.isin : existingIsins[i][0]];
    navResults[i] = [match && match.nav !== '' && match.nav !== null && match.nav !== undefined ? match.nav : existingNavs[i][0]];
  }

  transactionsSheet.getRange(2, outputISINCol, numTxRows, 1).setValues(isinResults);
  transactionsSheet.getRange(2, outputNAVCol, numTxRows, 1).setValues(navResults);
}

function updateAMFICache() {
  const sheetName = "All Nav";
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const mutualFundHoldingsSheet = ss.getSheetByName("Mutual Investment Holdings");
  const TIMESTAMP = "Updated: " + new Date().toLocaleString();

  const urls = [
    "https://www.amfiindia.com/spages/NAVOpen.txt",
    "https://www.amfiindia.com/spages/NAVAll.txt"
  ];

  let data = "";
  for (let i = 0; i < urls.length; i++) {
    try {
      const response = UrlFetchApp.fetch(urls[i], { muteHttpExceptions: true });
      if (response.getResponseCode() === 200) {
        const tempText = response.getContentText();
        if (tempText.length > 300000) {
          data = tempText;
          Logger.log(`Successfully fetched data from: ${urls[i]}`);
          break;
        } else {
          Logger.log(`URL ${urls[i]} returned a truncated file. Trying fallback...`);
        }
      }
    } catch (e) {
      Logger.log(`Fetch failed for ${urls[i]}: ${e.toString()}`);
    }
  }

  if (data === "") {
    Logger.log("Both AMFI URLs failed or returned broken data today.");
    SpreadsheetApp.getUi().alert("Data fetch failed: Both AMFI URLs returned broken/empty data.");
    return;
  }

  const amfiMap = new Map();
  const rows = data.split('\n');

  for (let i = 1; i < rows.length; i++) {
    const row = rows[i].trim();
    if (row === "") continue;

    const splitData = row.split(";");
    if (splitData.length >= 8) {
      const schemeCode = splitData[0].trim();
      let navValue = parseFloat(splitData[4].trim());
      if (isNaN(navValue)) navValue = splitData[6].trim();

      amfiMap.set(schemeCode, {
        schemeName: splitData[3].trim().toUpperCase(),
        isin: splitData[1].trim(),
        nav: navValue,
        date: splitData[7].trim()
      });
    }
  }

  const sheet = ss.getSheetByName(sheetName);
  if (!sheet) {
    SpreadsheetApp.getUi().alert(`Sheet '${sheetName}' does not exist.`);
    return;
  }

  const lastRow = sheet.getLastRow();
  if (lastRow < 2) {
    Logger.log("No data rows found in sheet to update.");
    return;
  }

  const sheetData = sheet.getRange(1, 1, lastRow, 6).getValues();
  let updatedCount = 0;

  for (let r = 1; r < sheetData.length; r++) {
    const schemeCode = String(sheetData[r][5]).trim();

    if (schemeCode && amfiMap.has(schemeCode)) {
      const amfiData = amfiMap.get(schemeCode);

      sheetData[r][0] = amfiData.schemeName;
      sheetData[r][1] = amfiData.isin;
      sheetData[r][2] = amfiData.nav;
      sheetData[r][3] = amfiData.date;
      sheetData[r][4] = TIMESTAMP;

      updatedCount++;
    }
  }

  snapshotPreviousNAV(mutualFundHoldingsSheet, amfiMap);

  sheet.getRange(1, 1, sheetData.length, sheetData[0].length).setValues(sheetData);
  Logger.log(`Successfully updated ${updatedCount} records in sheet '${sheetName}'.`);
}

function snapshotPreviousNAV(sheet, amfiMap) {
  if (!sheet) return;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return;

  // Columns B through R (17 columns): B=0, I=7, L=10, N=12, R=16
  const data = sheet.getRange(2, 2, lastRow - 1, 17).getValues();
  const previousValues = new Array(data.length);
  let hasChanges = false;

  for (let i = 0; i < data.length; i++) {
    const schemeCode = String(data[i][0]).trim();
    const units = parseFloat(data[i][7]) || 0;
    const currentNav = parseFloat(data[i][10]) || 0;
    const currentValue = parseFloat(data[i][12]) || 0;
    let prevValue = data[i][16];

    if (prevValue === "" || prevValue === null || prevValue === 0) {
      prevValue = currentValue;
      hasChanges = true;
    }

    if (schemeCode && amfiMap.has(schemeCode)) {
      const newNav = parseFloat(amfiMap.get(schemeCode).nav);

      if (!isNaN(newNav) && !isNaN(currentNav) && Math.abs(newNav - currentNav) > 0.0001) {
        prevValue = units > 0 && currentNav > 0
          ? Math.floor(units * currentNav * 100) / 100
          : currentValue;
        hasChanges = true;
      }
    }

    previousValues[i] = [prevValue];
  }

  if (hasChanges) {
    Logger.log("Previous NAV values snapshot updated successfully.");
    sheet.getRange(2, 18, lastRow - 1, 1).setValues(previousValues);
  }
}

function updateMutualFundHoldings() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = ss.getSheetByName("Mutual Investment Holdings");

  if (!sheet) {
    SpreadsheetApp.getUi().alert('Sheet "Mutual Investment Holdings" not found.');
    return;
  }

  const lastRow = sheet.getLastRow();
  if (lastRow < 2) {
    ss.toast("No data rows found to update.", "Finance Automation", 3);
    return;
  }

  const values = sheet.getRange(2, 9, lastRow - 1, 2).getValues();
  const updatedInvested = values.map(([units, avgNav]) => {
    if (units === "" || avgNav === "" || isNaN(units) || isNaN(avgNav)) {
      return [""];
    }
    return [Math.round(Number(units) * Number(avgNav) * 100) / 100];
  });

  sheet.getRange(2, 11, lastRow - 1, 1).setValues(updatedInvested);
  SpreadsheetApp.flush();
  ss.toast("Mutual Fund Holdings updated.", "Finance Automation", 3);
}

// ============================================================================
// SECTION 3: Index Tracking & Crash Alerts
// ============================================================================

function checkMarketCrash() {
  if (isNonWorkingDay(new Date())) {
    console.log("It's a non-working day.");
    return;
  }

  const sheetName = "Index";
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = ss.getSheetByName(sheetName);
  if (!sheet) {
    console.warn(`checkMarketCrash: Sheet "${sheetName}" not found.`);
    return;
  }

  // Batch-read D2:D4 (D2: Large Cap, D3: Mid Cap, D4: Small Cap) in one API call
  const [[largeCapDrawdown], [midCapDrawdown], [smallCapDrawdown]] = sheet.getRange("D2:D4").getValues();

  const rules = [
    {
      name: "Large Cap",
      value: largeCapDrawdown,
      threshold: -10,
      subject: "🚨 RED ALERT: Large Cap Crash Detected!",
      buildBody: (val) => `The Nifty 50 Index is currently down ${val.toFixed(2)}% from its 52-week high.\n\nACTION: Per your V2 Architecture, deploy this month's surplus into Parag Parikh Flexi Cap immediately.`
    },
    {
      name: "Small Cap",
      value: smallCapDrawdown,
      threshold: -20,
      subject: "🚨 RED ALERT: Small Cap Crash Detected!",
      buildBody: (val) => `The BSE SmallCap Index is currently down ${val.toFixed(2)}% from its 52-week high.\n\nACTION: Per your V2 Architecture, deploy this month's surplus into Bandhan Small Cap immediately.`
    },
    {
      name: "Mid Cap",
      value: midCapDrawdown,
      threshold: -15,
      subject: "⚠️ YELLOW ALERT: Mid Cap Correction Detected",
      buildBody: (val) => `The Nifty Midcap 150 is currently down ${val.toFixed(2)}% from its 52-week high.\n\nACTION: Per your V2 Architecture, deploy this month's surplus into Invesco Mid Cap.`
    }
  ];

  const triggeredRules = rules.filter(
    (rule) => typeof rule.value === "number" && !isNaN(rule.value) && rule.value <= rule.threshold
  );

  if (triggeredRules.length === 0) {
    console.log("Markets are stable. No email sent.");
    return;
  }

  const myEmail = Session.getActiveUser().getEmail() || Session.getEffectiveUser().getEmail();
  if (!myEmail) {
    console.warn("checkMarketCrash: Could not resolve recipient email address.");
    return;
  }

  triggeredRules.forEach((rule) => {
    MailApp.sendEmail({
      to: myEmail,
      subject: rule.subject,
      body: rule.buildBody(rule.value)
    });
    console.log(`Crash alert email sent for ${rule.name}.`);
  });
}

function isWeekend(date) {
  const day = date.getDay();
  return day === 0 || day === 6;
}

function isPublicHoliday(date, holidayCalendarId = 'en.indian#holiday@group.v.calendar.google.com') {
  try {
    const calendar = CalendarApp.getCalendarById(holidayCalendarId);
    if (!calendar) return false;

    return calendar.getEventsForDay(date).length > 0;
  } catch (e) {
    console.warn('Holiday check failed: ' + e.message);
    return false;
  }
}

function isNonWorkingDay(date = new Date()) {
  return isWeekend(date) || isPublicHoliday(date);
}

// ============================================================================
// SECTION 4: Goals Calculation
// ============================================================================

/**
 * Calculates and updates Column C ("Occured Till Date") in the "Goals" sheet
 * based on JSON configuration in Column E.
 */
function updateGoalsOccurredTillDate() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const goalsSheet = ss.getSheetByName("Goals");
  const accountsSheet = ss.getSheetByName("Current Account Balance");
  const mfSheet = ss.getSheetByName("Mutual Investment Holdings");

  if (!goalsSheet || !accountsSheet || !mfSheet) {
    console.warn("updateGoalsOccurredTillDate: One or more required sheets ('Goals', 'Current Account Balance', 'Mutual Investment Holdings') are missing.");
    return;
  }

  const lastRow = goalsSheet.getLastRow();
  if (lastRow < 2) return;

  // 1. Build O(1) map of Account Balances
  const accountBalances = new Map();
  const accLastRow = accountsSheet.getLastRow();
  if (accLastRow >= 2) {
    const accData = accountsSheet.getRange(2, 1, accLastRow - 1, 2).getValues();
    for (let r = 0; r < accData.length; r++) {
      const accName = String(accData[r][0] || "").trim().toUpperCase();
      if (accName) {
        accountBalances.set(accName, parseFloat(accData[r][1]) || 0);
      }
    }
  }

  // 2. Read Mutual Investment Holdings headers and data
  const mfLastRow = mfSheet.getLastRow();
  const mfLastCol = mfSheet.getLastColumn();
  if (mfLastRow < 1 || mfLastCol < 1) {
    console.warn("updateGoalsOccurredTillDate: 'Mutual Investment Holdings' sheet is empty.");
    return;
  }

  const mfData = mfSheet.getRange(1, 1, mfLastRow, mfLastCol).getValues();
  const mfHeaderIndexMap = new Map();
  for (let c = 0; c < mfData[0].length; c++) {
    const header = String(mfData[0][c] || "").trim().toLowerCase();
    if (header && !mfHeaderIndexMap.has(header)) {
      mfHeaderIndexMap.set(header, c);
    }
  }

  const currentValueColIdx = mfHeaderIndexMap.get("current value");
  if (currentValueColIdx === undefined) {
    console.warn("updateGoalsOccurredTillDate: 'Current Value' column not found in 'Mutual Investment Holdings'.");
    return;
  }

  // Lazy cache: aggregates Current Value per column value once per referenced column
  const mfSumsByCol = new Map();
  const getMfColumnMap = (colIdx) => {
    let colMap = mfSumsByCol.get(colIdx);
    if (!colMap) {
      colMap = new Map();
      for (let m = 1; m < mfData.length; m++) {
        const key = String(mfData[m][colIdx] || "").trim().toLowerCase();
        const currentValue = parseFloat(mfData[m][currentValueColIdx]) || 0;
        colMap.set(key, (colMap.get(key) || 0) + currentValue);
      }
      mfSumsByCol.set(colIdx, colMap);
    }
    return colMap;
  };

  // 3. Process Goals (Columns A to E: Name, Goal Amount, Occurred, Achieved, Contribution JSON)
  const goalsValues = goalsSheet.getRange(2, 1, lastRow - 1, 5).getValues();
  const updatedOccurredValues = new Array(goalsValues.length);
  let hasChanges = false;

  for (let i = 0; i < goalsValues.length; i++) {
    const goalName = String(goalsValues[i][0] || "").trim();
    const existingOccurred = goalsValues[i][2];
    const rawJson = String(goalsValues[i][4] || "").trim();

    if (!goalName) {
      if (existingOccurred !== "") hasChanges = true;
      updatedOccurredValues[i] = [""];
      continue;
    }

    if (!rawJson) {
      updatedOccurredValues[i] = [existingOccurred];
      continue;
    }

    let config;
    try {
      config = JSON.parse(rawJson);
    } catch (e) {
      console.warn("JSON parse error for goal '" + goalName + "': " + e.message);
      updatedOccurredValues[i] = [existingOccurred];
      continue;
    }

    let totalOccurred = 0;

    // --- A. Sum Account Balances ---
    if (config.accounts && typeof config.accounts === "object") {
      for (const [accountKey, weight] of Object.entries(config.accounts)) {
        const cleanKey = String(accountKey).trim().toUpperCase();
        const factor = parseFloat(weight) || 0;
        if (factor !== 0 && accountBalances.has(cleanKey)) {
          totalOccurred += accountBalances.get(cleanKey) * factor;
        }
      }
    }

    // --- B. Sum Mutual Fund Holdings via O(1) pre-aggregated lookup ---
    if (Array.isArray(config.mutual_funds) && mfData.length > 1) {
      for (const rule of config.mutual_funds) {
        const targetColName = String(rule.column || "").trim().toLowerCase();
        let targetColIdx = mfHeaderIndexMap.get(targetColName);
        if (targetColIdx === undefined) {
          // Alias map: normalise common misspellings and shorthand column names
          // so Goals JSON can reference "savings type", "catgory", "category", etc.
          const MF_COL_ALIASES = {
            // Savings Type (col F) aliases — values like "Emergency Mutual Fund", "Credit Mutual Fund"
            "savings type": "savings type",
            "type": "savings type",
            // Savings Catgory (col G) aliases — values like "Savings", "Family Credit Savings"
            "savings catgory": "savings catgory",
            "savings category": "savings catgory",
            "catgory": "savings catgory",
            "category": "savings catgory",
            // Sub-category (col E) alias
            "sub-category": "sub-category",
            "subcategory": "sub-category",
          };
          const resolved = MF_COL_ALIASES[targetColName];
          if (resolved) targetColIdx = mfHeaderIndexMap.get(resolved);
        }
        if (targetColIdx === undefined) continue;

        const matchValue = String(rule.value || "").trim().toLowerCase();
        const parsedPct = parseFloat(rule.percentage);
        const factor = !isNaN(parsedPct) ? parsedPct : 1.0;

        const colMap = getMfColumnMap(targetColIdx);
        if (colMap.has(matchValue)) {
          totalOccurred += colMap.get(matchValue) * factor;
        } else if (targetColName === "catgory" || targetColName === "category") {
          // Fallback to Savings Type when a "catgory" / "category" rule's value isn't in Savings Catgory
          const fallbackColIdx = mfHeaderIndexMap.get("savings type");
          if (fallbackColIdx !== undefined) {
            const fallbackColMap = getMfColumnMap(fallbackColIdx);
            if (fallbackColMap.has(matchValue)) {
              totalOccurred += fallbackColMap.get(matchValue) * factor;
            }
          }
        }
      }
    }

    const roundedTotal = Math.round(totalOccurred * 100) / 100;
    if (roundedTotal !== existingOccurred) hasChanges = true;
    updatedOccurredValues[i] = [roundedTotal];
  }

  // 4. Write calculated values back to Column C only if any value changed
  if (hasChanges) {
    goalsSheet.getRange(2, 3, updatedOccurredValues.length, 1).setValues(updatedOccurredValues);
  }
}

// ============================================================================
// SECTION 5: Web App API & Sync Engine (Android & Web)
// ============================================================================

let _BATCH_DEFER_FLUSH = false;

/**
 * Executes recalculation functions if present in the Apps Script project,
 * invalidates response cache, bumps DB revision, and flushes spreadsheet modifications.
 */
function runCalculationScriptsAndFlush() {
  if (_BATCH_DEFER_FLUSH) return;
  if (typeof processTransactionsRows === 'function') {
    try {
      // processTransactionsRows() already invokes calculateRemainders()
      processTransactionsRows();
    } catch (eProcTx) {
      console.warn('processTransactionsRows error: ' + eProcTx);
      if (typeof calculateRemainders === 'function') {
        try {
          calculateRemainders();
        } catch (eCalc) {
          console.warn('calculateRemainders fallback error: ' + eCalc);
        }
      }
    }
  } else if (typeof calculateRemainders === 'function') {
    try {
      calculateRemainders();
    } catch (eCalc) {
      console.warn('calculateRemainders error: ' + eCalc);
    }
  }
  if (typeof processMutualFunds === 'function') {
    try {
      processMutualFunds();
    } catch (eProcMf) {
      console.warn('processMutualFunds error: ' + eProcMf);
    }
  }
  SpreadsheetApp.flush();
  invalidateDbCacheAndBumpRevision();
}

const DB_CACHE_PREFIX = 'fm_db_v1_';

function getIsoTimestamp() {
  return new Date().toISOString().replace(/\.\d{3}Z$/, 'Z');
}

function formatSyncUpdatedAt(val) {
  if (!val) return '';
  if (val instanceof Date) {
    return val.toISOString().replace(/\.\d{3}Z$/, 'Z');
  }
  return String(val).trim();
}

function getDbRevision() {
  try {
    const props = PropertiesService.getScriptProperties();
    let rev = props.getProperty('DB_REVISION');
    if (!rev) {
      rev = String(Date.now());
      props.setProperty('DB_REVISION', rev);
    }
    return rev;
  } catch (e) {
    return String(Date.now());
  }
}

function invalidateDbCacheAndBumpRevision() {
  try {
    const props = PropertiesService.getScriptProperties();
    props.setProperty('DB_REVISION', String(Date.now()));
    const cache = CacheService.getScriptCache();
    const metaRaw = cache.get(DB_CACHE_PREFIX + 'meta');
    const keys = [DB_CACHE_PREFIX + 'rev', DB_CACHE_PREFIX + 'meta'];
    if (metaRaw) {
      const n = parseInt(metaRaw, 10) || 0;
      for (let i = 0; i < n; i++) keys.push(DB_CACHE_PREFIX + 'c_' + i);
    }
    cache.removeAll(keys);
  } catch (e) {
    console.warn('Cache invalidation skipped: ' + e);
  }
}

function isValidSyncId(val) {
  if (val === null || val === undefined) return false;
  const s = String(val).trim();
  return s.length >= 8 && s.toLowerCase() !== 'done';
}

function ensureSheetSyncIds(ss) {
  if (!ss) ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheetNames = [
    'Transactions',
    'Credit Cards',
    'Goals',
    'SIP Tracer',
    'LIC AND TATA AIA',
    'Mutual Fund Transactions'
  ];
  const nowIso = getIsoTimestamp();
  let modifiedAny = false;

  for (let s = 0; s < sheetNames.length; s++) {
    const sheet = ss.getSheetByName(sheetNames[s]);
    if (!sheet) continue;
    const lastRow = sheet.getLastRow();
    const lastCol = sheet.getLastColumn();
    if (lastRow < 2 || lastCol < 1) continue;

    const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0];
    let colSyncId = -1;
    let colSyncUpdatedAt = -1;
    for (let c = 0; c < headers.length; c++) {
      const h = String(headers[c] || '').toLowerCase().trim();
      if (colSyncId === -1 && (h === 'sync id' || h === 'sync_id' || h === 'syncid')) colSyncId = c + 1;
      else if (colSyncUpdatedAt === -1 && (h === 'sync updated at' || h === 'sync_updated_at' || h === 'syncupdatedat')) colSyncUpdatedAt = c + 1;
    }
    if (colSyncId === -1) continue;

    const numRows = lastRow - 1;
    const syncIdRange = sheet.getRange(2, colSyncId, numRows, 1);
    const syncIds = syncIdRange.getValues();
    let changedIds = false;
    let updatedRange = null;
    let updatedVals = null;
    let changedUpdated = false;

    if (colSyncUpdatedAt > 0) {
      updatedRange = sheet.getRange(2, colSyncUpdatedAt, numRows, 1);
      updatedVals = updatedRange.getValues();
    }

    for (let r = 0; r < numRows; r++) {
      if (!isValidSyncId(syncIds[r][0])) {
        syncIds[r][0] = Utilities.getUuid();
        changedIds = true;
        if (updatedVals) {
          updatedVals[r][0] = nowIso;
          changedUpdated = true;
        }
      } else if (updatedVals && (updatedVals[r][0] === '' || updatedVals[r][0] === null)) {
        updatedVals[r][0] = nowIso;
        changedUpdated = true;
      }
    }

    if (changedIds) {
      syncIdRange.setValues(syncIds);
      modifiedAny = true;
    }
    if (changedUpdated && updatedRange) {
      updatedRange.setValues(updatedVals);
      modifiedAny = true;
    }
  }
  if (modifiedAny) SpreadsheetApp.flush();
}

function writeDatabaseCache_(rev, db) {
  if (!rev || !db) return;
  try {
    let payloadStr = JSON.stringify(db);
    try {
      const gz = Utilities.gzip(Utilities.newBlob(payloadStr, 'application/json'));
      const b64 = 'GZIP:' + Utilities.base64Encode(gz.getBytes());
      if (b64.length < payloadStr.length) {
        payloadStr = b64;
      }
    } catch (gzErr) {
      console.warn('Gzip compression skipped: ' + gzErr);
    }
    const chunkSize = 85000; // safely below 100 KB per ScriptCache key
    const totalChunks = Math.ceil(payloadStr.length / chunkSize);
    if (totalChunks > 0 && totalChunks <= 20) {
      const cache = CacheService.getScriptCache();
      const entries = {};
      for (let i = 0; i < totalChunks; i++) {
        entries[DB_CACHE_PREFIX + 'c_' + i] = payloadStr.substring(i * chunkSize, (i + 1) * chunkSize);
      }
      entries[DB_CACHE_PREFIX + 'meta'] = String(totalChunks);
      entries[DB_CACHE_PREFIX + 'rev'] = rev;
      cache.putAll(entries, 300);
    }
  } catch (e) {
    console.warn('Cache write skipped: ' + e);
  }
}

function getCachedOrFreshDatabase(ss, allowCache) {
  const rev = getDbRevision();
  if (allowCache) {
    try {
      const cache = CacheService.getScriptCache();
      const cachedRev = cache.get(DB_CACHE_PREFIX + 'rev');
      const chunksRaw = cache.get(DB_CACHE_PREFIX + 'meta');
      if (cachedRev === rev && chunksRaw) {
        const count = parseInt(chunksRaw, 10) || 0;
        if (count > 0) {
          const keys = [];
          for (let i = 0; i < count; i++) keys.push(DB_CACHE_PREFIX + 'c_' + i);
          const map = cache.getAll(keys);
          let joined = '';
          let ok = true;
          for (let i = 0; i < count; i++) {
            const part = map[DB_CACHE_PREFIX + 'c_' + i];
            if (!part) { ok = false; break; }
            joined += part;
          }
          if (ok && joined) {
            if (joined.indexOf('GZIP:') === 0) {
              const b64 = joined.substring(5);
              const gzBlob = Utilities.newBlob(Utilities.base64Decode(b64), 'application/x-gzip');
              const plainJson = Utilities.ungzip(gzBlob).getDataAsString('UTF-8');
              return JSON.parse(plainJson);
            }
            return JSON.parse(joined);
          }
        }
      }
    } catch (e) {
      console.warn('Cache read failed, fetching fresh: ' + e);
    }
  }

  ensureSheetSyncIds(ss);
  const db = getFullDatabase(ss);
  writeDatabaseCache_(rev, db);
  return db;
}

/**
 * Retrieves the full synchronized database across all sheets.
 */
function getFullDatabase(ss) {
  if (_BATCH_DEFER_FLUSH) return null;
  if (!ss) ss = SpreadsheetApp.getActiveSpreadsheet();
  return {
    accounts: getAccounts(ss),
    loans: getLoans(ss),
    budget: getBudget(ss),
    goals: getGoals(ss),
    holdings: getHoldings(ss),
    mutualFundTransactions: getMutualFundTransactions(ss),
    insurance: getInsurance(ss),
    sips: getSips(ss),
    categories: getCategories(ss),
    expenseTracker: getExpenseTracker(ss),
    transactions: getTransactions(ss),
    creditCards: getCreditCards(ss)
  };
}

/**
 * Optional server-side API secret verification.
 * Set Script Property 'API_SECRET' in Apps Script Project Settings to enforce authentication.
 */
function verifyApiSecret(e, bodyData) {
  const configuredSecret = PropertiesService.getScriptProperties().getProperty('API_SECRET');
  if (!configuredSecret) return true;
  const paramSecret = e && e.parameter && e.parameter.apiSecret;
  const bodySecret = bodyData && bodyData.apiSecret;
  return paramSecret === configuredSecret || bodySecret === configuredSecret;
}

function doGet(e) {
  try {
    if (!verifyApiSecret(e, null)) {
      return jsonResponse({ status: 'error', message: 'Unauthorized: invalid API secret' });
    }
    const action = (e && e.parameter && e.parameter.action) || 'all';
    const ss = SpreadsheetApp.getActiveSpreadsheet();

    if (action === 'recalculateRemainders') {
      if (typeof calculateRemainders === 'function') {
        calculateRemainders();
      }
      SpreadsheetApp.flush();
      return jsonResponse({
        status: 'success',
        message: 'Remainders and account/loan balances recalculated successfully'
      });
    }

    if (action === 'resync') {
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'all') {
      const clientRev = e && e.parameter && e.parameter.ifRevision;
      const force = e && e.parameter && (e.parameter.force === '1' || e.parameter.force === 'true');
      const sinceYear = parseInt((e && e.parameter && e.parameter.sinceYear) || '0', 10) || 0;
      const currentRev = getDbRevision();
      if (!force && clientRev && String(clientRev) === String(currentRev)) {
        return jsonResponse({
          status: 'not_modified',
          revision: currentRev
        });
      }
      if (force) {
        SpreadsheetApp.flush();
      }
      let db = getCachedOrFreshDatabase(ss, !force);
      const sliced = sliceDatabaseSinceYear_(db, sinceYear);
      return jsonResponse({
        status: 'success',
        revision: getDbRevision(),
        meta: sliced.meta,
        data: sliced.data
      });
    }

    if (action === 'sips') {
      SpreadsheetApp.flush();
      return jsonResponse({
        status: 'success',
        data: getSips(ss)
      });
    }

    if (action === 'transactions') {
      const limit = parseInt(e.parameter.limit || '500', 10);
      const page = parseInt(e.parameter.page || '1', 10);
      return jsonResponse({
        status: 'success',
        data: getTransactions(ss, limit, page)
      });
    }

    if (action === 'summary') {
      return jsonResponse({
        status: 'success',
        data: {
          accounts: getAccounts(ss),
          loans: getLoans(ss),
          budget: getBudget(ss),
          goals: getGoals(ss)
        }
      });
    }

    return jsonResponse({ status: 'error', message: 'Unknown action: ' + action });
  } catch (err) {
    return jsonResponse({ status: 'error', message: err.toString() });
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  let hasLock = false;
  try {
    const data = JSON.parse(e.postData.contents || '{}');
    if (!verifyApiSecret(e, data)) {
      return jsonResponse({ status: 'error', message: 'Unauthorized: invalid API secret' });
    }
    hasLock = lock.tryLock(30000);
    if (!hasLock) {
      return jsonResponse({ status: 'error', message: 'Server busy: could not acquire lock, please retry' });
    }
    const action = data.action || (e.parameter && e.parameter.action);
    const ss = SpreadsheetApp.getActiveSpreadsheet();

    if (action === 'batchPushAndPull') {
      const dirtyTransactions = Array.isArray(data.dirtyTransactions) ? data.dirtyTransactions : [];
      const tombstones = Array.isArray(data.tombstones) ? data.tombstones : [];
      const rawActions = Array.isArray(data.rawActions) ? data.rawActions : [];
      const force = data.force === true || data.force === '1';
      const sinceYear = parseInt((data.sinceYear || (e.parameter && e.parameter.sinceYear) || '0'), 10) || 0;

      if (dirtyTransactions.length === 0 && tombstones.length === 0 && rawActions.length === 0) {
        const currentRev = getDbRevision();
        if (!force && data.ifRevision && String(data.ifRevision) === String(currentRev)) {
          return jsonResponse({ status: 'not_modified', revision: currentRev });
        }
        const slicedEmpty = sliceDatabaseSinceYear_(getCachedOrFreshDatabase(ss, !force), sinceYear);
        return jsonResponse({
          status: 'success',
          revision: getDbRevision(),
          meta: slicedEmpty.meta,
          pushStats: { upserted: 0, deleted: 0, actions: 0 },
          data: slicedEmpty.data
        });
      }

      let deletedCount = 0;
      let upsertedCount = 0;
      let actionsCount = 0;

      try {
        _BATCH_DEFER_FLUSH = true;

        const txSheet = ss.getSheetByName('Transactions');
        const txTombRows = [];
        for (let i = 0; i < tombstones.length; i++) {
          const tomb = tombstones[i] || {};
          const entity = String(tomb.entityType || 'transaction').toLowerCase();
          if (entity === 'goal') {
            try {
              dispatchDoPostAction(ss, 'deleteGoal', { name: tomb.name || tomb.syncId });
              deletedCount++;
            } catch (gErr) {
              console.warn('Batch tombstone goal skipped: ' + gErr);
            }
          } else if (txSheet) {
            const matchedRow = findTransactionRowBySyncIdOrId(txSheet, tomb.syncId, tomb.id);
            if (matchedRow >= 2) {
              txTombRows.push({ rowId: matchedRow, tomb: tomb });
            }
          }
        }
        txTombRows.sort((a, b) => b.rowId - a.rowId);
        for (let i = 0; i < txTombRows.length; i++) {
          try {
            dispatchDoPostAction(ss, 'deleteTransaction', {
              id: txTombRows[i].rowId,
              syncId: txTombRows[i].tomb.syncId || '',
              transaction: txTombRows[i].tomb
            });
            deletedCount++;
          } catch (delErr) {
            console.warn('Batch tombstone tx skipped: ' + delErr);
          }
        }

        for (let i = 0; i < dirtyTransactions.length; i++) {
          const tx = dirtyTransactions[i];
          if (!tx) continue;
          const existingRow = (txSheet && isValidSyncId(tx.syncId))
            ? findTransactionRowBySyncIdOrId(txSheet, tx.syncId, 0) : -1;
          if (existingRow >= 2 || (String(tx.op || '').toLowerCase() === 'edit' && Number(tx.id) >= 2)) {
            dispatchDoPostAction(ss, 'editTransaction', { id: existingRow >= 2 ? existingRow : tx.id, syncId: tx.syncId, transaction: tx });
          } else {
            dispatchDoPostAction(ss, 'addTransaction', { transaction: tx });
          }
          upsertedCount++;
        }

        for (let i = 0; i < rawActions.length; i++) {
          const rawItem = rawActions[i];
          if (!rawItem || !rawItem.action) continue;
          try {
            dispatchDoPostAction(ss, rawItem.action, rawItem);
            actionsCount++;
          } catch (actErr) {
            console.warn('Batch rawAction error (' + rawItem.action + '): ' + actErr);
          }
        }
      } finally {
        _BATCH_DEFER_FLUSH = false;
      }

      ensureSheetSyncIds(ss);
      runCalculationScriptsAndFlush();
      const freshAfterPush = getFullDatabase(ss);
      const revAfterPush = getDbRevision();
      writeDatabaseCache_(revAfterPush, freshAfterPush);
      const slicedAfterPush = sliceDatabaseSinceYear_(freshAfterPush, sinceYear);
      return jsonResponse({
        status: 'success',
        message: 'Batch push & pull complete',
        revision: revAfterPush,
        meta: slicedAfterPush.meta,
        pushStats: { upserted: upsertedCount, deleted: deletedCount, actions: actionsCount },
        data: slicedAfterPush.data
      });
    }

    return dispatchDoPostAction(ss, action, data);
  } catch (err) {
    return jsonResponse({ status: 'error', message: err.toString() });
  } finally {
    _BATCH_DEFER_FLUSH = false;
    if (hasLock) {
      try {
        lock.releaseLock();
      } catch (ignored) {}
    }
  }
}

function sliceDatabaseSinceYear_(db, sinceYear) {
  let partialTransactions = false;
  let result = db;
  if (sinceYear > 1900 && db && Array.isArray(db.transactions)) {
    partialTransactions = true;
    result = Object.assign({}, db, {
      transactions: db.transactions.filter(function(tx) {
        const y = parseInt(tx && (tx.resolvedYear || tx.year), 10) || 0;
        return y === 0 || y >= sinceYear;
      })
    });
  }
  return {
    data: result,
    meta: {
      sinceYear: partialTransactions ? sinceYear : 0,
      partialTransactions: partialTransactions
    }
  };
}

function resolveTransactionOffsetTarget(tx, forceUnbilledForDebit) {
  if (forceUnbilledForDebit) return true;
  if (tx && tx.isEffectingUnbilled !== undefined && tx.isEffectingUnbilled !== null && tx.isEffectingUnbilled !== '') {
    return (tx.isEffectingUnbilled === true || String(tx.isEffectingUnbilled).toLowerCase().trim() === 'true');
  }
  if (tx && tx.ccOffsetTarget !== undefined && tx.ccOffsetTarget !== null && String(tx.ccOffsetTarget).trim() !== '') {
    return (String(tx.ccOffsetTarget).toLowerCase().trim() !== 'billed');
  }
  return true;
}

function findTransactionRowBySyncIdOrId(sheet, syncId, fallbackId) {
  if (!sheet) return -1;
  const lastRow = sheet.getLastRow();
  const lastCol = sheet.getLastColumn();
  if (lastRow < 2 || lastCol < 1) return -1;

  if (isValidSyncId(syncId)) {
    const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0];
    const cols = findTransactionsColumnIndices(headers);
    if (cols.colSyncId > 0) {
      const target = String(syncId).trim();
      const ids = sheet.getRange(2, cols.colSyncId, lastRow - 1, 1).getValues();
      for (let i = ids.length - 1; i >= 0; i--) {
        if (String(ids[i][0] || '').trim() === target) {
          return i + 2;
        }
      }
    }
  }

  const rowId = Number(fallbackId);
  if (rowId >= 2 && rowId <= lastRow) return rowId;
  return -1;
}

function findSheetRowBySyncId_(sheet, syncId) {
  if (!sheet || !isValidSyncId(syncId)) return -1;
  const lastRow = sheet.getLastRow();
  const lastCol = sheet.getLastColumn();
  if (lastRow < 2 || lastCol < 1) return -1;
  const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0];
  let colSyncId = -1;
  for (let c = 0; c < headers.length; c++) {
    const h = String(headers[c] || '').toLowerCase().trim();
    if (h === 'sync id' || h === 'sync_id' || h === 'syncid') {
      colSyncId = c + 1;
      break;
    }
  }
  if (colSyncId === -1) return -1;
  const target = String(syncId).trim();
  const ids = sheet.getRange(2, colSyncId, lastRow - 1, 1).getValues();
  for (let i = ids.length - 1; i >= 0; i--) {
    if (String(ids[i][0] || '').trim() === target) {
      return i + 2;
    }
  }
  return -1;
}

function dispatchDoPostAction(ss, action, data) {
    if (action === 'resync' || action === 'all') {
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addTransaction') {
      const sheet = ss.getSheetByName('Transactions');
      if (!sheet) throw new Error('Transactions sheet not found');

      const tx = data.transaction || {};
      const date = tx.date || Utilities.formatDate(new Date(), Session.getScriptTimeZone(), 'dd/MM/yyyy');
      const credit = (tx.credit !== undefined && tx.credit !== null && tx.credit !== '' && Number(tx.credit) > 0) ? Number(tx.credit) : 0;
      const debitWithoutSign = (tx.debitWithoutSign !== undefined && tx.debitWithoutSign !== null && tx.debitWithoutSign !== '') ? Number(tx.debitWithoutSign) : 0;
      const subCategory = tx.subCategory || '';
      const type = tx.type || 'Expense';
      const loans = tx.loans || '';
      const account = tx.account || '';

      if (isValidSyncId(tx.syncId)) {
        const dupRow = findTransactionRowBySyncIdOrId(sheet, tx.syncId, 0);
        if (dupRow >= 2) {
          return dispatchDoPostAction(ss, 'editTransaction', { id: dupRow, syncId: tx.syncId, transaction: tx });
        }
      }

      const lastCol = sheet.getLastColumn();
      const transHeaders = sheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
      const cols = findTransactionsColumnIndices(transHeaders);

      let ccCtx = null;
      const getCcCtx = () => {
        if (!ccCtx) ccCtx = getCreditCardContext(ss);
        return ccCtx;
      };

      let taggedCard = String(tx.taggedCreditCard || tx.creditCard || '').trim();
      if (!taggedCard) {
        const ctx = getCcCtx();
        if (ctx && ctx.values.length >= 2) {
          const checkLoan = String(loans || '').trim().toLowerCase();
          const checkAccount = String(account || '').trim().toLowerCase();
          for (let i = 1; i < ctx.values.length; i++) {
            const cName = String(ctx.values[i][ctx.cols.colCardName - 1] || '').trim();
            if (cName && (cName.toLowerCase() === checkLoan || cName.toLowerCase() === checkAccount)) {
              taggedCard = cName;
              break;
            }
          }
        }
      }

      const txNet = (tx.net !== undefined && tx.net !== '') ? (Number(tx.net) || 0) : (credit - debitWithoutSign);
      const creditAmount = (credit > 0 ? credit : (txNet > 0 ? txNet : 0));

      const isEffectingUnbilled = resolveTransactionOffsetTarget(tx, creditAmount === 0 && (debitWithoutSign > 0 || txNet < 0));

      if (cols.colTaggedCard > lastCol || !transHeaders[cols.colTaggedCard - 1]) {
        sheet.getRange(1, cols.colTaggedCard).setValue('Tagged Credit Card');
      }
      if (cols.colCcOffsetTarget > lastCol || !transHeaders[cols.colCcOffsetTarget - 1]) {
        sheet.getRange(1, cols.colCcOffsetTarget).setValue('Is Effecting Unbilled Amount');
      }

      const maxCol = Math.max(
        lastCol,
        cols.colDate, cols.colCredit, cols.colDebit, cols.colNet,
        cols.colRemainder, cols.colSubCategory, cols.colType, cols.colLoans,
        cols.colAccount, cols.colCategory, cols.colYear, cols.colMonth,
        cols.colDebitWithoutSign, cols.colProcessed, cols.colTaggedCard,
        cols.colCcOffsetTarget, cols.colSyncId, cols.colSyncUpdatedAt
      );
      const newRow = new Array(maxCol).fill('');

      if (cols.colDate > 0) newRow[cols.colDate - 1] = date;
      if (cols.colCredit > 0 && credit > 0) newRow[cols.colCredit - 1] = credit;
      if (cols.colSubCategory > 0) newRow[cols.colSubCategory - 1] = subCategory;
      if (cols.colType > 0) newRow[cols.colType - 1] = type;
      if (cols.colLoans > 0) newRow[cols.colLoans - 1] = loans;
      if (cols.colAccount > 0) newRow[cols.colAccount - 1] = account;
      if (cols.colDebitWithoutSign > 0) newRow[cols.colDebitWithoutSign - 1] = debitWithoutSign;
      if (cols.colTaggedCard > 0 && taggedCard) newRow[cols.colTaggedCard - 1] = taggedCard;
      if (cols.colCcOffsetTarget > 0) {
        if (taggedCard || String(loans).toUpperCase() === 'CREDIT CARD' || tx.isEffectingUnbilled !== undefined) {
          newRow[cols.colCcOffsetTarget - 1] = isEffectingUnbilled;
        } else {
          newRow[cols.colCcOffsetTarget - 1] = '';
        }
      }
      if (cols.colSyncId > 0) {
        newRow[cols.colSyncId - 1] = String(tx.syncId || '').trim() || Utilities.getUuid();
      }
      if (cols.colSyncUpdatedAt > 0) {
        newRow[cols.colSyncUpdatedAt - 1] = String(tx.syncUpdatedAt || '').trim() || getIsoTimestamp();
      }

      const usedIncrementalFastPath = tryPrepareIncrementalAppendRow_(
        ss, sheet, cols, newRow, date, credit, debitWithoutSign, subCategory, account, loans
      );
      sheet.appendRow(newRow);

      // If tagged to a credit card, update its Unbilled Amount or Billed Amount in 'Credit Cards' sheet
      if (taggedCard) {
        try {
          const ctx = getCcCtx();
          if (ctx && ctx.values.length >= 2) {
            const { sheet: ccSheet, cols: ccCols, values: ccValues } = ctx;
            const targetName = String(taggedCard).toLowerCase().trim();
            for (let i = 1; i < ccValues.length; i++) {
              const rowCardName = String(ccValues[i][ccCols.colCardName - 1] || '').toLowerCase().trim();
              if (rowCardName === targetName) {
                const currUnbilled = Number(ccValues[i][ccCols.colUnbilled - 1]) || 0;
                const currBilled = Number(ccValues[i][ccCols.colBilled - 1]) || 0;

                if (!isEffectingUnbilled && creditAmount > 0) {
                  // Offset Billed Amount with credit/payment
                  const newBilled = currBilled - creditAmount;
                  if (currBilled > 0 && (newBilled <= 0 || Math.abs(creditAmount - currBilled) < 0.01)) {
                    applyMarkCreditCardPaid(ccSheet, ccCols, i + 1, ccValues);
                  } else {
                    ccSheet.getRange(i + 1, ccCols.colBilled).setValue(Math.round(newBilled * 100) / 100);
                    if (newBilled > 0 && ccCols.colStatus > 0) {
                      ccSheet.getRange(i + 1, ccCols.colStatus).setValue('Unpaid');
                    }
                    if (ccCols.colSyncUpdatedAt > 0) {
                      ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                    }
                  }
                } else {
                  // Offset Unbilled Amount (for all debit/expense transactions, or credit transactions targeting unbilled)
                  let delta = 0;
                  if (debitWithoutSign > 0) delta += debitWithoutSign;
                  if (credit > 0) delta -= credit;
                  if (delta === 0 && tx.net !== undefined) {
                    delta = -Number(tx.net) || 0;
                  }
                  let newUnbilled = currUnbilled + delta;
                  if (currUnbilled >= 0 && newUnbilled < 0) newUnbilled = 0;
                  ccSheet.getRange(i + 1, ccCols.colUnbilled).setValue(Math.round(newUnbilled * 100) / 100);
                  if (ccCols.colSyncUpdatedAt > 0) {
                    ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                  }
                }
                break;
              }
            }
          }
        } catch (ccErr) {
          console.warn('Error updating credit card amount: ' + ccErr);
        }
      }

      if (usedIncrementalFastPath) {
        if (typeof updateGoalsOccurredTillDate === 'function') {
          try { updateGoalsOccurredTillDate(); } catch (eGoal) { console.warn('Goal update err: ' + eGoal); }
        }
        SpreadsheetApp.flush();
        invalidateDbCacheAndBumpRevision();
      } else {
        runCalculationScriptsAndFlush();
      }
      return jsonResponse({
        status: 'success',
        message: 'Transaction added successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'deleteTransaction') {
      const sheet = ss.getSheetByName('Transactions');
      if (!sheet) throw new Error('Transactions sheet not found');

      const tx = data.transaction || {};
      let rowId = findTransactionRowBySyncIdOrId(sheet, data.syncId || tx.syncId || '', data.id || tx.id);
      const lastRow = sheet.getLastRow();
      const lastCol = sheet.getLastColumn();

      let transHeaders;
      let cols;
      let rowValues = null;

      // Fallback row matching if both syncId and rowId are invalid
      if (rowId < 2 || rowId > lastRow) {
        const vals = sheet.getDataRange().getValues();
        transHeaders = vals[0] || [];
        cols = findTransactionsColumnIndices(transHeaders);
        for (let i = vals.length - 1; i >= 1; i--) {
          const rDate = cols.colDate > 0 ? (vals[i][cols.colDate - 1] instanceof Date ? Utilities.formatDate(vals[i][cols.colDate - 1], 'Asia/Kolkata', 'dd/MM/yyyy') : String(vals[i][cols.colDate - 1] || '').trim()) : '';
          const rSub = cols.colSubCategory > 0 ? String(vals[i][cols.colSubCategory - 1] || '').trim() : '';
          if (tx.date && rDate === String(tx.date).trim() && (!tx.subCategory || rSub === String(tx.subCategory).trim())) {
            rowId = i + 1;
            rowValues = vals[i];
            break;
          }
        }
      } else {
        transHeaders = sheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
        cols = findTransactionsColumnIndices(transHeaders);
      }

      if (!rowId || rowId < 2 || rowId > lastRow) {
        throw new Error('Invalid transaction row ID: ' + (data.id || tx.id));
      }

      // Read row values before deleting to reverse credit card effect if tagged
      if (!rowValues) {
        const readCols = Math.max(lastCol, cols.colTaggedCard, cols.colDebitWithoutSign, cols.colCredit, cols.colDebit, cols.colLoans, cols.colCcOffsetTarget);
        rowValues = sheet.getRange(rowId, 1, 1, readCols).getValues()[0];
      }

      const rowCredit = cols.colCredit > 0 ? (Number(rowValues[cols.colCredit - 1]) || 0) : 0;
      const rowDebitWithoutSign = cols.colDebitWithoutSign > 0 ? (Number(rowValues[cols.colDebitWithoutSign - 1]) || 0) : 0;
      const rowDebit = cols.colDebit > 0 ? (Number(rowValues[cols.colDebit - 1]) || 0) : 0;
      const rowLoan = cols.colLoans > 0 ? String(rowValues[cols.colLoans - 1] || '').trim() : '';
      let rowTaggedCard = (cols.colTaggedCard > 0 && rowValues.length >= cols.colTaggedCard && rowValues[cols.colTaggedCard - 1]) ? String(rowValues[cols.colTaggedCard - 1]).trim() : '';
      if (!rowTaggedCard && tx.taggedCreditCard) {
        rowTaggedCard = String(tx.taggedCreditCard).trim();
      }
      if (!rowTaggedCard && (data.taggedCreditCard || data.creditCard)) {
        rowTaggedCard = String(data.taggedCreditCard || data.creditCard).trim();
      }

      let ccCtx = null;
      const getCcCtx = () => {
        if (!ccCtx) ccCtx = getCreditCardContext(ss);
        return ccCtx;
      };

      let cr = rowCredit;
      if (cr === 0 && tx.credit) cr = Number(tx.credit) || 0;
      if (cr === 0 && tx.net && Number(tx.net) > 0) cr = Number(tx.net);

      const rawOffsetVal = (cols.colCcOffsetTarget > 0 && rowValues.length >= cols.colCcOffsetTarget) ? rowValues[cols.colCcOffsetTarget - 1] : '';
      let isEffectingUnbilled = true;
      if (cr === 0 && (rowDebitWithoutSign > 0 || rowDebit < 0 || Number(tx.debitWithoutSign) > 0 || Number(tx.debit) < 0)) {
        isEffectingUnbilled = true;
      } else if (rawOffsetVal !== '' && rawOffsetVal !== null && rawOffsetVal !== undefined) {
        if (typeof rawOffsetVal === 'boolean') {
          isEffectingUnbilled = rawOffsetVal;
        } else {
          const s = String(rawOffsetVal).toLowerCase().trim();
          isEffectingUnbilled = !(s === 'false' || s === 'billed' || s === 'no' || s === '0');
        }
      } else if (tx.isEffectingUnbilled !== undefined && tx.isEffectingUnbilled !== null) {
        isEffectingUnbilled = (tx.isEffectingUnbilled === true || String(tx.isEffectingUnbilled).toLowerCase().trim() === 'true');
      } else if (tx.ccOffsetTarget) {
        isEffectingUnbilled = String(tx.ccOffsetTarget).toLowerCase().trim() !== 'billed';
      }

      // Reverse effect on target Credit Card
      if (rowTaggedCard) {
        try {
          const ctx = getCcCtx();
          if (ctx && ctx.values.length >= 2) {
            const { sheet: ccSheet, cols: ccCols, values: ccValues } = ctx;
            const targetName = rowTaggedCard.toLowerCase().trim();
            for (let i = 1; i < ccValues.length; i++) {
              const rowCardName = String(ccValues[i][ccCols.colCardName - 1] || '').toLowerCase().trim();
              if (rowCardName === targetName) {
                if (!isEffectingUnbilled && cr > 0) {
                  // Reverse Billed Amount
                  const currBilled = Number(ccValues[i][ccCols.colBilled - 1]) || 0;
                  const currStatus = String(ccValues[i][ccCols.colStatus - 1] || '').trim();
                  const restoredBilled = Math.round((currBilled + cr) * 100) / 100;
                  ccSheet.getRange(i + 1, ccCols.colBilled).setValue(restoredBilled);
                  if (currBilled === 0 || currStatus.toLowerCase() === 'paid') {
                    // Roll back due date by 1 month and mark Unpaid
                    let currDueDate = ccValues[i][ccCols.colDueDate - 1];
                    if (currDueDate instanceof Date) {
                      currDueDate = Utilities.formatDate(currDueDate, 'Asia/Kolkata', 'dd/MM/yyyy');
                    } else {
                      currDueDate = String(currDueDate || '').trim();
                    }
                    const rolledBackDate = rollbackDateByOneMonth(currDueDate);
                    if (rolledBackDate && ccCols.colDueDate > 0) {
                      ccSheet.getRange(i + 1, ccCols.colDueDate).setValue(rolledBackDate);
                    }
                    if (ccCols.colStatus > 0) {
                      ccSheet.getRange(i + 1, ccCols.colStatus).setValue('Unpaid');
                    }
                  }
                  if (ccCols.colSyncUpdatedAt > 0) {
                    ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                  }
                } else {
                  // Reverse Unbilled Amount
                  const currUnbilled = Number(ccValues[i][ccCols.colUnbilled - 1]) || 0;
                  let dws = rowDebitWithoutSign;
                  if (dws === 0 && tx.debitWithoutSign) dws = Number(tx.debitWithoutSign) || 0;
                  let delta = 0;
                  if (dws > 0) delta += dws;
                  if (cr > 0) delta -= cr;
                  if (delta === 0 && (rowDebit !== 0 || tx.debit || tx.net)) {
                    delta = -Number(rowDebit || tx.debit || tx.net || 0);
                  }
                  let newUnbilled = currUnbilled - delta;
                  if (newUnbilled < 0) newUnbilled = 0;
                  newUnbilled = Math.round(newUnbilled * 100) / 100;
                  ccSheet.getRange(i + 1, ccCols.colUnbilled).setValue(newUnbilled);
                  if (ccCols.colSyncUpdatedAt > 0) {
                    ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                  }
                }
                break;
              }
            }
          }
        } catch (ccErr) {
          console.warn('Error reversing credit card amount on delete: ' + ccErr);
        }
      }

      sheet.deleteRow(rowId);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Transaction deleted successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'editTransaction') {
      const sheet = ss.getSheetByName('Transactions');
      if (!sheet) throw new Error('Transactions sheet not found');

      const tx = data.transaction || {};
      const rowId = findTransactionRowBySyncIdOrId(sheet, data.syncId || tx.syncId || '', data.id || tx.id);
      const lastRow = sheet.getLastRow();
      const lastCol = sheet.getLastColumn();
      if (rowId < 2 || rowId > lastRow) {
        throw new Error('Invalid transaction row ID: ' + (data.syncId || tx.syncId || data.id || tx.id));
      }

      const transHeaders = sheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
      const cols = findTransactionsColumnIndices(transHeaders);
      const readCols = Math.max(lastCol, cols.colDate, cols.colCredit, cols.colDebit, cols.colSubCategory, cols.colType, cols.colLoans, cols.colAccount, cols.colDebitWithoutSign, cols.colTaggedCard, cols.colCcOffsetTarget, cols.colSyncId, cols.colSyncUpdatedAt);
      const oldValues = sheet.getRange(rowId, 1, 1, readCols).getValues()[0];

      // Reverse prior credit card offset if old row was tagged
      const oldTaggedCard = (cols.colTaggedCard > 0 && oldValues[cols.colTaggedCard - 1]) ? String(oldValues[cols.colTaggedCard - 1]).trim() : '';
      if (oldTaggedCard) {
        try {
          const ctx = getCreditCardContext(ss);
          if (ctx && ctx.values.length >= 2) {
            const { sheet: ccSheet, cols: ccCols, values: ccValues } = ctx;
            const targetName = oldTaggedCard.toLowerCase().trim();
            const oldCr = cols.colCredit > 0 ? (Number(oldValues[cols.colCredit - 1]) || 0) : 0;
            const oldDws = cols.colDebitWithoutSign > 0 ? (Number(oldValues[cols.colDebitWithoutSign - 1]) || 0) : 0;
            const oldDebit = cols.colDebit > 0 ? (Number(oldValues[cols.colDebit - 1]) || 0) : 0;
            const rawOldOffset = cols.colCcOffsetTarget > 0 ? oldValues[cols.colCcOffsetTarget - 1] : '';
            let oldUnbilled = true;
            if (oldCr === 0 && (oldDws > 0 || oldDebit < 0)) {
              oldUnbilled = true;
            } else if (rawOldOffset !== '' && rawOldOffset !== null && rawOldOffset !== undefined) {
              const s = String(rawOldOffset).toLowerCase().trim();
              oldUnbilled = !(s === 'false' || s === 'billed' || s === 'no' || s === '0');
            }
            for (let i = 1; i < ccValues.length; i++) {
              if (String(ccValues[i][ccCols.colCardName - 1] || '').toLowerCase().trim() === targetName) {
                if (!oldUnbilled && oldCr > 0) {
                  const currBilled = Number(ccValues[i][ccCols.colBilled - 1]) || 0;
                  ccSheet.getRange(i + 1, ccCols.colBilled).setValue(Math.round((currBilled + oldCr) * 100) / 100);
                  if (ccCols.colStatus > 0) ccSheet.getRange(i + 1, ccCols.colStatus).setValue('Unpaid');
                } else {
                  const currUnbilled = Number(ccValues[i][ccCols.colUnbilled - 1]) || 0;
                  let delta = 0;
                  if (oldDws > 0) delta += oldDws;
                  if (oldCr > 0) delta -= oldCr;
                  if (delta === 0 && oldDebit !== 0) delta = -oldDebit;
                  let restored = Math.round((currUnbilled - delta) * 100) / 100;
                  if (restored < 0) restored = 0;
                  ccSheet.getRange(i + 1, ccCols.colUnbilled).setValue(restored);
                }
                if (ccCols.colSyncUpdatedAt > 0) {
                  ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                }
                break;
              }
            }
          }
        } catch (revErr) {
          console.warn('Error reversing card on editTransaction: ' + revErr);
        }
      }

      const newDate = tx.date || oldValues[cols.colDate - 1];
      const newCredit = (tx.credit !== undefined && tx.credit !== null && tx.credit !== '' && Number(tx.credit) > 0) ? Number(tx.credit) : 0;
      const newDws = (tx.debitWithoutSign !== undefined && tx.debitWithoutSign !== null && tx.debitWithoutSign !== '') ? Number(tx.debitWithoutSign) : 0;
      const newSubCat = tx.subCategory !== undefined ? tx.subCategory : (cols.colSubCategory > 0 ? oldValues[cols.colSubCategory - 1] : '');
      const newType = tx.type || (cols.colType > 0 ? oldValues[cols.colType - 1] : 'Expense');
      const newLoans = tx.loans !== undefined ? tx.loans : '';
      const newAccount = tx.account !== undefined ? tx.account : '';
      const newTaggedCard = String(tx.taggedCreditCard || '').trim();
      const newEffectingUnbilled = resolveTransactionOffsetTarget(tx, newCredit === 0 && newDws > 0);

      if (cols.colDate > 0) sheet.getRange(rowId, cols.colDate).setValue(newDate);
      if (cols.colCredit > 0) sheet.getRange(rowId, cols.colCredit).setValue(newCredit > 0 ? newCredit : '');
      if (cols.colDebitWithoutSign > 0) sheet.getRange(rowId, cols.colDebitWithoutSign).setValue(newDws);
      if (cols.colSubCategory > 0) sheet.getRange(rowId, cols.colSubCategory).setValue(newSubCat);
      if (cols.colType > 0) sheet.getRange(rowId, cols.colType).setValue(newType);
      if (cols.colLoans > 0) sheet.getRange(rowId, cols.colLoans).setValue(newLoans);
      if (cols.colAccount > 0) sheet.getRange(rowId, cols.colAccount).setValue(newAccount);
      if (cols.colTaggedCard > 0) sheet.getRange(rowId, cols.colTaggedCard).setValue(newTaggedCard);
      if (cols.colCcOffsetTarget > 0) {
        if (newTaggedCard || String(newLoans).toUpperCase() === 'CREDIT CARD') {
          sheet.getRange(rowId, cols.colCcOffsetTarget).setValue(newEffectingUnbilled);
        } else {
          sheet.getRange(rowId, cols.colCcOffsetTarget).setValue('');
        }
      }
      if (cols.colSyncId > 0) {
        const existingSyncId = String(oldValues[cols.colSyncId - 1] || '').trim();
        const nextSyncId = String(tx.syncId || '').trim() || existingSyncId || Utilities.getUuid();
        sheet.getRange(rowId, cols.colSyncId).setValue(nextSyncId);
      }
      if (cols.colSyncUpdatedAt > 0) {
        sheet.getRange(rowId, cols.colSyncUpdatedAt).setValue(String(tx.syncUpdatedAt || '').trim() || getIsoTimestamp());
      }

      // Re-apply credit card effect for new tagged card
      if (newTaggedCard) {
        try {
          const ctx = getCreditCardContext(ss);
          if (ctx && ctx.values.length >= 2) {
            const { sheet: ccSheet, cols: ccCols, values: ccValues } = ctx;
            const targetName = newTaggedCard.toLowerCase().trim();
            for (let i = 1; i < ccValues.length; i++) {
              if (String(ccValues[i][ccCols.colCardName - 1] || '').toLowerCase().trim() === targetName) {
                const currUnbilled = Number(ccValues[i][ccCols.colUnbilled - 1]) || 0;
                const currBilled = Number(ccValues[i][ccCols.colBilled - 1]) || 0;
                if (!newEffectingUnbilled && newCredit > 0) {
                  const updatedBilled = currBilled - newCredit;
                  if (currBilled > 0 && (updatedBilled <= 0 || Math.abs(newCredit - currBilled) < 0.01)) {
                    applyMarkCreditCardPaid(ccSheet, ccCols, i + 1, ccValues);
                  } else {
                    ccSheet.getRange(i + 1, ccCols.colBilled).setValue(Math.round(updatedBilled * 100) / 100);
                    if (updatedBilled > 0 && ccCols.colStatus > 0) ccSheet.getRange(i + 1, ccCols.colStatus).setValue('Unpaid');
                    if (ccCols.colSyncUpdatedAt > 0) ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                  }
                } else {
                  let delta = 0;
                  if (newDws > 0) delta += newDws;
                  if (newCredit > 0) delta -= newCredit;
                  let updatedUnbilled = currUnbilled + delta;
                  if (currUnbilled >= 0 && updatedUnbilled < 0) updatedUnbilled = 0;
                  ccSheet.getRange(i + 1, ccCols.colUnbilled).setValue(Math.round(updatedUnbilled * 100) / 100);
                  if (ccCols.colSyncUpdatedAt > 0) ccSheet.getRange(i + 1, ccCols.colSyncUpdatedAt).setValue(getIsoTimestamp());
                }
                break;
              }
            }
          }
        } catch (applyErr) {
          console.warn('Error applying card on editTransaction: ' + applyErr);
        }
      }

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Transaction updated successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'updateSipStatus') {
      const sheet = ss.getSheetByName('SIP Tracer');
      if (!sheet) throw new Error('SIP Tracer sheet not found');

      const fundName = (data.fundName || '').toLowerCase().trim();
      const targetMonth = data.targetMonth || 'current';
      const status = data.status || 'Paid';
      const col = targetMonth === 'next' ? 8 : 5; // Column E = 5, Column H = 8

      const values = sheet.getDataRange().getValues();
      let matchedRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]).toLowerCase().trim() === fundName) {
          matchedRow = i + 1;
          break;
        }
      }

      if (matchedRow === -1) {
        throw new Error('Fund not found in SIP Tracer: ' + fundName);
      }

      sheet.getRange(matchedRow, col).setValue(status);
      if (!String(values[matchedRow - 1][10] || '').trim()) {
        sheet.getRange(matchedRow, 11).setValue(Utilities.getUuid());
      }
      sheet.getRange(matchedRow, 12).setValue(getIsoTimestamp());
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'SIP status updated to ' + status,
        data: getFullDatabase(ss)
      });
    }

    if (action === 'updatePolicy') {
      const sheet = ss.getSheetByName('LIC AND TATA AIA');
      if (!sheet) throw new Error('LIC AND TATA AIA sheet not found');

      const p = data.policy || {};
      const policyNumber = String(p.policyNumber || '').trim();
      if (!policyNumber) throw new Error('Policy number is required');

      const values = sheet.getDataRange().getValues();
      let matchedRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]).trim() === policyNumber) {
          matchedRow = i + 1;
          break;
        }
      }

      if (matchedRow === -1) {
        throw new Error('Policy not found: ' + policyNumber);
      }

      // Only Last Paid and Due Date can be modified
      const hasLastPaid = p.lastPaid !== undefined && p.lastPaid !== null;
      const hasDueDate = p.dueDate !== undefined && p.dueDate !== null;
      if (hasLastPaid && hasDueDate) {
        sheet.getRange(matchedRow, 4, 1, 2).setValues([[String(p.lastPaid).trim(), String(p.dueDate).trim()]]);
      } else {
        if (hasLastPaid) {
          sheet.getRange(matchedRow, 4).setValue(String(p.lastPaid).trim());
        }
        if (hasDueDate) {
          sheet.getRange(matchedRow, 5).setValue(String(p.dueDate).trim());
        }
      }
      if (p.installmentsRemaining !== undefined && p.installmentsRemaining !== null && String(p.installmentsRemaining).trim() === '0') {
        sheet.getRange(matchedRow, 7).setValue('0');
      }
      if (!String(values[matchedRow - 1][13] || '').trim()) {
        sheet.getRange(matchedRow, 14).setValue(String(p.syncId || '').trim() || Utilities.getUuid());
      }
      sheet.getRange(matchedRow, 15).setValue(String(p.syncUpdatedAt || '').trim() || getIsoTimestamp());

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Policy dates updated successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addPolicy') {
      const sheet = ss.getSheetByName('LIC AND TATA AIA');
      if (!sheet) throw new Error('LIC AND TATA AIA sheet not found');

      const p = data.policy || {};
      const policyNumber = String(p.policyNumber || '').trim();
      if (!policyNumber) throw new Error('Policy number is required');
      if (findSheetRowBySyncId_(sheet, p.syncId || data.syncId) >= 2) {
        return jsonResponse({ status: 'success', message: 'Policy already added', data: getFullDatabase(ss) });
      }

      const birthDate = p.birthDate || '05/05/2000';
      const amount = Number(p.amount) || Number(p.premiumAmount) || 0;
      const lastPaid = p.lastPaid || '';
      const dueDate = p.dueDate || '';
      const lastDate = p.lastDate || p.maturityDate || ''; // Maturity Date in Last Date column
      const subCategory = p.subCategory || 'LIC Policies';
      const id = p.id || '';
      const password = p.password || '';
      const sumAssured = Number(p.sumAssured) || 0;
      const notes = p.notes || '';
      const syncId = String(p.syncId || '').trim() || Utilities.getUuid();
      const syncUpdatedAt = String(p.syncUpdatedAt || '').trim() || getIsoTimestamp();

      sheet.appendRow([
        policyNumber,    // Col 1: Policy Number
        birthDate,       // Col 2: Birth Date
        amount,          // Col 3: Amount
        lastPaid,        // Col 4: Last Paid
        dueDate,         // Col 5: Due Date
        lastDate,        // Col 6: Last Date (Maturity Date)
        '',              // Col 7: Installment Remains (auto-calculated by sheet formula)
        subCategory,     // Col 8: Sub Category
        '',              // Col 9: Category
        id,              // Col 10: Id
        password,        // Col 11: Password
        sumAssured,      // Col 12: Sum Assured
        notes,           // Col 13: Notes / Remarks
        syncId,          // Col 14: Sync ID
        syncUpdatedAt    // Col 15: Sync Updated At
      ]);

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Policy added successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'updateSip') {
      const sheet = ss.getSheetByName('SIP Tracer');
      if (!sheet) throw new Error('SIP Tracer sheet not found');

      const sip = data.sip || {};
      const fundName = (sip.fundName || '').toLowerCase().trim();

      const values = sheet.getDataRange().getValues();
      let matchedRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]).toLowerCase().trim() === fundName) {
          matchedRow = i + 1;
          break;
        }
      }

      if (matchedRow === -1) {
        throw new Error('Fund not found in SIP Tracer: ' + fundName);
      }

      const rawRow = values[matchedRow - 1] || [];
      const row = new Array(11);
      for (let c = 0; c < 11; c++) {
        row[c] = (rawRow[c + 1] !== undefined && rawRow[c + 1] !== null) ? rawRow[c + 1] : '';
      }
      if (sip.role !== undefined && sip.role !== null) row[0] = String(sip.role).trim();
      if (sip.currentSip !== undefined && sip.currentSip !== null) row[1] = Number(sip.currentSip) || 0;
      if (sip.currentMonth !== undefined && sip.currentMonth !== null) row[2] = String(sip.currentMonth).trim();
      if (sip.currentStatus !== undefined && sip.currentStatus !== null) row[3] = String(sip.currentStatus).trim();
      if (sip.nextSip !== undefined && sip.nextSip !== null) row[4] = Number(sip.nextSip) || 0;
      if (sip.nextMonth !== undefined && sip.nextMonth !== null) row[5] = String(sip.nextMonth).trim();
      if (sip.nextStatus !== undefined && sip.nextStatus !== null) row[6] = String(sip.nextStatus).trim();
      if (sip.bankAccount !== undefined && sip.bankAccount !== null) row[7] = String(sip.bankAccount).trim();
      if (sip.platform !== undefined && sip.platform !== null) row[8] = String(sip.platform).trim();
      row[9] = String(sip.syncId || '').trim() || String(row[9] || '').trim() || Utilities.getUuid();
      row[10] = String(sip.syncUpdatedAt || '').trim() || getIsoTimestamp();

      sheet.getRange(matchedRow, 2, 1, 11).setValues([row]);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'SIP updated successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addSip') {
      const sheet = ss.getSheetByName('SIP Tracer');
      if (!sheet) throw new Error('SIP Tracer sheet not found');

      const sip = data.sip || {};
      const fundName = String(sip.fundName || '').trim();
      if (!fundName) throw new Error('Fund Name is required');
      if (findSheetRowBySyncId_(sheet, sip.syncId || data.syncId) >= 2) {
        return jsonResponse({ status: 'success', message: 'SIP already added', data: getFullDatabase(ss) });
      }

      const role = String(sip.role || '').trim();
      const currentSip = Number(sip.currentSip) || 0;
      const currentMonth = String(sip.currentMonth || '').trim();
      const currentStatus = String(sip.currentStatus || 'Not Paid').trim();
      const nextSip = Number(sip.nextSip) || currentSip;
      const nextMonth = String(sip.nextMonth || '').trim();
      const nextStatus = String(sip.nextStatus || 'Not Paid').trim();
      const bankAccount = String(sip.bankAccount || '').trim();
      const platform = String(sip.platform || '').trim();
      const syncId = String(sip.syncId || '').trim() || Utilities.getUuid();
      const syncUpdatedAt = String(sip.syncUpdatedAt || '').trim() || getIsoTimestamp();

      sheet.appendRow([
        fundName,       // 1: Fund Name
        role,           // 2: Role in Architecture
        currentSip,     // 3: This Month's SIP
        currentMonth,   // 4: This Month
        currentStatus,  // 5: Payment Status
        nextSip,        // 6: Next SIP (Final)
        nextMonth,      // 7: Next Month
        nextStatus,     // 8: Next Month's Payment Status
        bankAccount,    // 9: Linked Bank Account
        platform,       // 10: Platform
        syncId,         // 11: Sync ID
        syncUpdatedAt   // 12: Sync Updated At
      ]);

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'SIP added successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'deleteSip') {
      const sheet = ss.getSheetByName('SIP Tracer');
      if (!sheet) throw new Error('SIP Tracer sheet not found');

      const fundName = String(data.fundName || (data.sip && data.sip.fundName) || '').toLowerCase().trim();
      if (!fundName) throw new Error('Fund Name is required to delete SIP');

      const values = sheet.getDataRange().getValues();
      let matchedRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]).toLowerCase().trim() === fundName) {
          matchedRow = i + 1;
          break;
        }
      }

      if (matchedRow === -1) {
        throw new Error('Fund not found in SIP Tracer: ' + fundName);
      }

      sheet.deleteRow(matchedRow);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'SIP deleted successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addMutualFundTransaction') {
      const sheet = ss.getSheetByName('Mutual Fund Transactions');
      if (!sheet) throw new Error('Mutual Fund Transactions sheet not found');

      const tx = data.transaction || {};
      const incomingSyncId = String(tx.syncId || data.syncId || '').trim();
      if (findSheetRowBySyncId_(sheet, incomingSyncId) >= 2) {
        return jsonResponse({
          status: 'success',
          message: 'Mutual Fund transaction already recorded',
          data: getFullDatabase(ss)
        });
      }
      const date = tx.date || Utilities.formatDate(new Date(), Session.getScriptTimeZone(), 'dd/MM/yyyy');
      const schemeId = tx.schemeId || '';
      const schemeCode = tx.schemeCode || '';
      const fundCategory = tx.fundCategory || 'Equity';
      const fundSubCategory = tx.fundSubCategory || 'Mutual Fund';
      const platform = tx.platform || 'Groww';
      const subCategory = tx.subCategory || 'Mutual Fund';
      const folioNumber = tx.folioNumber || '';
      const isRedeem = tx.isRedeem === true || (tx.units && Number(tx.units) < 0);
      const units = isRedeem ? -Math.abs(Number(tx.units) || 0) : Math.abs(Number(tx.units) || 0);
      const nav = Number(tx.nav) || 0;
      const actualInvested = isRedeem ? '' : (tx.actualInvested !== undefined && tx.actualInvested !== null && tx.actualInvested !== '' ? Number(tx.actualInvested) : (Number(tx.amount) || ''));
      const syncId = String(tx.syncId || '').trim() || Utilities.getUuid();
      const syncUpdatedAt = String(tx.syncUpdatedAt || '').trim() || getIsoTimestamp();

      const nextRow = Math.max(2, sheet.getLastRow() + 1);
      // Write only input columns so Row 2 =MAP(...) formulas in A, I, K, O, P stay untouched
      sheet.getRange(nextRow, 2, 1, 7).setValues([[
        schemeId,        // 2: Scheme Id
        date,            // 3: Date
        fundCategory,    // 4: Fund Category
        fundSubCategory, // 5: Fund Sub Category
        platform,        // 6: Platform
        subCategory,     // 7: Sub Category
        folioNumber      // 8: Folio Number
      ]]);
      sheet.getRange(nextRow, 10).setValue(actualInvested); // 10: Actual Invested
      sheet.getRange(nextRow, 12, 1, 3).setValues([[
        units,           // 12: Units
        nav,             // 13: Buy NAV/Redeem NAV
        nav              // 14: Current NAV
      ]]);
      sheet.getRange(nextRow, 18, 1, 3).setValues([[
        schemeCode,      // 18: Scheme Code
        syncId,          // 19: Sync ID
        syncUpdatedAt    // 20: Sync Updated At
      ]]);

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Mutual Fund transaction recorded successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'deleteMutualFundTransaction') {
      const sheet = ss.getSheetByName('Mutual Fund Transactions');
      if (!sheet) throw new Error('Mutual Fund Transactions sheet not found');

      const tx = data.transaction || {};
      const incomingSyncId = String(data.syncId || tx.syncId || '').trim();
      const lastRow = sheet.getLastRow();
      const lastCol = Math.max(1, sheet.getLastColumn());
      if (lastRow < 2) {
        return jsonResponse({
          status: 'success',
          message: 'Mutual Fund transaction already deleted',
          data: getFullDatabase(ss)
        });
      }

      const vals = sheet.getDataRange().getValues();
      const headers = vals[0] || [];
      const processedColIdx = headers.findIndex(h => {
        const lower = String(h || '').toLowerCase().trim();
        return lower === 'processed' || lower === 'processed at sheet';
      });

      let rowToDelete = -1;
      if (isValidSyncId(incomingSyncId)) {
        rowToDelete = findSheetRowBySyncId_(sheet, incomingSyncId);
        if (rowToDelete < 2) {
          return jsonResponse({
            status: 'success',
            message: 'Mutual Fund transaction already deleted',
            data: getFullDatabase(ss)
          });
        }
      } else {
        const tz = 'Asia/Kolkata';
        const targetScheme = String(tx.schemeName || '').trim().toLowerCase();
        const targetSchemeId = String(tx.schemeId || '').trim().toLowerCase();
        const targetSchemeCode = String(tx.schemeCode || '').trim().toLowerCase();
        const targetDate = String(tx.date || '').trim();
        const targetFolio = String(tx.folioNumber || '').trim().toLowerCase();
        const targetUnits = Number(tx.units);
        const hasUnits = tx.units !== undefined && tx.units !== null && !isNaN(targetUnits);
        const rowIdHint = Number(data.id || tx.id);

        for (let i = vals.length - 1; i >= 1; i--) {
          const r = vals[i];
          const rScheme = String(r[0] || '').trim().toLowerCase();
          const rSchemeId = String(r[1] || '').trim().toLowerCase();
          const rSchemeCode = String(r[17] || '').trim().toLowerCase();
          const rDate = r[2] instanceof Date ? Utilities.formatDate(r[2], tz, 'dd/MM/yyyy') : String(r[2] || '').trim();
          const rFolio = String(r[7] || '').trim().toLowerCase();
          const rUnits = Number(r[11]);

          const schemeMatch = (targetSchemeCode && rSchemeCode === targetSchemeCode)
            || (targetSchemeId && rSchemeId === targetSchemeId)
            || (targetScheme && rScheme === targetScheme);
          const dateMatch = !targetDate || rDate === targetDate;
          const folioMatch = !targetFolio || rFolio === targetFolio;
          const unitsMatch = !hasUnits || (!isNaN(rUnits) && Math.abs(rUnits - targetUnits) <= 0.001);

          if (schemeMatch && dateMatch && folioMatch && unitsMatch) {
            rowToDelete = i + 1;
            break;
          }
        }
        // Optional rowId hint from getMutualFundTransactions (`idx + 1` in values slice) if still unmatched
        if (rowToDelete < 2 && !isNaN(rowIdHint) && rowIdHint >= 1 && (rowIdHint + 1) <= lastRow && !targetScheme && !targetDate) {
          rowToDelete = rowIdHint + 1;
        }
        if (rowToDelete < 2) {
          return jsonResponse({
            status: 'success',
            message: 'Mutual Fund transaction already deleted',
            data: getFullDatabase(ss)
          });
        }
      }

      const txRow = vals[rowToDelete - 1];
      reverseMfTransactionOnHoldings_(ss, txRow, processedColIdx, tx);
      deleteMfTransactionRowPreservingMap_(sheet, rowToDelete, lastRow, lastCol);

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Mutual Fund transaction deleted and holdings reversed successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addCreditCard') {
      const ctx = getCreditCardContext(ss);
      if (!ctx) throw new Error('Credit Cards sheet not found');
      const { sheet, cols, values } = ctx;

      const c = data.card || {};
      const cardName = String(c.cardName || '').trim();
      if (!cardName) throw new Error('Card name is mandatory');
      if (findSheetRowBySyncId_(sheet, c.syncId || data.syncId) >= 2) {
        return jsonResponse({ status: 'success', message: 'Credit card already added', data: getFullDatabase(ss) });
      }

      const targetLower = cardName.toLowerCase();
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][cols.colCardName - 1] || '').toLowerCase().trim() === targetLower) {
          throw new Error('A credit card named "' + cardName + '" already exists');
        }
      }

      const billedAmount = Number(c.billedAmount) || 0;
      const unbilledAmount = 0; // Unbilled amount not taken during creation, defaults to 0
      const dueDate = String(c.dueDate || '').trim();
      const lastPaid = '';
      const status = billedAmount > 0 ? 'Unpaid' : 'Paid';
      const syncId = String(c.syncId || '').trim() || Utilities.getUuid();
      const syncUpdatedAt = String(c.syncUpdatedAt || '').trim() || getIsoTimestamp();

      const rowLen = Math.max(values[0].length, cols.colCardName, cols.colBilled, cols.colUnbilled, cols.colDueDate, cols.colLastPaid, cols.colStatus, cols.colSyncId, cols.colSyncUpdatedAt);
      const newRow = new Array(rowLen).fill('');
      newRow[cols.colCardName - 1] = cardName;
      newRow[cols.colBilled - 1] = billedAmount;
      newRow[cols.colUnbilled - 1] = unbilledAmount;
      newRow[cols.colDueDate - 1] = dueDate;
      if (cols.colLastPaid > 0) newRow[cols.colLastPaid - 1] = lastPaid;
      if (cols.colStatus > 0) newRow[cols.colStatus - 1] = status;
      if (cols.colSyncId > 0) newRow[cols.colSyncId - 1] = syncId;
      if (cols.colSyncUpdatedAt > 0) newRow[cols.colSyncUpdatedAt - 1] = syncUpdatedAt;

      sheet.appendRow(newRow);
      runCalculationScriptsAndFlush();

      return jsonResponse({
        status: 'success',
        message: 'Credit card ' + cardName + ' added successfully',
        data: getFullDatabase(ss),
        card: {
          id: sheet.getLastRow() - 1,
          cardName: cardName,
          billedAmount: billedAmount,
          unbilledAmount: unbilledAmount,
          dueDate: dueDate,
          lastPaid: lastPaid,
          status: status,
          syncId: syncId,
          syncUpdatedAt: syncUpdatedAt
        }
      });
    }

    if (action === 'updateCreditCard') {
      const ctx = getCreditCardContext(ss);
      if (!ctx) throw new Error('Credit Cards sheet not found');
      const { sheet, cols, values } = ctx;

      const c = data.card || {};
      const cardName = String(c.cardName || '').trim();
      if (!cardName) throw new Error('Card name is required');

      const matchedRow = findCreditCardRowIndex(values, cols.colCardName, cardName);
      if (matchedRow === -1) {
        throw new Error('Credit Card not found: ' + cardName);
      }

      // User constraint: from the update option user CANNOT mark it as paid.
      // Only Due Date and Billed Amount can be updated.
      if (c.dueDate !== undefined && c.dueDate !== null) {
        sheet.getRange(matchedRow, cols.colDueDate).setValue(String(c.dueDate).trim());
      }
      if (c.billedAmount !== undefined && c.billedAmount !== null) {
        const bAmt = Number(c.billedAmount) || 0;
        sheet.getRange(matchedRow, cols.colBilled).setValue(bAmt);
        if (bAmt > 0 && cols.colStatus > 0) {
          sheet.getRange(matchedRow, cols.colStatus).setValue('Unpaid');
        }
      }
      if (cols.colSyncId > 0 && !String(values[matchedRow - 1][cols.colSyncId - 1] || '').trim()) {
        sheet.getRange(matchedRow, cols.colSyncId).setValue(String(c.syncId || '').trim() || Utilities.getUuid());
      }
      if (cols.colSyncUpdatedAt > 0) {
        sheet.getRange(matchedRow, cols.colSyncUpdatedAt).setValue(String(c.syncUpdatedAt || '').trim() || getIsoTimestamp());
      }

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Credit card details updated successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'markCreditCardPaid') {
      const ctx = getCreditCardContext(ss);
      if (!ctx) throw new Error('Credit Cards sheet not found');
      const { sheet, cols, values } = ctx;

      const c = data.card || {};
      const cardName = String(c.cardName || '').trim();
      if (!cardName) throw new Error('Card name is required');

      const matchedRow = findCreditCardRowIndex(values, cols.colCardName, cardName);
      if (matchedRow === -1) {
        throw new Error('Credit Card not found: ' + cardName);
      }

      const nextDueDate = applyMarkCreditCardPaid(sheet, cols, matchedRow, values);

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: cardName + ' marked as paid! Next due date moved 1 month to ' + nextDueDate,
        nextDueDate: nextDueDate,
        data: getFullDatabase(ss)
      });
    }

    if (action === 'markCreditCardBillGenerated') {
      const ctx = getCreditCardContext(ss);
      if (!ctx) throw new Error('Credit Cards sheet not found');
      const { sheet, cols, values } = ctx;

      const c = data.card || {};
      const cardName = String(c.cardName || '').trim();
      if (!cardName) throw new Error('Card name is required');

      const matchedRow = findCreditCardRowIndex(values, cols.colCardName, cardName);
      if (matchedRow === -1) {
        throw new Error('Credit Card not found: ' + cardName);
      }

      let unbilledVal = Number(values[matchedRow - 1][cols.colUnbilled - 1]) || 0;
      if (c.unbilledAmount !== undefined && Number(c.unbilledAmount) > 0 && unbilledVal === 0) {
        unbilledVal = Number(c.unbilledAmount);
      }

      sheet.getRange(matchedRow, cols.colBilled).setValue(unbilledVal);
      sheet.getRange(matchedRow, cols.colUnbilled).setValue(0);

      if (cols.colStatus > 0) {
        sheet.getRange(matchedRow, cols.colStatus).setValue(unbilledVal > 0 ? 'Unpaid' : 'Paid');
      }
      if (cols.colSyncId > 0 && !String(values[matchedRow - 1][cols.colSyncId - 1] || '').trim()) {
        sheet.getRange(matchedRow, cols.colSyncId).setValue(Utilities.getUuid());
      }
      if (cols.colSyncUpdatedAt > 0) {
        sheet.getRange(matchedRow, cols.colSyncUpdatedAt).setValue(getIsoTimestamp());
      }

      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: cardName + ' bill generated: ₹' + unbilledVal + ' billed, unbilled reset to ₹0',
        billedAmount: unbilledVal,
        unbilledAmount: 0,
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addGoal') {
      const sheet = ss.getSheetByName('Goals');
      if (!sheet) throw new Error('Goals sheet not found');

      const g = data.goal || {};
      const goalName = String(g.name || g.goalName || '').trim();
      if (!goalName) throw new Error('Goal Name is required');
      if (findSheetRowBySyncId_(sheet, g.syncId || data.syncId) >= 2) {
        return jsonResponse({ status: 'success', message: 'Goal already added', data: getFullDatabase(ss) });
      }

      const goalAmount = Number(g.targetAmount || g.goalAmount) || 0;
      const currentAmount = Number(g.currentAmount || g.occuredTillDate) || 0;
      const contributionJson = typeof g.contributionJson === 'object' ? JSON.stringify(g.contributionJson, null, 2) : String(g.contributionJson || '{}').trim();
      const syncId = String(g.syncId || '').trim() || Utilities.getUuid();
      const syncUpdatedAt = String(g.syncUpdatedAt || '').trim() || getIsoTimestamp();

      const rows = sheet.getDataRange().getValues();
      validateGoalAllocations(rows, contributionJson, -1);

      sheet.appendRow([
        goalName,
        goalAmount,
        currentAmount,
        '',
        contributionJson,
        syncId,
        syncUpdatedAt
      ]);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Goal "' + goalName + '" added successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'updateGoal' || action === 'editGoal') {
      const sheet = ss.getSheetByName('Goals');
      if (!sheet) throw new Error('Goals sheet not found');

      const oldName = String(data.oldName || data.oldGoalName || (data.goal && data.goal.oldName) || (data.goal && data.goal.name) || '').trim();
      const g = data.goal || {};
      const newName = String(g.name || g.goalName || oldName).trim();
      if (!oldName && !newName) throw new Error('Goal Name is required');

      const goalAmount = Number(g.targetAmount || g.goalAmount) || 0;
      const currentAmount = Number(g.currentAmount || g.occuredTillDate) || 0;
      const contributionJson = typeof g.contributionJson === 'object' ? JSON.stringify(g.contributionJson, null, 2) : String(g.contributionJson || '{}').trim();

      const values = sheet.getDataRange().getValues();
      const oldLower = oldName.toLowerCase();
      const newLower = newName.toLowerCase();
      let matchedRow = -1;
      for (let i = 1; i < values.length; i++) {
        const rowName = String(values[i][0] || '').trim().toLowerCase();
        if (rowName === oldLower || rowName === newLower) {
          matchedRow = i + 1;
          break;
        }
      }

      if (matchedRow === -1) {
        throw new Error('Goal not found: ' + (oldName || newName));
      }

      validateGoalAllocations(values, contributionJson, matchedRow);

      // Batch-update columns A-C without overwriting Column D formula, then update Column E and Sync columns
      sheet.getRange(matchedRow, 1, 1, 3).setValues([[newName, goalAmount, currentAmount]]);
      sheet.getRange(matchedRow, 5).setValue(contributionJson);
      if (!String(values[matchedRow - 1][5] || '').trim()) {
        sheet.getRange(matchedRow, 6).setValue(String(g.syncId || '').trim() || Utilities.getUuid());
      }
      sheet.getRange(matchedRow, 7).setValue(String(g.syncUpdatedAt || '').trim() || getIsoTimestamp());
      runCalculationScriptsAndFlush();

      return jsonResponse({
        status: 'success',
        message: 'Goal "' + newName + '" updated successfully',
        data: getFullDatabase(ss)
      });
    }
    if (action === 'sortByDateASC' || action === 'sortByDate') {
      fallbackSortTransactionsByDateASC(ss);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Transactions sorted by date successfully',
        data: getFullDatabase(ss)
      });
    }
    if (action === 'deleteGoal') {
      const sheet = ss.getSheetByName('Goals');
      if (!sheet) throw new Error('Goals sheet not found');

      const goalName = String(data.name || (data.goal && data.goal.name) || '').trim();
      if (!goalName) throw new Error('Goal Name is required to delete');

      const vals = sheet.getDataRange().getValues();
      const targetLower = goalName.toLowerCase();
      let rowToDelete = -1;
      for (let i = 1; i < vals.length; i++) {
        if (String(vals[i][0] || '').trim().toLowerCase() === targetLower) {
          rowToDelete = i + 1;
          break;
        }
      }

      if (rowToDelete === -1) {
        throw new Error('Goal not found: ' + goalName);
      }

      sheet.deleteRow(rowToDelete);
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Goal "' + goalName + '" deleted successfully',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'addCategory') {
      const c = data.category || data;
      const catName = String(c.categoryName || c.name || '').trim();
      const subName = String(c.subCategory || '').trim();
      if (!catName || !subName) {
        throw new Error('Category Name and SubCategory are required');
      }
      let catSheet = ss.getSheetByName('Category Tables');
      if (!catSheet) {
        catSheet = ss.insertSheet('Category Tables');
        catSheet.appendRow(['Category Name', 'SubCategory']);
      }
      const values = catSheet.getDataRange().getValues();
      const headers = (values[0] || []).map(h => String(h || '').trim().toLowerCase());
      const colCat = Math.max(1, headers.indexOf('category name') + 1);
      const colSub = Math.max(2, headers.indexOf('subcategory') + 1);
      const catLower = catName.toLowerCase();
      const subLower = subName.toLowerCase();
      let exists = false;
      for (let i = 1; i < values.length; i++) {
        const rCat = String(values[i][colCat - 1] || '').trim().toLowerCase();
        const rSub = String(values[i][colSub - 1] || '').trim().toLowerCase();
        if (rCat === catLower && rSub === subLower) {
          exists = true;
          break;
        }
      }
      if (!exists) {
        const newRow = new Array(Math.max(colCat, colSub)).fill('');
        newRow[colCat - 1] = catName;
        newRow[colSub - 1] = subName;
        catSheet.appendRow(newRow);
      }
      runCalculationScriptsAndFlush();
      return jsonResponse({
        status: 'success',
        message: 'Category "' + catName + ' / ' + subName + '" saved',
        data: getFullDatabase(ss)
      });
    }

    if (action === 'deleteCategory') {
      const c = data.category || data;
      const catName = String(c.categoryName || c.name || '').trim();
      const subName = String(c.subCategory || '').trim();
      const catSheet = ss.getSheetByName('Category Tables');
      if (catSheet && catName && subName) {
        const values = catSheet.getDataRange().getValues();
        const headers = (values[0] || []).map(h => String(h || '').trim().toLowerCase());
        const colCat = Math.max(1, headers.indexOf('category name') + 1);
        const colSub = Math.max(2, headers.indexOf('subcategory') + 1);
        const catLower = catName.toLowerCase();
        const subLower = subName.toLowerCase();
        for (let i = values.length - 1; i >= 1; i--) {
          const rCat = String(values[i][colCat - 1] || '').trim().toLowerCase();
          const rSub = String(values[i][colSub - 1] || '').trim().toLowerCase();
          if (rCat === catLower && rSub === subLower) {
            catSheet.deleteRow(i + 1);
          }
        }
        runCalculationScriptsAndFlush();
      }
      return jsonResponse({
        status: 'success',
        message: 'Category "' + catName + ' / ' + subName + '" removed',
        data: getFullDatabase(ss)
      });
    }

    return jsonResponse({ status: 'error', message: 'Unsupported POST action: ' + action });
}

function jsonResponse(obj) {
  if (obj && obj.status === 'success' && obj.revision === undefined) {
    obj.revision = getDbRevision();
  }
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

// Helpers
function getCreditCardContext(ss) {
  const sheet = ss.getSheetByName('Credit Cards');
  if (!sheet) return null;
  const values = sheet.getDataRange().getValues();
  if (values.length === 0) return null;
  const cols = findCreditCardColumnIndices(values[0]);
  return { sheet, cols, values };
}

function findCreditCardRowIndex(values, colCardName, cardName) {
  const targetLower = String(cardName || '').toLowerCase().trim();
  for (let i = 1; i < values.length; i++) {
    if (String(values[i][colCardName - 1] || '').toLowerCase().trim() === targetLower) {
      return i + 1;
    }
  }
  return -1;
}

function validateGoalAllocations(rows, contributionJson, excludeRowIndex) {
  try {
    const incomingContrib = JSON.parse(contributionJson);
    const accAllocations = {};
    const mfAllocations = {};

    for (let i = 1; i < rows.length; i++) {
      if (i + 1 === excludeRowIndex) continue;
      const rowJsonStr = String(rows[i][4] || '').trim();
      if (!rowJsonStr || rowJsonStr === '{}') continue;
      try {
        const exObj = JSON.parse(rowJsonStr);
        if (exObj.accounts && typeof exObj.accounts === 'object') {
          for (const acc in exObj.accounts) {
            const cleanAcc = acc.trim().toUpperCase();
            let p = Number(exObj.accounts[acc]) || 0;
            if (p > 1.0) p = p / 100.0;
            accAllocations[cleanAcc] = (accAllocations[cleanAcc] || 0) + p;
          }
        }
        if (Array.isArray(exObj.mutual_funds)) {
          for (const mf of exObj.mutual_funds) {
            const mfVal = String(mf.value || '').trim().toLowerCase();
            let p = Number(mf.percentage) || 1.0;
            if (p > 1.0) p = p / 100.0;
            mfAllocations[mfVal] = (mfAllocations[mfVal] || 0) + p;
          }
        }
      } catch (e) { }
    }

    if (incomingContrib.accounts && typeof incomingContrib.accounts === 'object') {
      for (const acc in incomingContrib.accounts) {
        const cleanAcc = acc.trim().toUpperCase();
        let p = Number(incomingContrib.accounts[acc]) || 0;
        if (p > 1.0) p = p / 100.0;
        const total = (accAllocations[cleanAcc] || 0) + p;
        if (total > 1.0001) {
          throw new Error('Total allocation for account "' + acc + '" exceeds 100% (' + (total * 100).toFixed(1) + '% across goals). Allocation must be <= 100%.');
        }
      }
    }

    if (Array.isArray(incomingContrib.mutual_funds)) {
      for (const mf of incomingContrib.mutual_funds) {
        const mfVal = String(mf.value || '').trim().toLowerCase();
        let p = Number(mf.percentage) || 1.0;
        if (p > 1.0) p = p / 100.0;
        const total = (mfAllocations[mfVal] || 0) + p;
        if (total > 1.0001) {
          throw new Error('Total allocation for mutual fund "' + (mf.value || '') + '" exceeds 100% (' + (total * 100).toFixed(1) + '% across goals). Allocation must be <= 100%.');
        }
      }
    }
  } catch (err) {
    if (err.message && err.message.indexOf('Total allocation') !== -1) {
      throw err;
    }
  }
}

function getSheetValues(ss, sheetName) {
  const sheet = ss.getSheetByName(sheetName);
  if (!sheet) return [];
  const values = sheet.getDataRange().getValues();
  if (values.length < 2) return [];

  const tz = 'Asia/Kolkata';
  const headers = values[0];
  const validHeaders = [];
  for (let c = 0; c < headers.length; c++) {
    if (headers[c]) {
      validHeaders.push({ name: headers[c].toString().trim(), index: c });
    }
  }

  const results = [];
  for (let i = 1; i < values.length; i++) {
    const row = values[i];
    let isEmpty = true;
    for (let c = 0; c < row.length; c++) {
      if (row[c] !== '' && row[c] !== null) {
        isEmpty = false;
        break;
      }
    }
    if (isEmpty) continue;

    const obj = {};
    for (let k = 0; k < validHeaders.length; k++) {
      const h = validHeaders[k];
      let val = row[h.index];
      if (val instanceof Date) {
        val = Utilities.formatDate(val, tz, 'dd/MM/yyyy');
      }
      obj[h.name] = val;
    }
    results.push(obj);
  }
  return results;
}

function getTransactions(ss, limit, page) {
  const sheet = ss.getSheetByName('Transactions');
  if (!sheet) return [];
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];

  let startRow = 2;
  let numRows = lastRow - 1;
  if (limit && Number(limit) > 0) {
    startRow = Math.max(2, lastRow - Number(limit) + 1);
    numRows = lastRow - startRow + 1;
  }
  const lastCol = sheet.getLastColumn();
  const transHeaders = sheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
  const cols = findTransactionsColumnIndices(transHeaders);
  const maxCol = Math.max(
    lastCol,
    cols.colDate, cols.colCredit, cols.colDebit, cols.colNet,
    cols.colRemainder, cols.colSubCategory, cols.colType, cols.colLoans,
    cols.colAccount, cols.colCategory, cols.colYear, cols.colMonth,
    cols.colDebitWithoutSign, cols.colProcessed, cols.colTaggedCard,
    cols.colCcOffsetTarget, cols.colSyncId, cols.colSyncUpdatedAt
  );
  const values = sheet.getRange(startRow, 1, numRows, maxCol).getValues();
  const tz = 'Asia/Kolkata';

  // Read credit cards list once for single-card fallback
  const creditCardNamesList = [];
  try {
    const ccCtx = getCreditCardContext(ss);
    if (ccCtx && ccCtx.values.length >= 2) {
      for (let cIdx = 1; cIdx < ccCtx.values.length; cIdx++) {
        const cName = String(ccCtx.values[cIdx][ccCtx.cols.colCardName - 1] || '').trim();
        if (cName) creditCardNamesList.push(cName);
      }
    }
  } catch (ignored) { }

  return values.map((row, idx) => {
    let dateVal = cols.colDate > 0 ? row[cols.colDate - 1] : '';
    if (dateVal instanceof Date) {
      dateVal = Utilities.formatDate(dateVal, tz, 'dd/MM/yyyy');
    } else if (dateVal !== null && dateVal !== undefined) {
      dateVal = String(dateVal).trim();
    } else {
      dateVal = '';
    }

    const credit = cols.colCredit > 0 ? (Number(row[cols.colCredit - 1]) || 0) : 0;
    let debit = cols.colDebit > 0 ? (Number(row[cols.colDebit - 1]) || 0) : 0;
    let net = cols.colNet > 0 ? (Number(row[cols.colNet - 1]) || 0) : 0;
    const remainder = cols.colRemainder > 0 ? (Number(row[cols.colRemainder - 1]) || 0) : 0;
    let dws = cols.colDebitWithoutSign > 0 ? (Number(row[cols.colDebitWithoutSign - 1]) || 0) : 0;

    if (debit === 0 && dws > 0) {
      debit = -dws;
    } else if (debit !== 0 && dws === 0) {
      dws = Math.abs(debit);
    }
    if (net === 0 && (credit > 0 || debit !== 0 || dws > 0)) {
      net = credit + (debit !== 0 ? debit : -dws);
    }

    let year = cols.colYear > 0 ? (Number(row[cols.colYear - 1]) || 0) : 0;
    let month = cols.colMonth > 0 ? (Number(row[cols.colMonth - 1]) || 0) : 0;
    if ((year === 0 || month === 0) && dateVal && dateVal.includes('/')) {
      const dParts = dateVal.split('/');
      if (dParts.length === 3) {
        const dDay = Number(dParts[0]) || 0;
        let resolvedM = Number(dParts[1]) || (new Date().getMonth() + 1);
        let resolvedY = Number(dParts[2]) || new Date().getFullYear();
        if (dDay >= 1 && dDay <= 5) {
          if (resolvedM === 1) {
            resolvedM = 12;
            resolvedY -= 1;
          } else {
            resolvedM -= 1;
          }
        }
        if (year === 0) year = resolvedY;
        if (month === 0) month = resolvedM;
      }
    }

    const loanVal = cols.colLoans > 0 ? String(row[cols.colLoans - 1] || '').trim() : '';
    const subCatVal = cols.colSubCategory > 0 ? String(row[cols.colSubCategory - 1] || '').trim() : '';
    const typeVal = cols.colType > 0 ? String(row[cols.colType - 1] || '').trim() : 'Expense';
    const accVal = cols.colAccount > 0 ? String(row[cols.colAccount - 1] || '').trim() : '';
    const catVal = cols.colCategory > 0 ? String(row[cols.colCategory - 1] || '').trim() : '';
    const procVal = cols.colProcessed > 0 ? String(row[cols.colProcessed - 1] || '').trim() : '';
    const syncIdVal = (cols.colSyncId > 0 && row.length >= cols.colSyncId) ? String(row[cols.colSyncId - 1] || '').trim() : '';
    const syncUpdatedAtVal = (cols.colSyncUpdatedAt > 0 && row.length >= cols.colSyncUpdatedAt) ? formatSyncUpdatedAt(row[cols.colSyncUpdatedAt - 1]) : '';

    let taggedCard = (cols.colTaggedCard > 0 && row.length >= cols.colTaggedCard && row[cols.colTaggedCard - 1]) ? String(row[cols.colTaggedCard - 1]).trim() : '';

    let isEffectingUnbilled = true;
    if (credit === 0 && (dws > 0 || debit < 0)) {
      isEffectingUnbilled = true;
    } else if (cols.colCcOffsetTarget > 0 && row.length >= cols.colCcOffsetTarget) {
      const val = row[cols.colCcOffsetTarget - 1];
      if (typeof val === 'boolean') {
        isEffectingUnbilled = val;
      } else {
        const s = String(val || '').toLowerCase().trim();
        if (s === 'false' || s === 'billed' || s === 'no' || s === '0') {
          isEffectingUnbilled = false;
        }
      }
    }

    return {
      id: startRow + idx,
      date: dateVal,
      credit: credit,
      debit: debit,
      net: net,
      remainder: remainder,
      subCategory: subCatVal,
      type: typeVal || 'Expense',
      loans: loanVal,
      account: accVal,
      category: catVal,
      year: year,
      month: month,
      debitWithoutSign: dws,
      scannedForBudgetAnalysis: procVal,
      taggedCreditCard: taggedCard,
      isEffectingUnbilled: isEffectingUnbilled,
      ccOffsetTarget: isEffectingUnbilled ? 'unbilled' : 'billed',
      isProcessed: procVal === 'Done' || procVal !== '',
      syncId: syncIdVal,
      syncUpdatedAt: syncUpdatedAtVal
    };
  }).reverse();
}

function toCleanNumber_(val) {
  if (typeof val === 'number') return isNaN(val) ? 0 : val;
  if (val === null || val === undefined || val === '') return 0;
  const n = Number(String(val).replace(/[₹,\s]/g, ''));
  return isNaN(n) ? 0 : n;
}

function getAccounts(ss) {
  const raw = getSheetValues(ss, 'Current Account Balance');
  return raw.map(a => ({
    name: String(a['Accounts'] || '').trim(),
    currentBalance: toCleanNumber_(a['Current Balance'])
  }));
}

function getLoans(ss) {
  const raw = getSheetValues(ss, 'Current Loan OutStanding');
  return raw.map(l => ({
    name: String(l['Loans'] || '').trim(),
    outstanding: toCleanNumber_(l['Current OutStanding']),
    interestRate: toCleanNumber_(l['Interest Rate']),
    isDebt: String(l['IsDebt']).toUpperCase() === 'TRUE'
  }));
}

function getExpenseTracker(ss) {
  const raw = getSheetValues(ss, 'Expense Tracker');
  return raw.map(e => ({
    expenseType: e['Expense Type'] || '',
    subCategory: e['Sub-Category'] || '',
    amountToBePaid: Number(e['Amount To Be Paid']) || 0,
    amount: Number(e['Amount']) || 0,
    year: Number(e['Year']) || 0,
    month: Number(e['Month']) || 0,
    percent: Number(e['Percent']) || 0,
    previousMonthCost: Number(e['Previouse Months Cost'] !== undefined ? e['Previouse Months Cost'] : (e['Previous Months Cost'] || 0)) || 0,
    deviation: Number(e['Deviation']) || 0,
    currentMonthCost: Number(e['Current Month Costing']) || 0
  }));
}

function getBudget(ss) {
  const raw = getSheetValues(ss, 'Budget');
  return raw.map(b => ({
    year: b['Year'],
    month: b['Month'],
    monthNumber: b['Month Number'],
    budget: Number(b['BUDGET']) || 0,
    spend: Number(b['Spend']) || 0,
    remainder: Number(b['Remainder']) || 0,
    canSpendPerDay: Number(b['Can Spend Per Day']) || 0,
    investment: Number(b['Investment']) || 0
  }));
}

function getGoals(ss) {
  const raw = getSheetValues(ss, 'Goals');
  return raw.map(g => {
    const target = Number(g['Goal Amount']) || 0;
    const current = Number(g['Occured Till Date']) || 0;
    const rawAchieved = (g['Achived Till Date'] !== undefined && g['Achived Till Date'] !== '')
      ? Number(g['Achived Till Date'])
      : ((g['Achieved Till Date'] !== undefined && g['Achieved Till Date'] !== '')
        ? Number(g['Achieved Till Date'])
        : (target > 0 ? (current / target) : 0));
    const achievedPct = target > 0 ? Math.round(rawAchieved * 1000) / 10 : 0;
    return {
      name: g['Goals Name'],
      targetAmount: target,
      currentAmount: current,
      achievedPercent: achievedPct,
      savingAllocationPercent: (Number(g['Percentage Of saving To Put']) || 0) * 100,
      contributionJson: String(g['Contribution JSON'] || '{}').trim(),
      syncId: String(g['Sync ID'] || '').trim(),
      syncUpdatedAt: formatSyncUpdatedAt(g['Sync Updated At'])
    };
  });
}

function getHoldings(ss) {
  const raw = getSheetValues(ss, 'Mutual Investment Holdings');
  return raw.map(h => {
    const invested = Number(h['Invested Value']) || 0;
    const current = Number(h['Current Value']) || 0;
    const prev = Number(h['Previous Value']) || current;
    const oneDay = Number(h['1D Change']) || (current - prev);
    const oneDayPct = prev > 0 ? (oneDay / prev) * 100 : 0;
    const returns = Number(h['Returns']) || (current - invested);
    const absReturn = Number(h['ABS Return']) || (invested > 0 ? (returns / invested) * 100 : 0);
    const afterTax = Number(h['After tax Return Approx']) || (returns * 0.8);

    let navDateVal = h['NAV Date'] || h['Nav Date'] || h['NAV date'] || h['Date'] || '';
    if (navDateVal instanceof Date) {
      navDateVal = Utilities.formatDate(navDateVal, 'Asia/Kolkata', 'dd/MM/yyyy');
    } else if (navDateVal) {
      navDateVal = String(navDateVal).trim();
    }

    return {
      schemeName: h['Scheme Name'],
      schemeCode: h['Scheme Code'],
      schemeId: h['Scheme Id'],
      category: h['Category'],
      subCategory: h['Sub-category'],
      savingsType: h['Savings Type'],
      savingsCategory: h['Savings Catgory'],
      source: h['Source'] || 'Groww',
      units: Number(h['Units']) || 0,
      avgBuyingNav: Number(h['Avg Buying Nav']) || 0,
      investedValue: invested,
      nav: Number(h['NAV']) || 0,
      navDate: navDateVal,
      currentValue: current,
      returns: returns,
      absReturn: absReturn,
      afterTaxReturn: afterTax,
      previousValue: prev,
      oneDayChange: oneDay,
      oneDayChangePercent: oneDayPct
    };
  });
}

function getMutualFundTransactions(ss, limit) {
  const raw = getSheetValues(ss, 'Mutual Fund Transactions');
  const items = (limit && Number(limit) > 0) ? raw.slice(-Number(limit)) : raw;
  return items.map((t, idx) => {
    const amount = Number(t['Invested / Redeemed Amount']) || 0;
    const rawActual = t['Actual Invested'];
    const hasActual = rawActual !== '' && rawActual !== null && rawActual !== undefined && !isNaN(Number(rawActual));
    const actualInvested = hasActual ? Number(rawActual) : 0;
    return {
      id: idx + 1,
      schemeName: t['Scheme Name'],
      schemeId: t['Scheme Id'],
      schemeCode: t['Scheme Code'],
      date: t['Date'],
      fundCategory: t['Fund Category'],
      fundSubCategory: t['Fund Sub Category'],
      subCategory: t['Sub Category'],
      platform: t['Platform'] || 'Groww',
      folioNumber: t['Folio Number'],
      amount: amount,
      actualInvested: actualInvested,
      cost: Number(t['Cost']) || 0,
      units: Number(t['Units']) || 0,
      nav: Number(t['Buy NAV/Reedem NAV']) || 0,
      currentNav: Number(t['Current NAV']) || 0,
      pnl: Number(t['P&L']) || 0,
      daysInvested: Number(t['Days Invested']) || 0,
      processed: t['Processed'] || 'Done',
      syncId: isValidSyncId(t['Sync ID']) ? String(t['Sync ID']).trim() : '',
      syncUpdatedAt: formatSyncUpdatedAt(t['Sync Updated At'])
    };
  }).reverse();
}

function getInsurance(ss) {
  const raw = getSheetValues(ss, 'LIC AND TATA AIA');
  return raw.map(p => ({
    policyNumber: String(p['Policy Number'] || '').trim(),
    birthDate: p['Birth Date'] || '',
    premiumAmount: Number(p['Amount '] || p['Amount']) || 0,
    lastPaid: p['Last Paid'] || '',
    dueDate: p['Due Date'] || '',
    lastDate: p['Last Date'] || '',
    installmentsRemaining: String(p['Installment Remains'] || ''),
    subCategory: p['Sub Category'] || '',
    category: p['Category'] || '',
    id: String(p['Id'] || ''),
    password: String(p['Password'] || ''),
    sumAssured: Number(p['Sum Assured']) || 0,
    notes: p['Status / Notes'] || p['Notes'] || '',
    syncId: String(p['Sync ID'] || '').trim(),
    syncUpdatedAt: formatSyncUpdatedAt(p['Sync Updated At'])
  }));
}

function getSips(ss) {
  const raw = getSheetValues(ss, 'SIP Tracer');
  return raw.map(s => ({
    fundName: s['Fund Name'],
    role: s['Role in Architecture'],
    currentSip: Number(s["This Month's SIP"]) || 0,
    currentMonth: s['This Month'] || '',
    currentStatus: s['Payment Status'] || 'Not Paid',
    nextSip: Number(s['Next SIP (Final)']) || 0,
    nextMonth: s['Next Month'] || '',
    nextStatus: s["Next Month's Payment Status"] || 'Not Paid',
    bankAccount: s['Linked Bank Account'] || '',
    platform: s['Platform'] || '',
    syncId: String(s['Sync ID'] || '').trim(),
    syncUpdatedAt: formatSyncUpdatedAt(s['Sync Updated At'])
  }));
}

function getCategories(ss) {
  const raw = getSheetValues(ss, 'Category Tables');
  const catMap = {};
  raw.forEach(r => {
    const cat = r['Category Name'];
    const sub = r['SubCategory'];
    if (!cat || !sub) return;
    if (!catMap[cat]) catMap[cat] = [];
    catMap[cat].push(sub);
  });
  return Object.keys(catMap).map(k => ({ name: k, subCategories: catMap[k] }));
}

/**
 * Standalone function to calculate running balance (Remainder) in Column E.
 * Fetches opening balances from both 'Account Opening Balance' and 'Loans Opening Balance',
 * calculates chronological running balances per account/loan, and batch-updates Column E.
 */
function calculateRemainders() {
  SpreadsheetApp.flush();
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const transSheet = ss.getSheetByName('Transactions');
  if (!transSheet) {
    Logger.log("Error: 'Transactions' sheet not found.");
    return;
  }

  const accBalances = {};
  const accSheet = ss.getSheetByName('Account Opening Balance');
  if (accSheet) {
    const accData = accSheet.getDataRange().getValues();
    for (let i = 1; i < accData.length; i++) {
      const accName = accData[i][0] ? String(accData[i][0]).trim() : '';
      if (accName !== '') {
        accBalances[accName] = Number(accData[i][1]) || 0;
      }
    }
  }

  const loanBalances = {};
  const loanSheet = ss.getSheetByName('Loans Opening Balance');
  if (loanSheet) {
    const loanData = loanSheet.getDataRange().getValues();
    for (let i = 1; i < loanData.length; i++) {
      const loanName = loanData[i][0] ? String(loanData[i][0]).trim() : '';
      if (loanName !== '') {
        loanBalances[loanName] = Number(loanData[i][1]) || 0;
      }
    }
  }

  const lastRow = transSheet.getLastRow();
  if (lastRow < 2) return;

  const numRows = lastRow - 1;
  const lastCol = transSheet.getLastColumn();
  const transHeaders = transSheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
  const cols = findTransactionsColumnIndices(transHeaders);
  const maxReadCol = Math.max(
    lastCol,
    cols.colCredit,
    cols.colDebit,
    cols.colLoans,
    cols.colAccount,
    cols.colDebitWithoutSign,
    cols.colRemainder
  );

  const transData = transSheet.getRange(2, 1, numRows, maxReadCol).getValues();
  const runningBalances = {};
  const remainderOutput = new Array(numRows);

  for (let i = 0; i < numRows; i++) {
    const row = transData[i];
    const credit = cols.colCredit > 0 ? (Number(row[cols.colCredit - 1]) || 0) : 0;
    let debit = cols.colDebit > 0 ? (Number(row[cols.colDebit - 1]) || 0) : 0;
    const loan = cols.colLoans > 0 && row[cols.colLoans - 1] ? String(row[cols.colLoans - 1]).trim() : '';
    const account = cols.colAccount > 0 && row[cols.colAccount - 1] ? String(row[cols.colAccount - 1]).trim() : '';
    const dws = cols.colDebitWithoutSign > 0 ? (Number(row[cols.colDebitWithoutSign - 1]) || 0) : 0;

    if (debit === 0 && dws !== 0) {
      debit = -Math.abs(dws);
    }

    const netEffect = credit + debit;
    const entityKey = account !== '' ? account : loan;
    let currentBalance = 0;

    if (entityKey !== '') {
      if (!(entityKey in runningBalances)) {
        if (account !== '') {
          runningBalances[entityKey] = (account in accBalances) ? accBalances[account] : 0;
        } else {
          runningBalances[entityKey] = (loan in loanBalances) ? loanBalances[loan] : 0;
        }
      }

      runningBalances[entityKey] += netEffect;
      currentBalance = Math.round(runningBalances[entityKey] * 100) / 100;
    }

    if (account !== '' && loan !== '' && loan.toLowerCase() !== account.toLowerCase()) {
      if (!(loan in runningBalances)) {
        runningBalances[loan] = (loan in loanBalances) ? loanBalances[loan] : 0;
      }
      runningBalances[loan] += (-netEffect);
    }

    remainderOutput[i] = [currentBalance];
  }

  if (cols.colRemainder > 0) {
    transSheet.getRange(2, cols.colRemainder, remainderOutput.length, 1).setValues(remainderOutput);
  }
  SpreadsheetApp.flush();
}

function parseSheetDateValue_(val) {
  if (!val) return null;
  if (val instanceof Date) return isNaN(val.getTime()) ? null : val;
  const s = String(val).trim();
  const dmy = /^(\d{1,2})[\/\-](\d{1,2})[\/\-](\d{4})$/.exec(s);
  if (dmy) {
    return new Date(Number(dmy[3]), Number(dmy[2]) - 1, Number(dmy[1]));
  }
  const ymd = /^(\d{4})[\/\-](\d{1,2})[\/\-](\d{1,2})/.exec(s);
  if (ymd) {
    return new Date(Number(ymd[1]), Number(ymd[2]) - 1, Number(ymd[3]));
  }
  const parsed = new Date(s);
  return isNaN(parsed.getTime()) ? null : parsed;
}

/**
 * Populates Debit, NET, Remainder, Category, Year, Month, and Scanned on a chronological
 * single-row append before calling sheet.appendRow(newRow), avoiding full-sheet batch rewrites.
 */
function tryPrepareIncrementalAppendRow_(ss, sheet, cols, newRow, dateVal, credit, debitWithoutSign, subCategory, account, loans) {
  if (_BATCH_DEFER_FLUSH) return false;
  try {
    const lastRow = sheet.getLastRow();
    if (lastRow < 2 || cols.colDate < 1) return false;
    const prevDateRaw = sheet.getRange(lastRow, cols.colDate).getValue();
    const prevDate = parseSheetDateValue_(prevDateRaw);
    const txDate = parseSheetDateValue_(dateVal);
    if (!prevDate || !txDate || txDate.getTime() < prevDate.getTime()) return false;

    const debitSigned = debitWithoutSign > 0 ? -Math.abs(debitWithoutSign) : 0;
    const netVal = Math.round((Number(credit || 0) + debitSigned) * 100) / 100;

    let monthFinal = txDate.getMonth() + 1;
    let yearFinal = txDate.getFullYear();
    if (txDate.getDate() <= 5) {
      if (monthFinal === 1) {
        monthFinal = 12;
        yearFinal -= 1;
      } else {
        monthFinal -= 1;
      }
    }

    let resolvedCategory = '';
    const subKey = String(subCategory || '').trim().toLowerCase();
    const categorySheet = ss.getSheetByName('Category Tables');
    if (subKey && categorySheet && categorySheet.getLastRow() >= 2) {
      const catData = categorySheet.getRange(2, 1, categorySheet.getLastRow() - 1, 2).getValues();
      for (let i = 0; i < catData.length; i++) {
        if (String(catData[i][1] || '').trim().toLowerCase() === subKey) {
          resolvedCategory = String(catData[i][0] || '').trim();
          break;
        }
      }
    }

    const budgetSheet = ss.getSheetByName('Budget');
    if (budgetSheet && budgetSheet.getLastRow() >= 1) {
      const bRows = budgetSheet.getRange(1, 1, budgetSheet.getLastRow(), 3).getValues();
      let hasBudgetRow = false;
      for (let i = 1; i < bRows.length; i++) {
        if (Number(bRows[i][0]) === yearFinal && Number(bRows[i][2]) === monthFinal) {
          hasBudgetRow = true;
          break;
        }
      }
      if (!hasBudgetRow) {
        budgetSheet.appendRow([yearFinal, getMonthName(monthFinal), monthFinal, 51400]);
      }
    }

    const accStr = String(account || '').trim();
    const loanStr = String(loans || '').trim();
    const entityKey = accStr !== '' ? accStr : loanStr;
    let newRemainder = 0;

    if (entityKey !== '') {
      let priorBal = null;
      let trailingCounterpartyDelta = 0;
      const readCols = Math.max(cols.colRemainder, cols.colAccount, cols.colLoans, cols.colCredit, cols.colDebit, cols.colDebitWithoutSign);
      const existing = sheet.getRange(2, 1, lastRow - 1, readCols).getValues();
      for (let i = existing.length - 1; i >= 0; i--) {
        const r = existing[i];
        const rAcc = cols.colAccount > 0 ? String(r[cols.colAccount - 1] || '').trim() : '';
        const rLoan = cols.colLoans > 0 ? String(r[cols.colLoans - 1] || '').trim() : '';
        const primary = rAcc !== '' ? rAcc : rLoan;
        if (primary.toLowerCase() === entityKey.toLowerCase()) {
          priorBal = (cols.colRemainder > 0 ? (Number(r[cols.colRemainder - 1]) || 0) : 0) + trailingCounterpartyDelta;
          break;
        }
        if (rAcc !== '' && rLoan !== '' && rLoan.toLowerCase() === entityKey.toLowerCase() && rAcc.toLowerCase() !== rLoan.toLowerCase()) {
          const rCred = cols.colCredit > 0 ? (Number(r[cols.colCredit - 1]) || 0) : 0;
          let rDeb = cols.colDebit > 0 ? (Number(r[cols.colDebit - 1]) || 0) : 0;
          const rDws = cols.colDebitWithoutSign > 0 ? (Number(r[cols.colDebitWithoutSign - 1]) || 0) : 0;
          if (rDeb === 0 && rDws !== 0) rDeb = -Math.abs(rDws);
          trailingCounterpartyDelta += -(rCred + rDeb);
        }
      }
      if (priorBal === null) {
        let openBal = 0;
        if (accStr !== '') {
          const accSheet = ss.getSheetByName('Account Opening Balance');
          if (accSheet && accSheet.getLastRow() >= 2) {
            const accRows = accSheet.getRange(2, 1, accSheet.getLastRow() - 1, 2).getValues();
            for (let i = 0; i < accRows.length; i++) {
              if (String(accRows[i][0] || '').trim().toLowerCase() === accStr.toLowerCase()) {
                openBal = Number(accRows[i][1]) || 0;
                break;
              }
            }
          }
        } else {
          const loanSheet = ss.getSheetByName('Loans Opening Balance');
          if (loanSheet && loanSheet.getLastRow() >= 2) {
            const loanRows = loanSheet.getRange(2, 1, loanSheet.getLastRow() - 1, 2).getValues();
            for (let i = 0; i < loanRows.length; i++) {
              if (String(loanRows[i][0] || '').trim().toLowerCase() === loanStr.toLowerCase()) {
                openBal = Number(loanRows[i][1]) || 0;
                break;
              }
            }
          }
        }
        priorBal = openBal + trailingCounterpartyDelta;
      }
      newRemainder = Math.round((priorBal + netVal) * 100) / 100;
    }

    if (cols.colCredit > 0) newRow[cols.colCredit - 1] = Number(credit || 0);
    if (cols.colDebit > 0) newRow[cols.colDebit - 1] = debitSigned;
    if (cols.colNet > 0) newRow[cols.colNet - 1] = netVal;
    if (cols.colRemainder > 0) newRow[cols.colRemainder - 1] = newRemainder;
    if (cols.colCategory > 0 && resolvedCategory) newRow[cols.colCategory - 1] = resolvedCategory;
    if (cols.colYear > 0) newRow[cols.colYear - 1] = yearFinal;
    if (cols.colMonth > 0) newRow[cols.colMonth - 1] = monthFinal;
    if (cols.colDebitWithoutSign > 0) newRow[cols.colDebitWithoutSign - 1] = Number(debitWithoutSign || 0);
    if (cols.colProcessed > 0) newRow[cols.colProcessed - 1] = 'Done';
    return true;
  } catch (e) {
    console.warn('Incremental append fallback triggered: ' + e);
    return false;
  }
}

function applyMarkCreditCardPaid(sheet, cols, rowIndex, values) {
  const todayStr = Utilities.formatDate(new Date(), 'Asia/Kolkata', 'dd/MM/yyyy');
  if (cols.colBilled > 0) {
    sheet.getRange(rowIndex, cols.colBilled).setValue(0);
  }

  let currDueDate = '';
  if (values && values.length >= rowIndex && cols.colDueDate > 0) {
    currDueDate = values[rowIndex - 1][cols.colDueDate - 1];
  } else if (cols.colDueDate > 0) {
    currDueDate = sheet.getRange(rowIndex, cols.colDueDate).getValue();
  }

  if (currDueDate instanceof Date) {
    currDueDate = Utilities.formatDate(currDueDate, 'Asia/Kolkata', 'dd/MM/yyyy');
  } else {
    currDueDate = String(currDueDate || '').trim();
  }
  if (!currDueDate) {
    currDueDate = todayStr;
  }
  const nextDueDate = advanceDateByOneMonth(currDueDate);
  if (nextDueDate && cols.colDueDate > 0) {
    sheet.getRange(rowIndex, cols.colDueDate).setValue(nextDueDate);
  }

  if (cols.colLastPaid > 0) {
    sheet.getRange(rowIndex, cols.colLastPaid).setValue(todayStr);
  }
  if (cols.colStatus > 0) {
    sheet.getRange(rowIndex, cols.colStatus).setValue('Paid');
  }
  if (cols.colSyncId > 0) {
    const existingSyncId = (values && values.length >= rowIndex) ? String(values[rowIndex - 1][cols.colSyncId - 1] || '').trim() : '';
    if (!existingSyncId) {
      sheet.getRange(rowIndex, cols.colSyncId).setValue(Utilities.getUuid());
    }
  }
  if (cols.colSyncUpdatedAt > 0) {
    sheet.getRange(rowIndex, cols.colSyncUpdatedAt).setValue(getIsoTimestamp());
  }
  return nextDueDate;
}

function advanceDateByOneMonth(dateStr) {
  if (!dateStr || typeof dateStr !== 'string') return dateStr;
  const parts = dateStr.trim().split('/');
  if (parts.length === 3) {
    let day = parseInt(parts[0], 10);
    let month = parseInt(parts[1], 10);
    let year = parseInt(parts[2], 10);

    month += 1;
    if (month > 12) {
      month = 1;
      year += 1;
    }

    const maxDaysInMonth = new Date(year, month, 0).getDate();
    if (day > maxDaysInMonth) {
      day = maxDaysInMonth;
    }

    const dd = day < 10 ? '0' + day : '' + day;
    const mm = month < 10 ? '0' + month : '' + month;
    return dd + '/' + mm + '/' + year;
  }
  return dateStr;
}

function rollbackDateByOneMonth(dateStr) {
  if (!dateStr || typeof dateStr !== 'string') return dateStr;
  const parts = dateStr.trim().split('/');
  if (parts.length === 3) {
    let day = parseInt(parts[0], 10);
    let month = parseInt(parts[1], 10);
    let year = parseInt(parts[2], 10);

    month -= 1;
    if (month < 1) {
      month = 12;
      year -= 1;
    }

    const maxDaysInMonth = new Date(year, month, 0).getDate();
    if (day > maxDaysInMonth) {
      day = maxDaysInMonth;
    }

    const dd = day < 10 ? '0' + day : '' + day;
    const mm = month < 10 ? '0' + month : '' + month;
    return dd + '/' + mm + '/' + year;
  }
  return dateStr;
}

function findTransactionsTaggedCardColumn(headers) {
  return findTransactionsColumnIndices(headers).colTaggedCard;
}

function findTransactionsColumnIndices(headers) {
  let colDate = -1;
  let colCredit = -1;
  let colDebit = -1;
  let colNet = -1;
  let colRemainder = -1;
  let colSubCategory = -1;
  let colType = -1;
  let colLoans = -1;
  let colAccount = -1;
  let colCategory = -1;
  let colYear = -1;
  let colMonth = -1;
  let colDebitWithoutSign = -1;
  let colProcessed = -1;
  let colTaggedCard = -1;
  let colCcOffsetTarget = -1;
  let colSyncId = -1;
  let colSyncUpdatedAt = -1;

  if (headers && headers.length) {
    for (let c = 0; c < headers.length; c++) {
      const h = String(headers[c] || '').toLowerCase().trim();
      if (!h) continue;
      const idx = c + 1;

      if (colSyncId === -1 && (h === 'sync id' || h === 'sync_id' || h === 'syncid')) {
        colSyncId = idx;
      } else if (colSyncUpdatedAt === -1 && (h === 'sync updated at' || h === 'sync_updated_at' || h === 'syncupdatedat')) {
        colSyncUpdatedAt = idx;
      } else if (colTaggedCard === -1 && (
        h.includes('tagged') ||
        h === 'credit card' ||
        h === 'credit_card' ||
        h === 'card' ||
        (h.includes('credit') && h.includes('card'))
      )) {
        colTaggedCard = idx;
      } else if (colDebitWithoutSign === -1 && (
        (h.includes('debit') && (h.includes('without') || h.includes('sign') || h.includes('w/o') || h.includes('abs') || h.includes('no') || h.includes('pos'))) ||
        h === 'dws'
      )) {
        colDebitWithoutSign = idx;
      } else if (colSubCategory === -1 && (
        h.includes('sub') ||
        h.includes('subcategory') ||
        h.includes('sub category') ||
        h.includes('sub-cat')
      )) {
        colSubCategory = idx;
      } else if (colRemainder === -1 && (
        h.includes('remainder') ||
        h.includes('running') ||
        (h.includes('balance') && !h.includes('account') && !h.includes('loan')) ||
        h.includes('cumulative')
      )) {
        colRemainder = idx;
      } else if (colDebit === -1 && (
        (h.includes('debit') && !h.includes('without') && !h.includes('sign') && !h.includes('w/o')) ||
        h === 'dr' ||
        h.includes('dr ') ||
        h.includes('dr amount') ||
        h === 'outflow'
      )) {
        colDebit = idx;
      } else if (colCredit === -1 && (
        (h.includes('credit') && !h.includes('card')) ||
        h === 'cr' ||
        h.includes('cr ') ||
        h.includes('cr amount') ||
        h === 'inflow' ||
        h === 'deposit'
      )) {
        colCredit = idx;
      } else if (colNet === -1 && (
        h.includes('net') ||
        (h.includes('amount') && !h.includes('credit') && !h.includes('debit') && !h.includes('bill') && !h.includes('cr') && !h.includes('dr'))
      )) {
        colNet = idx;
      } else if (colLoans === -1 && (h.includes('loan') || h.includes('liability'))) {
        colLoans = idx;
      } else if (colType === -1 && h.includes('type')) {
        colType = idx;
      } else if (colAccount === -1 && (
        h.includes('account') ||
        h.includes('bank') ||
        h.includes('source') ||
        h.includes('payment mode')
      ) && !h.includes('loan')) {
        colAccount = idx;
      } else if (colCategory === -1 && (h.includes('category') || h.includes('cat')) && !h.includes('sub')) {
        colCategory = idx;
      } else if (colYear === -1 && (h.includes('year') || h === 'yr' || h === 'yyyy')) {
        colYear = idx;
      } else if (colMonth === -1 && (h.includes('month') || h === 'mo' || h === 'mm')) {
        colMonth = idx;
      } else if (colDate === -1 && h.includes('date')) {
        colDate = idx;
      } else if (colProcessed === -1 && (
        h.includes('scanned') ||
        h.includes('budget analysis') ||
        h.includes('process') ||
        h.includes('status')
      )) {
        colProcessed = idx;
      } else if (colCcOffsetTarget === -1 && (
        h.includes('effecting unbilled') ||
        h.includes('affecting unbilled') ||
        h.includes('effect unbilled') ||
        h.includes('affect unbilled') ||
        (h.includes('unbilled') && (h.includes('amount') || h.includes('is'))) ||
        h.includes('offset') ||
        h.includes('target') ||
        h === 'cc offset' ||
        h === 'offset target' ||
        h === 'offset_target'
      )) {
        colCcOffsetTarget = idx;
      }
    }
  }

  if (colDate === -1) colDate = 1;
  if (colCredit === -1) colCredit = 2;
  if (colDebit === -1) colDebit = 3;
  if (colNet === -1) colNet = 4;
  if (colRemainder === -1) colRemainder = 5;
  if (colSubCategory === -1) colSubCategory = 6;
  if (colType === -1) colType = 7;
  if (colLoans === -1) colLoans = 8;
  if (colAccount === -1) colAccount = 9;
  if (colCategory === -1) colCategory = 10;
  if (colYear === -1) colYear = 11;
  if (colMonth === -1) colMonth = 12;
  if (colDebitWithoutSign === -1) colDebitWithoutSign = 13;
  if (colTaggedCard === -1) colTaggedCard = 14;
  if (colProcessed === -1) colProcessed = 16;
  if (colCcOffsetTarget === -1) colCcOffsetTarget = 15;
  if (colSyncId === -1) colSyncId = 17;
  if (colSyncUpdatedAt === -1) colSyncUpdatedAt = 18;

  return {
    colDate,
    colCredit,
    colDebit,
    colNet,
    colRemainder,
    colSubCategory,
    colType,
    colLoans,
    colAccount,
    colCategory,
    colYear,
    colMonth,
    colDebitWithoutSign,
    colTaggedCard,
    colProcessed,
    colCcOffsetTarget,
    colSyncId,
    colSyncUpdatedAt,
  };
}

function findCreditCardColumnIndices(headers) {
  let colCardName = -1;
  let colBilled = -1;
  let colUnbilled = -1;
  let colDueDate = -1;
  let colLastPaid = -1;
  let colStatus = -1;
  let colSyncId = -1;
  let colSyncUpdatedAt = -1;

  for (let c = 0; c < headers.length; c++) {
    const h = String(headers[c] || '').toLowerCase().trim();
    if (colSyncId === -1 && (h === 'sync id' || h === 'sync_id' || h === 'syncid')) {
      colSyncId = c + 1;
    } else if (colSyncUpdatedAt === -1 && (h === 'sync updated at' || h === 'sync_updated_at' || h === 'syncupdatedat')) {
      colSyncUpdatedAt = c + 1;
    } else if (colUnbilled === -1 && (h.includes('unbill') || h.includes('un-bill'))) {
      colUnbilled = c + 1;
    } else if (colBilled === -1 && (h.includes('bill') || h.includes('due amount'))) {
      colBilled = c + 1;
    } else if (colDueDate === -1 && h.includes('due')) {
      colDueDate = c + 1;
    } else if (colLastPaid === -1 && (h.includes('paid date') || h.includes('last paid'))) {
      colLastPaid = c + 1;
    } else if (colCardName === -1 && (h.includes('card') || h.includes('name') || h.includes('option'))) {
      colCardName = c + 1;
    } else if (colStatus === -1 && h.includes('status')) {
      colStatus = c + 1;
    }
  }

  if (colCardName === -1) colCardName = 1;
  if (colBilled === -1) colBilled = 2;
  if (colUnbilled === -1) colUnbilled = 3;
  if (colDueDate === -1) colDueDate = 4;
  if (colLastPaid === -1) colLastPaid = 5;
  if (colStatus === -1) colStatus = 6;
  if (colSyncId === -1) colSyncId = 7;
  if (colSyncUpdatedAt === -1) colSyncUpdatedAt = 8;

  return { colCardName, colBilled, colUnbilled, colDueDate, colLastPaid, colStatus, colSyncId, colSyncUpdatedAt };
}

function getCreditCards(ss) {
  const ctx = getCreditCardContext(ss);
  if (!ctx || ctx.values.length < 2) return [];
  const { cols, values } = ctx;
  const tz = 'Asia/Kolkata';
  const results = [];

  for (let i = 1; i < values.length; i++) {
    const row = values[i];
    if (row.every(cell => cell === '' || cell === null)) continue;

    const cardName = String(row[cols.colCardName - 1] || '').trim();
    if (!cardName) continue;

    const billedAmount = Number(row[cols.colBilled - 1]) || 0;
    const unbilledAmount = Number(row[cols.colUnbilled - 1]) || 0;

    let dueDateVal = row[cols.colDueDate - 1];
    if (dueDateVal instanceof Date) {
      dueDateVal = Utilities.formatDate(dueDateVal, tz, 'dd/MM/yyyy');
    } else {
      dueDateVal = String(dueDateVal || '').trim();
    }

    let lastPaidVal = cols.colLastPaid > 0 ? row[cols.colLastPaid - 1] : '';
    if (lastPaidVal instanceof Date) {
      lastPaidVal = Utilities.formatDate(lastPaidVal, tz, 'dd/MM/yyyy');
    } else {
      lastPaidVal = String(lastPaidVal || '').trim();
    }

    let statusVal = cols.colStatus > 0 ? String(row[cols.colStatus - 1] || '').trim() : '';
    if (!statusVal) {
      statusVal = billedAmount <= 0 ? 'Paid' : 'Unpaid';
    }

    const syncIdVal = (cols.colSyncId > 0 && row.length >= cols.colSyncId) ? String(row[cols.colSyncId - 1] || '').trim() : '';
    const syncUpdatedAtVal = (cols.colSyncUpdatedAt > 0 && row.length >= cols.colSyncUpdatedAt) ? formatSyncUpdatedAt(row[cols.colSyncUpdatedAt - 1]) : '';

    results.push({
      id: i,
      cardName: cardName,
      billedAmount: billedAmount,
      unbilledAmount: unbilledAmount,
      dueDate: dueDateVal,
      lastPaid: lastPaidVal,
      status: statusVal,
      syncId: syncIdVal,
      syncUpdatedAt: syncUpdatedAtVal
    });
  }
  return results;
}

function fallbackSortTransactionsByDateASC(ss) {
  if (!ss) ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = ss.getSheetByName('Transactions');
  if (!sheet) return;
  const lastRow = sheet.getLastRow();
  if (lastRow < 3) return; // Header row + at least 2 data rows needed to sort
  const lastCol = sheet.getLastColumn();
  if (lastCol < 1) return;
  const transHeaders = sheet.getRange(1, 1, 1, Math.max(18, lastCol)).getValues()[0];
  const cols = findTransactionsColumnIndices(transHeaders);
  const colDate = cols.colDate > 0 ? cols.colDate : 1;

  try {
    const range = sheet.getRange(2, 1, lastRow - 1, lastCol);
    const data = range.getValues();

    function parseToTime(val) {
      if (!val) return 0;
      if (val instanceof Date) return val.getTime();
      const s = String(val).trim();
      if (s.includes('/')) {
        const parts = s.split('/');
        if (parts.length === 3) {
          const d = parseInt(parts[0], 10);
          const m = parseInt(parts[1], 10);
          const y = parseInt(parts[2], 10);
          return new Date(y, m - 1, d).getTime();
        }
      }
      const t = Date.parse(s);
      return isNaN(t) ? 0 : t;
    }

    data.sort(function(a, b) {
      const tA = parseToTime(a[colDate - 1]);
      const tB = parseToTime(b[colDate - 1]);
      return tA - tB;
    });

    range.setValues(data);
  } catch (e) {
    console.warn('fallbackSortTransactionsByDateASC error: ' + e);
  }
}
