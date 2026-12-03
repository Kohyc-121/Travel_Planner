package com.example.travel_planner.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.launch

private object DocumentColors {
    val ScreenBackground = Color(0xFFF3FAFC)
    val CardBackground = Color(0xFFFFFFFF)
    val Border = Color(0xFFE1ECEB)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF7B8E95)

    val TealPrimary = Color(0xFF00778F)
    val TealIconBg = Color(0xFFD9F1F4)
    val TealIconTint = Color(0xFF147D89)

    val AmberIconBg = Color(0xFFFAECD8)
    val AmberTint = Color(0xFFA36A1B)
    val WarningBannerBg = Color(0xFFFBE9D4)

    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun DocumentScreen(
    onNavigateBack: () -> Unit,
    onAddDocumentClick: () -> Unit = {},
    onEditDocumentClick: (TravelDocumentEntity) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var uiState by remember { mutableStateOf(DocumentsUiState(isLoading = true)) }
    var documentToDelete by remember { mutableStateOf<TravelDocumentEntity?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    fun refreshDocuments() {
        coroutineScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            val docs = DocumentRepository.loadAllDocuments()
            val trips = DashboardRepository.loadTrips()
            val activeTrip = trips.firstOrNull()
            val tripEndIso = activeTrip?.endDate.orEmpty()

            val expiringDoc = docs.firstOrNull { doc ->
                doc.category == DocumentCategory.INSURANCE &&
                        doc.isExpiredOrEndingBefore(tripEndIso)
            }

            uiState = uiState.copy(
                documents = docs,
                expiringInsuranceDoc = expiringDoc,
                tripEndIsoDate = tripEndIso,
                tripEndDateText = DocumentUtils.formatShortDate(tripEndIso),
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DocumentColors.PrimaryText,
                        modifier = Modifier.size(24.dp)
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
                uiState.expiringInsuranceDoc?.let { insuranceDoc ->
                    InsuranceWarningBanner(
                        insuranceEndDateText = DocumentUtils.formatShortDate(insuranceDoc.expiryDate),
                        tripEndDateText = uiState.tripEndDateText,
                        onReviewPolicyClick = { onEditDocumentClick(insuranceDoc) }
                    )
                }

                Button(
                    onClick = onAddDocumentClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(28.dp),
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
                        fontWeight = FontWeight.SemiBold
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
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = DocumentColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DocumentFilterPill(
                    text = "All · ${uiState.totalCount}",
                    selected = uiState.selectedTab == DocumentFilterTab.ALL,
                    onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.ALL) }
                )
                DocumentFilterPill(
                    text = "Passport · ${uiState.passportCount}",
                    selected = uiState.selectedTab == DocumentFilterTab.PASSPORT,
                    onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.PASSPORT) }
                )
                DocumentFilterPill(
                    text = "Insurance · ${uiState.insuranceCount}",
                    selected = uiState.selectedTab == DocumentFilterTab.INSURANCE,
                    onClick = { uiState = uiState.copy(selectedTab = DocumentFilterTab.INSURANCE) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                            fontSize = 14.sp,
                            color = DocumentColors.SecondaryText
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredDocuments,
                            key = { if (it.documentId != 0L) it.documentId else it.hashCode() }
                        ) { document ->
                            val needsExtend = document.isExpiredOrEndingBefore(
                                if (document.category == DocumentCategory.INSURANCE) uiState.tripEndIsoDate else null
                            )
                            DocumentCard(
                                document = document,
                                needsExtension = needsExtend,
                                onEdit = { onEditDocumentClick(document) },
                                onDeleteRequest = { documentToDelete = document }
                            )
                        }
                    }
                }
            }
        }
    }

    documentToDelete?.let { doc ->
        DocumentDeleteConfirmationDialog(
            title = doc.displayTitle,
            subtitle = doc.metadataLineText(),
            isDeleting = isDeleting,
            onDismiss = { if (!isDeleting) documentToDelete = null },
            onConfirmDelete = {
                isDeleting = true
                coroutineScope.launch {
                    DocumentRepository.deleteDocument(doc.documentId)
                    isDeleting = false
                    documentToDelete = null
                    refreshDocuments()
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
    val bgColor = if (selected) DocumentColors.TealPrimary else DocumentColors.CardBackground
    val textColor = if (selected) Color.White else DocumentColors.SecondaryText
    val borderColor = if (selected) DocumentColors.TealPrimary else DocumentColors.Border

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun DocumentCard(
    document: TravelDocumentEntity,
    needsExtension: Boolean,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val isInsuranceOrExtend = document.category == DocumentCategory.INSURANCE || needsExtension
    val badgeBg = if (isInsuranceOrExtend) DocumentColors.AmberIconBg else DocumentColors.TealIconBg
    val badgeTint = if (isInsuranceOrExtend) DocumentColors.AmberTint else DocumentColors.TealIconTint
    val subtitleColor = if (isInsuranceOrExtend) DocumentColors.AmberTint else DocumentColors.SecondaryText
    val statusText = if (needsExtension) "Extend" else "Valid"
    val statusColor = if (needsExtension) DocumentColors.AmberTint else DocumentColors.TealIconTint

    val badgeIcon = when (document.category) {
        DocumentCategory.PASSPORT -> Icons.Outlined.Badge
        DocumentCategory.INSURANCE -> Icons.Outlined.VerifiedUser
        DocumentCategory.VISA, DocumentCategory.ARRIVAL_CARDS -> Icons.Outlined.Description
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DocumentColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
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
                        fontWeight = if (isInsuranceOrExtend) FontWeight.Medium else FontWeight.Normal,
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
                            tint = DocumentColors.SecondaryText
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = DocumentColors.DeleteRed) },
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
    insuranceEndDateText: String,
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
                    text = if (insuranceEndDateText.isNotBlank()) {
                        "Insurance ends $insuranceEndDateText"
                    } else {
                        "Insurance coverage ending soon"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = DocumentColors.AmberTint
                )

                Spacer(modifier = Modifier.height(4.dp))

                val bodyMessage = if (tripEndDateText.isNotBlank()) {
                    "Your trip ends $tripEndDateText. Extend coverage before you go."
                } else {
                    "Extend coverage before your trip ends."
                }
                Text(
                    text = bodyMessage,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = DocumentColors.AmberTint.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Review policy",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DocumentColors.AmberTint,
                    modifier = Modifier.clickable(onClick = onReviewPolicyClick)
                )
            }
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
                        border = BorderStroke(1.dp, DocumentColors.Border),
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