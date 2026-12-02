package com.example.travel_planner.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.data.SupabaseProvider
import com.example.travel_planner.data.UserProfile
import com.example.travel_planner.ui.theme.Travel_PlannerTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

private object ProfileColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFD9EFF4)
    val AvatarBg = Color(0xFFDCE4E6)
    val TitleDark = Color(0xFF1A333A)
    val TealAccent = Color(0xFF0D8596)
    val FieldBg = Color.White
    val IconMuted = Color(0xFF5A6B70)
    val LogoutRed = Color(0xFFD92D20)
}

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isLoading by remember { mutableStateOf(true) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isUpdatingPassword by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }

    var userId by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var birthDay by remember { mutableStateOf("") }
    var birthMonth by remember { mutableStateOf("") }
    var birthYear by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf<String?>(null) }

    var passwordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isUploadingAvatar by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                isUploadingAvatar = true
                try {
                    val uid = userId.ifBlank {
                        SupabaseProvider.client.auth.currentUserOrNull()?.id.orEmpty()
                    }
                    val result = withContext(Dispatchers.IO) {
                        readAndCompressAvatar(context, uri)
                    }
                    if (result == null) {
                        snackbarHostState.showSnackbar("Unable to read selected image.")
                        return@launch
                    }
                    val (bitmap, bytes) = result
                    if (uid.isBlank()) {
                        snackbarHostState.showSnackbar("Not signed in. Cannot upload head portrait.")
                        return@launch
                    }

                    SupabaseProvider.client.storage
                        .from("head_portrait")
                        .upload(path = "$uid/avatar.jpg", data = bytes) {
                            upsert = true
                            contentType = ContentType.Image.JPEG
                        }

                    withContext(Dispatchers.IO) {
                        FileOutputStream(avatarFile(context, uid)).use { it.write(bytes) }
                    }
                    avatarBitmap = bitmap
                    Toast.makeText(context, "Head portrait saved", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e("ProfileScreen", "Avatar upload failed", e)
                    snackbarHostState.showSnackbar(
                        "Upload failed: ${e.localizedMessage ?: e.message ?: "Unknown error"}"
                    )
                } finally {
                    isUploadingAvatar = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val currentUser = SupabaseProvider.client.auth.currentUserOrNull()
            if (currentUser != null) {
                userId = currentUser.id
                avatarBitmap = loadSavedAvatar(context, currentUser.id)
                email = currentUser.email.orEmpty()
                val metadata = currentUser.userMetadata
                val metaName = metadata?.get("username")?.jsonPrimitive?.contentOrNull.orEmpty()
                val metaPhone = metadata?.get("phone_number")?.jsonPrimitive?.contentOrNull.orEmpty()
                val metaBirthday = metadata?.get("birthday")?.jsonPrimitive?.contentOrNull.orEmpty()

                val profile = try {
                    SupabaseProvider.client.from("profiles")
                        .select { filter { eq("id", currentUser.id) } }
                        .decodeSingleOrNull<UserProfile>()
                } catch (_: Exception) {
                    null
                }

                username = profile?.userName?.takeIf { it.isNotBlank() }
                    ?: metaName.ifBlank { email.substringBefore("@").ifBlank { "Traveler" } }
                phone = profile?.phoneNum?.takeIf { it.isNotBlank() } ?: metaPhone
                email = profile?.email?.takeIf { it.isNotBlank() } ?: email
                currentPassword = profile?.password
                val rawBirthday = profile?.birthday?.takeIf { it.isNotBlank() } ?: metaBirthday
                val parts = parseBirthdayParts(rawBirthday)
                birthYear = parts.first
                birthMonth = parts.second
                birthDay = parts.third

                // Fetch latest head portrait from Supabase Storage ("head_portrait")
                try {
                    val bytes = SupabaseProvider.client.storage
                        .from("head_portrait")
                        .downloadAuthenticated("${currentUser.id}/avatar.jpg")
                    val remoteBitmap = withContext(Dispatchers.IO) {
                        FileOutputStream(avatarFile(context, currentUser.id)).use { it.write(bytes) }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }
                    if (remoteBitmap != null) {
                        avatarBitmap = remoteBitmap
                    }
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    ProfileContent(
        snackbarHostState = snackbarHostState,
        isLoading = isLoading,
        isEditing = isEditing,
        isSavingProfile = isSavingProfile,
        isUpdatingPassword = isUpdatingPassword,
        username = username,
        phone = phone,
        email = email,
        birthDay = birthDay,
        birthMonth = birthMonth,
        birthYear = birthYear,
        avatarBitmap = avatarBitmap,
        isUploadingAvatar = isUploadingAvatar,
        passwordInput = passwordInput,
        confirmPasswordInput = confirmPasswordInput,
        onAvatarClick = { imagePickerLauncher.launch("image/*") },
        onUsernameChange = { username = it },
        onPhoneChange = { phone = it },
        onBirthDayChange = {
            isEditing = true
            birthDay = it
        },
        onBirthMonthChange = {
            isEditing = true
            birthMonth = it
        },
        onBirthYearChange = {
            isEditing = true
            birthYear = it
        },
        onPasswordChange = { passwordInput = it },
        onConfirmPasswordChange = { confirmPasswordInput = it },
        onNavigateBack = onNavigateBack,
        onToggleEdit = {
            if (!isEditing) {
                isEditing = true
            } else {
                if (username.isBlank()) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Name cannot be empty.")
                    }
                    return@ProfileContent
                }
                val formattedBirthday = if (
                    birthYear.isNotBlank() && birthMonth.isNotBlank() && birthDay.isNotBlank()
                ) {
                    "$birthYear-$birthMonth-$birthDay"
                } else {
                    null
                }
                isSavingProfile = true
                coroutineScope.launch {
                    try {
                        if (userId.isNotBlank()) {
                            val updatedProfile = UserProfile(
                                id = userId,
                                userName = username.trim(),
                                email = email.trim(),
                                phoneNum = phone.trim().ifBlank { null },
                                birthday = formattedBirthday,
                                password = currentPassword
                            )
                            SupabaseProvider.client.from("profiles").upsert(updatedProfile)
                            SupabaseProvider.client.auth.updateUser {
                                data = buildJsonObject {
                                    put("username", username.trim())
                                    put("phone_number", phone.trim())
                                    if (formattedBirthday != null) {
                                        put("birthday", formattedBirthday)
                                    }
                                }
                            }
                        }
                        isEditing = false
                        Toast.makeText(context, "Profile updated", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            e.localizedMessage ?: "Failed to update profile."
                        )
                    } finally {
                        isSavingProfile = false
                    }
                }
            }
        },
        onUpdatePassword = {
            if (passwordInput.length < 6) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Password must be at least 6 characters.")
                }
                return@ProfileContent
            }
            if (passwordInput != confirmPasswordInput) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Passwords do not match.")
                }
                return@ProfileContent
            }
            isUpdatingPassword = true
            coroutineScope.launch {
                try {
                    SupabaseProvider.client.auth.updateUser {
                        password = passwordInput
                    }
                    if (userId.isNotBlank()) {
                        SupabaseProvider.client.from("profiles").update(
                            {
                                set("password", passwordInput)
                            }
                        ) {
                            filter {
                                eq("id", userId)
                            }
                        }
                    }
                    currentPassword = passwordInput
                    passwordInput = ""
                    confirmPasswordInput = ""
                    Toast.makeText(context, "Password updated successfully", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        e.localizedMessage ?: "Failed to update password."
                    )
                } finally {
                    isUpdatingPassword = false
                }
            }
        },
        onSignOut = {
            coroutineScope.launch {
                try {
                    SupabaseProvider.client.auth.signOut()
                } catch (_: Exception) {
                }
                onSignOut()
            }
        }
    )
}

