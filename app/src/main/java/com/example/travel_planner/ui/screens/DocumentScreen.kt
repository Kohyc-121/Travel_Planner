package com.example.travel_planner.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FlightLand
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.DocumentCategory
import com.example.travel_planner.data.DocumentFilterTab
import com.example.travel_planner.data.DocumentRepository
import com.example.travel_planner.data.DocumentUtils
import com.example.travel_planner.data.DocumentsUiState
import com.example.travel_planner.data.TravelDocumentEntity
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.travel_planner.data.DocumentImageUtils
private object DocumentColors {
    val ScreenBackground = Color(0xFFF3FAFC)
    val CardBackground = Color(0xFFFFFFFF)
    val FieldBorder = Color(0xFFDCE6EB)
    val UploadBoxBg = Color(0xFFF2F3F4)
    val PrimaryText = Color(0xFF1B3B48)
    val SecondaryText = Color(0xFF7B8E95)

    val TealPrimary = Color(0xFF007E94)
    val TealIconBg = Color(0xFFD4EFF2)
    val TealIconTint = Color(0xFF007E94)

    val AmberIconBg = Color(0xFFFAECD8)
    val AmberTint = Color(0xFFA36A1B)
    val WarningBannerBg = Color(0xFFFBE9D4)

    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun DocumentScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var uiState by remember { mutableStateOf(DocumentsUiState(isLoading = true)) }

