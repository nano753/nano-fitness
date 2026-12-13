package com.nanofitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nanofitness.ui.NanoFitnessApp
import com.nanofitness.ui.NanoFitnessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NanoFitnessTheme {
                NanoFitnessApp()
            }
        }
    }
}
