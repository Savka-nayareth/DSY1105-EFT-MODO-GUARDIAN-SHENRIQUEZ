package com.example.modoguardian.data

import com.example.modoguardian.model.*
import kotlinx.coroutines.flow.Flow

interface EventsRepository {

    suspend fun editarEvento(
        usuario: User?,
        evento: Event
    ): Boolean = false

    suspend fun eliminarEvento(
        usuario: User?,
        id: String
    ): Boolean = false

    suspend fun inicializarEventos()
    fun observarEventos(): Flow<List<Event>>
    suspend fun registrarReporte(evento: Event, usuario: User): Boolean

    suspend fun actualizarEstadoEvento(
        usuario: User?,
        eventoId: String,
        nuevoEstado: EstadoEvento,
        fotoUri: String? = null,
        motivoCierre: MotivoCierre? = null
    ): Boolean
}