    // Inline modal & delete dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var editingDocument by remember { mutableStateOf<TravelDocumentEntity?>(null) }
    var documentToDelete by remember { mutableStateOf<TravelDocumentEntity?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    fun refreshDocuments() {
        coroutineScope.launch {
            uiState = uiState.copy(isLoading = uiState.documents.isEmpty(), errorMessage = null)
            val docs = DocumentRepository.loadAllDocuments()
            val trips = DashboardRepository.loadTrips()
            val activeTrip = trips.firstOrNull()
            val tripStartIso = activeTrip?.startDate.orEmpty()
            val tripEndIso = activeTrip?.endDate.orEmpty()
            val tripTitle = activeTrip?.title.orEmpty()

            val alertDoc = docs.firstOrNull { doc ->
                doc.isInvalidForTrip(tripStartIso, tripEndIso)
            }

            uiState = uiState.copy(
                documents = docs,
                expiringInsuranceDoc = alertDoc ?: docs.firstOrNull { doc ->
                    doc.category == DocumentCategory.INSURANCE && doc.isExpiredOrEndingBefore(tripEndIso)
                },
                alertDoc = alertDoc,
                tripStartIsoDate = tripStartIso,
                tripEndIsoDate = tripEndIso,
                tripEndDateText = DocumentUtils.formatShortDate(tripEndIso),
                tripTitle = tripTitle,
                isLoading = false
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDocuments()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = DocumentColors.ScreenBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DocumentColors.PrimaryText
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DocumentColors.ScreenBackground)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.alertDoc?.let { alertDoc ->
                    InsuranceWarningBanner(
                        docTitle = alertDoc.displayTitle,
                        statusText = alertDoc.tripCoverageStatusText(uiState.tripStartIsoDate, uiState.tripEndIsoDate),
                        tripTitle = uiState.tripTitle,
                        tripEndDateText = uiState.tripEndDateText,
                        onReviewPolicyClick = { editingDocument = alertDoc }
                    )
                }

                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DocumentColors.TealPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Upload document",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = "Documents",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = DocumentColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Filter Pills Row: All · X | Passport · X | Insurance · X | Visa · X | Arrival Cards · X
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    DocumentFilterPill(
                        text = "All · ${uiState.totalCount}",
                        selected = uiState.selectedTab == DocumentFilterTab.ALL,
                        onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.ALL) }
                    )
                }
                item {
                    DocumentFilterPill(
                        text = "Passport · ${uiState.passportCount}",
                        selected = uiState.selectedTab == DocumentFilterTab.PASSPORT,
                        onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.PASSPORT) }
                    )
                }
                item {
                    DocumentFilterPill(
                        text = "Insurance · ${uiState.insuranceCount}",
                        selected = uiState.selectedTab == DocumentFilterTab.INSURANCE,
                        onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.INSURANCE) }
                    )
                }
                item {
                    DocumentFilterPill(
                        text = "Visa · ${uiState.visaCount}",
                        selected = uiState.selectedTab == DocumentFilterTab.VISA,
                        onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.VISA) }
                    )
                }
                item {
                    DocumentFilterPill(
                        text = "Arrival Cards · ${uiState.arrivalCardsCount}",
                        selected = uiState.selectedTab == DocumentFilterTab.ARRIVAL_CARDS,
                        onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.ARRIVAL_CARDS) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DocumentColors.TealPrimary)
                    }
                }

                uiState.filteredDocuments.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when (uiState.selectedTab) {
                            DocumentFilterTab.ALL -> "No documents yet. Tap + Upload document to add one."
                            DocumentFilterTab.PASSPORT -> "No passport documents uploaded."
                            DocumentFilterTab.INSURANCE -> "No travel insurance documents uploaded."
                            DocumentFilterTab.VISA -> "No visa documents uploaded."
                            DocumentFilterTab.ARRIVAL_CARDS -> "No arrival card documents uploaded."
                        }
                        Text(
                            text = emptyText,
                            fontSize = 15.sp,
                            color = DocumentColors.SecondaryText
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredDocuments,
                            key = { if (it.documentId != 0L) it.documentId else it.hashCode() }
                        ) { document ->
                            DocumentCard(
                                document = document,
                                tripStartIsoDate = uiState.tripStartIsoDate,
                                tripEndIsoDate = uiState.tripEndIsoDate,
                                onEdit = { editingDocument = document },
                                onDeleteRequest = { documentToDelete = document }
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Inline Add Document Modal ─────────────────────────────────────────────
    if (showAddDialog) {
        DocumentFormDialog(
            title = "Add Document",
            confirmText = "Add",
            showDeleteButton = false,
            initialDocument = null,
            isBusy = isSaving,
            onDismiss = { if (!isSaving) showAddDialog = false },
            onDeleteClick = {},
            onSubmit = { documentType, documentNo, issueDate, expiryDate, imageBase64 ->
                isSaving = true
                coroutineScope.launch {
                    val result = DocumentRepository.createDocument(
                        documentType = documentType,
                        documentNo = documentNo,
                        issueDate = issueDate,
                        expiryDate = expiryDate ,
                        imageBase64 = imageBase64
                    )
                    isSaving = false
                    result.onSuccess {
                        showAddDialog = false
                        Toast.makeText(context, "Document added!", Toast.LENGTH_SHORT).show()
                        refreshDocuments()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to add document.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Inline Edit Document Modal ────────────────────────────────────────────
    editingDocument?.let { doc ->
        DocumentFormDialog(
            title = "Edit Document",
            confirmText = "Update",
            showDeleteButton = true,
            initialDocument = doc,
            isBusy = isSaving,
            onDismiss = { if (!isSaving) editingDocument = null },
            onDeleteClick = {
                editingDocument = null
                documentToDelete = doc
            },
            onSubmit = { documentType, documentNo, issueDate, expiryDate, imageBase64 ->
                isSaving = true
                coroutineScope.launch {
                    val result = DocumentRepository.updateDocument(
                        documentId = doc.documentId,
                        documentType = documentType,
                        documentNo = documentNo,
                        issueDate = issueDate,
                        expiryDate = expiryDate,
                        imageBase64 = imageBase64
                    )
                    isSaving = false
                    result.onSuccess {
                        editingDocument = null
                        Toast.makeText(context, "Document updated!", Toast.LENGTH_SHORT).show()
                        refreshDocuments()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to update document.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Double-Confirmation Delete Dialog ─────────────────────────────────────
    documentToDelete?.let { doc ->
        DocumentDeleteConfirmationDialog(
            title = doc.displayTitle,
            subtitle = doc.metadataLineText(),
            isDeleting = isDeleting,
            onDismiss = { if (!isDeleting) documentToDelete = null },
            onConfirmDelete = {
                isDeleting = true
                val targetId = doc.documentId
                uiState = uiState.copy(
                    documents = uiState.documents.filter { it.documentId != targetId }
                )
                coroutineScope.launch {
                    val result = DocumentRepository.deleteDocument(targetId)
                    isDeleting = false
                    documentToDelete = null
                    result.onSuccess {
                        Toast.makeText(context, "Document deleted!", Toast.LENGTH_SHORT).show()
                        refreshDocuments()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to delete document.",
                            Toast.LENGTH_LONG
                        ).show()
                        refreshDocuments()
                    }
                }
            }
        )
    }
}

@Composable
private fun DocumentFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(38.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) DocumentColors.TealPrimary else DocumentColors.CardBackground,
        border = if (!selected) BorderStroke(1.dp, DocumentColors.FieldBorder) else null
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else DocumentColors.PrimaryText
            )
        }
    }
}

@Composable
private fun DocumentCard(
    document: TravelDocumentEntity,
    tripStartIsoDate: String,
    tripEndIsoDate: String,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val statusText = document.tripCoverageStatusText(tripStartIsoDate, tripEndIsoDate)
    val isWarning = statusText != "Valid"

    val badgeBg = if (isWarning) DocumentColors.AmberIconBg else DocumentColors.TealIconBg
    val badgeTint = if (isWarning) DocumentColors.AmberTint else DocumentColors.TealIconTint
    val subtitleColor = if (isWarning) DocumentColors.AmberTint else DocumentColors.SecondaryText
    val statusColor = if (isWarning) DocumentColors.DeleteRed else DocumentColors.TealIconTint

    val badgeIcon = when (document.category) {
        DocumentCategory.PASSPORT -> Icons.Outlined.Badge
        DocumentCategory.INSURANCE -> Icons.Outlined.VerifiedUser
        DocumentCategory.VISA -> Icons.Outlined.Description
        DocumentCategory.ARRIVAL_CARDS -> Icons.Outlined.FlightLand
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(18.dp),
        color = DocumentColors.CardBackground,
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.displayTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DocumentColors.PrimaryText
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = document.subtitleText(),
                        fontSize = 12.sp,
                        fontWeight = if (isWarning) FontWeight.Medium else FontWeight.Normal,
                        color = subtitleColor
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Document options",
                            tint = DocumentColors.SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Delete",
                                    color = DocumentColors.DeleteRed,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 50.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = document.metadataLineText(),
                    fontSize = 11.sp,
                    color = DocumentColors.SecondaryText
                )

                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                    modifier = Modifier.clickable(onClick = onEdit)
                )
            }
        }
    }
}

@Composable
private fun InsuranceWarningBanner(
    docTitle: String,
    statusText: String,
    tripTitle: String,
    tripEndDateText: String,
    onReviewPolicyClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DocumentColors.WarningBannerBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Warning",
                tint = DocumentColors.AmberTint,
                modifier = Modifier
                    .size(22.dp)
                    .padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trip Document Coverage Alert",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = DocumentColors.AmberTint
                )

                Spacer(modifier = Modifier.height(4.dp))

                val bodyMessage = when (statusText) {
                    "Expired" -> "$docTitle is expired. Please update it before your trip."
                    "Expiring before trip" -> "$docTitle expires before your trip ends on $tripEndDateText."
                    "Not valid for trip" -> "$docTitle issue date is after your trip start date."
                    else -> "$docTitle needs review for your trip."
                }
                Text(
                    text = bodyMessage,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = DocumentColors.AmberTint.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Review document",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DocumentColors.AmberTint,
                    modifier = Modifier.clickable(onClick = onReviewPolicyClick)
                )
            }
        }
    }
}

