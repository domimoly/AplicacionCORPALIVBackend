package cl.corpaliv.contenidos.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

// SEGURIDAD: define qué endpoints son públicos y cuáles necesitan un token JWT.
// EXPLICAR: el visitante de la app NO inicia sesión, así que los GET de contenido son públicos.
// Crear, modificar y eliminar (POST, PUT, DELETE) exigen un token con rol ADMIN o GESTOR; las listas '/admin'
// (que incluyen borradores) también las puede ver un ANALISTA. El token se obtiene al iniciar sesión en ms-admin
// (POST /auth/login) y trae el rol en el dato "rol". Un COLABORADOR (persona registrada desde la app) no puede
// modificar contenidos aunque tenga un token válido.
@Configuration
public class SecurityConfig {

    // Misma clave que usa ms-admin para firmar los tokens (viene de application.properties)
    @Value("${jwt.secret}")
    private String secret;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            // IMPORTANTE: Spring revisa las reglas EN ORDEN y usa la primera que coincide.
            // Por eso '/admin' va ANTES de 'cualquier GET'.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/doc/**", "/v3/api-docs/**", "/swagger-ui/**").permitAll()
                // Listas '/admin' (incluyen borradores): las puede VER un ADMIN, GESTOR o ANALISTA
                .requestMatchers(HttpMethod.GET, "/programas/admin", "/historias/admin",
                        "/indicadores/admin").hasAnyRole("ADMIN", "GESTOR", "ANALISTA")
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                // Crear, modificar y eliminar: solo ADMIN o GESTOR (el ANALISTA lee y el COLABORADOR no entra)
                .anyRequest().hasAnyRole("ADMIN", "GESTOR")
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles()))
            );

        return http.build();
    }

    // Lee el dato "rol" del token (por ejemplo "GESTOR") y lo convierte en la autoridad "ROLE_GESTOR" que entiende hasRole()
    private JwtAuthenticationConverter convertidorDeRoles() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("rol");
        autoridades.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(autoridades);
        return convertidor;
    }

    // Valida la firma del token con la clave secreta (HMAC). Si la firma no coincide, el token se rechaza (401)
    @Bean
    public JwtDecoder jwtDecoder() {
        SecretKeySpec key = new SecretKeySpec(
            secret.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256"
        );

        return NimbusJwtDecoder.withSecretKey(key).build();
    }
}
