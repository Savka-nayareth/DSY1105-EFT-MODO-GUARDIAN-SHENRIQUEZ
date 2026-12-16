package cl.modoguardian.usuarios;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import cl.modoguardian.usuarios.AuthService.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService service;
    private final JdbcTemplate db;

    public AuthController(AuthService service, JdbcTemplate db) {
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

    @PostMapping("/register")
    public Sesion register(@RequestBody Registro registro) {
        return service.registrar(registro);
    }

    @PostMapping("/google/challenge")
    public Map<String, String> googleChallenge() {
        return Map.of("nonce", service.googleChallenge());
    }

    @PostMapping("/google")
    public Sesion google(@RequestBody GoogleEntrada datos) {
        return service.loginGoogle(datos);
    }

    @PostMapping("/login")
    public Sesion login(@RequestBody Credenciales credenciales) {
        return service.login(credenciales);
    }

    @GetMapping("/me")
    public Usuario me(
        @RequestHeader(value="Authorization", required=false) String auth
    ) {
        return service.me(auth);
    }

    @PutMapping("/profile")
    public Usuario profile(
        @RequestHeader(value="Authorization", required=false) String auth,
        @RequestBody Perfil perfil
    ) {
        return service.actualizarPerfil(auth, perfil);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        @RequestHeader(value="Authorization", required=false) String auth
    ) {
        service.logout(auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public List<Usuario> users(
        @RequestHeader(value="Authorization", required=false) String auth
    ) {
        return service.listarUsuarios(auth);
    }

    @PutMapping("/users/{id}/role")
    public Usuario role(
        @RequestHeader(value="Authorization", required=false) String auth,
        @PathVariable String id,
        @RequestBody CambioRol cambio
    ) {
        return service.cambiarRol(auth, id, cambio);
    }

    @PostMapping("/recover")
    public ResponseEntity<Map<String, String>> recover(
        @RequestBody Recuperacion solicitud
    ) {
        service.recuperar(solicitud);
        return ResponseEntity.accepted().body(
            Map.of("message", "Si la cuenta existe, se procesará la recuperación")
        );
    }

    @PostMapping("/reset")
    public ResponseEntity<Void> reset(
        @RequestBody Restablecer solicitud
    ) {
        service.restablecer(solicitud);
        return ResponseEntity.noContent().build();
    }
}
