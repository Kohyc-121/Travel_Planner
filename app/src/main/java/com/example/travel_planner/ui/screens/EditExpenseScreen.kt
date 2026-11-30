package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.ExpenseCategory
import com.example.travel_planner.data.ExpenseFormatUtils
import com.example.travel_planner.data.ExpenseRepository
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch

@Composable
fun EditExpenseScreen(
    expenseId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isLoadingInitial by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var tripSubtitle by remember { mutableStateOf("") }
    var initialTitle by remember { mutableStateOf("") }
    var initialPrice by remember { mutableStateOf("") }
    var initialCategory by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var initialNote by remember { mutableStateOf("") }
    var dateSummary by remember { mutableStateOf("") }

    LaunchedEffect(expenseId) {
        val expense = ExpenseRepository.getExpenseById(expenseId)
        if (expense != null) {
            initialTitle = expense.title
            initialPrice = if (expense.amount % 1.0 == 0.0) {
                expense.amount.toLong().toString()
            } else {
                String.format("%.2f", expense.amount)
            }
            initialCategory = ExpenseCategory.fromLabel(expense.category)
            initialNote = expense.note.orEmpty()
            dateSummary = ExpenseFormatUtils.formatShortDate(expense.spentAt)

            val trip = DashboardRepository.getTripById(expense.tripId)
            if (trip != null) {
                tripSubtitle = "${trip.title} · ${TripDateUtils.formatDateRange(trip.startDate, trip.endDate)}"
            }
        }
        isLoadingInitial = false
    }

    ExpenseFormScreen(
        screenTitle = "Edit Expenses",
        subtitle = tripSubtitle,
        primaryButtonLabel = "Save Changes",
        showDeleteButton = true,
        initialTitle = initialTitle,
        initialPrice = initialPrice,
        initialCategory = initialCategory,
        initialNote = initialNote,
        dateSummary = dateSummary,
        isLoadingInitial = isLoadingInitial,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {
            isBusy = true
            coroutineScope.launch {
                val result = ExpenseRepository.deleteExpense(expenseId)
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Expense deleted.", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to delete expense.")
                }
            }
        },
        onSubmit = { title, price, category, note ->
            isBusy = true
            coroutineScope.launch {
                val result = ExpenseRepository.updateExpense(
                    expenseId = expenseId,
                    title = title,
                    amount = price,
                    category = category,
                    note = note
                )
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to update expense.")
                }
            }
        }
    )
}