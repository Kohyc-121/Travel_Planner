package com.example.travel_planner.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.travel_planner.data.ExpenseCategory
import com.example.travel_planner.data.ExpenseEntity
import com.example.travel_planner.data.ExpenseFormatUtils
import com.example.travel_planner.data.ExpenseRepository
import com.example.travel_planner.data.ExpensesUiState
import com.example.travel_planner.data.TripEntity
import kotlinx.coroutines.launch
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
    onNavigateToAddExpense: (tripId: String) -> Unit,
    onNavigateToEditExpense: (expenseId: String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var uiState by remember { mutableStateOf(ExpensesUiState()) }
    var selectedTripId by remember { mutableStateOf<String?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showAllExpenses by remember { mutableStateOf(false) }
    var showTripPicker by remember { mutableStateOf(false) }
    var showEditBudgetDialog by remember { mutableStateOf(false) }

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
                                onClick = { onNavigateToEditExpense(expense.id) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { onNavigateToAddExpense(activeTrip.id) },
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
                color = Color.White,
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
                    text = "${ExpenseFormatUtils.formatMoney(remaining, currency, spaceAfterSymbol = true)} remaining",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = "$percentUsed% used",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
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
                Text(
                    text = "${category.label} · ${ExpenseFormatUtils.formatShortDate(expense.spentAt)}",
                    fontSize = 12.sp,
                    color = ExpenseColors.SecondaryText
                )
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