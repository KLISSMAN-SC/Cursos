package com.aulabreve.catalogo.config;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.authorization.AuthorityAuthorizationManager;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.jwt.JwtDecoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(

            HttpSecurity http,

            JwtDecoder jwtDecoder,

            JwtAuthenticationConverter jwtAuthenticationConverter

    ) throws Exception {

        http

            // CONFIGURACION CORS

            .cors(Customizer.withDefaults())


            // API REST SIN SESION HTTP

            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .requestCache(cache -> cache.disable())


            // REGLAS DE AUTORIZACION

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()


                // ACTUATOR

                .requestMatchers(
                    HttpMethod.GET,
                    "/actuator/health",
                    "/actuator/health/**"
                ).permitAll()


                // CATEGORIAS PUBLICAS

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/categories",
                    "/api/v1/categories/*"
                ).permitAll()


                // ETIQUETAS PUBLICAS

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/tags",
                    "/api/v1/tags/*"
                ).permitAll()


                // CURSOS PUBLICOS

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/courses",
                    "/api/v1/courses/*"
                ).permitAll()


                // Solo el estudiante del JWT puede consultar sus cursos.
                .requestMatchers(HttpMethod.GET, "/api/internal/progreso/cursos")
                    .hasAuthority("ESTUDIANTE")
                .requestMatchers(HttpMethod.POST, "/api/internal/progreso/autorizar")
                    .hasAuthority("ESTUDIANTE")

                // ADMINISTRACION DEL CATALOGO

                .requestMatchers(
                    "/api/v1/admin/**"
                ).access(
                    AuthorizationManagers.allOf(

                        AuthorityAuthorizationManager
                            .hasAuthority("SCOPE_aulabreve.api"),

                        AuthorityAuthorizationManager
                            .hasAuthority("ADMIN_CATALOGO")
                    )
                )


                // DENEGAR ENDPOINTS NO CONFIGURADOS

                .anyRequest().denyAll()
            )


            // VALIDACION DE JWT

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt -> jwt

                    .decoder(jwtDecoder)

                    .jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                )
            )


            // RESPUESTAS DE AUTENTICACION

            .exceptionHandling(exceptions ->
                exceptions.authenticationEntryPoint(
                    new BearerTokenAuthenticationEntryPoint()
                )
            );

        return http.build();
    }
}
