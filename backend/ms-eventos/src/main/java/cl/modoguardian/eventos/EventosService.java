package cl.modoguardian.eventos;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import cl.modoguardian.common.AuthClient;
import cl.modoguardian.common.AuthClient.Usuario;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventosService {

    public record Evento(
        String id,
        String titulo,
        String descripcion,
        String ubicacion,
        String prioridad,
        String estado,
        String fechaHora,
        String evidenciaFotoUri,
        String motivoCierre,
        String evidenciaVideoUri,
        String cameraId,
        String reportadoPorId,
        String reportadoPorNombre
    ) {}

    public record Entrada(
        String id, String titulo, String descripcion,
        String ubicacion, String prioridad, String cameraId
    ) {}

    public record CambioEstado(
        String estado, String motivoCierre
    ) {}

    private final JdbcTemplate db;
    private final AuthClient auth;

    private static final Set<String> PRIORIDADES =
        Set.of("CRITICA", "ALTA", "MEDIA", "BAJA");

    private static final Set<String> ESTADOS =
        Set.of("PENDIENTE", "EN_PROCESO", "RESUELTO");

    private static final Set<String> MOTIVOS =
        Set.of("INCIDENTE_SOLUCIONADO", "FALSA_ALARMA");

    private static final RowMapper<Evento> MAPPER = (rs, i) ->
        new Evento(
            rs.getString("id"),
            rs.getString("titulo"),
            rs.getString("descripcion"),
            rs.getString("ubicacion"),
            rs.getString("prioridad"),
            rs.getString("estado"),
            rs.getString("fecha_hora"),
            null,
            rs.getString("motivo_cierre"),
            null,
            rs.getString("camera_id"),
            rs.getString("reportado_por_id"),
            rs.getString("reportado_por_nombre")
        );

    public EventosService(
        JdbcTemplate db,
        @Value("${guardian.auth-url}") String authUrl
    ) {
        this.db = db;
        this.auth = new AuthClient(authUrl);
    }

    private String campo(String value, int max) {
        if (value == null || value.isBlank()
                || value.trim().length() > max) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Campo obligatorio o inválido"
            );
        }
        return value.trim();
    }

    private void validar(Entrada entrada) {
        campo(entrada.titulo(), 150);
        campo(entrada.descripcion(), 2000);
        campo(entrada.ubicacion(), 250);

        if (entrada.prioridad() == null
                || !PRIORIDADES.contains(entrada.prioridad())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Prioridad inválida"
            );
        }

        if (entrada.cameraId() != null) {
            campo(entrada.cameraId(), 36);
        }
    }

    private Evento buscar(String id) {
        return db.query(
            "SELECT * FROM guardian_event WHERE id=?",
            MAPPER, id
        ).stream().findFirst().orElseThrow(
            () -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Evento no encontrado"
            )
        );
    }

    public List<Evento> listar(String token) {
        auth.autenticar(token);

        return db.query(
            "SELECT * FROM guardian_event ORDER BY fecha_hora DESC",
            MAPPER
        );
    }

    public Evento obtener(String token, String id) {
        auth.autenticar(token);
        return buscar(id);
    }

    public Evento crear(String token, Entrada entrada) {
        Usuario usuario = auth.autorizar(
            token, "ADMINISTRADOR", "SUPERVISOR"
        );

        validar(entrada);

        String id = entrada.id() == null || entrada.id().isBlank()
            ? UUID.randomUUID().toString()
            : entrada.id();

        if (!id.matches("[a-zA-Z0-9_-]{1,36}")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Identificador inválido"
            );
        }

        try {
            db.update(
                """
                INSERT INTO guardian_event
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                id,
                entrada.titulo().trim(),
                entrada.descripcion().trim(),
                entrada.ubicacion().trim(),
                entrada.prioridad(),
                "PENDIENTE",
                Instant.now().toString(),
                null,
                entrada.cameraId(),
                usuario.id(),
                usuario.nombre() + " " + usuario.apellido()
            );
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El evento ya existe"
            );
        }

        return buscar(id);
    }

    public Evento modificar(
        String token, String id, Entrada entrada
    ) {
        auth.autorizar(token, "ADMINISTRADOR", "SUPERVISOR");
        validar(entrada);
        buscar(id);

        db.update(
            """
            UPDATE guardian_event
            SET titulo=?, descripcion=?, ubicacion=?,
                prioridad=?, camera_id=?
            WHERE id=?
            """,
            entrada.titulo().trim(),
            entrada.descripcion().trim(),
            entrada.ubicacion().trim(),
            entrada.prioridad(),
            entrada.cameraId(),
            id
        );

        return buscar(id);
    }

    public Evento actualizarEstado(
        String token, String id, CambioEstado cambio
    ) {
        auth.autorizar(
            token, "ADMINISTRADOR", "SUPERVISOR", "OPERADOR"
        );

        Evento anterior = buscar(id);

        if (cambio.estado() == null
                || !ESTADOS.contains(cambio.estado())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Estado inválido"
            );
        }

        if ("RESUELTO".equals(anterior.estado())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El evento ya está cerrado"
            );
        }

        if ("RESUELTO".equals(cambio.estado())) {
            if (cambio.motivoCierre() == null
                    || !MOTIVOS.contains(cambio.motivoCierre())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Motivo de cierre requerido"
                );
            }
        } else if (cambio.motivoCierre() != null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Motivo no permitido"
            );
        }

        int filas = db.update(
            """
            UPDATE guardian_event
            SET estado=?, motivo_cierre=?
            WHERE id=? AND estado<>'RESUELTO'
            """,
            cambio.estado(), cambio.motivoCierre(), id
        );

        if (filas == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El evento cambió previamente"
            );
        }

        return buscar(id);
    }

    public void eliminar(String token, String id) {
        auth.autorizar(token, "ADMINISTRADOR");

        if (db.update(
            "DELETE FROM guardian_event WHERE id=?", id
        ) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Evento no encontrado"
            );
        }
    }
}
