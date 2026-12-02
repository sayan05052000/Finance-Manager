package com.samiy.financemanager.ui.dialog

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.data.CalculationEngine
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.databinding.DialogGoalContributionBinding
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class GoalContributionBottomSheet : BaseBottomSheetDialogFragment() {

    private var _binding: DialogGoalContributionBinding? = null
    private val binding get() = _binding!!
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogGoalContributionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        val goalName = arguments?.getString(ARG_GOAL_NAME, "").orEmpty()

        val db = FinanceRepository.getInstance(ctx).database
        val currentGoal = db?.goals?.firstOrNull {
            it?.name?.trim().equals(goalName.trim(), ignoreCase = true)
        } ?: GoalItem(goalName, 0.0, 0.0, 0.0, 0.0, "{}")

        binding.btnCloseContribSheet.setOnClickListener { dismiss() }
        binding.btnCloseGoalContrib.setOnClickListener { dismiss() }

        binding.tvGoalContribTitle.text = "🎯 ${currentGoal.name}"
        binding.tvGoalContribSubtitle.text = "Target: ${formatCurrency(currentGoal.targetAmount)}"
        binding.tvGoalContribAccumulated.text = formatCurrency(currentGoal.currentAmount)

        val achieved = currentGoal.achievedPercent
        binding.tvGoalContribPercent.text = String.format(Locale.US, "%.1f%% Achieved", achieved)
        binding.pbGoalContribProgress.progress = min(100, achieved.roundToInt())

        val remainingToTarget = max(0.0, currentGoal.targetAmount - currentGoal.currentAmount)
        if (remainingToTarget <= 0.0001 && currentGoal.targetAmount > 0) {
            binding.tvGoalContribRemaining.text = "🎉 Target Goal Fully Reached!"
            binding.tvGoalContribRemaining.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
        } else {
            binding.tvGoalContribRemaining.text = "${formatCurrency(remainingToTarget)} remaining to reach target"
            binding.tvGoalContribRemaining.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
        }

        binding.btnEditGoalFromContrib.setOnClickListener { v ->
            HapticHelper.tick(v)
            dismiss()
            EditGoalBottomSheet.newInstance(currentGoal)
                .show(parentFragmentManager, "edit_goal_${currentGoal.name}")
        }

        val breakdown = CalculationEngine.getGoalContributionBreakdown(currentGoal, db)
        val containerAssets = binding.layoutContributingAssets
        containerAssets.removeAllViews()
        if (breakdown.isEmpty()) {
            val tvEmpty = TextView(ctx).apply {
                text = "No active contributing assets linked to this goal. Tap 'Edit Goal' to link an account or mutual fund."
                setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
                textSize = 12f
                setPadding(0, 16, 0, 16)
            }
            containerAssets.addView(tvEmpty)
        } else {
            for (item in breakdown) {
                val itemCard = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(R.drawable.bg_card)
                    setPadding(32, 28, 32, 28)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 18) }
                }

                val row1 = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                val colLeft = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
                }
                colLeft.addView(TextView(ctx).apply {
                    text = item.sourceName
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                })
                colLeft.addView(TextView(ctx).apply {
                    text = "${item.sourceType} • ${String.format(Locale.US, "%.0f%% Allocated", item.allocationPercentage)}"
                    setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                    textSize = 11f
                    setPadding(0, 4, 0, 0)
                })

                val colRight = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.END
                }
                colRight.addView(TextView(ctx).apply {
                    val contribText = formatCurrency(item.contributedAmount)
                    text = if (ThemeManager.isPrivacyMode(ctx)) contribText else "+$contribText"
                    setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                })
                colRight.addView(TextView(ctx).apply {
                    text = "of ${formatCurrency(item.sourceTotal)}"
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
                    textSize = 10.5f
                })

                row1.addView(colLeft)
                row1.addView(colRight)
                itemCard.addView(row1)

                if (!item.holdingDetails.isNullOrEmpty()) {
                    val divider = View(ctx).apply {
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_dark))
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                            setMargins(0, 18, 0, 14)
                        }
                    }
                    itemCard.addView(divider)
                    itemCard.addView(TextView(ctx).apply {
                        text = "Underlying Holdings (${item.holdingDetails.size}):"
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                        textSize = 10.5f
                        setTypeface(null, Typeface.BOLD)
                    })

                    for (hDetail in item.holdingDetails) {
                        val hRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            setPadding(0, 6, 0, 2)
                        }
                        hRow.addView(TextView(ctx).apply {
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
                            text = "• ${hDetail.schemeName}"
                            setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                            textSize = 11f
                        })
                        hRow.addView(TextView(ctx).apply {
                            text = formatCurrency(hDetail.contributedValue)
                            setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                            textSize = 11f
                            setTypeface(null, Typeface.BOLD)
                        })
                        itemCard.addView(hRow)
                    }
                }

                containerAssets.addView(itemCard)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_GOAL_NAME = "arg_goal_name"

        @JvmStatic
        fun newInstance(goal: GoalItem?): GoalContributionBottomSheet =
            GoalContributionBottomSheet().apply {
                arguments = Bundle().apply {
                    if (goal != null) {
                        putString(ARG_GOAL_NAME, goal.name ?: "")
                    }
                }
            }
    }
}
