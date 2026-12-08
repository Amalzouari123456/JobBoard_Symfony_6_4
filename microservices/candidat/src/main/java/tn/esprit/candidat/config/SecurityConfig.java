package tn.esprit.candidat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

// Atelier "Securisation d'un microservice avec Keycloak"
// - Candidat est un OAuth2 Resource Server : chaque requete doit porter un JWT emis par Keycloak.
// - Les roles du client "candidat-service" (user, admin) sont lus dans le token
//   (claim resource_access.candidat-service.roles) et deviennent ROLE_user / ROLE_admin.
// - @EnableMethodSecurity active @PreAuthorize sur les methodes du controleur.
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    // Client Keycloak dont on lit les roles
    private static final String CLIENT_ID = "candidat-service";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                // API REST sans session : le token est envoye a chaque requete
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // la console H2 s'affiche dans des frames
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // NB de l'enonce : /actuator reste accessible sans token
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/h2/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // tout le reste : token obligatoire (les roles sont verifies par @PreAuthorize)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter())));
        return http.build();
    }

    // Extrait les roles du client "candidat-service" du token Keycloak :
    // "resource_access": { "candidat-service": { "roles": ["admin"] } }  ->  ROLE_admin
    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> keycloakRolesConverter() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = extractClientRoles(jwt);
            // nom affiche : l'utilisateur Keycloak (ahmed, amine) plutot que son identifiant technique
            String username = jwt.getClaimAsString("preferred_username");
            return new JwtAuthenticationToken(jwt, authorities, username != null ? username : jwt.getSubject());
        };
    }

    @SuppressWarnings("unchecked")
    private Collection<GrantedAuthority> extractClientRoles(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess == null || !(resourceAccess.get(CLIENT_ID) instanceof Map<?, ?> client)) {
            return List.of();
        }
        Object roles = client.get("roles");
        if (!(roles instanceof Collection<?> list)) {
            return List.of();
        }
        return list.stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
