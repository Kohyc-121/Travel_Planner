package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.travel_planner.data.DocumentRepository
import com.example.travel_planner.data.TravelDocumentEntity
import kotlinx.coroutines.launch

@Composable
fun EditDocumentScreen(
    documentId: Long,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var existingDocument by remember { mutableStateOf<TravelDocumentEntity?>(null) }
    var isLoadingInitial by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(documentId) {
        isLoadingInitial = true
        existingDocument = DocumentRepository.getDocumentById(documentId)
        isLoadingInitial = false
    }

    DocumentFormScreen(
        screenTitle = "Edit Document",
        primaryButtonLabel = "Update",
        showDeleteButton = true,
        initialDocument = existingDocument,
        isLoadingInitial = isLoadingInitial,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {
            isBusy = true
            coroutineScope.launch {
                val result = DocumentRepository.deleteDocument(documentId)
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Document deleted!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.localizedMessage ?: "Failed to delete document."
                    )
                }
            }
        },
        onSubmit = { documentType, documentNo, issueDate, expiryDate ->
            isBusy = true
            coroutineScope.launch {
                val result = DocumentRepository.updateDocument(
                    documentId = documentId,
                    documentType = documentType,
                    documentNo = documentNo,
                    issueDate = issueDate,
                    expiryDate = expiryDate
                )
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Document updated!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.localizedMessage ?: "Failed to update document."
                    )
                }
            }
        }
    )
}