package com.example.mymeteo.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SectionHeader(text: String, top: Int = 24, bottom: Int = 8) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge, // Маленький, но четкий шрифт
        color = MaterialTheme.colorScheme.secondary,  // Приглушенный цвет
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = top.dp, bottom = bottom.dp) // Большой отступ сверху
    )
}

