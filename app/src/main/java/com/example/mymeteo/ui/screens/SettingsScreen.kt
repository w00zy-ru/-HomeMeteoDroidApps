package com.example.mymeteo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymeteo.data.SettingsManager
import com.example.mymeteo.ui.components.SettingSwitchRow
import com.example.mymeteo.ui.components.ThresholdSettings
import com.example.mymeteo.ui.components.TopToast
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {

    val currentUrl by vm.serverUrl.collectAsStateWithLifecycle()
    val textToastMsg by vm.textToast.collectAsState()
    val scope = rememberCoroutineScope()
    // Состояние для текстового поля
    var urlInput by remember { mutableStateOf("") }

    val isCheckSignEnabled by vm.checkSign.collectAsStateWithLifecycle()
    val isAlertEnabled by vm.alertEnable.collectAsStateWithLifecycle()

    var isExpanded by remember { mutableStateOf(false) }

    // Подставляем текущий URL в поле ввода, когда он загрузится
    LaunchedEffect(currentUrl) {
        if (urlInput.isEmpty() && currentUrl.isNotEmpty()) {
            urlInput = currentUrl
        }
    }
    // Box позволяет накладывать элементы и прижимать их к краям
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .imePadding() // Кнопка будет подниматься вместе с клавиатурой
    ) {
        // Контент сверху
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            ThresholdSettings(vm)
            // Переключатель 2: Алерт по порогу
            SettingSwitchRow(
                title = "Оповещать при превышении порога",
                isChecked = isAlertEnabled,
                onCheckedChange = { vm.toggleAlertEnable(it) }
            )
            HorizontalDivider() // Разделительная линия
            // Переключатель 1: Проверка подписи
            SettingSwitchRow(
                title = "Проверять подпись ответа",
                isChecked = isCheckSignEnabled,
                onCheckedChange = { vm.toggleCheckSign(it) }
            )
            HorizontalDivider() // Разделительная линия
            Spacer(modifier = Modifier.height(32.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                // Строка-заголовок "Дополнительно"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isExpanded = !isExpanded } // Переключаем по клику
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Дополнительно",
                        style = MaterialTheme.typography.titleMedium
                    )
                    // Иконка стрелочки (вращается при раскрытии)
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
                // Скрытая часть
                AnimatedVisibility(visible = isExpanded) {
                    // ВАЖНО: Все скрытые элементы должны быть в одном Column
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Server URL (http://...)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                if (urlInput != PrefKeys.DEFAULT_URL) {
                                    TextButton(onClick = {
                                        urlInput = PrefKeys.DEFAULT_URL
                                    }) {
                                        Text("Default")
                                    }
                                }
                            }
                        )

                        Text(
                            text = "Введите полный путь к скрипту",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // Кнопка  будет строго под текстом
                        Button(
                            onClick = {
                                if (urlInput.isNotBlank()) {
                                    scope.launch {
                                        vm.updateUrl(urlInput)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth() // Растянем для красоты
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Сохранить изменения")
                        }
                    }
                }


            }


        }


        // кастомный Toast вверху
        TopToast(
            message = textToastMsg,
            modifier = Modifier.align(Alignment.TopCenter)
        )

    }
}
