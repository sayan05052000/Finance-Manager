package com.samiy.financemanager.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.samiy.financemanager.R;

public class FinMngrDialog {

    public interface OnConfirmListener {
        void onConfirm();
    }

    public interface OnChoiceSelectedListener {
        void onSelected(String selected);
    }

    public static Dialog showSingleChoice(Context context, String title, String[] items, String currentSelection, OnChoiceSelectedListener onSelected) {
        java.util.List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> options = new java.util.ArrayList<>();
        if (items != null) {
            for (String s : items) {
                if (s != null) {
                    options.add(new com.samiy.financemanager.util.SearchablePickerHelper.OptionItem(s, s));
                }
            }
        }
        return showSingleChoiceOptions(context, title, options, currentSelection, onSelected);
    }

    public static Dialog showSingleChoiceOptions(
            Context context,
            String title,
            java.util.List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> items,
            String currentSelectionKey,
            OnChoiceSelectedListener onSelected
    ) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View v = LayoutInflater.from(context).inflate(R.layout.dialog_finmngr_single_choice, null);
        dialog.setContentView(v);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitle = v.findViewById(R.id.tvChoiceTitle);
        android.widget.EditText etSearch = v.findViewById(R.id.etChoiceSearch);
        View btnClear = v.findViewById(R.id.btnClearChoiceSearch);
        TextView tvEmpty = v.findViewById(R.id.tvChoiceEmpty);
        android.widget.ListView lvList = v.findViewById(R.id.lvChoiceList);
        MaterialButton btnCancel = v.findViewById(R.id.btnChoiceCancel);

        tvTitle.setText(title);

        final java.util.List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> allItems =
                items != null ? items : java.util.Collections.emptyList();
        final java.util.List<com.samiy.financemanager.util.SearchablePickerHelper.OptionItem> visibleItems =
                new java.util.ArrayList<>(allItems);
        final String selectedKey = currentSelectionKey != null ? currentSelectionKey.trim() : "";

