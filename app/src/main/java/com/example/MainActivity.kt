package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.FirstAidViewModel
import com.example.ui.navigation.FirstAidNavHost
import com.example.ui.theme.FirstAidCompanionTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: FirstAidViewModel = viewModel()
            val accessibility by viewModel.accessibilitySettings.collectAsStateWithLifecycle()

            FirstAidCompanionTheme(
                themeMode = accessibility.themeMode,
                highContrast = accessibility.highContrast,
                textScalePercent = accessibility.textScalePercent
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FirstAidNavHost(viewModel = viewModel)
                }
            }
        }
    }
}
