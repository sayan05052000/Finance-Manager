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
import com.samiy.financemanager.databinding.DialogEditGoalBinding
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import java.util.Locale

class EditGoalBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnGoalUpdatedListener {
        fun onGoalUpdated(updatedGoal: GoalItem?)
    }

    private var _binding: DialogEditGoalBinding? = null
    private val binding get() = _binding!!
    private var listener: OnGoalUpdatedListener? = null

    private var initialGoalName: String = ""
    private var initialTargetAmount: Double = 0.0
    private var initialCurrentAmount: Double = 0.0
    private var initialContribJson: String = "{}"

    fun setOnGoalUpdatedListener(listener: OnGoalUpdatedListener?) {
        this.listener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let { args ->
            initialGoalName = args.getString(ARG_NAME, "")
            initialTargetAmount = args.getDouble(ARG_TARGET, 0.0)
            initialCurrentAmount = args.getDouble(ARG_CURRENT, 0.0)
            initialContribJson = args.getString(ARG_CONTRIB, "{}")
        }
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

        _binding = DialogEditGoalBinding.inflate(inflater, container, false)
        val root = binding.root

        if (root is NestedScrollView) {
            root.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { vScroll, _, _, _, _ ->
                KeyboardHelper.hideKeyboard(vScroll)
            })
        }

        binding.etGoalName.setText(initialGoalName)
        if (initialTargetAmount > 0) {
            binding.etGoalTargetAmount.setText(String.format(Locale.US, "%.2f", initialTargetAmount))
        }
        if (initialCurrentAmount > 0) {
            binding.etGoalCurrentAmount.setText(String.format(Locale.US, "%.2f", initialCurrentAmount))
        }

        val db = FinanceRepository.getInstance(requireContext()).database
        val formController = GoalAllocationFormController(
            context = requireContext(),
            db = db,
            exemptGoalName = initialGoalName,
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
        formController.bind(initialContribJson)

        binding.btnCancelGoal.setOnClickListener { vBtn ->
            KeyboardHelper.hideKeyboard(vBtn)
            dismiss()
        }

        binding.btnSubmitGoal.setOnClickListener { vBtn ->
            KeyboardHelper.hideKeyboard(vBtn)
            val input = formController.validateAndCollect { goalName ->
                !goalName.equals(initialGoalName.trim(), ignoreCase = true) &&
                    db?.goals?.any { it?.name?.trim().equals(goalName, ignoreCase = true) } == true
            } ?: return@setOnClickListener

            HapticHelper.confirm(vBtn)
            val achievedPercent = if (input.targetAmount > 0) (input.currentAmount / input.targetAmount) * 100.0 else 0.0
            val updatedGoal = GoalItem(input.goalName, input.targetAmount, input.currentAmount, achievedPercent, 0.0, input.contributionJson)

            if (input.contributionJson != "{}" && db != null) {
                updatedGoal.currentAmount = CalculationEngine.calculateGoalBalance(updatedGoal, db)
                updatedGoal.achievedPercent = if (updatedGoal.targetAmount > 0) (updatedGoal.currentAmount / updatedGoal.targetAmount) * 100.0 else 0.0
            }

            binding.btnSubmitGoal.isEnabled = false
            binding.btnSubmitGoal.text = "Saving Changes..."

            FinanceRepository.getInstance(requireContext()).updateGoal(initialGoalName, updatedGoal, object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        FinMngrToast.showSuccess(context, "Goal '${input.goalName}' updated successfully!")
                        listener?.onGoalUpdated(updatedGoal)
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        binding.btnSubmitGoal.isEnabled = true
                        binding.btnSubmitGoal.text = "💾 Save Changes"
                        FinMngrToast.showError(context, "Failed to update goal: ${error.orEmpty()}")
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
        private const val ARG_NAME = "arg_name"
        private const val ARG_TARGET = "arg_target"
        private const val ARG_CURRENT = "arg_current"
        private const val ARG_CONTRIB = "arg_contrib"

        @JvmStatic
        fun newInstance(goal: GoalItem?): EditGoalBottomSheet {
            val fragment = EditGoalBottomSheet()
            if (goal != null) {
                fragment.arguments = Bundle().apply {
                    putString(ARG_NAME, goal.name.orEmpty())
                    putDouble(ARG_TARGET, goal.targetAmount)
                    putDouble(ARG_CURRENT, goal.currentAmount)
                    putString(ARG_CONTRIB, goal.contributionJson ?: "{}")
                }
            }
            return fragment
        }
    }
}
