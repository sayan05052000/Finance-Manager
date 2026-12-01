package com.samiy.financemanager.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.ViewConfiguration;
import android.widget.ListAdapter;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;

import com.samiy.financemanager.ui.adapter.AllocationSourceAdapter;
import com.samiy.financemanager.ui.dialog.FinMngrDialog;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shared formatting, substring filtering, and searchable modal picker attachment
 * for Android Spinners and single-choice pickers.
 */
public final class SearchablePickerHelper {

    private SearchablePickerHelper() {}

    public static class OptionItem {
        public final String key;
        public final String label;
        public final boolean enabled;

        public OptionItem(String key, String label) {
            this(key, label, true);
        }

        public OptionItem(String key, String label, boolean enabled) {
            this.key = key != null ? key : "";
            this.label = label != null ? label : this.key;
            this.enabled = enabled;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static String formatInrCompact(double amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        boolean neg = amount < -0.004;
        String raw = nf.format(Math.abs(amount))
                .replace("INR", "₹")
                .replace("\u00A0", "")
                .trim()
                .replaceAll("\\.00$", "");
        return neg ? "-" + raw : raw;
    }

    public static String formatUnitsCompact(double units) {
        if (Math.abs(units) < 0.0001) return "";
        String formatted = String.format(Locale.US, "%.2f", units)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
        return formatted + "u";
    }

    public static String formatBankAccountLabel(String name, double balance) {
        String cleanName = name != null ? name.trim() : "";
        return cleanName + " • " + formatInrCompact(balance);
    }

    public static String formatCreditCardLabel(String cardName, double billed, double unbilled) {
        String cleanName = cardName != null ? cardName.trim() : "";
        return cleanName + " • Billed: " + formatInrCompact(billed) + " • Unbilled: " + formatInrCompact(unbilled);
    }

    public static String formatHoldingLabel(String schemeName, double units, double currentValue, double lastNav) {
        String cleanName = schemeName != null ? schemeName.trim() : "";
        if (Math.abs(units) > 0.0001 || Math.abs(currentValue) > 0.01) {
            String u = formatUnitsCompact(units);
            return cleanName + " • " + (u.isEmpty() ? "0u" : u) + " • " + formatInrCompact(currentValue);
        }
        if (lastNav > 0) {
            return cleanName + " • NAV: " + formatInrCompact(lastNav);
        }
        return cleanName;
    }

    public static List<OptionItem> filterOptions(List<OptionItem> allItems, String query) {
        List<OptionItem> out = new ArrayList<>();
        if (allItems == null) return out;
        String q = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        if (q.isEmpty()) {
            out.addAll(allItems);
            return out;
        }
        for (OptionItem item : allItems) {
            if (item == null) continue;
            if (item.label.toLowerCase(Locale.ROOT).contains(q)
                    || item.key.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(item);
            }
        }
        return out;
    }

    public static String extractKey(Object item) {
        if (item == null) return "";
        if (item instanceof OptionItem) return ((OptionItem) item).key;
        if (item instanceof AllocationSourceAdapter.SourceItem) return ((AllocationSourceAdapter.SourceItem) item).name;
        return item.toString().trim();
    }

    public static List<OptionItem> buildBankAccountOptions(
            String[] defaults,
            List<com.samiy.financemanager.data.model.Account> accounts,
            String currentSelection
    ) {
        List<String> keys = new ArrayList<>();
        if (defaults != null) {
            for (String d : defaults) {
                if (d != null && !d.trim().isEmpty() && !keys.contains(d.trim())) {
                    keys.add(d.trim());
                }
            }
        }
        java.util.Map<String, Double> balByBank = new java.util.LinkedHashMap<>();
        if (accounts != null) {
            for (com.samiy.financemanager.data.model.Account a : accounts) {
                if (a != null && a.name != null && !a.name.trim().isEmpty()) {
                    String nm = a.name.trim();
                    if (!keys.contains(nm)) keys.add(nm);
                    balByBank.put(nm.toLowerCase(Locale.ROOT), a.currentBalance);
                }
            }
        }
        String cur = currentSelection != null ? currentSelection.trim() : "";
        if (!cur.isEmpty() && !keys.contains(cur)) {
            keys.add(cur);
        }
        List<OptionItem> out = new ArrayList<>();
        for (String key : keys) {
            Double bal = balByBank.get(key.toLowerCase(Locale.ROOT));
            out.add(new OptionItem(key, bal != null ? formatBankAccountLabel(key, bal) : key));
        }
        return out;
    }

    /**
     * Intercepts taps on an enabled Spinner and opens FinMngrDialog's searchable picker,
     * selecting the matching original adapter index on tap.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachSpinner(Spinner spinner, String pickerTitle) {
        if (spinner == null) return;
        Context ctx = spinner.getContext();
        final int touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        final float[] downPos = new float[2];
        final boolean[] moved = new boolean[1];

        spinner.setOnTouchListener((v, event) -> {
            if (!v.isEnabled()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downPos[0] = event.getX();
                downPos[1] = event.getY();
                moved[0] = false;
                return false;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (Math.hypot(event.getX() - downPos[0], event.getY() - downPos[1]) > touchSlop) {
                    moved[0] = true;
                }
                return false;
            }
            if (action == MotionEvent.ACTION_UP && !moved[0]) {
                v.playSoundEffect(SoundEffectConstants.CLICK);
                KeyboardHelper.hideKeyboard(v);
                openSpinnerSearchModal(spinner, pickerTitle);
                return true;
            }
            return false;
        });

        spinner.setOnKeyListener((v, keyCode, event) -> {
            if (v.isEnabled()
                    && event.getAction() == KeyEvent.ACTION_UP
                    && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
                openSpinnerSearchModal(spinner, pickerTitle);
                return true;
            }
            return false;
        });
    }

    private static boolean isAdapterItemEnabled(SpinnerAdapter adapter, int position) {
        if (adapter instanceof ListAdapter) {
            return ((ListAdapter) adapter).isEnabled(position);
        }
        return true;
    }

    private static void openSpinnerSearchModal(Spinner spinner, String pickerTitle) {
        SpinnerAdapter adapter = spinner.getAdapter();
        if (adapter == null || adapter.getCount() == 0) return;

        List<OptionItem> choices = new ArrayList<>();
        int count = adapter.getCount();
        for (int i = 0; i < count; i++) {
            Object raw = adapter.getItem(i);
            String label = raw != null ? raw.toString() : "";
            boolean enabled = isAdapterItemEnabled(adapter, i);
            choices.add(new OptionItem(String.valueOf(i), label, enabled));
        }

        int selPos = spinner.getSelectedItemPosition();
        String currentPosKey = selPos >= 0 ? String.valueOf(selPos) : "";
        String title = (pickerTitle != null && !pickerTitle.trim().isEmpty()) ? pickerTitle : "Select Option";

        FinMngrDialog.showSingleChoiceOptions(spinner.getContext(), title, choices, currentPosKey, selectedKey -> {
            try {
                int targetPos = Integer.parseInt(selectedKey);
                if (targetPos >= 0 && targetPos < adapter.getCount() && isAdapterItemEnabled(adapter, targetPos)) {
                    spinner.setSelection(targetPos);
                }
            } catch (NumberFormatException ignored) {}
        });
    }
}
