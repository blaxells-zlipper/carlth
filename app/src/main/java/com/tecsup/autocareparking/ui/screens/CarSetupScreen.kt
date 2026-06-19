package com.tecsup.autocareparking.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.viewmodel.CarSetupViewModel

@Composable
fun CarSetupScreen(
    viewModel: CarSetupViewModel,
    onSaved: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null)
                Text("Configura tu auto", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Este modelo se usara para personalizar el inicio y el asistente local.")
                OutlinedTextField(
                    value = uiState.carModel,
                    onValueChange = viewModel::onCarModelChange,
                    label = { Text("Modelo del auto") },
                    placeholder = { Text("Toyota Corolla 2020") },
                    singleLine = true,
                    isError = uiState.errorMessage != null,
                    supportingText = { uiState.errorMessage?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.save(onSaved) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entrar a Inicio")
                }
            }
        }
    }
}
