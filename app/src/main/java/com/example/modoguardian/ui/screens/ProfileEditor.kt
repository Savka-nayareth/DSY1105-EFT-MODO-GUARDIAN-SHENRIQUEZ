package com.example.modoguardian.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.modoguardian.data.remote.*

@Composable
fun ProfileEditor(
    usuario: UsuarioRemoto,
    onCerrar: () -> Unit,
    onGuardar: (PerfilRemoto) -> Unit
) {

    var nombre by remember { mutableStateOf(usuario.nombre) }
    var apellido by remember { mutableStateOf(usuario.apellido) }
    var domicilio by remember { mutableStateOf(usuario.domicilio) }
    var telefono by remember { mutableStateOf(usuario.telefono) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Editar mi perfil") },
        text = {

            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                OutlinedTextField(
                    nombre,
                    { nombre = it },
                    label = { Text("Nombre") }
                )

                OutlinedTextField(
                    apellido,
                    { apellido = it },
                    label = { Text("Apellido") }
                )

                OutlinedTextField(
                    domicilio,
                    { domicilio = it },
                    label = { Text("Domicilio") }
                )

                OutlinedTextField(
                    telefono,
                    { telefono = it },
                    label = { Text("Teléfono") }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = listOf(
                    nombre, apellido, domicilio, telefono
                ).all { it.isNotBlank() },
                onClick = {
                    onGuardar(
                        PerfilRemoto(
                            nombre.trim(),
                            apellido.trim(),
                            domicilio.trim(),
                            telefono.trim()
                        )
                    )
                    onCerrar()
                }
            ) {
                Text("Guardar cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}
