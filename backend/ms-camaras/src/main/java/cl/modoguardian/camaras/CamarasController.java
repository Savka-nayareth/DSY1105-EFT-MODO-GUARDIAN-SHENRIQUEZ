package cl.modoguardian.camaras;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import cl.modoguardian.camaras.CamarasService.*;

@RestController
@RequestMapping("/cameras")
public class CamarasController {

    private final CamarasService service;
    private final JdbcTemplate db;

    public CamarasController(CamarasService service, JdbcTemplate db) {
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
    public List<Camara> listar(
        @RequestHeader(value="Authorization", required=false) String token
    ) {
        return service.listar(token);
    }

    @GetMapping("/{id}")
    public Camara obtener(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id
    ) {
        return service.obtener(token, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Camara crear(
        @RequestHeader(value="Authorization", required=false) String token,
        @RequestBody Entrada entrada
    ) {
        return service.crear(token, entrada);
    }

    @PutMapping("/{id}")
    public Camara modificar(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id,
        @RequestBody Entrada entrada
    ) {
        return service.modificar(token, id, entrada);
    }

    @PatchMapping("/{id}/status")
    public Camara estado(
        @RequestHeader(value="Authorization", required=false) String token,
        @PathVariable String id,
        @RequestBody Estado estado
    ) {
        return service.actualizarEstado(token, id, estado);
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
