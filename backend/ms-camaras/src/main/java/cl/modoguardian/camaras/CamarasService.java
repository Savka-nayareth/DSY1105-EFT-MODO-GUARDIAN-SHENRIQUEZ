package cl.modoguardian.camaras;

import java.util.List;
import java.util.UUID;

import cl.modoguardian.common.AuthClient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CamarasService {

    public record Camara(
        String id, String name, String zone, boolean online
    ) {}

    public record Entrada(
        String id, String name, String zone, Boolean online
    ) {}

    public record Estado(Boolean online) {}

    private final JdbcTemplate db;
    private final AuthClient auth;

    @Value("${guardian.demo:true}")
    private boolean demo;

    private static final RowMapper<Camara> MAPPER = (rs, i) ->
        new Camara(
            rs.getString("id"),
            rs.getString("name"),
            rs.getString("zone"),
            rs.getBoolean("online")
        );

    public CamarasService(
        JdbcTemplate db,
        @Value("${guardian.auth-url}") String authUrl
    ) {
        this.db = db;
        this.auth = new AuthClient(authUrl);
    }

    private String campo(String text) {
        if (text == null || text.isBlank()
                || text.trim().length() > 150) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Campo inválido"
            );
        }
        return text.trim();
    }

    private void validar(Entrada entrada) {
        campo(entrada.name());
        campo(entrada.zone());

        if (entrada.online() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Estado requerido"
            );
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void inicializarDemo() {
        if (!demo) return;

        Integer existente = db.queryForObject(
            "SELECT COUNT(*) FROM camera_metadata WHERE id='demo'",
            Integer.class
        );

        if (existente != null && existente > 0) return;

        db.update(
            "INSERT INTO guardian_camera VALUES (?, ?, ?, ?)",
            "CAM-01", "Entrada Principal", "Zona Sur", true
        );

        db.update(
            "INSERT INTO guardian_camera VALUES (?, ?, ?, ?)",
            "CAM-04", "Perímetro Norte", "Zona Sur", true
        );

        db.update(
            "INSERT INTO guardian_camera VALUES (?, ?, ?, ?)",
            "CAM-07", "Bodega A", "Zona Sur", false
        );

        db.update(
            "INSERT INTO guardian_camera VALUES (?, ?, ?, ?)",
            "CAM-02", "Estacionamiento", "Zona Sur", true
        );

        db.update(
            "INSERT INTO camera_metadata VALUES ('demo')"
        );
    }

    private Camara buscar(String id) {
        return db.query(
            "SELECT * FROM guardian_camera WHERE id=?",
            MAPPER, id
        ).stream().findFirst().orElseThrow(
            () -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Cámara no encontrada"
            )
        );
    }

    public List<Camara> listar(String token) {
        auth.autenticar(token);

        return db.query(
            "SELECT * FROM guardian_camera ORDER BY name",
            MAPPER
        );
    }

    public Camara obtener(String token, String id) {
        auth.autenticar(token);
        return buscar(id);
    }

    public Camara crear(String token, Entrada entrada) {
        auth.autorizar(token, "ADMINISTRADOR");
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
                "INSERT INTO guardian_camera VALUES (?, ?, ?, ?)",
                id, campo(entrada.name()),
                campo(entrada.zone()), entrada.online()
            );
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cámara registrada"
            );
        }

        return buscar(id);
    }

    public Camara modificar(
        String token, String id, Entrada entrada
    ) {
        auth.autorizar(token, "ADMINISTRADOR");
        validar(entrada);
        buscar(id);

        db.update(
            """
            UPDATE guardian_camera SET name=?, zone=?, online=?
            WHERE id=?
            """,
            campo(entrada.name()),
            campo(entrada.zone()),
            entrada.online(), id
        );

        return buscar(id);
    }

    public Camara actualizarEstado(
        String token, String id, Estado estado
    ) {
        auth.autorizar(token, "ADMINISTRADOR", "SUPERVISOR");

        if (estado.online() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Estado requerido"
            );
        }

        buscar(id);

        db.update(
            "UPDATE guardian_camera SET online=? WHERE id=?",
            estado.online(), id
        );

        return buscar(id);
    }

    public void eliminar(String token, String id) {
        auth.autorizar(token, "ADMINISTRADOR");

        if (db.update(
            "DELETE FROM guardian_camera WHERE id=?", id
        ) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Cámara no encontrada"
            );
        }
    }
}
