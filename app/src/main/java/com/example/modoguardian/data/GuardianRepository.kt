package com.example.modoguardian.data

import android.content.Context
import com.example.modoguardian.data.remote.RemoteSession
import com.example.modoguardian.data.remote.EventoEntrada
import com.example.modoguardian.data.remote.EventoEstado

import com.example.modoguardian.data.local.AppDatabase
import com.example.modoguardian.data.local.toEntity
import com.example.modoguardian.data.local.toEvent

import com.example.modoguardian.model.EstadoEvento
import com.example.modoguardian.model.Event
import com.example.modoguardian.model.MotivoCierre
import com.example.modoguardian.model.Prioridad
import com.example.modoguardian.model.Role
import com.example.modoguardian.model.User

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GuardianRepository : EventsRepository {
  companion object {
    @Volatile
    private var database: AppDatabase? = null
    fun inicializar(context: Context) {
      database = AppDatabase.getDatabase(
        context.applicationContext
      )
    }
    
    private fun obtenerDatabase(): AppDatabase {
      return requireNotNull(database) {
        "GuardianRepository no fue inicializado"
      }
    }
  }

  private val usuariosPrueba = listOf(
    User(
      "1",
      "Carlos Pérez (Admin)",
      "admin@guardián.cl",
      Role.ADMINISTRADOR
    ),

    User(
      "2",
      "María González (Sup)",
      "supervisor@guardián.cl",
      Role.SUPERVISOR
    ),

    User(
      "3",
      "Juan Silva (Operador)",
      "operador@guardián.cl",
      Role.OPERADOR
    ),
    User(
      "4",
      "Auditor de Seguridad",
      "auditor@guardian.test",
      Role.AUDITOR
    )
  )

  private val eventosIniciales = listOf(
    Event(
      id = "EVT-001",
      titulo = "Detección de Movimiento Sospechoso",
      descripcion =
        "Sensor del sector Norte activado fuera del horario hábil.",
      ubicacion = "Perímetro Norte - Bodega 2",
      prioridad = Prioridad.CRITICA,
      estado = EstadoEvento.PENDIENTE,
      fechaHora = "2026-10-01 21:15"
    ),

    Event(
      id = "EVT-002",
      titulo = "Cámara Desconectada",
      descripcion =
        "Pérdida de señal de video en el acceso principal.",
      ubicacion = "Acceso Principal - Portón 1",
      prioridad = Prioridad.ALTA,
      estado = EstadoEvento.EN_PROCESO,
      fechaHora = "2026-10-01 20:40"
    ),

    Event(
      id = "EVT-003",
      titulo = "Puerta de Emergencia Abierta",
      descripcion =
        "Apertura no autorizada en pasillo central.",
      ubicacion = "Edificio A - Piso 2",
      prioridad = Prioridad.MEDIA,
      estado = EstadoEvento.RESUELTO,
      fechaHora = "2026-10-01 18:30"
    )
  )

  suspend fun obtenerUsuarios(): List<User> {
    return usuariosPrueba
  }


  override suspend fun inicializarEventos() {

    if (RemoteSession.token == null) return

    val dao = obtenerDatabase().eventDao()

    val remotos = RemoteSession.api().eventos()

    val locales = dao.obtenerEventos()
      .associateBy { it.id }

    val sincronizados = remotos.map { evento ->

      val anterior = locales[evento.id]

      evento.copy(
        evidenciaFotoUri = anterior?.evidenciaFotoUri,
        evidenciaVideoUri = anterior?.evidenciaVideoUri
      ).toEntity()
    }

    dao.reemplazarEventos(sincronizados)
  }

  suspend fun obtenerEventos(): List<Event> {
    inicializarEventos()

    return obtenerDatabase()
      .eventDao()
      .obtenerEventos()
      .map { it.toEvent() }
  }

  override fun observarEventos(): Flow<List<Event>> {
    return obtenerDatabase()
      .eventDao()
      .observarEventos()
      .map { entidades ->
        entidades.map { it.toEvent() }
      }
  }
  
  override suspend fun registrarReporte(
    evento: Event,
    usuario: User
  ): Boolean {

    if (usuario.rol != Role.SUPERVISOR) {
      return false
    }
    

    val reporte = RemoteSession.api().crearEvento(
      EventoEntrada(
        id = evento.id,
        titulo = evento.titulo,
        descripcion = evento.descripcion,
        ubicacion = evento.ubicacion,
        prioridad = evento.prioridad.name,
        cameraId = evento.cameraId
      )
    )

    obtenerDatabase().eventDao().guardarEvento(
      reporte.copy(
        evidenciaFotoUri = evento.evidenciaFotoUri,
        evidenciaVideoUri = evento.evidenciaVideoUri
      ).toEntity()
    )

    return true
  }

  override suspend fun actualizarEstadoEvento(
    usuario: User?,
    eventoId: String,
    nuevoEstado: EstadoEvento,
    fotoUri: String?,
    motivoCierre: MotivoCierre?
  ): Boolean {
    if (usuario?.rol?.puedeGestionarIncidentes != true) return false

    if (
      motivoCierre != null &&
      nuevoEstado != EstadoEvento.RESUELTO
    ) {
      return false
    }

    val dao = obtenerDatabase().eventDao()


    val anterior = dao.obtenerEvento(eventoId)

    val actualizado = RemoteSession.api().cambiarEstado(
      eventoId,
      EventoEstado(
        estado = nuevoEstado.name,
        motivoCierre = motivoCierre?.name
      )
    )

    dao.guardarEvento(
      actualizado.copy(
        evidenciaFotoUri = fotoUri ?: anterior?.evidenciaFotoUri,
        evidenciaVideoUri = anterior?.evidenciaVideoUri
      ).toEntity()
    )

    return true

  }

  suspend fun resolverIncidente(
    usuario: User?,
    eventoId: String,
    fotoUri: String? = null
  ): Boolean {
    return actualizarEstadoEvento(
      usuario = usuario,
      eventoId = eventoId,
      nuevoEstado = EstadoEvento.RESUELTO,
      fotoUri = fotoUri,
      motivoCierre =
        MotivoCierre.INCIDENTE_SOLUCIONADO
    )
  }

  suspend fun registrarFalsaAlarma(
    usuario: User?,
    eventoId: String,
    fotoUri: String? = null
  ): Boolean {
    return actualizarEstadoEvento(
      usuario = usuario,
      eventoId = eventoId,
      nuevoEstado = EstadoEvento.RESUELTO,
      fotoUri = fotoUri,
      motivoCierre = MotivoCierre.FALSA_ALARMA
    )
  }

  suspend fun obtenerFalsasAlarmas(): List<Event> {
    return obtenerDatabase()
      .eventDao()
      .obtenerFalsasAlarmas()
      .map { it.toEvent() }
  }

  suspend fun contarFalsasAlarmas(): Int {
    return obtenerDatabase()
      .eventDao()
      .contarFalsasAlarmas()
  }
  
  suspend fun obtenerIncidentesSolucionados(): List<Event> {
    return obtenerDatabase()
      .eventDao()
      .obtenerIncidentesSolucionados()
      .map { it.toEvent() }
  }

  override suspend fun editarEvento(
    usuario: User?,
    evento: Event
  ): Boolean {

    if (usuario?.rol !in listOf(
        Role.ADMINISTRADOR, Role.SUPERVISOR
    )) return false

    val actualizado = RemoteSession.api().editarEvento(
      evento.id,
      EventoEntrada(
        evento.id,
        evento.titulo,
        evento.descripcion,
        evento.ubicacion,
        evento.prioridad.name,
        evento.cameraId
      )
    )

    obtenerDatabase().eventDao().guardarEvento(
      actualizado.copy(
        evidenciaFotoUri = evento.evidenciaFotoUri,
        evidenciaVideoUri = evento.evidenciaVideoUri
      ).toEntity()
    )

    return true
  }

  override suspend fun eliminarEvento(
    usuario: User?,
    id: String
  ): Boolean {

    if (usuario?.rol != Role.ADMINISTRADOR)
      return false

    RemoteSession.api().eliminarEvento(id)

    obtenerDatabase().eventDao().eliminarEventoLocal(id)

    return true
  }
}
