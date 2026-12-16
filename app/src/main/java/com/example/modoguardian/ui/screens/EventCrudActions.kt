package com.example.modoguardian.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.modoguardian.model.Event
import com.example.modoguardian.model.Prioridad

@Composable
fun EventCrudActions(
    evento: Event,
    onEditar: ((Event) -> Unit)?,
    onEliminar: (() -> Unit)?,
    ocupado: Boolean = false
) {

    var editar by remember { mutableStateOf(false) }
    var eliminar by remember { mutableStateOf(false) }

    var titulo by remember(evento) {
        mutableStateOf(evento.titulo)
    }

    var descripcion by remember(evento) {
        mutableStateOf(evento.descripcion)
    }

    var ubicacion by remember(evento) {
        mutableStateOf(evento.ubicacion)
    }

    var prioridad by remember(evento) {
        mutableStateOf(evento.prioridad)
    }

    var menu by remember { mutableStateOf(false) }

    if (onEditar != null) {

        OutlinedButton(
            onClick = { editar = true },
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Editar incidente")
        }
    }

    if (onEliminar != null) {

        OutlinedButton(
            onClick = { eliminar = true },
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Eliminar incidente", color = MaterialTheme.colorScheme.error)
        }
    }

    if (editar) {

        AlertDialog(
            onDismissRequest = { editar = false },
            title = { Text("Editar incidente") },
            text = {

                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedTextField(
                        titulo, { titulo = it },
                        label = { Text("Título") }
                    )

                    OutlinedTextField(
                        descripcion, { descripcion = it },
                        label = { Text("Descripción") }
                    )

                    OutlinedTextField(
                        ubicacion, { ubicacion = it },
                        label = { Text("Ubicación") }
                    )

                    Box {

                        TextButton(onClick = { menu = true }) {
                            Text("Prioridad: \${prioridad.name}")
                        }

                        DropdownMenu(
                            expanded = menu,
                            onDismissRequest = { menu = false }
                        ) {
                            Prioridad.values().forEach {

                                DropdownMenuItem(
                                    text = { Text(it.name) },
                                    onClick = {
                                        prioridad = it
                                        menu = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {

                Button(
                    enabled = titulo.isNotBlank() &&
                        descripcion.isNotBlank() &&
                        ubicacion.isNotBlank(),
                    onClick = {

                        onEditar?.invoke(
                            evento.copy(
                                titulo = titulo.trim(),
                                descripcion = descripcion.trim(),
                                ubicacion = ubicacion.trim(),
                                prioridad = prioridad
                            )
                        )

                        editar = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (eliminar) {

        AlertDialog(
            onDismissRequest = { eliminar = false },
            title = { Text("Eliminar incidente") },
            text = {
                Text(
                    "¿Deseas eliminar este incidente definitivamente?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminar?.invoke()
                        eliminar = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { eliminar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
