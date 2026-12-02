package com.example.travel_planner.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.plugins.HttpTimeout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object SupabaseConfig {
    const val SUPABASE_URL = "https://spdswxqtaiddvylqsezw.supabase.co"
    const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNwZHN3eHF0YWlkZHZ5bHFzZXp3Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTQxOTY3NjQsImV4cCI6MjEwOTc3Mjc2NH0.02jivs1zp3H7pC9VEp4Tx0JEH6Ngkpw9Q17yzUunh5w"
}

object SupabaseProvider {
    @OptIn(SupabaseInternal::class)
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.SUPABASE_URL,
            supabaseKey = SupabaseConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
            httpConfig {
                install(HttpTimeout) {
                    requestTimeoutMillis = 30000L
                    connectTimeoutMillis = 30000L
                    socketTimeoutMillis = 30000L
                }
            }
        }
    }
}

@Serializable
data class UserProfile(
    @SerialName("id")
    val id: String,
    @SerialName("username")
    val userName: String,
    @SerialName("email")
    val email: String,
    @SerialName("phone_number")
    val phoneNum: String? = null,
    @SerialName("birthday")
    val birthday: String? = null,
    @SerialName("password")
    val password: String? = null
)
