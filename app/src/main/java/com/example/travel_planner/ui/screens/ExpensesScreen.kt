package com.example.travel_planner.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import com.example.travel_planner.data.DocumentUtils
import com.example.travel_planner.data.TripDateUtils
import java.util.Calendar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Museum
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.travel_planner.data.ExpenseCategory
import com.example.travel_planner.data.ExpenseEntity
import com.example.travel_planner.data.ExpenseFormatUtils
import com.example.travel_planner.data.ExpenseRepository
import com.example.travel_planner.data.ExpensesUiState
import com.example.travel_planner.data.TripEntity
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private object ExpenseColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val TealPrimary = Color(0xFF007B8F)
    val TealDark = Color(0xFF06697A)

    val InfoIconBg = Color(0xFFD7F0F2)
    val InfoIconTint = Color(0xFF147D89)
    val WarnIconBg = Color(0xFFFAECD8)
    val WarnIconTint = Color(0xFFA36A1B)
}

@Composable
fun ExpensesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddExpense: (tripId: String) -> Unit = {},
    onNavigateToEditExpense: (expenseId: String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var uiState by remember { mutableStateOf(ExpensesUiState()) }
    var selectedTripId by remember { mutableStateOf<String?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showAllExpenses by remember { mutableStateOf(false) }
    var showTripPicker by remember { mutableStateOf(false) }
    var showEditBudgetDialog by remember { mutableStateOf(false) }

    // Dialog states for Add, Edit, Delete
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }
    var isSavingExpense by remember { mutableStateOf(false) }
    var isDeletingExpense by remember { mutableStateOf(false) }

    fun refreshData(tripIdOverride: String? = selectedTripId) {
        coroutineScope.launch {
            uiState = uiState.copy(isLoading = true)
            val data = ExpenseRepository.loadExpensesScreenData(tripIdOverride)
            uiState = data
            selectedTripId = data.selectedTrip?.id
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeTrip = uiState.selectedTrip
    val currency = activeTrip?.currencySymbol ?: "RM"

    val filteredExpenses = remember(uiState.expenses, selectedCategoryFilter, showAllExpenses) {
        val base = if (selectedCategoryFilter == null) {
            uiState.expenses
        } else {
            uiState.expenses.filter {
                ExpenseCategory.fromLabel(it.category) == selectedCategoryFilter
            }
        }
        if (showAllExpenses) base else base.take(3)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ExpenseColors.ScreenBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = ExpenseColors.PrimaryText,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Expenses",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseColors.PrimaryText
                    )
                    Text(
                        text = activeTrip?.let { "${it.title} · Trip budget" } ?: "Trip budget",
                        fontSize = 13.sp,
                        color = ExpenseColors.SecondaryText
                    )
                }

                if (uiState.trips.size > 1) {
                    Box {
                        Text(
                            text = "Switch trip",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ExpenseColors.TealPrimary,
                            modifier = Modifier.clickable { showTripPicker = true }
                        )
                        DropdownMenu(
                            expanded = showTripPicker,
                            onDismissRequest = { showTripPicker = false }
                        ) {
                            uiState.trips.forEach { trip ->
                                DropdownMenuItem(
                                    text = { Text(trip.title) },
                                    onClick = {
                                        showTripPicker = false
                                        selectedCategoryFilter = null
                                        refreshData(trip.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ExpenseColors.TealPrimary)
                }
            } else if (activeTrip == null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No trip found yet. Create a trip first in the Trip screen to track expenses.",
                        color = ExpenseColors.SecondaryText,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        TotalSpentCard(
                            trip = activeTrip,
                            totalSpent = uiState.totalSpent,
                            onEditBudgetClick = { showEditBudgetDialog = true }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By category",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseColors.PrimaryText
                            )
                            if (selectedCategoryFilter != null) {
                                Text(
                                    text = "Clear filter",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ExpenseColors.TealPrimary,
                                    modifier = Modifier.clickable { selectedCategoryFilter = null }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExpenseCategory.entries.chunked(2).forEach { rowCats ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowCats.forEach { category ->
                                        val amount = uiState.categoryTotals[category] ?: 0.0
                                        CategoryTotalCard(
                                            category = category,
                                            amountText = ExpenseFormatUtils.formatMoney(
                                                amount = amount,
                                                currencySymbol = currency,
                                                spaceAfterSymbol = true
                                            ),
                                            isSelected = selectedCategoryFilter == category,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                selectedCategoryFilter =
                                                    if (selectedCategoryFilter == category) null else category
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent expenses",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseColors.PrimaryText
                            )
                            Text(
                                text = if (showAllExpenses) "Show less" else "See all",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ExpenseColors.TealPrimary,
                                modifier = Modifier.clickable { showAllExpenses = !showAllExpenses }
                            )
                        }
                    }

                    if (filteredExpenses.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = ExpenseColors.CardBg),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No expenses recorded yet.",
                                    color = ExpenseColors.SecondaryText,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredExpenses, key = { it.id }) { expense ->
                            RecentExpenseRow(
                                expense = expense,
                                currencySymbol = currency,
                                onClick = { editingExpense = expense }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { showAddExpenseDialog = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseColors.TealPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add expense",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showEditBudgetDialog && activeTrip != null) {
        EditBudgetDialog(
            currentBudget = activeTrip.budgetAmount,
            currencySymbol = currency,
            onDismiss = { showEditBudgetDialog = false },
            onSave = { newBudget ->
                showEditBudgetDialog = false
                coroutineScope.launch {
                    ExpenseRepository.updateTripBudget(activeTrip.id, newBudget)
                    refreshData(activeTrip.id)
                }
            }
        )
    }

    // ── Inline Add Expense Modal ──────────────────────────────────────────────
    if (showAddExpenseDialog && activeTrip != null) {
        ExpenseFormDialog(
            title = "Add Expenses",
            confirmText = "Add",
            showDeleteButton = false,
            tripStartDate = activeTrip.startDate,
            tripEndDate = activeTrip.endDate,
            initialExpense = null,
            isBusy = isSavingExpense,
            onDismiss = { if (!isSavingExpense) showAddExpenseDialog = false },
            onDeleteClick = {},
            onSubmit = { title, price, category, spentAt ->
                isSavingExpense = true
                coroutineScope.launch {
                    val result = ExpenseRepository.createExpense(
                        tripId = activeTrip.id,
                        title = title,
                        amount = price,
                        category = category,
                        spentAt = spentAt
                    )
                    isSavingExpense = false
                    result.onSuccess {
                        showAddExpenseDialog = false
                        Toast.makeText(context, "Expense added!", Toast.LENGTH_SHORT).show()
                        refreshData(activeTrip.id)
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to add expense.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Inline Edit Expense Modal ─────────────────────────────────────────────
    editingExpense?.let { expense ->
        ExpenseFormDialog(
            title = "Edit Expenses",
            confirmText = "Save Changes",
            showDeleteButton = true,
            tripStartDate = activeTrip?.startDate.orEmpty(),
            tripEndDate = activeTrip?.endDate.orEmpty(),
            initialExpense = expense,
            isBusy = isSavingExpense,
            onDismiss = { if (!isSavingExpense) editingExpense = null },
            onDeleteClick = {
                editingExpense = null
                expenseToDelete = expense
            },
            onSubmit = { title, price, category, spentAt ->
                isSavingExpense = true
                coroutineScope.launch {
                    val result = ExpenseRepository.updateExpense(
                        expenseId = expense.id,
                        title = title,
                        amount = price,
                        category = category,
                        spentAt = spentAt
                    )
                    isSavingExpense = false
                    result.onSuccess {
                        editingExpense = null
                        Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                        refreshData(selectedTripId)
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to update expense.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Double-Confirmation Delete Expense Dialog ──────────────────────────────
    expenseToDelete?.let { expense ->
        ExpenseDeleteConfirmationDialog(
            expenseTitle = expense.title,
            expenseAmountText = ExpenseFormatUtils.formatMoney(expense.amount, currency),
            isDeleting = isDeletingExpense,
            onDismiss = { if (!isDeletingExpense) expenseToDelete = null },
            onConfirmDelete = {
                isDeletingExpense = true
                coroutineScope.launch {
                    val result = ExpenseRepository.deleteExpense(expense.id)
                    isDeletingExpense = false
                    expenseToDelete = null
                    result.onSuccess {
                        Toast.makeText(context, "Expense deleted.", Toast.LENGTH_SHORT).show()
                        refreshData(selectedTripId)
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to delete expense.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun TotalSpentCard(
    trip: TripEntity,
    totalSpent: Double,
    onEditBudgetClick: () -> Unit
) {
    val currency = trip.currencySymbol
    val budget = trip.budgetAmount
    val remaining = (budget - totalSpent).coerceAtLeast(0.0)
    val progress = if (budget > 0) (totalSpent / budget).toFloat().coerceIn(0f, 1f) else 0f
    val percentUsed = if (budget > 0) ((totalSpent / budget) * 100).roundToInt() else 0

    val isOverBudget = budget > 0 && totalSpent > budget
    val isNearLimit = budget > 0 && percentUsed >= 80 && !isOverBudget

    val progressColor = when {
        isOverBudget -> Color(0xFFFF5252)
        isNearLimit -> Color(0xFFFFD54F)
        else -> Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(ExpenseColors.TealPrimary, ExpenseColors.TealDark)
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL SPENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Edit budget",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.clickable(onClick = onEditBudgetClick)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = ExpenseFormatUtils.formatMoney(totalSpent, currency),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "of ${ExpenseFormatUtils.formatMoney(budget, currency)} trip budget",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = progressColor,
                trackColor = Color.White.copy(alpha = 0.28f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isOverBudget) {
                        "Over budget by ${ExpenseFormatUtils.formatMoney(totalSpent - budget, currency, spaceAfterSymbol = true)}"
                    } else {
                        "${ExpenseFormatUtils.formatMoney(remaining, currency, spaceAfterSymbol = true)} remaining"
                    },
                    fontSize = 12.sp,
                    fontWeight = if (isOverBudget) FontWeight.Bold else FontWeight.Normal,
                    color = if (isOverBudget) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = "$percentUsed% used",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOverBudget) Color(0xFFFF8A80) else if (isNearLimit) Color(0xFFFFD54F) else Color.White
                )
            }

            if (isOverBudget) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFFDE8E8),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFE52E2E),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Alert: Budget Exceeded (> 100%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828)
                        )
                    }
                }
            } else if (isNearLimit) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFFFF8E1),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFF8F00),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Warning: 80% Budget Threshold Reached",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB78103)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTotalCard(
    category: ExpenseCategory,
    amountText: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isWarnTone = category == ExpenseCategory.FOOD || category == ExpenseCategory.ACTIVITIES
    val iconBg = if (isWarnTone) ExpenseColors.WarnIconBg else ExpenseColors.InfoIconBg
    val iconTint = if (isWarnTone) ExpenseColors.WarnIconTint else ExpenseColors.InfoIconTint

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) ExpenseColors.InfoIconBg else ExpenseColors.CardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.toIcon(),
                    contentDescription = category.label,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = category.label,
                    fontSize = 12.sp,
                    color = ExpenseColors.SecondaryText
                )
                Text(
                    text = amountText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseColors.PrimaryText
                )
            }
        }
    }
}

@Composable
private fun RecentExpenseRow(
    expense: ExpenseEntity,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val category = ExpenseCategory.fromLabel(expense.category)
    val isWarnTone = category == ExpenseCategory.FOOD || category == ExpenseCategory.ACTIVITIES
    val iconBg = if (isWarnTone) ExpenseColors.WarnIconBg else ExpenseColors.InfoIconBg
    val iconTint = if (isWarnTone) ExpenseColors.WarnIconTint else ExpenseColors.InfoIconTint

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ExpenseColors.CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.toIcon(),
                    contentDescription = category.label,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ExpenseColors.PrimaryText
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${category.label} · ${ExpenseFormatUtils.formatShortDate(expense.spentAt)}",
                        fontSize = 12.sp,
                        color = ExpenseColors.SecondaryText
                    )
                    if (expense.bookingId != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = ExpenseColors.InfoIconBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "From Booking",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ExpenseColors.TealPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = ExpenseFormatUtils.formatMoney(expense.amount, currencySymbol),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ExpenseColors.PrimaryText
            )
        }
    }
}

private fun startOfDayMillis(isoDate: String): Long? {
    if (isoDate.isBlank()) return null
    val parts = isoDate.trim().take(10).split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = (parts[1].toIntOrNull() ?: return null) - 1
    val d = parts[2].toIntOrNull() ?: return null
    val cal = Calendar.getInstance().apply {
        set(y, m, d, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun endOfDayMillis(isoDate: String): Long? {
    if (isoDate.isBlank()) return null
    val parts = isoDate.trim().take(10).split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = (parts[1].toIntOrNull() ?: return null) - 1
    val d = parts[2].toIntOrNull() ?: return null
    val cal = Calendar.getInstance().apply {
        set(y, m, d, 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}

@Composable
private fun ExpenseFormDialog(
    title: String,
    confirmText: String,
    showDeleteButton: Boolean,
    tripStartDate: String = "",
    tripEndDate: String = "",
    initialExpense: ExpenseEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onDeleteClick: () -> Unit,
    onSubmit: (title: String, price: Double, category: ExpenseCategory, spentAt: String) -> Unit
) {
    val context = LocalContext.current
    val todayIso = remember { DocumentUtils.todayIsoDate() }
    val initialDate = remember(initialExpense, tripStartDate, tripEndDate) {
        val expDate = initialExpense?.spentAt?.take(10)
        when {
            !expDate.isNullOrBlank() -> expDate
            tripStartDate.isNotBlank() && tripEndDate.isNotBlank() -> {
                if (todayIso >= tripStartDate && todayIso <= tripEndDate) todayIso else tripStartDate
            }
            tripStartDate.isNotBlank() -> tripStartDate
            else -> todayIso
        }
    }

    var expenseTitle by remember(initialExpense) { mutableStateOf(initialExpense?.title.orEmpty()) }
    var priceText by remember(initialExpense) {
        mutableStateOf(
            initialExpense?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString()
                else String.format(Locale.US, "%.2f", it.amount)
            }.orEmpty()
        )
    }
    var category by remember(initialExpense) {
        mutableStateOf(
            initialExpense?.let { ExpenseCategory.fromLabel(it.category) } ?: ExpenseCategory.FOOD
        )
    }
    var expenseDate by remember(initialExpense) { mutableStateOf(initialDate) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var showCategoryDropdown by remember { mutableStateOf(false) }

    fun openExpenseDatePicker() {
        val cal = Calendar.getInstance()
        val initIso = expenseDate.ifBlank { tripStartDate }
        startOfDayMillis(initIso)?.let { cal.timeInMillis = it }

        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                expenseDate = selected
                if (dateError != null) dateError = null
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )

        startOfDayMillis(tripStartDate)?.let { dialog.datePicker.minDate = it }
        endOfDayMillis(tripEndDate)?.let { dialog.datePicker.maxDate = it }

        dialog.show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )

                    if (showDeleteButton) {
                        IconButton(onClick = onDeleteClick, enabled = !isBusy) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete expense",
                                tint = Color(0xFFE52E2E),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Field 1: Expenses Name
                Text(
                    text = "Expenses name",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseColors.PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = expenseTitle,
                    onValueChange = {
                        expenseTitle = it
                        if (titleError != null) titleError = null
                    },
                    isError = titleError != null,
                    enabled = !isBusy,
                    placeholder = { Text("Enter expense name", fontSize = 13.sp, color = ExpenseColors.SecondaryText) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ExpenseColors.TealPrimary,
                        unfocusedBorderColor = Color(0xFFDCE6EB),
                        errorBorderColor = Color(0xFFE52E2E),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Field 2: Price
                Text(
                    text = "Expenses Price",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseColors.PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) {
                            priceText = input
                            if (priceError != null) priceError = null
                        }
                    },
                    isError = priceError != null,
                    enabled = !isBusy,
                    prefix = { Text("RM ", color = ExpenseColors.PrimaryText, fontSize = 14.sp) },
                    placeholder = { Text("0.00", fontSize = 13.sp, color = ExpenseColors.SecondaryText) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ExpenseColors.TealPrimary,
                        unfocusedBorderColor = Color(0xFFDCE6EB),
                        errorBorderColor = Color(0xFFE52E2E),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                priceError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Field 3: Category
                Text(
                    text = "Category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseColors.PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFDCE6EB), RoundedCornerShape(14.dp))
                            .clickable(enabled = !isBusy) { showCategoryDropdown = true }
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = category.label,
                            fontSize = 13.sp,
                            color = ExpenseColors.PrimaryText
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Select category",
                            tint = ExpenseColors.SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showCategoryDropdown,
                        onDismissRequest = { showCategoryDropdown = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        ExpenseCategory.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    category = option
                                    showCategoryDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Field 4: Date Selector
                Text(
                    text = "Date",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseColors.PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, if (dateError != null) Color(0xFFE52E2E) else Color(0xFFDCE6EB), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBusy) { openExpenseDatePicker() }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (expenseDate.isNotBlank()) TripDateUtils.formatDisplayDate(expenseDate) else "Select date",
                        fontSize = 13.sp,
                        color = if (expenseDate.isBlank()) ExpenseColors.SecondaryText else ExpenseColors.PrimaryText
                    )
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Select date",
                        tint = ExpenseColors.TealPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                dateError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Confirm Button
                Button(
                    onClick = {
                        titleError = null
                        priceError = null
                        dateError = null

                        val parsedPrice = priceText.toDoubleOrNull()
                        val minDate = tripStartDate.trim().take(10)
                        val maxDate = tripEndDate.trim().take(10)
                        var hasError = false

                        if (expenseTitle.isBlank()) {
                            titleError = "Expense title is required."
                            hasError = true
                        }

                        if (parsedPrice == null || parsedPrice <= 0.0) {
                            priceError = "Amount must be greater than 0."
                            hasError = true
                        }

                        if (expenseDate.isBlank()) {
                            dateError = "Expense date is required."
                            hasError = true
                        } else if (minDate.isNotBlank() && maxDate.isNotBlank() && (expenseDate < minDate || expenseDate > maxDate)) {
                            dateError = "Expense date must be within trip dates ($minDate to $maxDate)."
                            hasError = true
                        }

                        if (hasError) return@Button

                        onSubmit(expenseTitle.trim(), parsedPrice!!, category, expenseDate)
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseColors.TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = confirmText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "cancel",
                    color = ExpenseColors.PrimaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(enabled = !isBusy, onClick = onDismiss)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseDeleteConfirmationDialog(
    expenseTitle: String,
    expenseAmountText: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFDE8E8))
                            .border(1.dp, Color(0xFFE52E2E).copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = Color(0xFFE52E2E),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Delete This Expense?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF3F4F6))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = expenseTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = expenseAmountText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "This permanently removes this expense from your trip budget.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = ExpenseColors.SecondaryText
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE6EB)),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = ExpenseColors.PrimaryText
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE52E2E),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = if (isDeleting) "Deleting..." else "Delete",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBudgetDialog(
    currentBudget: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var budgetText by remember {
        mutableStateOf(
            if (currentBudget % 1.0 == 0.0) currentBudget.toLong().toString()
            else currentBudget.toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Trip Budget") },
        text = {
            OutlinedTextField(
                value = budgetText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) {
                        budgetText = input
                    }
                },
                label = { Text("Budget ($currencySymbol)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    budgetText.toDoubleOrNull()?.let(onSave)
                }
            ) {
                Text("Save", color = ExpenseColors.TealPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun ExpenseCategory.toIcon(): ImageVector = when (this) {
    ExpenseCategory.STAY -> Icons.Outlined.Hotel
    ExpenseCategory.TRANSPORT -> Icons.Outlined.DirectionsTransit
    ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
    ExpenseCategory.ACTIVITIES -> Icons.Outlined.Museum
}