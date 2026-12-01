package com.samiy.financemanager.ui.fragment;

import com.samiy.financemanager.auth.GoogleAuthManager;
import com.samiy.financemanager.MainActivity;
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet;
import com.samiy.financemanager.ui.dialog.TransactionDetailsBottomSheet;
import android.widget.Toast;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.samiy.financemanager.R;
import com.samiy.financemanager.util.FinMngrToast;
import com.samiy.financemanager.ui.dialog.FinMngrDialog;
import com.samiy.financemanager.data.FinanceRepository;
import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.data.model.Loan;
import com.samiy.financemanager.data.model.Transaction;
import com.samiy.financemanager.ui.adapter.TransactionsAdapter;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class LedgerFragment extends Fragment {
    private SwipeRefreshLayout swipeRefresh;
    private Spinner spCycleFilter, spTypeFilter, spAccountFilter, spLoanFilter, spCategoryFilter, spYearFilter;
    private TextView tvMatchingEntries, tvTotalDebit, tvTotalCredit, tvNetInflow;
    private TextView tvCycleBudgetRemainder, tvAccountLoanRemainder;
    private RecyclerView rvLedger;
    private TransactionsAdapter adapter;

    private TextView btnSortByDateLedger, btnExportCsvLedger, btnResetFiltersLedger;
    private EditText etLedgerSearch;
    private String searchQuery = "";
    private final android.os.Handler searchDebounceHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable pendingSearchRunnable;
    private List<Transaction> lastFilteredTransactions = new ArrayList<>();
    private View layoutSortProgressLedger;
    private TextView tvSortProgressMessage;
    private boolean isSorting = false;
    private final android.os.Handler sortTimeoutHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable sortTimeoutRunnable = () -> {
        if (isSorting) {
            setSortingUi(false, null);
            stopRefreshing();
            if (isAdded()) {
                FinMngrToast.showInfo(getContext(), "Sort request timed out. You can try again.");
            }
        }
    };

    private void setSortingUi(boolean sorting, String message) {
        this.isSorting = sorting;
        if (sorting) {
            sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable);
            sortTimeoutHandler.postDelayed(sortTimeoutRunnable, 60000L); // 60s safety watchdog
        } else {
            sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable);
        }

        if (btnSortByDateLedger != null) {
            btnSortByDateLedger.setEnabled(!sorting);
            btnSortByDateLedger.setText(sorting ? "⏳ Sorting..." : "⇅ Sort Date");
            btnSortByDateLedger.setAlpha(sorting ? 0.6f : 1.0f);
        }
        if (layoutSortProgressLedger != null) {
            layoutSortProgressLedger.setVisibility(sorting ? View.VISIBLE : View.GONE);
        }
        if (tvSortProgressMessage != null && message != null) {
            tvSortProgressMessage.setText(message);
        }
    }

    private void stopRefreshing() {
        if (swipeRefresh != null) {
            swipeRefresh.post(() -> {
                if (swipeRefresh != null) {
                    swipeRefresh.setRefreshing(false);
                    swipeRefresh.clearAnimation();
                }
            });
        }
    }

    private final FinanceRepository.SyncStatusListener syncStatusListener = new FinanceRepository.SyncStatusListener() {
        @Override
        public void onSyncStarted(String message) {
            if (isAdded() && isSorting && tvSortProgressMessage != null) {
                tvSortProgressMessage.setText(message != null ? message : "Processing in Google Sheet...");
            }
        }

        @Override
        public void onSyncFinished(String message, boolean isError) {
            stopRefreshing();
            if (isSorting) {
                setSortingUi(false, null);
            }
        }
    };

    // Preserved user-selected filters so background resync never wipes active filters
    private String savedSelectedCycle = "All Cycles";
    private String savedSelectedType = "All Types";
    private String savedSelectedAccount = "All Accounts";
    private String savedSelectedLoan = "All Loan Accounts";
    private String savedSelectedCategory = "All Categories";
    private String savedSelectedYear = "All Years";

    private List<Transaction> allTransactions = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_ledger, container, false);

        swipeRefresh = v.findViewById(R.id.swipeRefreshLedger);
        spCycleFilter = v.findViewById(R.id.spCycleFilter);
        spTypeFilter = v.findViewById(R.id.spTypeFilter);
        spAccountFilter = v.findViewById(R.id.spAccountFilter);
        spLoanFilter = v.findViewById(R.id.spLoanFilter);
        spCategoryFilter = v.findViewById(R.id.spCategoryFilter);
        spYearFilter = v.findViewById(R.id.spYearFilter);

        tvMatchingEntries = v.findViewById(R.id.tvMatchingEntries);
        tvTotalDebit = v.findViewById(R.id.tvTotalDebit);
        tvTotalCredit = v.findViewById(R.id.tvTotalCredit);
        tvNetInflow = v.findViewById(R.id.tvNetInflow);
        tvCycleBudgetRemainder = v.findViewById(R.id.tvCycleBudgetRemainder);
        tvAccountLoanRemainder = v.findViewById(R.id.tvAccountLoanRemainder);

        rvLedger = v.findViewById(R.id.rvLedger);
        rvLedger.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TransactionsAdapter();
        adapter.setOnTransactionClickListener(this::showTransactionDetailsModal);
        adapter.setOnTransactionDeleteClickListener(this::confirmDeleteTransaction);
        adapter.setOnTransactionLongClickListener(this::showTransactionDetailsModal);
        rvLedger.setAdapter(adapter);

        View btnAddTx = v.findViewById(R.id.btnAddTransactionLedger);
        if (btnAddTx != null) {
            btnAddTx.setOnClickListener(view -> {
                if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
                    FinMngrToast.showError(getContext(), "You are not authorized");
                    return;
                }
                AddTransactionBottomSheet dialog = new AddTransactionBottomSheet();
                dialog.setListener(() -> {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).updateHeaderInfo();
                    }
                    stopRefreshing();
                    populateUI();
                });
                dialog.show(getChildFragmentManager(), "AddTxDialog");
            });
        }

        btnSortByDateLedger = v.findViewById(R.id.btnSortByDateLedger);
        btnExportCsvLedger = v.findViewById(R.id.btnExportCsvLedger);
        btnResetFiltersLedger = v.findViewById(R.id.btnResetFiltersLedger);
        etLedgerSearch = v.findViewById(R.id.etLedgerSearch);
        layoutSortProgressLedger = v.findViewById(R.id.layoutSortProgressLedger);
        tvSortProgressMessage = v.findViewById(R.id.tvSortProgressMessage);

        if (etLedgerSearch != null) {
            etLedgerSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    final String q = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                    if (pendingSearchRunnable != null) {
                        searchDebounceHandler.removeCallbacks(pendingSearchRunnable);
                    }
                    pendingSearchRunnable = () -> {
                        searchQuery = q;
                        if (isAdded()) applyFilters();
                    };
                    searchDebounceHandler.postDelayed(pendingSearchRunnable, 120L);
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        if (btnResetFiltersLedger != null) {
            btnResetFiltersLedger.setOnClickListener(view -> resetAllFilters());
        }

        if (btnExportCsvLedger != null) {
            btnExportCsvLedger.setOnClickListener(view -> exportFilteredToCsv());
        }

        if (btnSortByDateLedger != null) {
            btnSortByDateLedger.setOnClickListener(view -> {
                if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
                    FinMngrToast.showError(getContext(), "You are not authorized");
                    return;
                }
                if (isSorting) {
                    FinMngrDialog.showConfirmation(requireContext(),
                            "Reset Sorting State?",
                            "A sort operation was previously started. Would you like to reset the state and try sorting again?",
                            "Reset & Sort Again",
                            () -> {
                                setSortingUi(false, null);
                                executeSortByDate();
                            }
                    );
                    return;
                }

                FinMngrDialog.showConfirmation(requireContext(),
                        "Sort Transactions by Date",
                        "This will call sortByDateASC in Google Sheets to order all transactions chronologically (oldest to newest) and sync your database. Proceed?",
                        "Sort & Sync",
                        this::executeSortByDate
                );
            });
        }

        setupFilters();
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(R.color.colorPrimary, R.color.green_mint, R.color.blue_sky);
            swipeRefresh.setOnRefreshListener(this::refreshData);
            swipeRefresh.setOnChildScrollUpCallback((parent, child) -> rvLedger != null && rvLedger.canScrollVertically(-1));
            stopRefreshing();
        }

        populateUI();

        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getContext() != null) {
            FinanceRepository.getInstance(requireContext()).addSyncStatusListener(syncStatusListener);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable);
        if (pendingSearchRunnable != null) searchDebounceHandler.removeCallbacks(pendingSearchRunnable);
        stopRefreshing();
        if (getContext() != null) {
            FinanceRepository.getInstance(requireContext()).removeSyncStatusListener(syncStatusListener);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable);
        if (pendingSearchRunnable != null) searchDebounceHandler.removeCallbacks(pendingSearchRunnable);
        stopRefreshing();
        if (getContext() != null) {
            FinanceRepository.getInstance(requireContext()).removeSyncStatusListener(syncStatusListener);
        }
    }

    private void resetAllFilters() {
        if (pendingSearchRunnable != null) {
            searchDebounceHandler.removeCallbacks(pendingSearchRunnable);
        }
        searchQuery = "";
        if (etLedgerSearch != null) {
            etLedgerSearch.setText("");
            com.samiy.financemanager.util.KeyboardHelper.hideKeyboard(etLedgerSearch);
        }
        savedSelectedCycle = "All Cycles";
        savedSelectedType = "All Types";
        savedSelectedAccount = "All Accounts";
        savedSelectedLoan = "All Loan Accounts";
        savedSelectedCategory = "All Categories";
        savedSelectedYear = "All Years";

        Spinner[] spinners = {spCycleFilter, spTypeFilter, spAccountFilter, spLoanFilter, spCategoryFilter, spYearFilter};
        for (Spinner sp : spinners) {
            if (sp != null && sp.getAdapter() != null && sp.getAdapter().getCount() > 0) {
                sp.setSelection(0, false);
            }
        }
        applyFilters();
        FinMngrToast.showInfo(getContext(), "Filters reset");
    }

    @Override
    public void onResume() {
        super.onResume();
        stopRefreshing();
        if (!isSorting) {
            setSortingUi(false, null);
        }
        populateUI();
    }

    private void executeSortByDate() {
        if (!isAdded()) return;
        setSortingUi(true, "Calling sortByDateASC in Google Sheet...");
        if (swipeRefresh != null) {
            swipeRefresh.setRefreshing(true);
        }

        FinMngrToast.showUpdating(getContext(), "Sorting transactions by date in Google Sheet...");

        // Immediately sort UI locally as well
        if (allTransactions != null && !allTransactions.isEmpty()) {
            java.util.Collections.sort(allTransactions, Transaction.DATE_DESC_COMPARATOR);
            applyFilters();
        }

        FinanceRepository.getInstance(requireContext()).sortTransactionsByDate(new FinanceRepository.DataCallback() {
            @Override
            public void onLoaded(FinanceDatabase db) {
                stopRefreshing();
                setSortingUi(false, null);
                if (isAdded()) {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).updateHeaderInfo();
                    }
                    populateUI();
                    FinMngrToast.showSuccess(getContext(), "Transactions sorted by date & synced!");
                }
            }

            @Override
            public void onError(String error) {
                stopRefreshing();
                setSortingUi(false, null);
                if (isAdded()) {
                    FinMngrToast.showError(getContext(), "Sort failed: " + error);
                }
            }
        });
    }

    private void setupFilters() {
        // Types: All Types, Expense, Income, Do not Consider
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(requireContext(),
                R.layout.item_spinner_selected,
                new String[]{"All Types", "Expense", "Income", "Do not Consider"});
        typeAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spTypeFilter.setAdapter(typeAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Object item = parent.getSelectedItem();
                String key = com.samiy.financemanager.util.SearchablePickerHelper.extractKey(item);
                if (parent == spCycleFilter && item != null) {
                    savedSelectedCycle = key;
                } else if (parent == spTypeFilter && item != null) {
                    savedSelectedType = key;
                } else if (parent == spAccountFilter && item != null) {
                    savedSelectedAccount = key;
                } else if (parent == spLoanFilter && item != null) {
                    savedSelectedLoan = key;
                } else if (parent == spCategoryFilter && item != null) {
                    savedSelectedCategory = key;
                } else if (parent == spYearFilter && item != null) {
                    savedSelectedYear = key;
                }
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spCycleFilter.setOnItemSelectedListener(filterListener);
        spTypeFilter.setOnItemSelectedListener(filterListener);
        spAccountFilter.setOnItemSelectedListener(filterListener);
        spLoanFilter.setOnItemSelectedListener(filterListener);
        spCategoryFilter.setOnItemSelectedListener(filterListener);
        spYearFilter.setOnItemSelectedListener(filterListener);

        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spCycleFilter, "Filter by Cycle");
        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spTypeFilter, "Filter by Type");
        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spAccountFilter, "Filter by Account");
        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spLoanFilter, "Filter by Loan Account");
        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spCategoryFilter, "Filter by Category");
        com.samiy.financemanager.util.SearchablePickerHelper.attachSpinner(spYearFilter, "Filter by Year");
    }

    private void updateSpinnerSafely(Spinner spinner, List<?> newItems, String targetSelection) {
        if (spinner == null || newItems == null || !isAdded()) return;

        SpinnerAdapter currentAdapter = spinner.getAdapter();
        boolean needsNewAdapter = true;

        if (currentAdapter instanceof ArrayAdapter) {
            ArrayAdapter<?> arrAdapter = (ArrayAdapter<?>) currentAdapter;
            if (arrAdapter.getCount() == newItems.size()) {
                boolean allMatch = true;
                for (int i = 0; i < newItems.size(); i++) {
                    Object item = arrAdapter.getItem(i);
                    Object nxt = newItems.get(i);
                    if (item == null || nxt == null || !item.toString().equals(nxt.toString())) {
                        allMatch = false;
                        break;
                    }
                }
                if (allMatch) {
                    needsNewAdapter = false;
                }
            }
        }

        if (needsNewAdapter) {
            ArrayAdapter<Object> adapter = new ArrayAdapter<>(requireContext(), R.layout.item_spinner_selected, new java.util.ArrayList<>(newItems));
            adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
            spinner.setAdapter(adapter);
        }

        // Restore target selection if available without triggering unexpected jumps
        if (targetSelection != null) {
            for (int i = 0; i < newItems.size(); i++) {
                String k = com.samiy.financemanager.util.SearchablePickerHelper.extractKey(newItems.get(i));
                if (k.equalsIgnoreCase(targetSelection)) {
                    if (spinner.getSelectedItemPosition() != i) {
                        spinner.setSelection(i, false);
                    }
                    break;
                }
            }
        }
    }

    public void setInitialFilter(String accountName, String loanName) {
        if (accountName != null && !accountName.trim().isEmpty()) {
            this.savedSelectedAccount = accountName.trim();
            this.savedSelectedLoan = "All Loan Accounts";
        } else if (loanName != null && !loanName.trim().isEmpty()) {
            this.savedSelectedLoan = loanName.trim();
            this.savedSelectedAccount = "All Accounts";
        }
        if (isAdded()) {
            populateUI();
        }
    }

    public void populateUI() {
        FinanceDatabase db = FinanceRepository.getInstance(requireContext()).getDatabase();
        if (db == null) return;

        allTransactions = db.transactions != null ? new ArrayList<>(db.transactions) : new ArrayList<>();
        java.util.Collections.sort(allTransactions, Transaction.DATE_DESC_COMPARATOR);

        // 1. Populate Cycle Filter
        List<String> cycles = new ArrayList<>();
        cycles.add("All Cycles");
        String activeCycleMonth = (db.currentCycle != null && db.currentCycle.cycleMonth != null && !db.currentCycle.cycleMonth.isEmpty())
                ? db.currentCycle.cycleMonth : "November 2026";
        cycles.add(activeCycleMonth + " (Active)");

        java.util.LinkedHashSet<String> pastCycles = new java.util.LinkedHashSet<>();
        for (Transaction t : allTransactions) {
            String label = t.getCycleLabel();
            if (label != null && !label.isEmpty() && !label.equalsIgnoreCase(activeCycleMonth)) {
                pastCycles.add(label);
            }
        }
        cycles.addAll(pastCycles);

        if (savedSelectedCycle == null && cycles.size() > 1) {
            savedSelectedCycle = cycles.get(1);
        }
        updateSpinnerSafely(spCycleFilter, cycles, savedSelectedCycle);

        // 2. Populate Account Filter with current balances
        List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> accounts = new ArrayList<>();
        accounts.add(new com.samiy.financemanager.util.SearchablePickerHelper.OptionItem("All Accounts", "All Accounts"));
        if (db.accounts != null) {
            for (Account a : db.accounts) {
                if (a != null && a.name != null && !a.name.trim().isEmpty()) {
                    String nm = a.name.trim();
                    accounts.add(new com.samiy.financemanager.util.SearchablePickerHelper.OptionItem(
                            nm, com.samiy.financemanager.util.SearchablePickerHelper.formatBankAccountLabel(nm, a.currentBalance)));
                }
            }
        }
        updateSpinnerSafely(spAccountFilter, accounts, savedSelectedAccount);

        // 3. Populate Loan Filter with current balances
        List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> loans = new ArrayList<>();
        loans.add(new com.samiy.financemanager.util.SearchablePickerHelper.OptionItem("All Loan Accounts", "All Loan Accounts"));
        double ccDue = db.getCreditCardDueAmount();
        double ccPay = db.getCreditCardPaymentBalance();
        if (db.loans != null) {
            for (Loan l : db.loans) {
                if (l != null && l.name != null && !l.name.trim().isEmpty()) {
                    String nm = l.name.trim();
                    String label = "CREDIT CARD".equalsIgnoreCase(nm)
                            ? nm + " • Due: " + com.samiy.financemanager.util.SearchablePickerHelper.formatInrCompact(ccDue)
                                    + " • Pay: " + com.samiy.financemanager.util.SearchablePickerHelper.formatInrCompact(ccPay)
                            : com.samiy.financemanager.util.SearchablePickerHelper.formatBankAccountLabel(nm, l.outstanding);
                    loans.add(new com.samiy.financemanager.util.SearchablePickerHelper.OptionItem(nm, label));
                }
            }
        }
        updateSpinnerSafely(spLoanFilter, loans, savedSelectedLoan);

        // 4. Categories & Years
        Set<String> categoriesSet = new HashSet<>();
        Set<String> yearsSet = new HashSet<>();
        for (Transaction t : allTransactions) {
            if (t.category != null && !t.category.trim().isEmpty()) categoriesSet.add(t.category.trim());
            int y = t.getResolvedYear();
            if (y > 0) yearsSet.add(String.valueOf(y));
        }

        List<String> categories = new ArrayList<>();
        categories.add("All Categories");
        categories.addAll(categoriesSet);
        updateSpinnerSafely(spCategoryFilter, categories, savedSelectedCategory);

        List<String> years = new ArrayList<>();
        years.add("All Years");
        years.addAll(yearsSet);
        updateSpinnerSafely(spYearFilter, years, savedSelectedYear);

        applyFilters();
    }

    private void applyFilters() {
        String selectedCycle = spCycleFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spCycleFilter.getSelectedItem()) : savedSelectedCycle;
        String selectedType = spTypeFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spTypeFilter.getSelectedItem()) : savedSelectedType;
        String selectedAccount = spAccountFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spAccountFilter.getSelectedItem()) : savedSelectedAccount;
        String selectedLoan = spLoanFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spLoanFilter.getSelectedItem()) : savedSelectedLoan;
        String selectedCategory = spCategoryFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spCategoryFilter.getSelectedItem()) : savedSelectedCategory;
        String selectedYear = spYearFilter.getSelectedItem() != null
                ? com.samiy.financemanager.util.SearchablePickerHelper.extractKey(spYearFilter.getSelectedItem()) : savedSelectedYear;

        Parcelable scrollState = rvLedger.getLayoutManager() != null ? rvLedger.getLayoutManager().onSaveInstanceState() : null;

        List<Transaction> filtered = new ArrayList<>();
        double totalDebit = 0.0;
        double totalCredit = 0.0;

        for (Transaction t : allTransactions) {
            // 1. Cycle Filter
            if (!"All Cycles".equals(selectedCycle)) {
                if (selectedCycle.contains("Active")) {
                    FinanceDatabase currentDb = FinanceRepository.getInstance(requireContext()).getDatabase();
                    int cYear = (currentDb != null && currentDb.currentCycle != null) ? currentDb.currentCycle.cycleYear : 2026;
                    int cMonth = (currentDb != null && currentDb.currentCycle != null) ? currentDb.currentCycle.cycleMonthNumber : 11;
                    if (!t.isInCycle(cYear, cMonth)) continue;
                } else {
                    String label = t.getCycleLabel();
                    if (!selectedCycle.equalsIgnoreCase(label)) continue;
                }
            }

            // 2. Type Filter
            if (!"All Types".equals(selectedType) && !selectedType.equalsIgnoreCase(t.type)) {
                continue;
            }

            // 3. Account Filter
            if (!"All Accounts".equals(selectedAccount) && !selectedAccount.equalsIgnoreCase(t.account)) {
                continue;
            }

            // 4. Loan Filter
            if (!"All Loan Accounts".equals(selectedLoan) && !selectedLoan.equalsIgnoreCase(t.loans)) {
                continue;
            }

            // 5. Category Filter
            if (!"All Categories".equals(selectedCategory) && !selectedCategory.equalsIgnoreCase(t.category)) {
                continue;
            }

            // 6. Year Filter
            if (!"All Years".equals(selectedYear) && !selectedYear.equals(String.valueOf(t.getResolvedYear()))) {
                continue;
            }

            // 7. Text Search Filter
            if (!searchQuery.isEmpty() && !matchesSearchQuery(t, searchQuery)) {
                continue;
            }

            filtered.add(t);

            double debitAmount = t.debit != 0 ? t.debit : (t.debitWithoutSign != 0 ? -t.debitWithoutSign : 0);
            if (debitAmount < 0) {
                totalDebit += Math.abs(debitAmount);
            } else if (debitAmount > 0 && t.isExpense()) {
                // A positive debit in an expense balances out (reduces total debit)
                totalDebit -= debitAmount;
            }
            totalCredit += t.credit;
        }

        tvMatchingEntries.setText(String.valueOf(filtered.size()));
        tvTotalDebit.setText("-" + formatCurrency(totalDebit));
        tvTotalCredit.setText("+" + formatCurrency(totalCredit));

        double netInflow = totalCredit - totalDebit;
        String netSign = netInflow >= 0 ? "+" : "";
        tvNetInflow.setText(netSign + formatCurrency(netInflow));

        FinanceDatabase db = FinanceRepository.getInstance(requireContext()).getDatabase();
        double cycleRemainder = db != null && db.currentCycle != null ? db.currentCycle.remainder : 30209.72;
        tvCycleBudgetRemainder.setText(formatCurrency(cycleRemainder));
        tvAccountLoanRemainder.setText(formatCurrency(cycleRemainder));

        java.util.Collections.sort(filtered, Transaction.DATE_DESC_COMPARATOR);
        lastFilteredTransactions = new ArrayList<>(filtered);
        adapter.setItems(filtered);

        if (scrollState != null && rvLedger.getLayoutManager() != null) {
            rvLedger.getLayoutManager().onRestoreInstanceState(scrollState);
        }
    }

    private void refreshData() {
        if (swipeRefresh != null) {
            swipeRefresh.setRefreshing(true);
        }
        FinanceRepository.getInstance(requireContext()).syncWithGoogleSheets(true, new FinanceRepository.DataCallback() {
            @Override
            public void onLoaded(FinanceDatabase db) {
                stopRefreshing();
                if (isAdded()) {
                    populateUI();
                    FinMngrToast.showSuccess(getContext(), "Synced with Google Sheet");
                }
            }

            @Override
            public void onError(String error) {
                stopRefreshing();
                if (isAdded()) {
                    FinMngrToast.showError(getContext(), "Sync failed: " + error);
                }
            }
        });
    }

    private void showTransactionDetailsModal(Transaction tx) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
            FinMngrToast.showError(getContext(), "You are not authorized");
            return;
        }
        TransactionDetailsBottomSheet dialog = TransactionDetailsBottomSheet.newInstance(tx);
        dialog.setOnTransactionDeleteRequestedListener(this::confirmDeleteTransaction);
        dialog.setOnTransactionEditRequestedListener(editTx -> {
            com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet editSheet =
                    com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet.newInstanceForEdit(editTx);
            editSheet.setOnTransactionAddedListener(() -> {
                if (isAdded()) {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).updateHeaderInfo();
                    }
                    populateUI();
                }
            });
            editSheet.show(getChildFragmentManager(), "EditTxModal");
        });
        dialog.show(getChildFragmentManager(), "TxDetailsModal");
    }

    private void confirmDeleteTransaction(Transaction tx) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
            FinMngrToast.showError(getContext(), "You are not authorized");
            return;
        }

        // Tagged Credit Card resolution
        String taggedCard = tx.taggedCreditCard != null ? tx.taggedCreditCard.trim() : "";

        String details = (tx.getDisplaySource() != null ? tx.getDisplaySource() : "") +
                (tx.date != null ? " • " + tx.date : "") +
                (tx.subCategory != null ? "\n" + tx.subCategory : "");

        String message = "Are you sure you want to permanently delete this transaction from your Google Sheet?\n\n" + details;
        if (!taggedCard.isEmpty()) {
            double delta = (tx.debitWithoutSign > 0) ? (tx.debitWithoutSign - tx.credit) : -tx.credit;
            if (delta == 0 && tx.net != 0) delta = Math.abs(tx.net);
            message += "\n\n💳 " + taggedCard + " unbilled spend (" + formatCurrency(delta) + ") will be reversed.";
        }

        FinMngrDialog.showDestructiveConfirmation(requireContext(),
                "Delete Transaction",
                message,
                "Delete",
                () -> {
                    if (adapter != null) {
                        adapter.markDeleting(tx.id);
                    }
                    if (swipeRefresh != null) {
                        swipeRefresh.setRefreshing(true);
                    }

                    FinanceRepository.getInstance(requireContext()).deleteTransaction(tx.id, new FinanceRepository.DataCallback() {
                        @Override
                        public void onLoaded(FinanceDatabase updatedDb) {
                            if (adapter != null) {
                                adapter.unmarkDeleting(tx.id);
                            }
                            stopRefreshing();
                            if (isAdded()) {
                                if (getActivity() instanceof MainActivity) {
                                    ((MainActivity) getActivity()).updateHeaderInfo();
                                }
                                populateUI();
                            }
                        }

                        @Override
                        public void onError(String error) {
                            if (adapter != null) {
                                adapter.unmarkDeleting(tx.id);
                            }
                            stopRefreshing();
                            if (isAdded()) {
                                FinMngrToast.showError(getContext(), "Delete failed: " + error);
                            }
                        }
                    });
                });
    }

    private boolean matchesSearchQuery(Transaction t, String query) {
        if (t == null) return false;
        return containsIgnoreCase(t.subCategory, query)
                || containsIgnoreCase(t.description, query)
                || containsIgnoreCase(t.account, query)
                || containsIgnoreCase(t.loans, query)
                || containsIgnoreCase(t.taggedCreditCard, query)
                || containsIgnoreCase(t.category, query)
                || containsIgnoreCase(t.type, query)
                || containsIgnoreCase(t.getFormattedDate(), query)
                || String.valueOf(t.credit).contains(query)
                || String.valueOf(t.debit).contains(query)
                || String.valueOf(t.debitWithoutSign).contains(query);
    }

    private boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private void exportFilteredToCsv() {
        if (!isAdded() || getContext() == null) return;
        if (lastFilteredTransactions == null || lastFilteredTransactions.isEmpty()) {
            FinMngrToast.showInfo(getContext(), "No matching transactions to export.");
            return;
        }
        try {
            java.io.File exportFile = new java.io.File(requireContext().getCacheDir(), "finmngr_ledger_export.csv");
            try (java.io.BufferedWriter writer = new java.io.BufferedWriter(
                    new java.io.OutputStreamWriter(new java.io.FileOutputStream(exportFile), java.nio.charset.StandardCharsets.UTF_8))) {
                writer.write("ID,Date,Type,Category,SubCategory,Account,Loan,CreditCard,Credit,Debit,Net,Description\n");
                for (Transaction t : lastFilteredTransactions) {
                    writer.write(t.id + ","
                            + escapeCsv(t.getFormattedDate()) + ","
                            + escapeCsv(t.type) + ","
                            + escapeCsv(t.category) + ","
                            + escapeCsv(t.subCategory) + ","
                            + escapeCsv(t.account) + ","
                            + escapeCsv(t.loans) + ","
                            + escapeCsv(t.taggedCreditCard) + ","
                            + t.credit + ","
                            + t.debit + ","
                            + t.net + ","
                            + escapeCsv(t.description) + "\n");
                }
            }
            Uri uri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    exportFile
            );
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Finance Manager Ledger Export");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Export Ledger CSV"));
        } catch (Exception e) {
            FinMngrToast.showError(getContext(), "Export failed: " + e.getMessage());
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private String formatCurrency(double amount) {
        String formatted = currencyFormat.format(amount).replace("INR", "₹").replace(".00", "").trim();
        while (formatted.startsWith("₹₹")) {
            formatted = formatted.substring(1);
        }
        if (!formatted.startsWith("₹") && !formatted.startsWith("-₹") && !formatted.startsWith("+₹")) {
            formatted = "₹" + formatted;
        }
        return formatted;
    }
}
