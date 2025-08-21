package com.example.imageprocessing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import com.example.imageprocessing.feature.image.presentation.ImageUiState
import com.example.imageprocessing.feature.image.worker.DownloadWorker
import com.example.imageprocessing.feature.image.worker.GrayScaleWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val UNIQUE_WORK_NAME = "UNIQUE_WORK_NAME"
class WorkViewModel(val workManager: WorkManager): ViewModel() {
    private val _imageUiState = MutableStateFlow(ImageUiState())
    val imageUiState: StateFlow<ImageUiState> = _imageUiState

    private lateinit var downloadWorker: OneTimeWorkRequest
    private lateinit var grayScaleWorker: OneTimeWorkRequest

    init {
        viewModelScope.launch {
            workManager.getWorkInfosForUniqueWorkLiveData(UNIQUE_WORK_NAME)
                .asFlow()
                .collect { workInfos ->
                        val downloadWorkInfo = workInfos.firstOrNull {it.tags.contains(
                            DownloadWorker::class.java.name)}
                        val imageProcessWorkInfo = workInfos.firstOrNull {it.tags.contains(
                            GrayScaleWorker::class.java.name)}
                        val finalImagePath = imageProcessWorkInfo?.takeIf { it.state == WorkInfo.State.SUCCEEDED }?.outputData?.getString("final_path")
                        _imageUiState.update {
                            it.copy(
                                downloadState = downloadWorkInfo?.state,
                                imageProcessState = imageProcessWorkInfo?.state,
                                finalImagePath = finalImagePath,
                                isRunning = workInfos.any{ workInfo ->
                                    workInfo.state == WorkInfo.State.ENQUEUED ||
                                    workInfo.state == WorkInfo.State.BLOCKED ||
                                    workInfo.state == WorkInfo.State.RUNNING ||
                                    workInfo.state == WorkInfo.State.CANCELLED ||
                                    workInfo.state == WorkInfo.State.SUCCEEDED ||
                                    workInfo.state == WorkInfo.State.FAILED
                                },
                                status = when {
                                    workInfos.any { workInfo ->
                                        workInfo.state == WorkInfo.State.CANCELLED
                                    } -> "Canceled"
                                    workInfos.any { workInfo ->
                                        workInfo.state == WorkInfo.State.FAILED
                                    } -> "Failed"
                                    finalImagePath != null -> "Completed"
                                    else -> "Processing"
                                }
                            )
                        }
                }
        }
    }

    fun runChain(url: String) {
        downloadWorker = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(Data.Builder().putString("url", url).build())
            .setConstraints(
                Constraints.Builder()
                    .setRequiresStorageNotLow(true)
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.LINEAR, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .addTag(DownloadWorker::class.java.name)
            .build()
        grayScaleWorker = OneTimeWorkRequestBuilder<GrayScaleWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .addTag(GrayScaleWorker::class.java.name)
            .build()
        workManager.beginUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, downloadWorker)
            .then(grayScaleWorker)
            .enqueue()

    }
}