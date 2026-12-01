package com.example.travel_planner.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.R
import com.example.travel_planner.data.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.launch

// Color Palette
private val TealPrimary = Color(0xFF007E94) // Deep Teal button & accents
private val TealLightLink = Color(0xFF38B2AC) // Bright teal for links on dark background
private val TextWhite = Color.White
private val TextWhiteSubtle = Color.White.copy(alpha = 0.85f)
private val FieldBg = Color.White
private val FieldBorder = Color(0xFFE2E8F0)
private val IconTint = Color(0xFF4A5568)

@Composable
fun LoginScreen(
    onNavigateBackToWelcome: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { _ ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Full-screen background image
            Image(
                painter = painterResource(id = R.drawable.welcome_bg),
                contentDescription = "Scenic Travel Background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // 2. Dark semi-transparent overlay for enhanced contrast and readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            )

            // 3. Main Content Area
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Top Header Row: Back button & Vacapal brand + Slogan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateBackToWelcome,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "Vacapal",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = TextWhite
                        )
                    }

                    Text(
                        text = "TRAVEL WELL. PLAN LESS.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite.copy(alpha = 0.85f),
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(64.dp))

                // Hero Headline
                Text(
                    text = "Your next chapter\nstarts here.",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    lineHeight = 42.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Subtitle
                Text(
                    text = "Sign in to keep every little plan together.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextWhiteSubtle
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Label: Email address
                Text(
                    text = "Email address",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    placeholder = {
                        Text(
                            text = "alex.morgan@example.com",
                            color = Color(0xFF8C98A4),
                            fontSize = 15.sp
                        )
                    },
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
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = FieldBg,
                        unfocusedContainerColor = FieldBg,
                        cursorColor = TealPrimary
                    ),
                    enabled = !isLoading
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Label: Password
                Text(
                    text = "Password",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    placeholder = {
                        Text(
                            text = "••••••••••••",
                            color = Color(0xFF8C98A4),
                            fontSize = 15.sp
                        )
                    },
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
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = FieldBg,
                        unfocusedContainerColor = FieldBg,
                        cursorColor = TealPrimary
                    ),
                    enabled = !isLoading
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Sign in Pill Button with Right Arrow
                Button(
                    onClick = {
                        val email = emailInput.trim()
                        val password = passwordInput.trim()

                        if (email.isEmpty() || password.isEmpty()) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Please fill in both email and password.")
                            }
                            return@Button
                        }

                        isLoading = true
                        coroutineScope.launch {
                            try {
                                SupabaseProvider.client.auth.signInWith(Email) {
                                    this.email = email
                                    this.password = password
                                }
                                Toast.makeText(context, "Logged in successfully!", Toast.LENGTH_SHORT).show()
                                onNavigateToDashboard()
                            } catch (e: AuthRestException) {
                                Log.e("Login", "AuthRestException: ${e.error} / ${e.description}", e)
                                val msg = e.description ?: e.error ?: "Invalid credentials."
                                snackbarHostState.showSnackbar(msg)
                            } catch (e: RestException) {
                                Log.e("Login", "RestException: ${e.message}", e)
                                snackbarHostState.showSnackbar(e.message ?: "Server error during login.")
                            } catch (e: HttpRequestException) {
                                Log.e("Login", "HttpRequestException: ${e.message}", e)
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
                                Log.e("Login", "Generic Exception: ${e.message}", e)
                                snackbarHostState.showSnackbar(e.localizedMessage ?: "Login failed. Check your credentials.")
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
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign in",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Sign in arrow",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                                    .size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // New to roam? Create an account.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New to roam? ",
                        color = TextWhiteSubtle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Create an account.",
                        color = TealLightLink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onNavigateToRegister() }
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                // Bottom Disclaimer
                Text(
                    text = "By continuing, you agree to our Terms of service\nand Privacy policy",
                    color = TextWhite.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                )
            }
        }
    }
}
