package com.example.travel_planner.data

import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------- Document Categories & Filter Tabs ----------

enum class DocumentCategory(val dbValue: String, val label: String) {
    PASSPORT("Passport", "Passport"),
    INSURANCE("Insurance", "Insurance"),
    VISA("Visa", "Visa"),
    ARRIVAL_CARDS("Arrival Cards", "Arrival Cards");

    companion object {
        val allOptions: List<DocumentCategory> = listOf(
            PASSPORT,
            INSURANCE,
            VISA,
            ARRIVAL_CARDS
        )

        fun fromDb(value: String?): DocumentCategory {
            return when (value?.trim()?.lowercase().orEmpty()) {
                "passport", "passports" -> PASSPORT
                "insurance", "travel insurance", "policy" -> INSURANCE
                "visa", "visas" -> VISA
                "arrival cards", "arrival card", "arrival_cards" -> ARRIVAL_CARDS
                else -> PASSPORT
            }
        }
    }
}

enum class DocumentFilterTab(val label: String) {
    ALL("All"),
    PASSPORT("Passport"),
    INSURANCE("Insurance"),
    VISA("Visa"),
    ARRIVAL_CARDS("Arrival Cards")
}

// ---------- Supabase Table Entities ----------

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TravelDocumentEntity(
    @SerialName("documentId")
    @JsonNames("document_id", "id")
    val documentId: Long = 0L,

    @SerialName("userId")
    @JsonNames("user_id")
    val userId: String = "",

    @SerialName("documentType")
    @JsonNames("document_type", "type")
    val documentType: String = "Passport",

    @SerialName("documentNo")
    @JsonNames("document_no")
    val documentNo: String = "",

    @SerialName("issueDate")
    @JsonNames("issue_date")
    val issueDate: String = "",

    @SerialName("expiryDate")
    @JsonNames("expiry_date")
    val expiryDate: String = ""
) {
    val category: DocumentCategory
        get() = DocumentCategory.fromDb(documentType)

    val displayTitle: String
        get() = when (category) {
            DocumentCategory.INSURANCE -> "Travel insurance"
            else -> category.label
        }

    fun isExpiredOrEndingBefore(cutoffIsoDate: String?): Boolean {
        val cleanExpiry = expiryDate.trim().take(10)
        if (cleanExpiry.isBlank()) return false
        val todayIso = DocumentUtils.todayIsoDate()
        if (cleanExpiry < todayIso) return true
        if (!cutoffIsoDate.isNullOrBlank() && cleanExpiry < cutoffIsoDate.trim().take(10)) {
            return true
        }
        return false
    }

    fun subtitleText(): String {
        return if (category == DocumentCategory.INSURANCE && issueDate.isNotBlank() && expiryDate.isNotBlank()) {
            val range = TripDateUtils.formatDateRange(issueDate, expiryDate)
            "Coverage $range"
        } else if (expiryDate.isNotBlank()) {
            "Expires ${DocumentUtils.formatLongDate(expiryDate)}"
        } else {
            "No expiry date"
        }
    }

    fun metadataLineText(): String {
        val docNoPart = documentNo.trim().ifBlank { "-" }
        val issuedPart = if (issueDate.isNotBlank()) {
            "Issued ${DocumentUtils.formatShortDate(issueDate)}"
        } else {
            ""
        }
        return if (issuedPart.isNotBlank()) {
            "No. $docNoPart  ·  $issuedPart"
        } else {
            "No. $docNoPart"
        }
    }
}

@Serializable
data class TravelDocumentRequest(
    @SerialName("userId") val userId: String,
    @SerialName("documentType") val documentType: String,
    @SerialName("documentNo") val documentNo: String,
    @SerialName("issueDate") val issueDate: String,
    @SerialName("expiryDate") val expiryDate: String
)

// ---------- UI State Model ----------