        android.widget.BaseAdapter adapter = new android.widget.BaseAdapter() {
            @Override
            public int getCount() {
                return visibleItems.size();
            }

            @Override
            public Object getItem(int position) {
                return visibleItems.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public boolean isEnabled(int position) {
                return visibleItems.get(position).enabled;
            }

            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(context).inflate(R.layout.item_dialog_single_choice, parent, false);
                }
                android.widget.RadioButton rb = convertView.findViewById(R.id.rbChoiceItem);
                TextView tv = convertView.findViewById(R.id.tvChoiceLabel);

                com.samiy.financemanager.util.SearchablePickerHelper.OptionItem opt = visibleItems.get(position);
                tv.setText(opt.label);
                boolean isSelected = !selectedKey.isEmpty() && (opt.key.equalsIgnoreCase(selectedKey) || opt.label.equalsIgnoreCase(selectedKey));
                rb.setChecked(isSelected);
                convertView.setEnabled(opt.enabled);
                convertView.setAlpha(opt.enabled ? 1.0f : 0.45f);
                tv.setTextColor(ContextCompat.getColor(context, opt.enabled ? R.color.text_primary : R.color.red_rose));

                convertView.setOnClickListener(view -> {
                    if (!opt.enabled) return;
                    if (etSearch != null) com.samiy.financemanager.util.KeyboardHelper.hideKeyboard(etSearch);
                    dialog.dismiss();
                    if (onSelected != null) {
                        onSelected.onSelected(opt.key);
                    }
                });

                return convertView;
            }
        };

        lvList.setAdapter(adapter);
        for (int i = 0; i < visibleItems.size(); i++) {
            com.samiy.financemanager.util.SearchablePickerHelper.OptionItem opt = visibleItems.get(i);
            if (!selectedKey.isEmpty() && (opt.key.equalsIgnoreCase(selectedKey) || opt.label.equalsIgnoreCase(selectedKey))) {
                lvList.setSelection(i);
                break;
            }
        }

        Runnable adjustListHeight = () -> {
            if (tvEmpty != null) {
                tvEmpty.setVisibility(visibleItems.isEmpty() ? View.VISIBLE : View.GONE);
            }
            lvList.setVisibility(visibleItems.isEmpty() ? View.GONE : View.VISIBLE);
            if (visibleItems.isEmpty()) return;
            int totalHeight = 0;
            int maxAllowed = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.45);
            int widthSpec = View.MeasureSpec.makeMeasureSpec(
                    lvList.getWidth() > 0 ? lvList.getWidth() : (int) (context.getResources().getDisplayMetrics().widthPixels * 0.80),
                    View.MeasureSpec.AT_MOST);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            for (int i = 0; i < adapter.getCount(); i++) {
                View item = adapter.getView(i, null, lvList);
                item.measure(widthSpec, heightSpec);
                totalHeight += item.getMeasuredHeight();
                if (totalHeight >= maxAllowed) {
                    totalHeight = maxAllowed;
                    break;
                }
            }
            if (totalHeight > 0) {
                android.view.ViewGroup.LayoutParams lp = lvList.getLayoutParams();
                lp.height = Math.min(totalHeight + (int) (adapter.getCount() * 1.5f), maxAllowed);
                lvList.setLayoutParams(lp);
            }
        };

        // Only allocate that much space which is required:
        lvList.post(adjustListHeight);

        if (etSearch != null) {
            com.samiy.financemanager.util.KeyboardHelper.setupDoneAction(etSearch);
            if (btnClear != null) {
                btnClear.setOnClickListener(view -> etSearch.setText(""));
            }
            etSearch.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String q = s != null ? s.toString() : "";
                    if (btnClear != null) {
                        btnClear.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                    visibleItems.clear();
                    visibleItems.addAll(com.samiy.financemanager.util.SearchablePickerHelper.filterOptions(allItems, q));
                    adapter.notifyDataSetChanged();
                    lvList.post(adjustListHeight);
                }
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        }

        btnCancel.setOnClickListener(view -> {
            if (etSearch != null) com.samiy.financemanager.util.KeyboardHelper.hideKeyboard(etSearch);
            dialog.dismiss();
        });
        com.samiy.financemanager.util.KeyboardHelper.setupOutsideTouchDismiss(dialog);

        dialog.show();
        return dialog;
    }

    public static Dialog showConfirmation(Context context, String title, String message, String positiveText, OnConfirmListener onConfirm) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View v = LayoutInflater.from(context).inflate(R.layout.dialog_finmngr_modal, null);
        dialog.setContentView(v);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitle = v.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = v.findViewById(R.id.tvDialogMessage);
        MaterialButton btnCancel = v.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = v.findViewById(R.id.btnDialogConfirm);

        tvTitle.setText(title);
        tvMessage.setText(message);
        btnConfirm.setText(positiveText);

        btnCancel.setOnClickListener(view -> dialog.dismiss());
        btnConfirm.setOnClickListener(view -> {
            dialog.dismiss();
            if (onConfirm != null) onConfirm.onConfirm();
        });

        dialog.show();
        return dialog;
    }

    public static Dialog showDestructiveConfirmation(Context context, String title, String message, String destructiveText, OnConfirmListener onConfirm) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View v = LayoutInflater.from(context).inflate(R.layout.dialog_finmngr_modal, null);
        dialog.setContentView(v);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitle = v.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = v.findViewById(R.id.tvDialogMessage);
        MaterialButton btnCancel = v.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = v.findViewById(R.id.btnDialogConfirm);

        tvTitle.setText(title);
        tvMessage.setText(message);
        btnConfirm.setText(destructiveText);

        // Destructive button styling
        btnConfirm.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.red_bg));
        btnConfirm.setStrokeColor(ContextCompat.getColorStateList(context, R.color.red_rose));
        btnConfirm.setStrokeWidth(1);
        btnConfirm.setTextColor(ContextCompat.getColor(context, R.color.red_rose));

        btnCancel.setOnClickListener(view -> dialog.dismiss());
        btnConfirm.setOnClickListener(view -> {
            dialog.dismiss();
            if (onConfirm != null) onConfirm.onConfirm();
        });

        dialog.show();
        return dialog;
    }

    public static Dialog showAccountDialog(Context context, String name, String email, boolean authorized,
                                           Runnable onSwitchAccount, Runnable onSignOut) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View v = LayoutInflater.from(context).inflate(R.layout.dialog_finmngr_modal, null);
        dialog.setContentView(v);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitle = v.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = v.findViewById(R.id.tvDialogMessage);
        MaterialButton btnCancel = v.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = v.findViewById(R.id.btnDialogConfirm);

        tvTitle.setText("Google Account");
        String status = authorized ? "Status: Authorized (Full Access)" : "Status: Not Authorized (samiyasti@gmail.com required)";
        tvMessage.setText("Signed in as:\n" + name + "\n" + email + "\n\n" + status);

        btnCancel.setText("Sign Out");
        btnCancel.setTextColor(ContextCompat.getColor(context, R.color.red_rose));
        btnConfirm.setText("Switch Account");

        btnCancel.setOnClickListener(view -> {
            dialog.dismiss();
            if (onSignOut != null) onSignOut.run();
        });

        btnConfirm.setOnClickListener(view -> {
            dialog.dismiss();
            if (onSwitchAccount != null) onSwitchAccount.run();
        });

        dialog.show();
        return dialog;
    }
}
