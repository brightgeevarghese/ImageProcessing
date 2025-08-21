package com.example.imageprocessing.feature.image.presentation

import androidx.work.WorkInfo

data class ImageUiState(
    val downloadState: WorkInfo.State? = null,
    val imageProcessState: WorkInfo.State? = null,
    val finalImagePath: String? = null,
    val status: String = "Idle",
    val isRunning: Boolean = false
)