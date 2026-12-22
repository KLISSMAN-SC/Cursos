package com.aulabreve.catalogo.security;

import com.aulabreve.catalogo.config.JwtConfig;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.RSAPrivateKey;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "app.auth.issuer=http://localhost:8081",
    "app.auth.audience=aulabreve-api",
    "app.auth.frontend-origin=http://localhost:4200"
})
@AutoConfigureMockMvc
@Transactional
@Import(CatalogoSecurityTest.ConfiguracionPruebas.class)
class CatalogoSecurityTest {

    private static final String ISSUER =
        "http://localhost:8081";

    private static final String AUDIENCE =
        "aulabreve-api";

    private static final String SCOPE =
        "aulabreve.api";

    private static final String ADMIN =
        "ADMIN_CATALOGO";

    private static final String RUTA_ADMIN =
        "/api/v1/admin/categories";


    // CLAVES RSA EXCLUSIVAS DE PRUEBAS

    private static final KeyPair CLAVES =
        generarClaves();

    private static final KeyPair OTRAS_CLAVES =
        generarClaves();


    @Autowired
    private MockMvc mockMvc;


    // DECODIFICADOR EXCLUSIVO DE PRUEBAS

    @TestConfiguration
    static class ConfiguracionPruebas {

        @Bean
        @Primary
        JwtDecoder jwtDecoderPruebas() {

            NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withPublicKey(
                    (RSAPublicKey) CLAVES.getPublic()
                ).build();

            decoder.setJwtValidator(
                JwtConfig.crearValidador(
                    ISSUER,
                    AUDIENCE
                )
            );

            return decoder;
        }
    }


    // PRUEBA 1: CATALOGO PUBLICO

    @Test
    void debePermitirCatalogoSinToken() throws Exception {

        mockMvc.perform(
            get("/api/v1/courses")
        )
        .andExpect(status().isOk());
    }


    // PRUEBA 2: ADMINISTRACION SIN TOKEN

    @Test
    void debeRechazarAdministracionSinToken() throws Exception {

        mockMvc.perform(
            get(RUTA_ADMIN)
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 3: TOKEN MALFORMADO

    @Test
    void debeRechazarTokenMalformado() throws Exception {

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer token-invalido"
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 4: ESTUDIANTE SIN PERMISOS ADMIN

    @Test
    void debeRechazarEstudiante() throws Exception {

        String token = tokenValido("ESTUDIANTE");

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isForbidden());
    }


    // PRUEBA 5: MODERADOR SIN PERMISOS ADMIN

    @Test
    void debeRechazarModerador() throws Exception {

        String token = tokenValido(
            "MODERADOR_COMUNIDAD"
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isForbidden());
    }


    // PRUEBA 6: ADMINISTRADOR SIN SCOPE

    @Test
    void debeRechazarAdministradorSinScope() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            AUDIENCE,
            "openid",
            "1",
            Instant.now().plusSeconds(900),
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isForbidden());
    }


    // PRUEBA 7: ADMINISTRADOR AUTORIZADO

    @Test
    void debePermitirAdministradorCrearCategoria() throws Exception {

        String token = tokenValido(ADMIN);

        mockMvc.perform(

            post(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )

                .contentType(MediaType.APPLICATION_JSON)

                .content("""
                    {
                        "nombre": "Categoria Prueba JWT",
                        "descripcion": "Prueba de seguridad"
                    }
                    """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.slug")
            .value("categoria-prueba-jwt"));
    }


    // PRUEBA 8: TOKEN VENCIDO

    @Test
    void debeRechazarTokenVencido() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            AUDIENCE,
            SCOPE,
            "1",
            Instant.now().minusSeconds(300),
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 9: EMISOR INCORRECTO

    @Test
    void debeRechazarEmisorIncorrecto() throws Exception {

        String token = generarToken(

            ADMIN,
            "http://otro-emisor:8081",
            AUDIENCE,
            SCOPE,
            "1",
            Instant.now().plusSeconds(900),
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 10: AUDIENCIA INCORRECTA

    @Test
    void debeRechazarAudienciaIncorrecta() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            "otra-api",
            SCOPE,
            "1",
            Instant.now().plusSeconds(900),
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 11: IDENTIFICADOR INVALIDO

    @Test
    void debeRechazarIdentificadorInvalido() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            AUDIENCE,
            SCOPE,
            "usuario-invalido",
            Instant.now().plusSeconds(900),
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 12: FIRMA INCORRECTA

    @Test
    void debeRechazarFirmaIncorrecta() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            AUDIENCE,
            SCOPE,
            "1",
            Instant.now().plusSeconds(900),
            OTRAS_CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 13: TOKEN SIN VENCIMIENTO

    @Test
    void debeRechazarTokenSinVencimiento() throws Exception {

        String token = generarToken(

            ADMIN,
            ISSUER,
            AUDIENCE,
            SCOPE,
            "1",
            null,
            CLAVES
        );

        mockMvc.perform(

            get(RUTA_ADMIN)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer " + token
                )
        )
        .andExpect(status().isUnauthorized());
    }


    // PRUEBA 14: CORS PARA ANGULAR

    @Test
    void debePermitirOrigenAngular() throws Exception {

        mockMvc.perform(

            options(RUTA_ADMIN)

                .header(
                    HttpHeaders.ORIGIN,
                    "http://localhost:4200"
                )

                .header(
                    HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                    "POST"
                )

                .header(
                    HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                    "Authorization, Content-Type"
                )
        )
        .andExpect(status().isOk())
        .andExpect(header().string(
            HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
            "http://localhost:4200"
        ));
    }


    // GENERAR TOKEN VALIDO

    private String tokenValido(String rol) throws Exception {

        return generarToken(

            rol,
            ISSUER,
            AUDIENCE,
            SCOPE,
            "1",
            Instant.now().plusSeconds(900),
            CLAVES
        );
    }


    // GENERAR JWT FIRMADO

    private String generarToken(

            String rol,
            String issuer,
            String audience,
            String scope,
            String subject,
            Instant expiration,
            KeyPair claves

    ) throws Exception {

        JWTClaimsSet.Builder claims =
            new JWTClaimsSet.Builder()

                .issuer(issuer)

                .subject(subject)

                .audience(audience)

                .issueTime(
                    Date.from(
                        Instant.now().minusSeconds(600)
                    )
                )

                .claim(
                    "scope",
                    List.of(scope)
                )

                .claim(
                    "roles",
                    List.of(rol)
                );

        if (expiration != null) {

            claims.expirationTime(
                Date.from(expiration)
            );
        }

        SignedJWT jwt = new SignedJWT(

            new JWSHeader(JWSAlgorithm.RS256),

            claims.build()
        );

        jwt.sign(
            new RSASSASigner(
                (RSAPrivateKey) claves.getPrivate()
            )
        );

        return jwt.serialize();
    }


    // GENERAR CLAVES RSA DE PRUEBA

    private static KeyPair generarClaves() {

        try {

            KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

            generator.initialize(2048);

            return generator.generateKeyPair();

        } catch (Exception ex) {

            throw new IllegalStateException(
                "No se pudieron generar las claves de prueba",
                ex
            );
        }
    }
}
