package com.example.travel_planner.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.ExpenseCategory
import com.example.travel_planner.data.ExpenseFormatUtils
import com.example.travel_planner.data.ExpenseRepository
import kotlinx.coroutines.launch

private object ExpenseFormColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFFFFFFF)
    val Border = Color(0xFFE1ECEB)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val TealPrimary = Color(0xFF007B8F)
    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun AddExpenseScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isBusy by remember { mutableStateOf(false) }

    ExpenseFormScreen(
        screenTitle = "Add Expenses",
        subtitle = null,
        primaryButtonLabel = "Add",
        showDeleteButton = false,
        initialTitle = "",
        initialPrice = "",
        initialCategory = ExpenseCategory.FOOD,
        initialNote = "",
        dateSummary = "",
        isLoadingInitial = false,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {},
        onSubmit = { title, price, category, note ->
            isBusy = true
            coroutineScope.launch {
                val result = ExpenseRepository.createExpense(
                    tripId = tripId,
                    title = title,
                    amount = price,
                    category = category,
                    note = note
                )
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Expense added!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to add expense.")
                }
            }
        }
    )
}

@Composable
internal fun ExpenseFormScreen(
    screenTitle: String,
    subtitle: String?,
    primaryButtonLabel: String,
    showDeleteButton: Boolean,
    initialTitle: String,
    initialPrice: String,
    initialCategory: ExpenseCategory,
    initialNote: String,
    dateSummary: String,
    isLoadingInitial: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onSubmit: (title: String, price: Double, category: ExpenseCategory, note: String?) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var priceText by remember(initialPrice) { mutableStateOf(initialPrice) }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }

    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ExpenseFormColors.ScreenBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (isLoadingInitial) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ExpenseFormColors.TealPrimary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ExpenseFormColors.CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack, enabled = !isBusy) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = ExpenseFormColors.PrimaryText,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = screenTitle,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseFormColors.PrimaryText
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    fontSize = 12.sp,
                                    color = ExpenseFormColors.SecondaryText
                                )
                            }
                        }

                        if (showDeleteButton) {
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete expense",
                                    tint = ExpenseFormColors.DeleteRed,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Form fields
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        ExpenseFieldLabel("Expenses name")
                        ExpenseOutlinedField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "e.g. Dinner, Coffee, Taxi",
                            enabled = !isBusy
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        ExpenseFieldLabel("Expenses Price")
                        ExpenseOutlinedField(
                            value = priceText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() || it == '.' }) {
                                    priceText = input
                                }
                            },
                            placeholder = "e.g. 25.00",
                            prefixText = "RM ",
                            keyboardType = KeyboardType.Decimal,
                            enabled = !isBusy
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        ExpenseFieldLabel("Category")
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, ExpenseFormColors.Border, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isBusy) { showCategoryDropdown = true }
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category.label,
                                    fontSize = 15.sp,
                                    color = ExpenseFormColors.PrimaryText
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select category",
                                    tint = ExpenseFormColors.SecondaryText
                                )
                            }

                            DropdownMenu(
                                expanded = showCategoryDropdown,
                                onDismissRequest = { showCategoryDropdown = false }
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

                        ExpenseFieldLabel("Note (optional)")
                        ExpenseOutlinedField(
                            value = note,
                            onValueChange = { note = it },
                            placeholder = "e.g. Local Cafe, Station",
                            enabled = !isBusy
                        )
                    }

                    // Bottom Buttons
                    Button(
                        onClick = {
                            val parsedPrice = priceText.toDoubleOrNull()
                            when {
                                title.isBlank() -> coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Please enter an expense name.")
                                }
                                parsedPrice == null || parsedPrice <= 0.0 -> coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Please enter a valid price.")
                                }
                                else -> onSubmit(title, parsedPrice, category, note)
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseFormColors.TealPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = primaryButtonLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onNavigateBack,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ExpenseFormColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ExpenseFormColors.TealPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        val formattedAmount = priceText.toDoubleOrNull()
            ?.let { ExpenseFormatUtils.formatMoney(it, "RM") }
            ?: "RM0"

        DeleteExpenseDialog(
            expenseTitle = title,
            expenseDate = dateSummary,
            expenseAmount = formattedAmount,
            onDismiss = { showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteConfirmed()
            }
        )
    }
}

@Composable
private fun DeleteExpenseDialog(
    expenseTitle: String,
    expenseDate: String,
    expenseAmount: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ExpenseFormColors.DeleteSoftRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = ExpenseFormColors.DeleteRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Delete This expense ?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseFormColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Expense summary pill box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpenseFormColors.SummaryGrayBg)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = expenseTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = ExpenseFormColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = expenseDate,
                        fontSize = 13.sp,
                        color = ExpenseFormColors.SecondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(
                        text = expenseAmount,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseFormColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Deleting this expense will remove it permanently from your trip budget and category totals.",
                    fontSize = 12.sp,
                    color = ExpenseFormColors.SecondaryText,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ExpenseFormColors.PrimaryText),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = ExpenseFormColors.PrimaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseFormColors.DeleteRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(
                            text = "Delete",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseFieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = ExpenseFormColors.PrimaryText,
        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
    )
}

@Composable
private fun ExpenseOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    prefixText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = ExpenseFormColors.SecondaryText) },
        prefix = prefixText?.let { { Text(it, color = ExpenseFormColors.PrimaryText) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ExpenseFormColors.CardBg,
            unfocusedContainerColor = ExpenseFormColors.CardBg,
            focusedBorderColor = ExpenseFormColors.TealPrimary,
            unfocusedBorderColor = ExpenseFormColors.Border
        ),
        modifier = Modifier.fillMaxWidth()
    )
}