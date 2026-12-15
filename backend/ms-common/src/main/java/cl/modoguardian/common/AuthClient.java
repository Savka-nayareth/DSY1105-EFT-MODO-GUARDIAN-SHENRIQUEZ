package cl.modoguardian.common;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

public class AuthClient {

    public record Usuario(
        String id, String nombre, String apellido,
        String domicilio, String telefono, String email, String rol
    ) {}

    private final RestClient client;

    public AuthClient(String authUrl) {
        SimpleClientHttpRequestFactory factory =
            new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(5000);

        client = RestClient.builder()
            .baseUrl(authUrl)
            .requestFactory(factory)
            .build();
    }

    public Usuario autenticar(String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Sesión requerida"
            );
        }

        try {
            Usuario usuario = client.get()
                .uri("/auth/me")
                .header("Authorization", token)
                .retrieve()
                .body(Usuario.class);

            if (usuario == null) {
                throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesión inválida"
                );
            }

            return usuario;

        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 401 ||
                e.getStatusCode().value() == 403) {
                throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesión no autorizada"
                );
            }

            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Servicio de usuarios no disponible"
            );

        } catch (RestClientException e) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo validar la sesión"
            );
        }
    }

    public Usuario autorizar(String token, String... roles) {
        Usuario usuario = autenticar(token);

        if (!Set.of(roles).contains(usuario.rol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Permiso denegado"
            );
        }

        return usuario;
    }
}
