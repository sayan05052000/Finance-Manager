package com.samiy.financemanager.ui.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.databinding.DialogSipTracerBinding
import com.samiy.financemanager.ui.adapter.SipAdapter
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale

class SipTracerBottomSheet : BaseBottomSheetDialogFragment() {

    private var _binding: DialogSipTracerBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SipAdapter
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private val syncListener = FinanceRepository.SyncListener {
        if (isAdded && _binding != null) loadData()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener { d ->
            val bsd = d as BottomSheetDialog
            val bottomSheet = bsd.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.let {
                it.setBackgroundResource(android.R.color.transparent)
                val behavior = BottomSheetBehavior.from(it)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
            }
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            Toast.makeText(requireContext(), "You are not authorized", Toast.LENGTH_SHORT).show()
            dismissAllowingStateLoss()
            return null
        }
        _binding = DialogSipTracerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (_binding == null) return

        binding.rvSipList.layoutManager = LinearLayoutManager(context)
        adapter = SipAdapter()
        binding.rvSipList.adapter = adapter

        binding.btnSipClose.setOnClickListener { dismiss() }
        binding.btnSipRefresh.setOnClickListener { v ->
            HapticHelper.tick(v)
            refreshSips()
        }
        binding.btnAddSip.setOnClickListener { v ->
            HapticHelper.tick(v)
            AddSipBottomSheet.newInstance().apply {
                setListener { loadData() }
            }.show(parentFragmentManager, "AddSipDialog")
        }

        adapter.setListener(object : SipAdapter.OnSipActionListener {
            override fun onStatusChange(item: SipItem, targetMonth: String, newStatus: String) {
                showUpdatingState("Updating ${item.fundName} to $newStatus in Google Sheets...")
                adapter.markUpdating(item.fundName, targetMonth)

                FinanceRepository.getInstance(requireContext()).updateSipStatus(
                    item.fundName, targetMonth, newStatus,
                    object : FinanceRepository.DataCallback {
                        override fun onLoaded(db: FinanceDatabase?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkUpdating(item.fundName)
                                loadData()
                                FinMngrToast.showSuccess(context, "${item.fundName} updated to $newStatus")
                            }
                        }

                        override fun onError(error: String?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkUpdating(item.fundName)
                                loadData()
                                FinMngrToast.show(context, "Failed to update: $error", Toast.LENGTH_SHORT)
                            }
                        }
                    }
                )
            }

            override fun onAdvanceCycle(originalItem: SipItem, advancedItem: SipItem) {
                showUpdatingState("Advancing cycle for ${originalItem.fundName} to ${advancedItem.currentMonth}...")
                adapter.markUpdating(originalItem.fundName, "cycle")

                FinanceRepository.getInstance(requireContext()).updateSip(
                    advancedItem,
                    object : FinanceRepository.DataCallback {
                        override fun onLoaded(db: FinanceDatabase?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkUpdating(originalItem.fundName)
                                loadData()
                                FinMngrToast.showSuccess(
                                    context,
                                    "Marked as Paid! Cycle advanced to ${advancedItem.currentMonth}"
                                )
                            }
                        }

                        override fun onError(error: String?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkUpdating(originalItem.fundName)
                                loadData()
                                FinMngrToast.show(context, "Failed to advance cycle: $error", Toast.LENGTH_LONG)
                            }
                        }
                    }
                )
            }

            override fun onEditSip(item: SipItem) {
                EditSipBottomSheet.newInstance(item).apply {
                    setListener { loadData() }
                }.show(parentFragmentManager, "EditSipDialog")
            }

            override fun onDeleteSip(item: SipItem) {
                showUpdatingState("Deleting ${item.fundName} from Google Sheets...")
                adapter.markDeleting(item.fundName)

                FinanceRepository.getInstance(requireContext()).deleteSip(
                    item.fundName,
                    object : FinanceRepository.DataCallback {
                        override fun onLoaded(db: FinanceDatabase?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkDeleting(item.fundName)
                                loadData()
                                FinMngrToast.showSuccess(context, "SIP deleted successfully")
                            }
                        }

                        override fun onError(error: String?) {
                            if (isAdded) {
                                hideUpdatingState()
                                adapter.unmarkDeleting(item.fundName)
                                loadData()
                                FinMngrToast.show(context, "Failed to delete: $error", Toast.LENGTH_LONG)
                            }
                        }
                    }
                )
            }
        })

        loadData()
        if (!OfflineSyncBridge.hasBatchPending(requireContext())) {
            refreshSips()
        }
    }

    override fun onStart() {
        super.onStart()
        context?.let { FinanceRepository.getInstance(it).addSyncListener(syncListener) }
    }

    override fun onStop() {
        super.onStop()
        context?.let { FinanceRepository.getInstance(it).removeSyncListener(syncListener) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun refreshSips() {
        showUpdatingState("Syncing SIPs with Google Sheets...")
        FinanceRepository.getInstance(requireContext()).syncSips(object : FinanceRepository.DataCallback {
            override fun onLoaded(db: FinanceDatabase?) {
                if (isAdded) {
                    hideUpdatingState()
                    loadData()
                }
            }

            override fun onError(error: String?) {
                if (isAdded) {
                    hideUpdatingState()
                    FinMngrToast.show(context, "Sync notice: $error", Toast.LENGTH_SHORT)
                }
            }
        })
    }

    private fun showUpdatingState(message: String) {
        val b = _binding ?: return
        b.pbSipLoading.visibility = View.VISIBLE
        b.layoutSipUpdatingBanner.visibility = View.VISIBLE
        b.tvSipUpdatingText.text = message
    }

    private fun hideUpdatingState() {
        val b = _binding ?: return
        b.pbSipLoading.visibility = View.GONE
        b.layoutSipUpdatingBanner.visibility = View.GONE
    }

    private fun loadData() {
        val b = _binding ?: return
        val ctx = context ?: return
        val db = FinanceRepository.getInstance(ctx).database
        val sips = db?.sips ?: emptyList()

        adapter.setPrivacyMasked(ThemeManager.isPrivacyMode(ctx))
        val totalMonthlySip = sips.sumOf { it.currentSip }
        b.tvSipSubtitle.text = "${sips.size} Active SIPs • Total Monthly: ${formatCurrency(totalMonthlySip)}"

        if (sips.isEmpty()) {
            b.tvEmptySips.visibility = View.VISIBLE
            b.rvSipList.visibility = View.GONE
        } else {
            b.tvEmptySips.visibility = View.GONE
            b.rvSipList.visibility = View.VISIBLE
            adapter.setItems(sips)
        }
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)
}
