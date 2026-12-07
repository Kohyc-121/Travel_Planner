package com.example.travel_planner.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.data.SupabaseProvider
import com.example.travel_planner.data.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Color Tokens matching Image 2
private val ScreenBg = Color(0xFFF3FAFC)
private val TealPrimary = Color(0xFF007E94)
private val TextDark = Color(0xFF1B3B48)
private val TextPlaceholder = Color(0xFF8C98A4)
private val TextSubtle = Color(0xFF5B6E76)
private val FieldBg = Color.White
private val FieldBorder = Color(0xFFE2E8F0)
private val IconTint = Color(0xFF4A5568)

@Composable
fun RegisterScreen(
    onNavigateBackToWelcome: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var usernameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var birthDay by remember { mutableStateOf("") }
    var birthMonth by remember { mutableStateOf("") }
    var birthYear by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }

    var usernameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var birthdayError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }

    // Dropdown menus expanded states
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    val days = remember { (1..31).map { it.toString().padStart(2, '0') } }
    val months = remember { (1..12).map { it.toString().padStart(2, '0') } }
    val years = remember { (1950..2024).reversed().map { it.toString() } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = ScreenBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Optional back button
            IconButton(
                onClick = onNavigateBackToWelcome,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.8f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextDark,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title: Register Account
            Text(
                text = "Register Account",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 1. Username
            Text(
                text = "Username",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = usernameInput,
                onValueChange = {
                    usernameInput = it
                    if (usernameError != null) usernameError = null
                },
                isError = usernameError != null,
                placeholder = { Text("Alice", color = TextPlaceholder, fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Username",
                        tint = IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = FieldBorder,
                    errorBorderColor = Color(0xFFE52E2E),
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    cursorColor = TealPrimary
                ),
                enabled = !isLoading
            )
            usernameError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Email address
            Text(
                text = "Email address",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = emailInput,
                onValueChange = {
                    emailInput = it
                    if (emailError != null) emailError = null
                },
                isError = emailError != null,
                placeholder = { Text("alice.morgan@example.com", color = TextPlaceholder, fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = "Email",
                        tint = IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = FieldBorder,
                    errorBorderColor = Color(0xFFE52E2E),
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    cursorColor = TealPrimary
                ),
                enabled = !isLoading
            )
            emailError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Phone Number
            Text(
                text = "Phone Number",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = phoneInput,
                onValueChange = {
                    phoneInput = it
                    if (phoneError != null) phoneError = null
                },
                isError = phoneError != null,
                placeholder = { Text("0123456789", color = TextPlaceholder, fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Phone",
                        tint = IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = FieldBorder,
                    errorBorderColor = Color(0xFFE52E2E),
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    cursorColor = TealPrimary
                ),
                enabled = !isLoading
            )
            phoneError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. Birthday Dropdowns (DD / MM / YYYY)
            Text(
                text = "Birthday",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // DD Dropdown
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldBg)
                            .border(1.dp, if (birthdayError != null) Color(0xFFE52E2E) else FieldBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                dayExpanded = true
                                if (birthdayError != null) birthdayError = null
                            }
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (birthDay.isNotEmpty()) birthDay else "DD",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (birthDay.isNotEmpty()) TextDark else TextDark.copy(alpha = 0.8f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Day dropdown",
                            tint = TealPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = dayExpanded,
                        onDismissRequest = { dayExpanded = false }
                    ) {
                        days.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d) },
                                onClick = {
                                    birthDay = d
                                    dayExpanded = false
                                    if (birthdayError != null) birthdayError = null
                                }
                            )
                        }
                    }
                }

                // MM Dropdown
                Box(modifier = Modifier.weight(1.1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldBg)
                            .border(1.dp, if (birthdayError != null) Color(0xFFE52E2E) else FieldBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                monthExpanded = true
                                if (birthdayError != null) birthdayError = null
                            }
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (birthMonth.isNotEmpty()) birthMonth else "MM",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (birthMonth.isNotEmpty()) TextDark else TextDark.copy(alpha = 0.8f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Month dropdown",
                            tint = TealPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        months.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    birthMonth = m
                                    monthExpanded = false
                                    if (birthdayError != null) birthdayError = null
                                }
                            )
                        }
                    }
                }

                // YYYY Dropdown
                Box(modifier = Modifier.weight(1.3f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldBg)
                            .border(1.dp, if (birthdayError != null) Color(0xFFE52E2E) else FieldBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                yearExpanded = true
                                if (birthdayError != null) birthdayError = null
                            }
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (birthYear.isNotEmpty()) birthYear else "YYYY",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (birthYear.isNotEmpty()) TextDark else TextDark.copy(alpha = 0.8f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Year dropdown",
                            tint = TealPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = yearExpanded,
                        onDismissRequest = { yearExpanded = false }
                    ) {
                        years.forEach { y ->
                            DropdownMenuItem(
                                text = { Text(y) },
                                onClick = {
                                    birthYear = y
                                    yearExpanded = false
                                    if (birthdayError != null) birthdayError = null
                                }
                            )
                        }
                    }
                }
            }
            birthdayError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Password
            Text(
                text = "Password",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = passwordInput,
                onValueChange = {
                    passwordInput = it
                    if (passwordError != null) passwordError = null
                },
                isError = passwordError != null,
                placeholder = { Text("••••••••••••", color = TextPlaceholder, fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Password",
                        tint = IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle password visibility",
                            tint = IconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = FieldBorder,
                    errorBorderColor = Color(0xFFE52E2E),
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    cursorColor = TealPrimary
                ),
                enabled = !isLoading
            )
            passwordError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 6. Confirm Password
            Text(
                text = "Confirm Password",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = confirmPasswordInput,
                onValueChange = {
                    confirmPasswordInput = it
                    if (confirmPasswordError != null) confirmPasswordError = null
                },
                isError = confirmPasswordError != null,
                placeholder = { Text("••••••••••••", color = TextPlaceholder, fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Confirm password",
                        tint = IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                        Icon(
                            imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle confirm password visibility",
                            tint = IconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = FieldBorder,
                    errorBorderColor = Color(0xFFE52E2E),
                    focusedContainerColor = FieldBg,
                    unfocusedContainerColor = FieldBg,
                    cursorColor = TealPrimary
                ),
                enabled = !isLoading
            )
            confirmPasswordError?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFFE52E2E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp, start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Terms Checkbox Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { termsAccepted = !termsAccepted },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = TealPrimary,
                        checkmarkColor = Color.White,
                        uncheckedColor = Color(0xFFB0C4CE)
                    ),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "By continuing, you agree to our Terms of service\nand Privacy policy.",
                    fontSize = 12.sp,
                    color = TextSubtle,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Register Pill Button
            Button(
                onClick = {
                    val name = usernameInput.trim()
                    val email = emailInput.trim()
                    val password = passwordInput.trim()
                    val confirmPassword = confirmPasswordInput.trim()
                    val formattedBirthday = if (birthYear.isNotEmpty() && birthMonth.isNotEmpty() && birthDay.isNotEmpty()) {
                        "$birthYear-$birthMonth-$birthDay"
                    } else null

                    var hasError = false
                    usernameError = null
                    emailError = null
                    phoneError = null
                    birthdayError = null
                    passwordError = null
                    confirmPasswordError = null

                    if (name.isEmpty()) {
                        usernameError = "Username is required."
                        hasError = true
                    } else if (name.length < 3) {
                        usernameError = "Username must be at least 3 characters."
                        hasError = true
                    }

                    val emailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
                    if (email.isEmpty()) {
                        emailError = "Email address is required."
                        hasError = true
                    } else if (!emailPattern.matches(email)) {
                        emailError = "Please enter a valid email address."
                        hasError = true
                    }

                    if (phoneInput.isNotBlank() && phoneInput.trim().length < 8) {
                        phoneError = "Please enter a valid phone number (at least 8 digits)."
                        hasError = true
                    }

                    if (birthYear.isEmpty() || birthMonth.isEmpty() || birthDay.isEmpty()) {
                        birthdayError = "Please select your complete date of birth."
                        hasError = true
                    }

                    val hasLetter = password.any { it.isLetter() }
                    val hasDigit = password.any { it.isDigit() }
                    val hasSpecial = password.any { !it.isLetterOrDigit() }

                    if (password.isEmpty()) {
                        passwordError = "Password is required."
                        hasError = true
                    } else if (password.length < 8 || !hasLetter || !hasDigit || !hasSpecial) {
                        passwordError = "Password must be at least 8 characters and include letters, numbers, and a special symbol."
                        hasError = true
                    }

                    if (confirmPassword.isEmpty()) {
                        confirmPasswordError = "Please confirm your password."
                        hasError = true
                    } else if (password != confirmPassword) {
                        confirmPasswordError = "Passwords do not match."
                        hasError = true
                    }

                    if (hasError) return@Button

                    if (!termsAccepted) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Please agree to the Terms of service and Privacy policy.")
                        }
                        return@Button
                    }

                    isLoading = true
                    coroutineScope.launch {
                        try {
                            Log.d("Register", "Attempting signup for $email")
                            
                            // Pass user metadata so Supabase triggers can read it
                            val userMetadata = buildJsonObject {
                                put("username", name)
                                put("phone_number", phoneInput.trim())
                                if (formattedBirthday != null) {
                                    put("birthday", formattedBirthday)
                                }
                            }

                            SupabaseProvider.client.auth.signUpWith(Email) {
                                this.email = email
                                this.password = password
                                this.data = userMetadata
                            }

                            val currentUserId = SupabaseProvider.client.auth.currentUserOrNull()?.id
                            if (currentUserId != null) {
                                try {
                                    val profile = UserProfile(
                                        id = currentUserId,
                                        userName = name,
                                        email = email,
                                        phoneNum = phoneInput.trim(),
                                        birthday = formattedBirthday,
                                        password = password
                                    )
                                    // Upsert into profiles (in case trigger already created the row)
                                    SupabaseProvider.client.from("profiles").upsert(profile)
                                } catch (dbEx: Exception) {
                                    Log.e("Register", "Profile insertion note: ${dbEx.message}", dbEx)
                                }
                            }

                            // Sign out immediately so signUp auto-session doesn't log user in directly
                            runCatching {
                                SupabaseProvider.client.auth.signOut()
                            }

                            Toast.makeText(context, "Registration successful! Please log in.", Toast.LENGTH_SHORT).show()
                            onNavigateBackToWelcome()
                        } catch (e: AuthRestException) {
                            Log.e("Register", "AuthRestException: ${e.error} / ${e.description}", e)
                            val desc = (e.description ?: e.error ?: "").lowercase()
                            val msg = if (desc.contains("already registered") || desc.contains("already exists") || desc.contains("user_already_exists")) {
                                "This email is already registered. Please sign in."
                            } else {
                                e.description ?: e.error ?: "Registration failed."
                            }
                            snackbarHostState.showSnackbar(msg)
                        } catch (e: RestException) {
                            Log.e("Register", "RestException: ${e.message}", e)
                            snackbarHostState.showSnackbar(e.message ?: "Server error during registration.")
                        } catch (e: HttpRequestException) {
                            Log.e("Register", "HttpRequestException: ${e.message}", e)
                            val causeMsg = e.cause?.localizedMessage ?: e.localizedMessage
                            if (causeMsg?.contains("Unable to resolve host", ignoreCase = true) == true ||
                                causeMsg?.contains("ConnectException", ignoreCase = true) == true) {
                                snackbarHostState.showSnackbar("Cannot connect to server. Check your internet connection.")
                            } else if (causeMsg?.contains("timeout", ignoreCase = true) == true) {
                                snackbarHostState.showSnackbar("Connection timed out. Please try again.")
                            } else {
                                snackbarHostState.showSnackbar(causeMsg ?: "Network error. Please try again.")
                            }
                        } catch (e: Exception) {
                            Log.e("Register", "Generic Exception: ${e.message}", e)
                            snackbarHostState.showSnackbar(e.localizedMessage ?: "Registration failed.")
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    disabledContainerColor = TealPrimary.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Register",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Bottom link to log in
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account? ",
                    color = TextSubtle,
                    fontSize = 14.sp
                )
                Text(
                    text = "Login",
                    color = TealPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
