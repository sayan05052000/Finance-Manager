package com.samiy.financemanager.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.NestedScrollView
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.CalculationEngine
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.databinding.DialogAddGoalBinding
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper

class AddGoalBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnGoalAddedListener {
        fun onGoalAdded(newGoal: GoalItem)
    }

    private var _binding: DialogAddGoalBinding? = null
    private val binding get() = _binding!!
    private var listener: OnGoalAddedListener? = null

    fun setOnGoalAddedListener(listener: OnGoalAddedListener?) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.show(context, "You are not authorized", Toast.LENGTH_SHORT)
            dismissAllowingStateLoss()
            return null
        }

        _binding = DialogAddGoalBinding.inflate(inflater, container, false)
        val root = binding.root

        if (root is NestedScrollView) {
            root.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { vScroll, _, _, _, _ ->
                KeyboardHelper.hideKeyboard(vScroll)
            })
        }

        val db = FinanceRepository.getInstance(requireContext()).database
        val formController = GoalAllocationFormController(
            context = requireContext(),
            db = db,
            exemptGoalName = null,
            etGoalName = binding.etGoalName,
            etGoalTargetAmount = binding.etGoalTargetAmount,
            etGoalCurrentAmount = binding.etGoalCurrentAmount,
            rgGoalLinkType = binding.rgGoalLinkType,
            rbLinkNone = binding.rbLinkNone,
            rbLinkAssets = binding.rbLinkAssets,
            layoutLinkedAssetsContainer = binding.layoutLinkedAssetsContainer,
            layoutAccountsContainer = binding.layoutAccountsContainer,
            tvEmptyAccounts = binding.tvEmptyAccounts,
            btnAddAccountRow = binding.btnAddAccountRow,
            layoutMfContainer = binding.layoutMfContainer,
            tvEmptyMf = binding.tvEmptyMf,
            btnAddMfRow = binding.btnAddMfRow
        )
        formController.bind(initialContributionJson = null)

        binding.btnCancelGoal.setOnClickListener { vBtn ->
            KeyboardHelper.hideKeyboard(vBtn)
            dismiss()
        }

        binding.btnSubmitGoal.setOnClickListener { vBtn ->
            KeyboardHelper.hideKeyboard(vBtn)
            val input = formController.validateAndCollect { goalName ->
                db?.goals?.any { it?.name?.trim().equals(goalName, ignoreCase = true) } == true
            } ?: return@setOnClickListener

            HapticHelper.confirm(vBtn)
            val achievedPercent = if (input.targetAmount > 0) (input.currentAmount / input.targetAmount) * 100.0 else 0.0
            val newGoal = GoalItem(input.goalName, input.targetAmount, input.currentAmount, achievedPercent, 0.0, input.contributionJson)

            if (input.contributionJson != "{}" && db != null) {
                newGoal.currentAmount = CalculationEngine.calculateGoalBalance(newGoal, db)
                newGoal.achievedPercent = if (newGoal.targetAmount > 0) (newGoal.currentAmount / newGoal.targetAmount) * 100.0 else 0.0
            }

            binding.btnSubmitGoal.isEnabled = false
            binding.btnSubmitGoal.text = "Adding Goal..."

            FinanceRepository.getInstance(requireContext()).addGoal(newGoal, object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        FinMngrToast.showSuccess(context, "Goal '${input.goalName}' added successfully!")
                        listener?.onGoalAdded(newGoal)
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        binding.btnSubmitGoal.isEnabled = true
                        binding.btnSubmitGoal.text = "＋ Add Goal"
                        FinMngrToast.showError(context, "Failed to add goal: ${error.orEmpty()}")
                    }
                }
            })
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        @JvmStatic
        fun newInstance(): AddGoalBottomSheet = AddGoalBottomSheet()
    }
}
