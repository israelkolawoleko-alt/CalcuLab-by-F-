// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CalculatorDatabase
import com.example.data.CalculatorHistoryRepository
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.theme.CalcuLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CalculatorDatabase.getInstance(applicationContext)
        val repository = CalculatorHistoryRepository(database.historyDao())

        setContent {
            val calculatorViewModel: CalculatorViewModel = viewModel(
                factory = CalculatorViewModel.Factory(repository),
            )
            val uiState by calculatorViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = uiState.darkThemeOverride ?: isSystemInDarkTheme()

            CalcuLabTheme(darkTheme = darkTheme) {
                CalculatorScreen(viewModel = calculatorViewModel)
            }
        }
    }
}
