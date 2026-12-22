package com.aulabreve.catalogo.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class DerechosSecurityConfig {
    // Solo esta consulta interna acepta el secreto compartido con Comunidad.
    @Bean
    @Order(1)
    SecurityFilterChain derechosChain(HttpSecurity http,
            @Value("${app.derechos.token:}") String token) throws Exception {
        byte[] esperado = ("Bearer " + token).getBytes(StandardCharsets.UTF_8);
        http.securityMatcher("/api/v1/derechos")
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint()))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/api/v1/derechos").access((auth, ctx) -> {
                    var headers = Collections.list(ctx.getRequest().getHeaders(HttpHeaders.AUTHORIZATION));
                    boolean valido = !token.isBlank() && headers.size() == 1
                            && MessageDigest.isEqual(esperado, headers.get(0).getBytes(StandardCharsets.UTF_8));
                    return new AuthorizationDecision(valido);
                })
                .anyRequest().denyAll());
        return http.build();
    }
}
