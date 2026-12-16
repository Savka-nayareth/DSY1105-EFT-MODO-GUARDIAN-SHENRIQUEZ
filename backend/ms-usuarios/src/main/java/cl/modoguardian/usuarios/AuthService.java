package cl.modoguardian.usuarios;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    public record Usuario(
        String id, String nombre, String apellido,
        String domicilio, String telefono,
        String email, String rol
    ) {}

    public record Registro(
        String nombre, String apellido, String domicilio,
        String telefono, String email, String password,
        String confirmarPassword, String rol, String codigoCargo
    ) {}

    public record GoogleEntrada(String idToken, String nonce) {}

    public record Credenciales(String email, String password) {}
    public record Sesion(String token, Usuario usuario) {}

    public record Perfil(
        String nombre, String apellido,
        String domicilio, String telefono
    ) {}

    public record Recuperacion(String email) {}
    public record Restablecer(String token, String password) {}
    public record CambioRol(String rol) {}

    private record Cuenta(Usuario usuario, String passHash) {}

    private final GoogleIdentityService google;

    @Value("${GUARDIAN_ADMIN_INVITE:}")
    private String adminInvite;

    @Value("${GUARDIAN_SUPERVISOR_INVITE:}")
    private String supervisorInvite;

    private final JdbcTemplate db;
    private final ObjectProvider<JavaMailSender> mail;
    private final BCryptPasswordEncoder encoder =
        new BCryptPasswordEncoder(12);

    private final SecureRandom random = new SecureRandom();

    @Value("${guardian.demo:true}")
    private boolean demo;

    @Value("${SMTP_HOST:}")
    private String smtpHost;

    @Value("${SMTP_FROM:guardian@guardian.test}")
    private String from;

    private static final Set<String> ROLES = Set.of(
        "ADMINISTRADOR", "SUPERVISOR", "OPERADOR", "AUDITOR"
    );

    private static final RowMapper<Usuario> USER_MAPPER = (rs, i) ->
        new Usuario(
            rs.getString("id"),
            rs.getString("nombre"),
            rs.getString("apellido"),
            rs.getString("domicilio"),
            rs.getString("telefono"),
            rs.getString("email"),
            rs.getString("rol")
        );

    public AuthService(
        JdbcTemplate db,
        ObjectProvider<JavaMailSender> mail,
        GoogleIdentityService google
    ) {
        this.google = google;
        this.db = db;
        this.mail = mail;
    }

    private ResponseStatusException error(
        HttpStatus status, String mensaje
    ) {
        return new ResponseStatusException(status, mensaje);
    }

    private String campo(String value, int max) {
        if (value == null || value.isBlank()
                || value.trim().length() > max) {
            throw error(HttpStatus.BAD_REQUEST, "Campo inválido");
        }
        return value.trim();
    }

    private String email(String value) {
        String result = campo(value, 150)
            .toLowerCase(Locale.ROOT);

        if (!result.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw error(HttpStatus.BAD_REQUEST, "Correo inválido");
        }
        return result;
    }

    private String password(String value) {
        if (value == null || value.isBlank()
                || value.length() < 8
                || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "La contraseña debe tener al menos 8 caracteres y hasta 72 bytes"
            );
        }
        return value;
    }

    private String generarToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder()
            .withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String bearer(String authorization) {
        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.length() <= 7) {
            throw error(HttpStatus.UNAUTHORIZED, "Sesión requerida");
        }
        return authorization.substring(7);
    }

    private Cuenta buscarCuenta(String email) {
        return db.query(
            "SELECT * FROM guardian_user WHERE email = ?",
            (rs, i) -> new Cuenta(
                USER_MAPPER.mapRow(rs, i),
                rs.getString("pass_hash")
            ),
            email
        ).stream().findFirst().orElse(null);
    }

    private Sesion crearSesion(Usuario usuario) {
        String token = generarToken();

        db.update(
            "INSERT INTO guardian_session VALUES (?, ?, ?)",
            hashToken(token),
            usuario.id(),
            System.currentTimeMillis() + 86400000L
        );

        return new Sesion(token, usuario);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void crearUsuariosDemo() {
        if (!demo) return;

        for (String rol : ROLES) {
            String correo = rol.equals("ADMINISTRADOR")
                ? "admin@guardian.test"
                : rol.toLowerCase(Locale.ROOT) + "@guardian.test";

            if (buscarCuenta(correo) == null) {
                db.update(
                    "INSERT INTO guardian_user VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID().toString(),
                    rol, "Demo", "Sin domicilio", "00000000",
                    correo, encoder.encode("123456"), rol
                );
            }
        }
    }

    @Transactional
    public Sesion registrar(Registro r) {
        String correo = email(r.email());
        String clave = password(r.password());

        if (!clave.equals(r.confirmarPassword())) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Las contraseñas no coinciden"
            );
        }

        Usuario u = new Usuario(
            UUID.randomUUID().toString(),
            campo(r.nombre(), 100),
            campo(r.apellido(), 100),
            campo(r.domicilio(), 200),
            campo(r.telefono(), 30),
            correo,
            rolRegistro(r.rol(), r.codigoCargo())
        );

        try {
            db.update(
                "INSERT INTO guardian_user VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                u.id(), u.nombre(), u.apellido(),
                u.domicilio(), u.telefono(), u.email(),
                encoder.encode(clave), u.rol()
            );
        } catch (DuplicateKeyException e) {
            throw error(HttpStatus.CONFLICT, "Correo registrado");
        }

        return crearSesion(u);
    }

    private String rolRegistro(String solicitado, String codigo) {

        String rol = solicitado == null || solicitado.isBlank()
            ? "OPERADOR"
            : solicitado.trim().toUpperCase(Locale.ROOT);

        if ("OPERADOR".equals(rol)) {
            return rol;
        }

        String autorizado = switch (rol) {
            case "ADMINISTRADOR" -> adminInvite;
            case "SUPERVISOR" -> supervisorInvite;
            default -> "";
        };

        if (autorizado.isBlank() || codigo == null
                || !MessageDigest.isEqual(
                    autorizado.getBytes(StandardCharsets.UTF_8),
                    codigo.getBytes(StandardCharsets.UTF_8)
                )) {
            throw error(
                HttpStatus.FORBIDDEN,
                "Código de cargo inválido o acceso no autorizado"
            );
        }

        return rol;
    }

    public String googleChallenge() {
        return google.desafio();
    }

    private String nombreGoogle(String dato, String alternativa) {
        String nombre = dato == null || dato.isBlank()
            ? alternativa
            : dato.trim();

        return nombre.substring(0, Math.min(nombre.length(), 100));
    }

    @Transactional
    public Sesion loginGoogle(GoogleEntrada entrada) {

        GoogleIdentityService.Identidad identidad = google.validar(
            entrada.idToken(), entrada.nonce()
        );

        String correo = email(identidad.email());

        if (correo.endsWith("@guardian.test")) {
            throw error(HttpStatus.FORBIDDEN, "Correo reservado");
        }

        Usuario existente = db.query(
            """
            SELECT u.* FROM guardian_user u
            JOIN guardian_google g ON g.user_id = u.id
            WHERE g.google_sub = ?
            """,
            USER_MAPPER,
            identidad.sub()
        ).stream().findFirst().orElse(null);

        if (existente != null) {
            return crearSesion(existente);
        }

        if (buscarCuenta(correo) != null) {
            throw error(
                HttpStatus.CONFLICT,
                "El correo ya pertenece a otra cuenta"
            );
        }

        Usuario u = new Usuario(
            UUID.randomUUID().toString(),
            nombreGoogle(identidad.nombre(), "Usuario"),
            nombreGoogle(identidad.apellido(), "Google"),
            "Sin registrar",
            "Sin registrar",
            correo,
            "OPERADOR"
        );

        try {
            db.update(
                "INSERT INTO guardian_user VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                u.id(), u.nombre(), u.apellido(),
                u.domicilio(), u.telefono(), u.email(),
                encoder.encode(generarToken()), u.rol()
            );

            db.update(
                "INSERT INTO guardian_google VALUES (?, ?)",
                identidad.sub(), u.id()
            );
        } catch (DuplicateKeyException e) {
            throw error(HttpStatus.CONFLICT, "Cuenta ya registrada");
        }

        return crearSesion(u);
    }

    public Sesion login(Credenciales c) {
        Cuenta cuenta = buscarCuenta(email(c.email()));

        if (cuenta == null || c.password() == null
                || !encoder.matches(c.password(), cuenta.passHash())) {
            throw error(
                HttpStatus.UNAUTHORIZED,
                "Credenciales incorrectas"
            );
        }

        return crearSesion(cuenta.usuario());
    }

    public Usuario me(String authorization) {
        return db.query(
            """
            SELECT u.* FROM guardian_user u
            JOIN guardian_session s ON s.user_id = u.id
            WHERE s.token_hash = ? AND s.expires > ?
            """,
            USER_MAPPER,
            hashToken(bearer(authorization)),
            System.currentTimeMillis()
        ).stream().findFirst().orElseThrow(
            () -> error(HttpStatus.UNAUTHORIZED, "Sesión inválida")
        );
    }

    public Usuario actualizarPerfil(String auth, Perfil p) {
        Usuario u = me(auth);

        db.update(
            """
            UPDATE guardian_user
            SET nombre=?, apellido=?, domicilio=?, telefono=?
            WHERE id=?
            """,
            campo(p.nombre(), 100),
            campo(p.apellido(), 100),
            campo(p.domicilio(), 200),
            campo(p.telefono(), 30),
            u.id()
        );

        return me(auth);
    }

    public void logout(String authorization) {
        db.update(
            "DELETE FROM guardian_session WHERE token_hash=?",
            hashToken(bearer(authorization))
        );
    }

    private void verificarAdmin(String auth) {
        if (!me(auth).rol().equals("ADMINISTRADOR")) {
            throw error(
                HttpStatus.FORBIDDEN,
                "Solo el administrador tiene permiso"
            );
        }
    }

    public List<Usuario> listarUsuarios(String auth) {
        verificarAdmin(auth);
        return db.query(
            "SELECT * FROM guardian_user ORDER BY nombre",
            USER_MAPPER
        );
    }

    public Usuario cambiarRol(
        String auth, String id, CambioRol cambio
    ) {
        verificarAdmin(auth);

        if (me(auth).id().equals(id)
                || cambio.rol() == null
                || !ROLES.contains(cambio.rol())) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Cambio de rol no permitido"
            );
        }

        int filas = db.update(
            "UPDATE guardian_user SET rol=? WHERE id=?",
            cambio.rol(), id
        );

        if (filas == 0) {
            throw error(
                HttpStatus.NOT_FOUND,
                "Usuario no encontrado"
            );
        }

        return db.query(
            "SELECT * FROM guardian_user WHERE id=?",
            USER_MAPPER, id
        ).get(0);
    }

    @Transactional
    public void recuperar(Recuperacion solicitud) {
        Cuenta cuenta = buscarCuenta(email(solicitud.email()));
        if (cuenta == null) return;

        Integer googleCuenta = db.queryForObject(
            "SELECT COUNT(*) FROM guardian_google WHERE user_id = ?",
            Integer.class, cuenta.usuario().id()
        );

        if (googleCuenta != null && googleCuenta > 0) return;

        long ahora = System.currentTimeMillis();

        Integer activo = db.queryForObject(
            """
            SELECT COUNT(*) FROM guardian_reset
            WHERE user_id=? AND expires>?
            """,
            Integer.class,
            cuenta.usuario().id(),
            ahora + 840000L
        );

        if (activo != null && activo > 0) return;

        String code = generarToken();

        db.update(
            "DELETE FROM guardian_reset WHERE user_id=?",
            cuenta.usuario().id()
        );

        db.update(
            "INSERT INTO guardian_reset VALUES (?, ?, ?)",
            hashToken(code),
            cuenta.usuario().id(),
            ahora + 900000L
        );

        if (!smtpHost.isBlank()) {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(from);
            mensaje.setTo(cuenta.usuario().email());
            mensaje.setSubject("Modo Guardian - Recuperación");
            mensaje.setText(
                "Código válido por 15 minutos: " + code
            );

            mail.getObject().send(mensaje);
        } else if (demo) {
            System.out.println(
                "RECUPERACION DEMO PARA " +
                cuenta.usuario().email() + ": " + code
            );
        }
    }

    @Transactional
    public void restablecer(Restablecer solicitud) {
        String token = hashToken(campo(solicitud.token(), 100));
        String clave = password(solicitud.password());

        List<String> usuarios = db.queryForList(
            """
            SELECT user_id FROM guardian_reset
            WHERE token_hash=? AND expires>?
            """,
            String.class, token, System.currentTimeMillis()
        );

        if (usuarios.isEmpty()) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Código vencido o inválido"
            );
        }

        String id = usuarios.get(0);

        if (db.update(
                "DELETE FROM guardian_reset WHERE token_hash=?",
                token
            ) != 1) {
            throw error(HttpStatus.BAD_REQUEST, "Código utilizado");
        }

        db.update(
            "UPDATE guardian_user SET pass_hash=? WHERE id=?",
            encoder.encode(clave), id
        );

        db.update(
            "DELETE FROM guardian_session WHERE user_id=?",
            id
        );
    }
}
