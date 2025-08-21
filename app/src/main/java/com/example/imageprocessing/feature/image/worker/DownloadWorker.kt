package com.example.imageprocessing.feature.image.worker

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File
import java.net.URL

class DownloadWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {
    override fun doWork(): Result {
        return try {
            val urlString = inputData.getString("url") ?: return Result.failure()
            Log.d("DownloadWorker", "Downloading image from $urlString")
            val url = URL(urlString)
            val inputStream = url.openStream()
            val imageBytes = inputStream.readBytes()
            val file = File(applicationContext.cacheDir, "image.jpg")
            file.writeBytes(imageBytes)
            Log.d("DownloadWorker", "Image downloaded to ${file.absolutePath}")
            val output = workDataOf("image_path" to file.absolutePath)
            Result.success(output)
        } catch (e: Exception) {
            Log.e("DownloadWorker", "Error downloading image : ${e.message}")
            Result.retry()
        }
    }

}