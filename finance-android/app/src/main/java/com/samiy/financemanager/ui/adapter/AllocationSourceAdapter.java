package com.samiy.financemanager.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.samiy.financemanager.R;

import java.util.List;
import java.util.Locale;

public class AllocationSourceAdapter extends ArrayAdapter<AllocationSourceAdapter.SourceItem> {

    public static class SourceItem {
        public final String name;
        public final double balance;
        public final boolean hasBalance;
        public final double availablePercent;
        public final double consumedPercent;

        public SourceItem(String name, double availablePercent, double consumedPercent) {
            this(name, 0.0, false, availablePercent, consumedPercent);
        }

        public SourceItem(String name, double balance, boolean hasBalance, double availablePercent, double consumedPercent) {
            this.name = name;
            this.balance = balance;
            this.hasBalance = hasBalance;
            this.availablePercent = Math.max(0.0, availablePercent);
            this.consumedPercent = consumedPercent;
        }

        public boolean isSelectable() {
            return availablePercent > 0.0001;
        }

        private String nameWithBalance() {
            return hasBalance
                    ? name + " • " + com.samiy.financemanager.util.SearchablePickerHelper.formatInrCompact(balance)
                    : name;
        }

        @NonNull
        @Override
        public String toString() {
            if (!isSelectable()) {
                return nameWithBalance() + " • 0% available (Fully Allocated 🔒)";
            } else {
                return nameWithBalance() + " • " + String.format(Locale.US, "%.0f%% available", availablePercent);
            }
        }
    }

    private final LayoutInflater inflater;

    public AllocationSourceAdapter(@NonNull Context context, @NonNull List<SourceItem> objects) {
        super(context, R.layout.item_spinner_selected, objects);
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public boolean isEnabled(int position) {
        SourceItem item = getItem(position);
        return item != null && item.isSelectable();
    }

    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            v = inflater.inflate(R.layout.item_spinner_selected, parent, false);
        }
        TextView tv = v.findViewById(android.R.id.text1);
        SourceItem item = getItem(position);
        if (item != null && tv != null) {
            if (item.isSelectable()) {
                tv.setText(item.nameWithBalance() + " (" + String.format(Locale.US, "%.0f%% available", item.availablePercent) + ")");
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.text_primary));
            } else {
                tv.setText(item.nameWithBalance() + " (0% available - Fully Allocated 🔒)");
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.red_rose));
            }
        }
        return v;
    }

    @Override
    public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            v = inflater.inflate(R.layout.item_spinner_dropdown, parent, false);
        }
        TextView tv = v.findViewById(android.R.id.text1);
        SourceItem item = getItem(position);
        if (item != null && tv != null) {
            if (item.isSelectable()) {
                tv.setText(item.toString());
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.text_primary));
                v.setEnabled(true);
                v.setAlpha(1.0f);
            } else {
                tv.setText(item.name + " • 0% available (Fully Allocated 🔒)");
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.text_muted));
                v.setEnabled(false);
                v.setAlpha(0.45f);
            }
        }
        return v;
    }
}
