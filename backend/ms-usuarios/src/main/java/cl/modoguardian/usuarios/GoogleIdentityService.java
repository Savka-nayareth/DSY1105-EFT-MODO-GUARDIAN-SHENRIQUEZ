package cl.modoguardian.usuarios;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GoogleIdentityService {

    private final SecureRandom random = new SecureRandom();

    private final ConcurrentHashMap<String, Long> nonces =
        new ConcurrentHashMap<>();

    private final NimbusJwtDecoder decoder = NimbusJwtDecoder
        .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
        .build();

    @Value("${GUARDIAN_GOOGLE_CLIENT_ID:32020694402-f66fgk1tsjiag9ponbkinm5ck2gqtkrb.apps.googleusercontent.com}")
    private String clientId;

    public record Identidad(
        String sub, String email, String nombre, String apellido
    ) {}

    private ResponseStatusException invalido() {
        return new ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Autenticación de Google inválida o vencida"
        );
    }

    public synchronized String desafio() {
        long ahora = System.currentTimeMillis();

        nonces.entrySet().removeIf(e -> e.getValue() <= ahora);

        if (nonces.size() >= 1000) {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Intente nuevamente en unos minutos"
            );
        }

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        String nonce = Base64.getUrlEncoder()
            .withoutPadding().encodeToString(bytes);

        nonces.put(nonce, ahora + 300000L);

        return nonce;
    }

    public Identidad validar(String token, String nonce) {

        if (token == null || token.isBlank()
                || token.length() > 12000
                || nonce == null || nonce.isBlank()) {
            throw invalido();
        }

        Long expires = nonces.remove(nonce);

        if (expires == null || expires <= System.currentTimeMillis()) {
            throw invalido();
        }

        Jwt jwt;

        try {
            jwt = decoder.decode(token);
        } catch (JwtException e) {
            throw invalido();
        }

        String issuer = jwt.getClaimAsString("iss");
        String email = jwt.getClaimAsString("email");
        String sub = jwt.getSubject();

        if (!("https://accounts.google.com".equals(issuer)
                || "accounts.google.com".equals(issuer))
                || jwt.getAudience() == null
                || jwt.getAudience().size() != 1
                || !jwt.getAudience().contains(clientId)
                || jwt.getExpiresAt() == null
                || !jwt.getExpiresAt().isAfter(Instant.now())
                || !nonce.equals(jwt.getClaimAsString("nonce"))
                || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                || email == null || email.isBlank()
                || sub == null || sub.isBlank()) {
            throw invalido();
        }

        return new Identidad(
            sub,
            email,
            jwt.getClaimAsString("given_name"),
            jwt.getClaimAsString("family_name")
        );
    }
}
