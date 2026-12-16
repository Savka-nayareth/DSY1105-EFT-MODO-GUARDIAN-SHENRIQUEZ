package com.example.modoguardian.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.modoguardian.data.remote.*
import com.example.modoguardian.model.Role
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CamerasState(
    val camaras: List<CamaraRemota> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

class CamerasViewModel : ViewModel() {

    private var tarea: kotlinx.coroutines.Job? = null

    fun limpiar() {
        tarea?.cancel()
        _state.value = CamerasState()
    }

    private val _state = MutableStateFlow(CamerasState())

    val state = _state.asStateFlow()

    fun cargar() {
        ejecutar {
            RemoteSession.api().camaras()
        }
    }

    fun guardar(
        rol: Role?,
        datos: CamaraEntrada,
        existente: Boolean
    ) {

        if (rol != Role.ADMINISTRADOR) return

        ejecutar("Cámara guardada correctamente") {

            val api = RemoteSession.api()

            if (existente) {
                api.editarCamara(
                    requireNotNull(datos.id), datos
                )
            } else {
                api.crearCamara(datos)
            }

            api.camaras()
        }
    }

    fun cambiarEstado(rol: Role?, camara: CamaraRemota) {

        if (rol !in listOf(
            Role.ADMINISTRADOR, Role.SUPERVISOR
        )) return

        ejecutar("Estado actualizado") {

            val api = RemoteSession.api()

            api.cambiarEstadoCamara(
                camara.id,
                CamaraEstado(!camara.online)
            )

            api.camaras()
        }
    }

    fun eliminar(rol: Role?, id: String) {

        if (rol != Role.ADMINISTRADOR) return

        ejecutar("Cámara eliminada") {

            val api = RemoteSession.api()

            api.eliminarCamara(id)
            api.camaras()
        }
    }

    private fun ejecutar(
        mensaje: String? = null,
        accion: suspend () -> List<CamaraRemota>
    ) {

        if (_state.value.loading) return

        _state.value = _state.value.copy(
            loading = true,
            error = null,
            mensaje = null
        )

        tarea = viewModelScope.launch {

            try {

                _state.value = CamerasState(
                    camaras = accion(),
                    mensaje = mensaje
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _state.value = _state.value.copy(
                    loading = false,
                    error = "No se pudo conectar con el servicio de cámaras"
                )
            }
        }
    }
}