@Composable
private fun ProfileContent(
    snackbarHostState: SnackbarHostState,
    isLoading: Boolean,
    isEditing: Boolean,
    isSavingProfile: Boolean,
    isUpdatingPassword: Boolean,
    username: String,
    phone: String,
    email: String,
    birthDay: String,
    birthMonth: String,
    birthYear: String,
    avatarBitmap: ImageBitmap?,
    isUploadingAvatar: Boolean,
    passwordInput: String,
    confirmPasswordInput: String,
    onAvatarClick: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onBirthDayChange: (String) -> Unit,
    onBirthMonthChange: (String) -> Unit,
    onBirthYearChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onToggleEdit: () -> Unit,
    onUpdatePassword: () -> Unit,
    onSignOut: () -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val days = remember { (1..31).map { it.toString().padStart(2, '0') } }
    val months = remember { (1..12).map { it.toString().padStart(2, '0') } }
    val years = remember { (1950..2024).reversed().map { it.toString() } }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    }
                ) {
                    Text("Log Out", color = ProfileColors.LogoutRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = ProfileColors.ScreenBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar with back button and title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ProfileColors.TitleDark
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Profile Information",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileColors.TitleDark
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ProfileColors.TealAccent)
                }
            } else {
                // Card 1: Profile Information
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfileColors.CardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        // Top-right edit / save button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = onToggleEdit,
                                enabled = !isSavingProfile,
                                modifier = Modifier.size(28.dp)
                            ) {
                                if (isSavingProfile) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ProfileColors.TealAccent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isEditing) Icons.Outlined.Check else Icons.Outlined.Edit,
                                        contentDescription = if (isEditing) "Save Profile" else "Edit Profile",
                                        tint = ProfileColors.TealAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Avatar + Name / Phone / Email
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clickable(enabled = !isUploadingAvatar, onClick = onAvatarClick)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(ProfileColors.AvatarBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isUploadingAvatar) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = ProfileColors.TealAccent,
                                            strokeWidth = 2.5.dp
                                        )
                                    } else if (avatarBitmap != null) {
                                        Image(
                                            bitmap = avatarBitmap,
                                            contentDescription = "Profile Avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = "Profile Avatar",
                                            tint = Color.White,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(ProfileColors.TealAccent)
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = "Change profile picture",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                if (isEditing) {
                                    InlineEditableText(
                                        value = username,
                                        onValueChange = onUsernameChange,
                                        placeholder = "Name",
                                        textStyle = TextStyle(
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ProfileColors.TealAccent
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    InlineEditableText(
                                        value = phone,
                                        onValueChange = onPhoneChange,
                                        placeholder = "Phone number",
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = ProfileColors.TealAccent
                                        )
                                    )
                                } else {
                                    Text(
                                        text = username.ifBlank { "Traveler" },
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ProfileColors.TealAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = phone.ifBlank { "No phone number" },
                                        fontSize = 14.sp,
                                        color = ProfileColors.TealAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = email.ifBlank { "No email" },
                                    fontSize = 13.sp,
                                    color = ProfileColors.TealAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Birth of day (single row with DD / MM / YYYY dropdowns)
                        Text(
                            text = "Birth of day",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ProfileColors.TealAccent,
                            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BirthdayDropdownPill(
                                value = birthDay,
                                placeholder = "DD",
                                options = days,
                                contentDescription = "Select birth day",
                                onOptionSelected = onBirthDayChange,
                                modifier = Modifier.weight(1f)
                            )
                            BirthdayDropdownPill(
                                value = birthMonth,
                                placeholder = "MM",
                                options = months,
                                contentDescription = "Select birth month",
                                onOptionSelected = onBirthMonthChange,
                                modifier = Modifier.weight(1f)
                            )
                            BirthdayDropdownPill(
                                value = birthYear,
                                placeholder = "YYYY",
                                options = years,
                                contentDescription = "Select birth year",
                                onOptionSelected = onBirthYearChange,
                                modifier = Modifier.weight(1.25f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Card 2: Change Password
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfileColors.CardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "Change Password",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProfileColors.TealAccent
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        PasswordPillField(
                            label = "Password",
                            value = passwordInput,
                            onValueChange = onPasswordChange,
                            isVisible = showPassword,
                            onToggleVisibility = { showPassword = !showPassword }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        PasswordPillField(
                            label = "Confirm Password",
                            value = confirmPasswordInput,
                            onValueChange = onConfirmPasswordChange,
                            isVisible = showConfirmPassword,
                            onToggleVisibility = { showConfirmPassword = !showConfirmPassword }
                        )

                        if (passwordInput.isNotEmpty() || confirmPasswordInput.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onUpdatePassword,
                                enabled = !isUpdatingPassword,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ProfileColors.TealAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                if (isUpdatingPassword) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Update Password",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Bottom LogOut button
                Button(
                    onClick = { showLogoutDialog = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ProfileColors.LogoutRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "LogOut",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InlineEditableText(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ProfileColors.FieldBg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = textStyle.copy(color = textStyle.color.copy(alpha = 0.45f))
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(ProfileColors.TealAccent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BirthdayDropdownPill(
    value: String,
    placeholder: String,
    options: List<String>,
    contentDescription: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(50))
                .background(ProfileColors.FieldBg)
                .clickable { expanded = true }
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontSize = 13.sp,
                color = if (value.isBlank()) {
                    ProfileColors.TealAccent.copy(alpha = 0.5f)
                } else {
                    ProfileColors.TealAccent
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = contentDescription,
                tint = ProfileColors.TealAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PasswordPillField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = ProfileColors.TitleDark,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(50))
                .background(ProfileColors.FieldBg)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = ProfileColors.IconMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "••••••••••••",
                        fontSize = 14.sp,
                        color = ProfileColors.TitleDark.copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = ProfileColors.TitleDark
                    ),
                    cursorBrush = SolidColor(ProfileColors.TealAccent),
                    visualTransformation = if (isVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = if (isVisible) "Hide password" else "Show password",
                    tint = ProfileColors.IconMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun avatarFile(context: Context, userId: String): File =
    File(context.filesDir, "avatar_${userId.ifBlank { "default" }}.jpg")

private fun loadSavedAvatar(context: Context, userId: String): ImageBitmap? {
    val file = avatarFile(context, userId)
    if (!file.exists()) return null
    return try {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun readAndCompressAvatar(context: Context, uri: Uri): Pair<ImageBitmap, ByteArray>? {
    return try {
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        bitmap.asImageBitmap() to output.toByteArray()
    } catch (_: Exception) {
        null
    }
}

private fun parseBirthdayParts(raw: String): Triple<String, String, String> {
    val parts = raw.trim().split("-")
    if (parts.size != 3) return Triple("", "", "")
    val year = parts[0].takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
    val month = parts[1].toIntOrNull()?.toString()?.padStart(2, '0').orEmpty()
    val day = parts[2].toIntOrNull()?.toString()?.padStart(2, '0').orEmpty()
    return Triple(year, month, day)
}

@Preview(showBackground = true)
@Composable
private fun ProfilePreview() {
    Travel_PlannerTheme {
        ProfileContent(
            snackbarHostState = remember { SnackbarHostState() },
            isLoading = false,
            isEditing = false,
            isSavingProfile = false,
            isUpdatingPassword = false,
            username = "Alice",
            phone = "012-345678912",
            email = "alice.morgan@example.com",
            birthDay = "01",
            birthMonth = "04",
            birthYear = "2000",
            avatarBitmap = null,
            isUploadingAvatar = false,
            passwordInput = "",
            confirmPasswordInput = "",
            onAvatarClick = {},
            onUsernameChange = {},
            onPhoneChange = {},
            onBirthDayChange = {},
            onBirthMonthChange = {},
            onBirthYearChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onNavigateBack = {},
            onToggleEdit = {},
            onUpdatePassword = {},
            onSignOut = {}
        )
    }
}
