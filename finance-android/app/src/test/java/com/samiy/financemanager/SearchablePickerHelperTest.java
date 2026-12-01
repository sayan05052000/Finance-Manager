package com.samiy.financemanager;

import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.util.SearchablePickerHelper;
import com.samiy.financemanager.util.SearchablePickerHelper.OptionItem;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SearchablePickerHelperTest {

    @Test
    public void formatLabels_includeContextualBalancesAndCleanKeys() {
        String bank = SearchablePickerHelper.formatBankAccountLabel("PNB", 5975.53);
        assertTrue(bank.startsWith("PNB • ₹"));
        assertTrue(bank.contains("5,975.53"));

        String card = SearchablePickerHelper.formatCreditCardLabel("Cred Credit Card", 12000.0, 3450.50);
        assertTrue(card.contains("Cred Credit Card"));
        assertTrue(card.contains("Billed: ₹12,000"));
        assertTrue(card.contains("Unbilled: ₹3,450.50"));

        String holding = SearchablePickerHelper.formatHoldingLabel("Bandhan Small Cap", 63.55, 27057.0, 425.75);
        assertTrue(holding.contains("Bandhan Small Cap"));
        assertTrue(holding.contains("63.55u"));
        assertTrue(holding.contains("27,057"));

        String navFallback = SearchablePickerHelper.formatHoldingLabel("Liquid Fund", 0.0, 0.0, 425.75);
        assertTrue(navFallback.contains("NAV: ₹425.75"));
    }

    @Test
    public void filterOptions_matchesSubstringCaseInsensitiveAcrossKeyAndLabel() {
        List<OptionItem> all = Arrays.asList(
                new OptionItem("PNB", "PNB • ₹5,975.53"),
                new OptionItem("HDFC SAVINGS", "HDFC SAVINGS • ₹42,100"),
                new OptionItem("ICICI CREDIT CARD", "ICICI CREDIT CARD • Billed: ₹1,500 • Unbilled: ₹500")
        );

        assertEquals(3, SearchablePickerHelper.filterOptions(all, "").size());

        List<OptionItem> savings = SearchablePickerHelper.filterOptions(all, "savin");
        assertEquals(1, savings.size());
        assertEquals("HDFC SAVINGS", savings.get(0).key);

        List<OptionItem> billed = SearchablePickerHelper.filterOptions(all, "billed");
        assertEquals(1, billed.size());
        assertEquals("ICICI CREDIT CARD", billed.get(0).key);
    }

    @Test
    public void buildBankAccountOptions_attachesAccountBalanceAndPreservesKeyExtraction() {
        Account pnb = new Account();
        pnb.name = "PNB";
        pnb.currentBalance = 5975.0;

        List<OptionItem> opts = SearchablePickerHelper.buildBankAccountOptions(
                new String[]{"Slice", "Pnb"},
                Collections.singletonList(pnb),
                ""
        );

        OptionItem pnbOpt = null;
        for (OptionItem o : opts) {
            if ("Pnb".equalsIgnoreCase(o.key)) {
                pnbOpt = o;
                break;
            }
        }
        assertTrue(pnbOpt != null);
        assertTrue(pnbOpt.label.contains("5,975"));
        assertEquals("Pnb", SearchablePickerHelper.extractKey(pnbOpt));
    }
}