data class DocumentsUiState(
    val documents: List<TravelDocumentEntity> = emptyList(),
    val selectedTab: DocumentFilterTab = DocumentFilterTab.ALL,
    val expiringInsuranceDoc: TravelDocumentEntity? = null,
    val tripEndIsoDate: String = "",
    val tripEndDateText: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val totalCount: Int get() = documents.size
    val passportCount: Int get() = documents.count { it.category == DocumentCategory.PASSPORT }
    val insuranceCount: Int get() = documents.count { it.category == DocumentCategory.INSURANCE }
    val visaCount: Int get() = documents.count { it.category == DocumentCategory.VISA }
    val arrivalCardsCount: Int get() = documents.count { it.category == DocumentCategory.ARRIVAL_CARDS }

    val filteredDocuments: List<TravelDocumentEntity>
        get() = when (selectedTab) {
            DocumentFilterTab.ALL -> documents
            DocumentFilterTab.PASSPORT -> documents.filter { it.category == DocumentCategory.PASSPORT }
            DocumentFilterTab.INSURANCE -> documents.filter { it.category == DocumentCategory.INSURANCE }
            DocumentFilterTab.VISA -> documents.filter { it.category == DocumentCategory.VISA }
            DocumentFilterTab.ARRIVAL_CARDS -> documents.filter { it.category == DocumentCategory.ARRIVAL_CARDS }
        }
}

// ---------- Date & Validation Helpers ----------

object DocumentUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val longDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val shortDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun todayIsoDate(): String = isoFormat.format(Date())

    fun formatLongDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        val clean = isoDate.trim().take(10)
        return runCatching {
            val date = isoFormat.parse(clean) ?: return clean
            longDateFormat.format(date)
        }.getOrDefault(clean)
    }

    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        val clean = isoDate.trim().take(10)
        return runCatching {
            val date = isoFormat.parse(clean) ?: return clean
            shortDateFormat.format(date)
        }.getOrDefault(clean)
    }

    fun isExpiryAfterIssue(issueIso: String, expiryIso: String): Boolean {
        val cleanIssue = issueIso.trim().take(10)
        val cleanExpiry = expiryIso.trim().take(10)
        if (cleanIssue.isBlank() || cleanExpiry.isBlank()) return false
        return cleanExpiry > cleanIssue
    }
}

// ---------- Supabase Repository ----------

object DocumentRepository {
    private const val TAG = "DocumentRepository"
    private const val TABLE_NAME = "TravelDocument"

    private fun currentUserId(): String? =
        SupabaseProvider.client.auth.currentUserOrNull()?.id

    suspend fun loadAllDocumentsResult(): Result<List<TravelDocumentEntity>> = runCatching {
        val uid = currentUserId() ?: throw IllegalStateException("User not logged in.")
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select {
                filter { eq("userId", uid) }
                order("expiryDate", Order.ASCENDING)
            }
            .decodeList<TravelDocumentEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to load TravelDocument rows: ${err.message}", err)
    }

    suspend fun loadAllDocuments(): List<TravelDocumentEntity> =
        loadAllDocumentsResult().getOrDefault(emptyList())

    suspend fun getDocumentById(documentId: Long): TravelDocumentEntity? = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select { filter { eq("documentId", documentId) } }
            .decodeSingleOrNull<TravelDocumentEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to fetch documentId=$documentId: ${err.message}", err)
    }.getOrNull()

    suspend fun createDocument(
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String
    ): Result<Unit> = runCatching {
        val uid = currentUserId() ?: throw IllegalStateException("User not logged in.")
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)

        require(DocumentUtils.isExpiryAfterIssue(cleanIssue, cleanExpiry)) {
            "Expiry date must be after issue date."
        }

        val payload = TravelDocumentRequest(
            userId = uid,
            documentType = documentType.trim(),
            documentNo = documentNo.trim().uppercase(),
            issueDate = cleanIssue,
            expiryDate = cleanExpiry
        )
        SupabaseProvider.client.postgrest[TABLE_NAME].insert(payload)
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to insert TravelDocument: ${err.message}", err)
    }

    suspend fun updateDocument(
        documentId: Long,
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String
    ): Result<Unit> = runCatching {
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)

        require(DocumentUtils.isExpiryAfterIssue(cleanIssue, cleanExpiry)) {
            "Expiry date must be after issue date."
        }

        SupabaseProvider.client.postgrest[TABLE_NAME].update(
            {
                set("documentType", documentType.trim())
                set("documentNo", documentNo.trim().uppercase())
                set("issueDate", cleanIssue)
                set("expiryDate", cleanExpiry)
            }
        ) {
            filter { eq("documentId", documentId) }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to update documentId=$documentId: ${err.message}", err)
    }

    suspend fun deleteDocument(documentId: Long): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME].delete {
            filter { eq("documentId", documentId) }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to delete documentId=$documentId: ${err.message}", err)
    }
}