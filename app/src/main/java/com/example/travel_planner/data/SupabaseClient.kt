package com.example.travel_planner.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object SupabaseConfig {
    const val SUPABASE_URL = "https://spdswxqtaiddvylqsezw.supabase.co"
    const val SUPABASE_ANON_KEY = "sb_publishable_b2UmOGWS2RkA3BWLoQen5g_-ztsWEYH"
}

object SupabaseProvider {
    @OptIn(SupabaseInternal::class)
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.SUPABASE_URL,
            supabaseKey = SupabaseConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth) {
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
            }
            install(Postgrest)
            install(Storage)
            httpConfig {
                install(HttpTimeout) {
                    requestTimeoutMillis = 60000L
                    connectTimeoutMillis = 60000L
                    socketTimeoutMillis = 60000L
                }
            }
        }
    }
}

object AuthRepository {
    suspend fun loginUser(identifierInput: String, passwordInput: String): Result<Unit> {
        val trimmedInput = identifierInput.trim()
        val password = passwordInput.trim()

        if (trimmedInput.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please fill in both email and password."))
        }

        // Check the 'profiles' table first to verify whether the email or username exists
        val profileResult = runCatching {
            SupabaseProvider.client.postgrest["profiles"]
                .select {
                    filter {
                        if (trimmedInput.contains("@")) {
                            ilike("email", trimmedInput)
                        } else {
                            ilike("username", trimmedInput)
                        }
                    }
                }
                .decodeSingleOrNull<UserProfile>()
        }

        // If the network/database query itself failed, return that error
        val queryError = profileResult.exceptionOrNull()
        if (queryError != null) {
            return Result.failure(queryError)
        }

        // If no matching profile exists, fail specifically with "User not found"
        val matchedProfile = profileResult.getOrNull()
            ?: return Result.failure(IllegalArgumentException("User not found"))

        val targetEmail = matchedProfile.email

        var lastException: Throwable? = null
        for (attempt in 1..2) {
            try {
                SupabaseProvider.client.auth.signInWith(Email) {
                    this.email = targetEmail
                    this.password = password
                }
                return Result.success(Unit)
            } catch (e: AuthRestException) {
                val desc = "${e.description.orEmpty()} ${e.error.orEmpty()} ${e.message.orEmpty()}".lowercase()
                return if (desc.contains("invalid_credentials") || desc.contains("invalid login credentials")) {
                    Result.failure(IllegalArgumentException("Wrong password"))
                } else {
                    Result.failure(e)
                }
            } catch (e: Throwable) {
                lastException = e
                if (attempt < 2) {
                    delay(1500L)
                }
            }
        }
        return Result.failure(lastException ?: Exception("Login failed. Please check your connection."))
    }
}

@Serializable
data class UserProfile(
    @SerialName("id")
    val id: String? = null,
    @SerialName("username")
    val userName: String? = null,
    @SerialName("email")
    val email: String,
    @SerialName("phone_number")
    val phoneNum: String? = null,
    @SerialName("birthday")
    val birthday: String? = null,
    @SerialName("password")
    val password: String? = null
)