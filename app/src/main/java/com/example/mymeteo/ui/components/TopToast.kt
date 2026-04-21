package com.example.mymeteo.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun TopToast(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .padding(top = 28.dp) // Отступ от верхнего края экрана
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer ,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 6.dp
        ) {
            Text(
                text = message ?: "",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 17.dp),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Preview(showBackground = true, name = "TopToast Preview")
@Composable
fun TopToastPreview() {
    // Оборачиваем в тему вашего приложения (например, MyMeteoTheme)
    // чтобы цвета MaterialTheme.colorScheme подтянулись корректно
    MaterialTheme {
        // Box имитирует экран смартфона
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White) // Светлый фон для контраста
        ) {
            TopToast(
                message = "Данные успешно обновлены!",
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}