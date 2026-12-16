package com.example.modoguardian.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.modoguardian.data.remote.*
import com.example.modoguardian.model.Role
import com.example.modoguardian.viewmodel.CamerasState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraDetailScreen(
    cameraId: String,
    onBack: () -> Unit,
    state: CamerasState = CamerasState(),
    rol: Role? = null,
    onGuardar: (CamaraEntrada) -> Unit = {},
    onCambiarEstado: (CamaraRemota) -> Unit = {},
    onEliminar: (String) -> Unit = {}
) {

    val camara = state.camaras.find { it.id == cameraId }

    var editar by remember { mutableStateOf(false) }
    var eliminar by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de cámara") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Volver")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            state.mensaje?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }

            if (camara == null) {

                Text("Cámara no disponible")

            } else {

                Text(
                    camara.name,
                    style = MaterialTheme.typography.headlineMedium
                )

                Text("Identificador: " + camara.id)
                Text("Ubicación: " + camara.zone)

                Text(
                    if (camara.online) "Estado registrado: En línea"
                    else "Estado registrado: Sin conexión"
                )

                Text("Catálogo de cámaras. Sin transmisión CCTV en vivo.")

                if (rol in listOf(
                    Role.ADMINISTRADOR, Role.SUPERVISOR
                )) {

                    Button(
                        enabled = !state.loading,
                        onClick = { onCambiarEstado(camara) }
                    ) {
                        Text(
                            if (camara.online) "Marcar desconectada"
                            else "Marcar en línea"
                        )
                    }
                }

                if (rol == Role.ADMINISTRADOR) {

                    OutlinedButton(
                        onClick = { editar = true },
                        enabled = !state.loading
                    ) { Text("Editar cámara") }

                    OutlinedButton(
                        onClick = { eliminar = true },
                        enabled = !state.loading
                    ) {
                        Text(
                            "Eliminar cámara",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (editar) {
                    CameraForm(
                        camara = camara,
                        onDismiss = { editar = false },
                        onSave = onGuardar
                    )
                }

                if (eliminar) {

                    AlertDialog(
                        onDismissRequest = { eliminar = false },
                        title = { Text("Eliminar cámara") },
                        text = {
                            Text("¿Confirmas la eliminación de esta cámara?")
                        },
                        confirmButton = {
                            Button(onClick = {
                                onEliminar(camara.id)
                                eliminar = false
                            }) {
                                Text("Eliminar")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                eliminar = false
                            }) {
                                Text("Cancelar")
                            }
                        }
                    )
                }
            }
        }
    }
}
