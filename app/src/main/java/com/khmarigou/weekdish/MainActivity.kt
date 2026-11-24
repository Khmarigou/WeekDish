package com.khmarigou.weekdish

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.khmarigou.weekdish.core.navigation.WeekDishApp
import com.khmarigou.weekdish.core.theme.WeekDishTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WeekDishTheme {
                WeekDishApp()
            }
        }
    }
}
