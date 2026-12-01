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
        if (etSearch != null && allItems.size() >= 6) {
            etSearch.post(() -> {
                etSearch.requestFocus();
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                }
            });
        }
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

    public static Dialog showQueueInspector(
            Context context,
            Runnable onSyncNow,
            Runnable onQueueUpdated
    ) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        float density = context.getResources().getDisplayMetrics().density;
        int pad = (int) (18 * density);
        android.widget.LinearLayout root = new android.widget.LinearLayout(context);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card);
        root.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(context);
        tvTitle.setText("Queued Local Changes");
        tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(tvTitle);

        TextView tvSub = new TextView(context);
        tvSub.setText("Discard accidental edits before syncing, or Sync Now to push all.");
        tvSub.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        tvSub.setTextSize(12f);
        tvSub.setPadding(0, (int) (4 * density), 0, (int) (10 * density));
        root.addView(tvSub);

        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        int maxH = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.48f);
        android.widget.LinearLayout.LayoutParams scrollLp = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        scroll.setLayoutParams(scrollLp);

        android.widget.LinearLayout listContainer = new android.widget.LinearLayout(context);
        listContainer.setOrientation(android.widget.LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        android.widget.LinearLayout actions = new android.widget.LinearLayout(context);
        actions.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        actions.setPadding(0, (int) (12 * density), 0, 0);

        MaterialButton btnClear = new MaterialButton(context);
        btnClear.setText("Clear All");
        btnClear.setAllCaps(false);
        btnClear.setCornerRadius((int) (20 * density));
        btnClear.setTextColor(ContextCompat.getColor(context, R.color.red_rose));
        btnClear.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.bg_card_secondary));
        android.widget.LinearLayout.LayoutParams lpLeft = new android.widget.LinearLayout.LayoutParams(0, (int) (42 * density), 1f);
        lpLeft.setMarginEnd((int) (8 * density));
        actions.addView(btnClear, lpLeft);

        MaterialButton btnSync = new MaterialButton(context);
        btnSync.setText("Sync Now");
        btnSync.setAllCaps(false);
        btnSync.setCornerRadius((int) (20 * density));
        btnSync.setTextColor(ContextCompat.getColor(context, R.color.text_on_primary));
        btnSync.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.colorPrimary));
        android.widget.LinearLayout.LayoutParams lpRight = new android.widget.LinearLayout.LayoutParams(0, (int) (42 * density), 1f);
        actions.addView(btnSync, lpRight);
        root.addView(actions);

        MaterialButton btnClose = new MaterialButton(context);
        btnClose.setText("Close");
        btnClose.setAllCaps(false);
        btnClose.setCornerRadius((int) (20 * density));
        btnClose.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        btnClose.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.bg_card_secondary));
        android.widget.LinearLayout.LayoutParams lpClose = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * density));
        lpClose.topMargin = (int) (8 * density);
        root.addView(btnClose, lpClose);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            listContainer.removeAllViews();
            java.util.List<com.samiy.financemanager.core.QueuedMutationItem> items =
                    com.samiy.financemanager.data.local.OfflineSyncBridge.getQueuedItems(context);
            tvTitle.setText("Queued Local Changes (" + items.size() + ")");
            btnClear.setEnabled(!items.isEmpty());
            if (items.isEmpty()) {
                TextView tvEmpty = new TextView(context);
                tvEmpty.setText("No pending local mutations in queue.");
                tvEmpty.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
                tvEmpty.setPadding(0, (int) (18 * density), 0, (int) (18 * density));
                tvEmpty.setGravity(android.view.Gravity.CENTER);
                listContainer.addView(tvEmpty);
                return;
            }
            for (com.samiy.financemanager.core.QueuedMutationItem item : items) {
                android.widget.LinearLayout row = new android.widget.LinearLayout(context);
                row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(R.drawable.bg_pill_dark);
                int rPadH = (int) (12 * density);
                int rPadV = (int) (10 * density);
                row.setPadding(rPadH, rPadV, rPadH, rPadV);
                android.widget.LinearLayout.LayoutParams rLp = new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = (int) (6 * density);

                android.widget.LinearLayout col = new android.widget.LinearLayout(context);
                col.setOrientation(android.widget.LinearLayout.VERTICAL);
                TextView tvSum = new TextView(context);
                tvSum.setText(item.getSummary());
                tvSum.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
                tvSum.setTextSize(13f);
                tvSum.setTypeface(null, android.graphics.Typeface.BOLD);
                col.addView(tvSum);

                if (!item.getDetail().isEmpty()) {
                    TextView tvDet = new TextView(context);
                    tvDet.setText(item.getDetail());
                    tvDet.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                    tvDet.setTextSize(11.5f);
                    col.addView(tvDet);
                }
                row.addView(col, new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView btnDrop = new TextView(context);
                btnDrop.setText("✕ Discard");
                btnDrop.setTextColor(ContextCompat.getColor(context, R.color.red_rose));
                btnDrop.setTextSize(11.5f);
                btnDrop.setTypeface(null, android.graphics.Typeface.BOLD);
                btnDrop.setPadding((int) (10 * density), (int) (6 * density), (int) (6 * density), (int) (6 * density));
                btnDrop.setOnClickListener(vDrop -> {
                    com.samiy.financemanager.data.local.OfflineSyncBridge.discardQueuedItem(
                            context, item.getCategory(), item.getIndex());
                    renderRef[0].run();
                    if (onQueueUpdated != null) onQueueUpdated.run();
                });
                row.addView(btnDrop);
                listContainer.addView(row, rLp);
            }
            scroll.post(() -> {
                if (listContainer.getHeight() > maxH) {
                    scroll.getLayoutParams().height = maxH;
                    scroll.requestLayout();
                }
            });
        };

        renderRef[0].run();
        btnClear.setOnClickListener(v -> {
            com.samiy.financemanager.data.local.OfflineSyncBridge.clearAllQueued(context);
            renderRef[0].run();
            if (onQueueUpdated != null) onQueueUpdated.run();
        });
        btnSync.setOnClickListener(v -> {
            dialog.dismiss();
            if (onSyncNow != null) onSyncNow.run();
        });
        btnClose.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.92);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        return dialog;
    }
}
