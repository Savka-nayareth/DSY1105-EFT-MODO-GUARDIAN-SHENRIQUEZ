package com.example.modoguardian.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.modoguardian.data.GuardianRepository
import com.example.modoguardian.data.EventsRepository
import com.example.modoguardian.model.EstadoEvento
import com.example.modoguardian.model.Event
import com.example.modoguardian.model.MotivoCierre
import com.example.modoguardian.model.Role
import com.example.modoguardian.model.User
import com.example.modoguardian.ui.state.UiState

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class EventsViewModel(
  private val repository: EventsRepository = GuardianRepository()
) : ViewModel() {

  private val _eventsState =
    MutableStateFlow<UiState<List<Event>>>(UiState.Loading)

  val eventsState: StateFlow<UiState<List<Event>>> =
    _eventsState.asStateFlow()

  private val _selectedEvent =
    MutableStateFlow<Event?>(null)

  val selectedEvent: StateFlow<Event?> =
    _selectedEvent.asStateFlow()

  private val _operationError =
    MutableStateFlow<String?>(null)

  val operationError: StateFlow<String?> =
    _operationError.asStateFlow()

  private val _saving =
    MutableStateFlow(false)

  val saving: StateFlow<Boolean> =
    _saving.asStateFlow()

  private val _operationMessage =
    MutableStateFlow<String?>(null)

  val operationMessage: StateFlow<String?> =
    _operationMessage.asStateFlow()

  private var observationJob: Job? = null

  init {
    cargarEventos()
  }

  fun cerrarSesion() {
    observationJob?.cancel()
    _eventsState.value = UiState.Loading
    _selectedEvent.value = null
    _operationError.value = null
    _operationMessage.value = null
  }

  fun cargarEventos() {
    _eventsState.value = UiState.Loading
    observationJob?.cancel()

    observationJob = viewModelScope.launch {
      _eventsState.value = UiState.Loading

      try {
        repository.inicializarEventos()

        repository.observarEventos()
          .catch { error ->
            _eventsState.value =
              UiState.Error(
                error.message
                  ?: "Error al observar eventos"
              )
          }
          .collect { eventos ->

            _eventsState.value =
              UiState.Success(eventos)

            val selectedId =
              _selectedEvent.value?.id

            if (selectedId != null) {
              _selectedEvent.value =
                eventos.find {
                  it.id == selectedId
                }
            }
          }

      } catch (error: Exception) {
        _eventsState.value =
          UiState.Error(
            error.message
              ?: "No se pudieron cargar los eventos"
          )
      }
    }
  }

  fun seleccionarEventoPorId(id: String) {
    val eventos =
      (_eventsState.value as? UiState.Success)?.data

    _selectedEvent.value =
      eventos?.find { it.id == id }
  }

  fun registrarReporte(
    evento: Event,
    usuario: User
  ) {
    if (_saving.value) {
      _operationError.value =
        "Hay una operación en curso"
      return
    }
    
    if (usuario.rol != Role.SUPERVISOR) {
      _operationError.value =
        "Solo el supervisor puede crear reportes"
      return
    }

    viewModelScope.launch {
      _saving.value = true
      _operationError.value = null
      _operationMessage.value = null

      try {
        val registrado =
          repository.registrarReporte(
            evento = evento,
            usuario = usuario
          )

        if (registrado) {
          _operationMessage.value =
            "Reporte registrado correctamente"
        } else {
          _operationError.value =
            "No tienes permiso para crear reportes"
        }

      } catch (error: Exception) {
        _operationError.value =
          error.message
            ?: "No se pudo registrar el reporte"

      } finally {
        _saving.value = false
      }
    }
  }

  fun cambiarEstadoEvento(
    usuario: User?,
    eventoId: String,
    nuevoEstado: EstadoEvento,
    fotoUri: String? = null,
    motivoCierre: MotivoCierre? = null
  ) {
    if (usuario?.rol?.puedeGestionarIncidentes != true) {
      _operationError.value = "No tienes permisos para modificar incidentes"
      return
    }
    if (_saving.value) {
      _operationError.value =
        "Hay una actualización en curso"
      return
    }

    viewModelScope.launch {
      _saving.value = true
      _operationError.value = null
      _operationMessage.value = null

      try {
        val actualizado =
          repository.actualizarEstadoEvento(
            usuario = usuario,
            eventoId = eventoId,
            nuevoEstado = nuevoEstado,
            fotoUri = fotoUri,
            motivoCierre = motivoCierre
          )
          
        if (actualizado) {
          _operationMessage.value =
            when {
              motivoCierre ==
                MotivoCierre.FALSA_ALARMA ->
                "Falsa alarma registrada correctamente"

              motivoCierre ==
                MotivoCierre.INCIDENTE_SOLUCIONADO ->
                "Incidente resuelto correctamente"

              nuevoEstado ==
                EstadoEvento.EN_PROCESO ->
                "Alerta confirmada correctamente"

              nuevoEstado ==
                EstadoEvento.PENDIENTE ->
                "Evento marcado como pendiente"

              else ->
                "Estado actualizado correctamente"
            }

        } else {
          _operationError.value =
            "No fue posible actualizar el evento. " +
              "Verifica que exista y que el motivo " +
              "de cierre sea válido."
        }
        
      } catch (error: Exception) {
        _operationError.value =
          error.message
            ?: "No se pudo actualizar el evento"
      } finally {
        _saving.value = false
      }
    }
  }

  fun confirmarAlerta(usuario: User?, eventoId: String) {
    cambiarEstadoEvento(
      usuario = usuario,
      eventoId = eventoId,
      nuevoEstado = EstadoEvento.EN_PROCESO
    )
  }

  fun resolverIncidente(
    usuario: User?,
    eventoId: String,
    fotoUri: String? = null
  ) {
    cambiarEstadoEvento(
      usuario = usuario,
      eventoId = eventoId,
      nuevoEstado = EstadoEvento.RESUELTO,
      fotoUri = fotoUri,
      motivoCierre =
        MotivoCierre.INCIDENTE_SOLUCIONADO
    )
  }

  fun registrarFalsaAlarma(
    usuario: User?,
    eventoId: String,
    fotoUri: String? = null
  ) {
    cambiarEstadoEvento(
      usuario = usuario,
      eventoId = eventoId,
      nuevoEstado = EstadoEvento.RESUELTO,
      fotoUri = fotoUri,
      motivoCierre = MotivoCierre.FALSA_ALARMA
    )
  }


  fun editarEvento(usuario: User?, evento: Event) {
    ejecutarCrud("Evento actualizado correctamente") {
      repository.editarEvento(usuario, evento)
    }
  }

  fun eliminarEvento(usuario: User?, id: String) {
    ejecutarCrud("Evento eliminado correctamente") {
      repository.eliminarEvento(usuario, id)
    }
  }

  private fun ejecutarCrud(
    mensaje: String,
    operacion: suspend () -> Boolean
  ) {
    if (_saving.value) return

    _saving.value = true
    _operationError.value = null
    _operationMessage.value = null

    viewModelScope.launch {

      try {

        if (operacion()) {
          _operationMessage.value = mensaje
        } else {
          _operationError.value = "Operación no autorizada"
        }

      } catch (e: Exception) {

        _operationError.value =
          "No se pudo completar la operación"

      } finally {
        _saving.value = false
      }
    }
  }

  fun limpiarError() {
    _operationError.value = null
  }

  fun limpiarMensaje() {
    _operationMessage.value = null
  }

  fun limpiarSeleccion() {
    _selectedEvent.value = null
  }

  override fun onCleared() {
    observationJob?.cancel()
    super.onCleared()
  }
}
