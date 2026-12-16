package com.example.modoguardian.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.modoguardian.data.remote.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class WeatherViewModel : ViewModel() {

    var datos by mutableStateOf<WeatherCurrent?>(null)
        private set

    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    fun cargar() {

        if (loading) return

        loading = true
        error = null

        viewModelScope.launch {

            try {
                datos = WeatherRepository.consultar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "Información meteorológica no disponible"
            } finally {
                loading = false
            }
        }
    }
}

fun descripcionClima(codigo: Int): String = when (codigo) {
    0 -> "Despejado"
    1, 2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Niebla"
    in 51..57 -> "Llovizna"
    in 61..67 -> "Lluvia"
    in 71..77 -> "Nieve"
    in 80..82 -> "Chubascos"
    85, 86 -> "Chubascos de nieve"
    95, 96, 99 -> "Tormenta"
    else -> "Condición no clasificada"
}

@Composable
fun WeatherCard(vm: WeatherViewModel = viewModel()) {

    LaunchedEffect(Unit) {
        vm.cargar()
    }

    Card(Modifier.fillMaxWidth()) {

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                "Condiciones ambientales · Santiago",
                style = MaterialTheme.typography.titleMedium
            )

            if (vm.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            vm.datos?.let {

                Text(
                    it.temperatura.toString() + " °C",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(descripcionClima(it.codigo))
                Text("Viento: " + it.viento + " km/h")
                Text("Datos: " + it.time.replace('T', ' '))
            }

            vm.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Text(
                "Fuente: Open-Meteo",
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedButton(
                onClick = { vm.cargar() },
                enabled = !vm.loading
            ) {
                Text("Actualizar clima")
            }
        }
    }
}
