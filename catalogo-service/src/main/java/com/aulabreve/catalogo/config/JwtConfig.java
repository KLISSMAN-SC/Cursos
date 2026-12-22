package com.aulabreve.catalogo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.DelegatingJwtGrantedAuthoritiesConverter;

@Configuration
public class JwtConfig {

    @Value("${app.auth.issuer}")
    private String issuer;

    @Value("${app.auth.jwk-set-uri}")
    private String jwkSetUri;

    @Value("${app.auth.audience}")
    private String audience;


    // CONFIGURAR DECODIFICADOR JWT

    @Bean
    public JwtDecoder jwtDecoder() {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withJwkSetUri(jwkSetUri)
            .jwsAlgorithm(SignatureAlgorithm.RS256)
            .build();

        decoder.setJwtValidator(
            crearValidador(issuer, audience)
        );

        return decoder;
    }


    // VALIDAR EMISOR, FECHAS Y CLAIMS

    public static OAuth2TokenValidator<Jwt> crearValidador(
            String issuer,
            String audience) {

        OAuth2TokenValidator<Jwt> validadorEstandar =
            JwtValidators.createDefaultWithIssuer(issuer);

        OAuth2TokenValidator<Jwt> validadorPersonalizado = jwt -> {

            // VALIDAR AUDIENCIA

            if (jwt.getAudience() == null
                    || !jwt.getAudience().contains(audience)) {

                return tokenInvalido(
                    "La audiencia del access token no es valida"
                );
            }


            // VALIDAR EXISTENCIA DEL VENCIMIENTO

            if (jwt.getExpiresAt() == null) {

                return tokenInvalido(
                    "El access token no tiene vencimiento"
                );
            }


            // VALIDAR IDENTIFICADOR DEL USUARIO

            try {

                Integer usuarioId =
                    Integer.parseInt(jwt.getSubject());

                if (usuarioId <= 0) {

                    return tokenInvalido(
                        "El identificador del usuario no es valido"
                    );
                }

            } catch (NumberFormatException ex) {

                return tokenInvalido(
                    "El identificador del usuario no es valido"
                );
            }

            return OAuth2TokenValidatorResult.success();
        };

        return new DelegatingOAuth2TokenValidator<>(
            validadorEstandar,
            validadorPersonalizado
        );
    }


    // GENERAR ERROR DE TOKEN INVALIDO

    private static OAuth2TokenValidatorResult tokenInvalido(
            String mensaje) {

        return OAuth2TokenValidatorResult.failure(
            new OAuth2Error(
                "invalid_token",
                mensaje,
                null
            )
        );
    }


    // CONVERTIR SCOPES Y ROLES EN AUTORIDADES

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter scopes =
            new JwtGrantedAuthoritiesConverter();

        JwtGrantedAuthoritiesConverter roles =
            new JwtGrantedAuthoritiesConverter();

        roles.setAuthoritiesClaimName("roles");

        roles.setAuthorityPrefix("");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
            new DelegatingJwtGrantedAuthoritiesConverter(
                scopes,
                roles
            )
        );

        return converter;
    }
}
