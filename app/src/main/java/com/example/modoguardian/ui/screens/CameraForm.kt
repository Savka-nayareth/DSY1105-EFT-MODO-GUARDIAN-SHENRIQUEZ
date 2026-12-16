package com.example.modoguardian.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.example.modoguardian.data.remote.CamaraRemota
import com.example.modoguardian.data.remote.CamaraEntrada

@Composable
fun CameraForm(
    camara: CamaraRemota? = null,
    onDismiss: () -> Unit,
    onSave: (CamaraEntrada) -> Unit
) {

    var nombre by remember {
        mutableStateOf(camara?.name ?: "")
    }

    var zona by remember {
        mutableStateOf(camara?.zone ?: "")
    }

    var online by remember {
        mutableStateOf(camara?.online ?: true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (camara == null) "Registrar cámara"
                else "Editar cámara"
            )
        },
        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de cámara") }
                )

                OutlinedTextField(
                    value = zona,
                    onValueChange = { zona = it },
                    label = { Text("Zona o ubicación") }
                )

                Row {
                    Text("En línea")
                    Spacer(androidx.compose.ui.Modifier.width(12.dp))
                    Switch(
                        checked = online,
                        onCheckedChange = { online = it }
                    )
                }
            }
        },
        confirmButton = {

            Button(
                enabled = nombre.isNotBlank() && zona.isNotBlank(),
                onClick = {

                    onSave(
                        CamaraEntrada(
                            camara?.id,
                            nombre.trim(),
                            zona.trim(),
                            online
                        )
                    )

                    onDismiss()
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
