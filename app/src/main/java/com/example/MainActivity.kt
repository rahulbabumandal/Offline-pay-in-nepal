package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.AppDatabase
import com.example.ui.screens.OfflinePaymentScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.OfflineViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room DB and ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val factory = OfflineViewModel.Factory(database)
        val viewModel = ViewModelProvider(this, factory)[OfflineViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OfflinePaymentScreen(viewModel = viewModel)
                }
            }
        }
    }
}