// ─── Inline Add / Edit Document Modal Dialog ──────────────────────────────────
@Composable
private fun DocumentFormDialog(
    title: String,
    confirmText: String,
    showDeleteButton: Boolean,
    initialDocument: TravelDocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onDeleteClick: () -> Unit,
    onSubmit: (
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String,
        imageBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current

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
    var imageBase64 by remember(initialDocument) {
        mutableStateOf(initialDocument?.imageBase64)
    }
    val previewBitmap = remember(imageBase64) {
        DocumentImageUtils.base64ToBitmap(imageBase64)
    }

    var docNoError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var showTypeDropdown by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = DocumentImageUtils.uriToCompressedBase64(context, uri)
            if (encoded != null) {
                imageBase64 = encoded
            } else {
                Toast.makeText(context, "Could not load selected image.", Toast.LENGTH_SHORT).show()
            }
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
                // Header + Optional Top-Right Bin Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = DocumentColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )

                    if (showDeleteButton) {
                        IconButton(
                            onClick = onDeleteClick,
                            enabled = !isBusy
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete document",
                                tint = DocumentColors.DeleteRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Upload Box (PDF, JPG, or PNG)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (previewBitmap != null) 140.dp else 104.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DocumentColors.UploadBoxBg)
                        .border(1.dp, DocumentColors.FieldBorder, RoundedCornerShape(16.dp))
                        .clickable(enabled = !isBusy) {
                            imagePickerLauncher.launch("image/*")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Document photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Change photo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = "Upload document photo",
                                tint = DocumentColors.PrimaryText,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap to upload document photo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DocumentColors.PrimaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Type Of Document Dropdown
                DocModalFieldLabel("Type Of Document")
                Box {
                    DocModalSelectorBox(
                        text = selectedCategory.label,
                        placeholder = "Select document type",
                        enabled = !isBusy,
                        onClick = { showTypeDropdown = true }
                    )

                    DropdownMenu(
                        expanded = showTypeDropdown,
                        onDismissRequest = { showTypeDropdown = false },
                        modifier = Modifier.background(Color.White)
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

                Spacer(modifier = Modifier.height(14.dp))

                // Document Number
                DocModalFieldLabel("Document Number")
                OutlinedTextField(
                    value = documentNo,
                    onValueChange = {
                        documentNo = it
                        if (docNoError != null) docNoError = null
                    },
                    isError = docNoError != null,
                    enabled = !isBusy,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Enter document number",
                            fontSize = 13.sp,
                            color = DocumentColors.SecondaryText
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DocumentColors.TealPrimary,
                        unfocusedBorderColor = DocumentColors.FieldBorder,
                        errorBorderColor = DocumentColors.DeleteRed,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                docNoError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        fontSize = 11.sp,
                        color = DocumentColors.DeleteRed,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Available date (Issue Date -> Expiry Date)
                DocModalFieldLabel("Available date")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DocModalSelectorBox(
                        text = if (issueDateIso.isNotBlank()) {
                            DocumentUtils.formatShortDate(issueDateIso)
                        } else {
                            ""
                        },
                        placeholder = if (selectedCategory == DocumentCategory.PASSPORT) "Issue date" else "Start date",
                        showDropdownIcon = false,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            openDatePicker(issueDateIso) { selected ->
                                issueDateIso = selected
                                if (dateError != null) dateError = null
                            }
                        }
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = DocumentColors.PrimaryText,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(18.dp)
                    )

                    DocModalSelectorBox(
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
                                if (dateError != null) dateError = null
                            }
                        }
                    )
                }

                dateError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        fontSize = 11.sp,
                        color = DocumentColors.DeleteRed,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))


                // Confirm Button
                Button(
                    onClick = {
                        val cleanDocNo = documentNo.trim().uppercase()
                        val docNoRegex = Regex("^[A-Z0-9-]{4,20}$")

                        docNoError = when {
                            cleanDocNo.isBlank() -> "Document number is required."
                            !docNoRegex.matches(cleanDocNo) -> "Use 4–20 letters, numbers, or hyphens only."
                            else -> null
                        }

                        val today = DocumentUtils.todayIsoDate()
                        dateError = when {
                            issueDateIso.isBlank() || expiryDateIso.isBlank() ->
                                "Both issue and expiry dates are required."
                            selectedCategory == DocumentCategory.PASSPORT && issueDateIso > today ->
                                "Issue date cannot be in the future."
                            !DocumentUtils.isExpiryAfterIssue(issueDateIso, expiryDateIso) ->
                                "Expiry date must be after issue date."
                            else -> null
                        }

                        if (docNoError == null && dateError == null) {
                            onSubmit(
                                selectedCategory.dbValue,
                                cleanDocNo,
                                issueDateIso,
                                expiryDateIso,
                                imageBase64
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DocumentColors.TealPrimary),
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
                    color = DocumentColors.PrimaryText,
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
private fun DocModalFieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = DocumentColors.PrimaryText,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun DocModalSelectorBox(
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
            .border(1.dp, DocumentColors.FieldBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.ifBlank { placeholder },
            fontSize = 13.sp,
            color = if (text.isBlank()) DocumentColors.SecondaryText else DocumentColors.PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (showDropdownIcon) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = DocumentColors.SecondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DocumentDeleteConfirmationDialog(
    title: String,
    subtitle: String,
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
                            .background(DocumentColors.DeleteSoftRed)
                            .border(1.dp, DocumentColors.DeleteRed.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = DocumentColors.DeleteRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Delete This document ?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = DocumentColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DocumentColors.SummaryGrayBg)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DocumentColors.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = DocumentColors.SecondaryText
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "This permanently deletes this document.\nCannot be undone.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = DocumentColors.SecondaryText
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
                        border = BorderStroke(1.dp, DocumentColors.FieldBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DocumentColors.PrimaryText
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DocumentColors.DeleteRed,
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