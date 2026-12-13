package com.Interview_Management.Backend.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiSecurityTest {
    private static final String SUBJECT = UUID.randomUUID().toString();
    private static HttpServer keys;
    private static ECKey signingKey;
    private static String project;

    @DynamicPropertySource
    static void configureTestIssuer(DynamicPropertyRegistry properties) throws Exception {
        signingKey = new ECKeyGenerator(Curve.P_256).keyID("test").generate();
        keys = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        keys.createContext("/auth/v1/.well-known/jwks.json", exchange -> {
            byte[] body = new JWKSet(signingKey.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        keys.start();
        project = "http://127.0.0.1:" + keys.getAddress().getPort();
        properties.add("SUPABASE_URL", () -> project);
    }

    @AfterAll
    static void stopKeyServer() { if (keys != null) keys.stop(0); }

    @LocalServerPort
    int port;

    private int status(String path, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/" + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private String token(ECKey key, String issuer, String audience, String role, String subject, Instant expires) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(issuer).subject(subject).audience(audience)
                .claim("role", role).expirationTime(Date.from(expires)).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.ES256).keyID("test").build(), claims);
        jwt.sign(new ECDSASigner(key));
        return jwt.serialize();
    }

    @Test
    void healthIsPublicButApplicationDataRequiresTrustedProjectUser() throws Exception {
        assertEquals(200, status("hello", null));
        assertEquals(401, status("companies", null));
        String issuer = project + "/auth/v1";
        Instant expiry = Instant.now().plusSeconds(300);
        assertEquals(200, status("companies", token(signingKey, issuer, "authenticated", "authenticated", SUBJECT, expiry)));
        assertEquals(401, status("companies", token(signingKey, "https://other.invalid/auth/v1", "authenticated", "authenticated", SUBJECT, expiry)));
        assertEquals(401, status("companies", token(signingKey, issuer, "other", "authenticated", SUBJECT, expiry)));
        assertEquals(401, status("companies", token(signingKey, issuer, "authenticated", "service_role", SUBJECT, expiry)));
        assertEquals(401, status("companies", token(signingKey, issuer, "authenticated", "authenticated", "not-a-uuid", expiry)));
        assertEquals(401, status("companies", token(signingKey, issuer, "authenticated", "authenticated", SUBJECT, Instant.now().minusSeconds(300))));
        assertEquals(401, status("companies", token(new ECKeyGenerator(Curve.P_256).generate(), issuer, "authenticated", "authenticated", SUBJECT, expiry)));
    }

    @Test
    void aCompanyCreatedByOneSignedInAccountCannotBeAccessedByAnother() throws Exception {
        String issuer = project + "/auth/v1";
        Instant expiry = Instant.now().plusSeconds(300);
        String owner = token(signingKey, issuer, "authenticated", "authenticated", SUBJECT, expiry);
        String other = token(signingKey, issuer, "authenticated", "authenticated", UUID.randomUUID().toString(), expiry);
        var client = HttpClient.newHttpClient();
        var create = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/companies"))
                .header("Authorization", "Bearer " + owner).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"companyName\":\"Private account fixture\"}")).build();
        var created = client.send(create, HttpResponse.BodyHandlers.discarding());
        assertEquals(201, created.statusCode());
        var location = URI.create(created.headers().firstValue("Location").orElseThrow());
        try {
            var get = HttpRequest.newBuilder(location).header("Authorization", "Bearer " + other).GET().build();
            assertEquals(404, client.send(get, HttpResponse.BodyHandlers.discarding()).statusCode());
            var delete = HttpRequest.newBuilder(location).header("Authorization", "Bearer " + other).DELETE().build();
            assertEquals(404, client.send(delete, HttpResponse.BodyHandlers.discarding()).statusCode());
            var ownGet = HttpRequest.newBuilder(location).header("Authorization", "Bearer " + owner).GET().build();
            assertEquals(200, client.send(ownGet, HttpResponse.BodyHandlers.discarding()).statusCode());
        } finally {
            var cleanup = HttpRequest.newBuilder(location).header("Authorization", "Bearer " + owner).DELETE().build();
            client.send(cleanup, HttpResponse.BodyHandlers.discarding());
        }
    }
}
