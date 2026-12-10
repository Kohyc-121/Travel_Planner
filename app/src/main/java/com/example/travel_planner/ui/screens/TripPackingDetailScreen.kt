package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.PackingFilterTab
import com.example.travel_planner.data.PackingItem
import com.example.travel_planner.data.PackingRepository
import com.example.travel_planner.data.TripDateUtils
import com.example.travel_planner.data.TripEntity
import kotlinx.coroutines.launch

private val ScreenBackground = Color(0xFFF3FAFC)
private val TealPrimary = Color(0xFF007E94) // Deep Teal
private val TextDark = Color(0xFF1B3B48)
private val TextMuted = Color(0xFF8C98A4)
private val CardBackground = Color.White
private val FieldBorder = Color(0xFFDCE6EB)

@Composable
fun TripPackingDetailScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var trip by remember { mutableStateOf<TripEntity?>(null) }
    var items by remember { mutableStateOf<List<PackingItem>>(emptyList()) }
    var selectedTab by remember { mutableStateOf(PackingFilterTab.ALL) }

    // Dialog & Options states
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PackingItem?>(null) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<PackingItem?>(null) }
    var isDeletingItem by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    // Load trip & packing items
    LaunchedEffect(tripId) {
        isLoading = true
        trip = DashboardRepository.getTripById(tripId)
        val loaded = PackingRepository.loadPackingItems(tripId)
        items = loaded
        isLoading = false
    }

    val totalItems = items.size
    val packedCount = items.count { it.isPacked }
    val toPackCount = totalItems - packedCount
    val progress = if (totalItems > 0) packedCount.toFloat() / totalItems else 0f

    val displayedItems = when (selectedTab) {
        PackingFilterTab.ALL -> items
        PackingFilterTab.TO_PACK -> items.filter { !it.isPacked }
        PackingFilterTab.PACKED -> items.filter { it.isPacked }
    }

    val tripLocation = trip?.location ?: "Penang"
    val tripDateRange = if (trip != null) TripDateUtils.formatDateRange(trip!!.startDate, trip!!.endDate) else "Apr 12–17"

    Scaffold(
        containerColor = ScreenBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextDark,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Top right 3-dots menu for deleting the entire packing list/trip items
                Box {
                    IconButton(onClick = { showTopMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Page Options",
                            tint = TextDark,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showTopMenu,
                        onDismissRequest = { showTopMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Clear all packing items", color = Color(0xFFD32F2F)) },
                            onClick = {
                                showTopMenu = false
                                showDeleteConfirmDialog = true
                            }
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Floating pill button at bottom: "+ Add packing item"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add packing item",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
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
            // Title: Pack light. Go far.
            Text(
                text = "Pack light. Go far.",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle: Location · Dates
            Text(
                text = "$tripLocation  ·  $tripDateRange",
                fontSize = 15.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Teal Progress Banner Card (matching Image 2)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = TealPrimary
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = "$packedCount of $totalItems packed",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Almost there. Your future self says thanks.",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Filter Tabs: [All items] [To pack · X] [Packed · Y]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterTabChip(
                    text = "All items",
                    isSelected = selectedTab == PackingFilterTab.ALL,
                    onClick = { selectedTab = PackingFilterTab.ALL },
                    modifier = Modifier.weight(1f)
                )
                FilterTabChip(
                    text = "To pack · $toPackCount",
                    isSelected = selectedTab == PackingFilterTab.TO_PACK,
                    onClick = { selectedTab = PackingFilterTab.TO_PACK },
                    modifier = Modifier.weight(1.1f)
                )
                FilterTabChip(
                    text = "Packed · $packedCount",
                    isSelected = selectedTab == PackingFilterTab.PACKED,
                    onClick = { selectedTab = PackingFilterTab.PACKED },
                    modifier = Modifier.weight(1.1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section Header: "Essentials   2 of 4 packed"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Essentials",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "$packedCount of $totalItems packed",
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Packing Items List
            if (displayedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No packing items here.",
                        color = TextMuted,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(displayedItems, key = { it.id }) { item ->
                        PackingItemRow(
                            item = item,
                            onToggle = { isChecked ->
                                items = items.map {
                                    if (it.id == item.id) it.copy(isPacked = isChecked) else it
                                }
                                coroutineScope.launch {
                                    PackingRepository.toggleItemPacked(item.id, isChecked)
                                }
                            },
                            onEdit = {
                                editingItem = item
                            },
                            onDelete = {
                                itemToDelete = item
                            }
                        )
                    }
                }
            }
        }
    }

    // Add Item Dialog
    if (showAddDialog) {
        PackingItemDialog(
            title = "Add Item",
            initialName = "",
            initialBagType = "Luggage",
            initialDescription = "",
            confirmButtonText = "Add",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, bagType, desc ->
                val newItem = PackingItem(
                    id = System.currentTimeMillis().toString(),
                    tripId = tripId,
                    itemName = name,
                    isPacked = false,
                    bagType = bagType,
                    description = desc
                )
                items = items + newItem
                showAddDialog = false
                coroutineScope.launch {
                    PackingRepository.addPackingItem(tripId, name, bagType, desc)
                }
            }
        )
    }

    // Edit Item Dialog
    editingItem?.let { itemToEdit ->
        PackingItemDialog(
            title = "Edit Item",
            initialName = itemToEdit.itemName,
            initialBagType = itemToEdit.bagType,
            initialDescription = itemToEdit.description ?: "",
            confirmButtonText = "Save",
            onDismiss = { editingItem = null },
            onConfirm = { updatedName, updatedBagType, updatedDesc ->
                items = items.map {
                    if (it.id == itemToEdit.id) {
                        it.copy(
                            itemName = updatedName,
                            bagType = updatedBagType,
                            description = updatedDesc
                        )
                    } else it
                }
                editingItem = null
                coroutineScope.launch {
                    PackingRepository.updatePackingItem(
                        itemId = itemToEdit.id,
                        name = updatedName,
                        bagType = updatedBagType,
                        description = updatedDesc
                    )
                }
            }
        )
    }

    itemToDelete?.let { item ->
        PackingItemDeleteConfirmationDialog(
            itemName = item.itemName,
            isDeleting = isDeletingItem,
            onDismiss = { if (!isDeletingItem) itemToDelete = null },
            onConfirmDelete = {
                isDeletingItem = true
                coroutineScope.launch {
                    val targetId = item.id
                    PackingRepository.deletePackingItem(targetId)
                    isDeletingItem = false
                    itemToDelete = null
                    items = items.filter { it.id != targetId }
                    Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Clear / Delete All Dialog Confirmation
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Clear Packing List", fontWeight = FontWeight.Bold, color = TextDark) },
            text = { Text("Are you sure you want to delete all packing items for this trip?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        items = emptyList()
                        showDeleteConfirmDialog = false
                        coroutineScope.launch {
                            PackingRepository.deleteAllPackingItemsForTrip(tripId)
                        }
                    }
                ) {
                    Text("Delete All", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun FilterTabChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) TealPrimary else CardBackground,
        border = if (!isSelected) ButtonDefaults.outlinedButtonBorder(true) else null
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isSelected) Color.White else TextDark,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun PackingItemRow(
    item: PackingItem,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardBackground,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (item.isPacked) TealPrimary else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (item.isPacked) TealPrimary else FieldBorder,
                        RoundedCornerShape(6.dp)
                    )
                    .clickable { onToggle(!item.isPacked) },
                contentAlignment = Alignment.Center
            ) {
                if (item.isPacked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Checked",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Details - clicking on text opens edit dialog
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onEdit() }
            ) {
                Text(
                    text = item.itemName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isPacked) TextMuted else TextDark,
                    textDecoration = if (item.isPacked) TextDecoration.LineThrough else TextDecoration.None
                )
                Spacer(modifier = Modifier.height(2.dp))
                val detailText = listOfNotNull(item.bagType, item.description).joinToString("  ·  ")
                Text(
                    text = detailText,
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }

            // Options menu (Three dots): Delete only
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Item Options",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Medium) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

// Reusable Add / Edit Dialog
@Composable
fun PackingItemDialog(
    title: String,
    initialName: String,
    initialBagType: String,
    initialDescription: String,
    confirmButtonText: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, bagType: String, desc: String?) -> Unit
) {
    var itemName by remember { mutableStateOf(initialName) }
    var isLuggage by remember { mutableStateOf(initialBagType.equals("Luggage", ignoreCase = true)) }
    var isCarryOn by remember { mutableStateOf(!isLuggage) }
    var description by remember { mutableStateOf(initialDescription) }
    var itemNameError by remember { mutableStateOf<String?>(null) }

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
                    .padding(24.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Header
                Text(
                    text = title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Label: Item Name
                Text(
                    text = "Item Name",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        if (itemNameError != null) itemNameError = null
                    },
                    isError = itemNameError != null,
                    placeholder = { Text("Enter item name", color = TextMuted, fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = FieldBorder,
                        errorBorderColor = Color(0xFFE52E2E),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
                itemNameError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bag Type Checkboxes: [✓] Luggage   [ ] Carry-on
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Luggage Checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            isLuggage = true
                            isCarryOn = false
                        }
                    ) {
                        Checkbox(
                            checked = isLuggage,
                            onCheckedChange = {
                                isLuggage = it
                                if (it) isCarryOn = false
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = TealPrimary,
                                checkmarkColor = Color.White,
                                uncheckedColor = FieldBorder
                            ),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Luggage",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }

                    Spacer(modifier = Modifier.width(28.dp))

                    // Carry-on Checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            isCarryOn = true
                            isLuggage = false
                        }
                    ) {
                        Checkbox(
                            checked = isCarryOn,
                            onCheckedChange = {
                                isCarryOn = it
                                if (it) isLuggage = false
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = TealPrimary,
                                checkmarkColor = Color.White,
                                uncheckedColor = FieldBorder
                            ),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Carry-on",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Label: Description
                Text(
                    text = "Description",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("e.g. 2 sets, pack in carry-on bag", color = TextMuted, fontSize = 14.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = FieldBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Action Pill Button
                Button(
                    onClick = {
                        if (itemName.isBlank()) {
                            itemNameError = "Item name is required."
                        } else {
                            val bagType = if (isLuggage) "Luggage" else "Carry-on"
                            onConfirm(itemName.trim(), bagType, description.trim().takeIf { it.isNotEmpty() })
                        }
                    },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = confirmButtonText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Cancel Link
                Text(
                    text = "cancel",
                    color = TextDark,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(onClick = onDismiss)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun PackingItemDeleteConfirmationDialog(
    itemName: String,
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
                        text = "Delete Packing Item?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF3F4F6),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = itemName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "This permanently removes this item from your trip packing list.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextMuted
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
                        border = BorderStroke(1.dp, FieldBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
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
