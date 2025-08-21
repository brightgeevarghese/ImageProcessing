package com.example.imageprocessing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkManager
import coil.compose.AsyncImage

@Composable
fun WorkScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val workManager = remember { WorkManager.getInstance(context) }
    val viewModel: WorkViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                WorkViewModel(workManager)
            }
        }
    )
    val uiState by viewModel.imageUiState.collectAsStateWithLifecycle()
    Column(modifier = modifier) {
        Text(text = "Download State: ${uiState.downloadState}")
        Text(text = "Image Process State: ${uiState.imageProcessState}")
        Text(text = "Status: ${uiState.status}")
        uiState.finalImagePath?.let {
            Text(text = "Final Image: $it")
            AsyncImage(
                model = it,
                contentDescription = "Final Image"
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { viewModel.runChain("https://cdn.pixabay.com/photo/2022/08/22/11/04/skate-7403432_1280.jpg") }
        ) {
            Text(text = "Run Chain")
        }
    }
}