package com.example.travel_planner.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Upload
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.DocumentCategory
import com.example.travel_planner.data.DocumentRepository
import com.example.travel_planner.data.DocumentUtils
import com.example.travel_planner.data.TravelDocumentEntity
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private object DocumentFormColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFFFFFFF)
    val UploadBoxBg = Color(0xFFF2F3F4)
    val Border = Color(0xFFE1ECEB)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val TealPrimary = Color(0xFF007B8F)
    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun AddDocumentScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isBusy by remember { mutableStateOf(false) }

    DocumentFormScreen(
        screenTitle = "Add Document",
        primaryButtonLabel = "Add",
        showDeleteButton = false,
        initialDocument = null,
        isLoadingInitial = false,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {},
        onSubmit = { documentType, documentNo, issueDate, expiryDate ->
            isBusy = true
            coroutineScope.launch {
                val result = DocumentRepository.createDocument(
                    documentType = documentType,
                    documentNo = documentNo,
                    issueDate = issueDate,
                    expiryDate = expiryDate
                )
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Document added!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.localizedMessage ?: "Failed to add document."
                    )
                }
            }
        }
    )
}

@Composable
internal fun DocumentFormScreen(
    screenTitle: String,
    primaryButtonLabel: String,
    showDeleteButton: Boolean,
    initialDocument: TravelDocumentEntity?,
    isLoadingInitial: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onSubmit: (
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedCategory by remember(initialDocument?.documentId) {
        mutableStateOf(initialDocument?.category ?: DocumentCategory.PASSPORT)
    }
    var documentNo by remember(initialDocument) {
        mutableStateOf(initialDocument?.documentNo.orEmpty())
    }
    var issueDateIso by remember(initialDocument) {
        mutableStateOf(initialDocument?.issueDate.orEmpty())
    }
    var expiryDateIso by remember(initialDocument) {
        mutableStateOf(initialDocument?.expiryDate.orEmpty())
    }
    var selectedFileName by remember { mutableStateOf<String?>(null) }

    var showTypeDropdown by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var resolvedName: String? = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    resolvedName = cursor.getString(nameIndex)
                }
            }
            selectedFileName = resolvedName ?: uri.lastPathSegment ?: "Selected document"
        }
    }

    fun openDatePicker(currentIso: String, onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        TripDateUtils.isoDateToMillis(currentIso)?.let { cal.timeInMillis = it }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                onDateSelected(selected)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = DocumentFormColors.ScreenBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (isLoadingInitial) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DocumentFormColors.TealPrimary)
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
            // Top back arrow above card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack, enabled = !isBusy) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = DocumentFormColors.PrimaryText,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = DocumentFormColors.CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    // Card Header: Title + Optional Top-Right Bin Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = screenTitle,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = DocumentFormColors.PrimaryText,
                            modifier = Modifier.weight(1f)
                        )

                        if (showDeleteButton) {
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete document",
                                    tint = DocumentFormColors.DeleteRed,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Scrollable Form Content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Upload Box (PDF, JPG, or PNG)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DocumentFormColors.UploadBoxBg)
                                .border(1.dp, DocumentFormColors.Border, RoundedCornerShape(16.dp))
                                .clickable(enabled = !isBusy) {
                                    filePickerLauncher.launch(
                                        arrayOf("application/pdf", "image/jpeg", "image/png")
                                    )
                                }
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.Upload,
                                    contentDescription = "Upload document file",
                                    tint = DocumentFormColors.PrimaryText,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = selectedFileName
                                        ?: "Upload PDF, JPG, or PNG\nScan with Camera",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    color = DocumentFormColors.PrimaryText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Type Of Document Dropdown
                        DocumentFieldLabel("Type Of Document")
                        Box {
                            DocumentSelectorBox(
                                text = selectedCategory.label,
                                placeholder = "Select document type",
                                enabled = !isBusy,
                                onClick = { showTypeDropdown = true }
                            )

                            DropdownMenu(
                                expanded = showTypeDropdown,
                                onDismissRequest = { showTypeDropdown = false }
                            ) {
                                DocumentCategory.allOptions.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category.label) },
                                        onClick = {
                                            selectedCategory = category
                                            showTypeDropdown = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Document Number (Required, unique in TravelDocument table)
                        DocumentFieldLabel("Document Number")
                        OutlinedTextField(
                            value = documentNo,
                            onValueChange = { documentNo = it },
                            enabled = !isBusy,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = when (selectedCategory) {
                                        DocumentCategory.PASSPORT -> "e.g. A12345678"
                                        DocumentCategory.INSURANCE -> "e.g. POL-987654"
                                        DocumentCategory.VISA -> "e.g. V-2026-881"
                                        DocumentCategory.ARRIVAL_CARDS -> "e.g. MDAC-44210"
                                    },
                                    fontSize = 13.sp,
                                    color = DocumentFormColors.SecondaryText.copy(alpha = 0.6f)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DocumentFormColors.TealPrimary,
                                unfocusedBorderColor = DocumentFormColors.Border,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Available date (Issue Date -> Expiry Date)
                        DocumentFieldLabel("Available date")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DocumentSelectorBox(
                                text = if (issueDateIso.isNotBlank()) {
                                    DocumentUtils.formatShortDate(issueDateIso)
                                } else {
                                    ""
                                },
                                placeholder = "Issue date",
                                showDropdownIcon = false,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    openDatePicker(issueDateIso) { selected ->
                                        issueDateIso = selected
                                    }
                                }
                            )

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = DocumentFormColors.PrimaryText,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(18.dp)
                            )

                            DocumentSelectorBox(
                                text = if (expiryDateIso.isNotBlank()) {
                                    DocumentUtils.formatShortDate(expiryDateIso)
                                } else {
                                    ""
                                },
                                placeholder = "Expiry date",
                                showDropdownIcon = false,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    openDatePicker(expiryDateIso.ifBlank { issueDateIso }) { selected ->
                                        expiryDateIso = selected
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Bottom Submit Button (Add / Update)
                    Button(
                        onClick = {
                            when {
                                documentNo.isBlank() -> {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please enter the document number.")
                                    }
                                }
                                issueDateIso.isBlank() || expiryDateIso.isBlank() -> {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please select both issue and expiry dates.")
                                    }
                                }
                                !DocumentUtils.isExpiryAfterIssue(issueDateIso, expiryDateIso) -> {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Expiry date must be after issue date.")
                                    }
                                }
                                else -> {
                                    onSubmit(
                                        selectedCategory.dbValue,
                                        documentNo,
                                        issueDateIso,
                                        expiryDateIso
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DocumentFormColors.TealPrimary,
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

                    TextButton(
                        onClick = onNavigateBack,
                        enabled = !isBusy,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp)
                    ) {
                        Text(
                            text = "cancel",
                            fontSize = 13.sp,
                            color = DocumentFormColors.SecondaryText
                        )
                    }
                }
            }
        }
    }

    // Double-Confirmation Delete Dialog
    if (showDeleteDialog) {
        DocumentFormDeleteDialog(
            title = selectedCategory.label,
            subtitle = if (documentNo.isNotBlank()) "No. ${documentNo.uppercase()}" else "",
            isDeleting = isBusy,
            onDismiss = { if (!isBusy) showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteConfirmed()
            }
        )
    }
}

@Composable
private fun DocumentFieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = DocumentFormColors.PrimaryText,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun DocumentSelectorBox(
    text: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showDropdownIcon: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, DocumentFormColors.Border, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.ifBlank { placeholder },
            fontSize = 13.sp,
            color = if (text.isBlank()) {
                DocumentFormColors.SecondaryText.copy(alpha = 0.6f)
            } else {
                DocumentFormColors.PrimaryText
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (showDropdownIcon) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = DocumentFormColors.SecondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DocumentFormDeleteDialog(
    title: String,
    subtitle: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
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
                            .background(DocumentFormColors.DeleteSoftRed)
                            .border(1.dp, DocumentFormColors.DeleteRed.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = DocumentFormColors.DeleteRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Delete This document ?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = DocumentFormColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DocumentFormColors.SummaryGrayBg)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DocumentFormColors.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = DocumentFormColors.SecondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "This permanently deletes this document.\nCannot be undone.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = DocumentFormColors.SecondaryText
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
                        border = BorderStroke(1.dp, DocumentFormColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DocumentFormColors.PrimaryText
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DocumentFormColors.DeleteRed,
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