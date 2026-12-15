package cl.modoguardian.eventos;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import cl.modoguardian.eventos.EventosService.*;

@RestController
@RequestMapping("/events")
public class EventosController {

    private final EventosService service;
    private final JdbcTemplate db;

    public EventosController(EventosService service, JdbcTemplate db) {
        this.service = service;
        this.db = db;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "database", db.queryForObject("SELECT 1", Integer.class)
        );
    }

    @GetMapping
    public List<Evento> listar(
        @RequestHeader(value="Authorization", required=false) String token
    ) {
        return service.listar(token);
    }

    @GetMapping("/{id}")
    public Evento obtener(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id
    ) {
        return service.obtener(token, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Evento crear(
        @RequestHeader(value="Authorization", required=false) String token,
        @RequestBody Entrada entrada
    ) {
        return service.crear(token, entrada);
    }

    @PutMapping("/{id}")
    public Evento modificar(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id,
        @RequestBody Entrada entrada
    ) {
        return service.modificar(token, id, entrada);
    }

    @PatchMapping("/{id}/status")
    public Evento actualizarEstado(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id,
        @RequestBody CambioEstado cambio
    ) {
        return service.actualizarEstado(token, id, cambio);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id
    ) {
        service.eliminar(token, id);
        return ResponseEntity.noContent().build();
    }
}
