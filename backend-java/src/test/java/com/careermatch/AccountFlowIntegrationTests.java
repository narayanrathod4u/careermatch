package com.careermatch;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountFlowIntegrationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void signupStoresHashedPasswordAndSupportsEmailLoginAndPrivateCv() throws Exception {
        ResponseEntity<String> dashboardPage = restTemplate.getForEntity("/dashboard", String.class);
        assertEquals(HttpStatus.OK, dashboardPage.getStatusCode());
        assertTrue(dashboardPage.getBody().contains("account-dashboard"));
        assertTrue(dashboardPage.getBody().contains("save-cv-to-account"));

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = suffix + "@example.test";
        String phone = "+1415555" + String.format("%04d", Math.floorMod(suffix.hashCode(), 10_000));
        String password = "CareerMatch!Secure-2026";

        ResponseEntity<JsonNode> signup = restTemplate.postForEntity(
                "/api/auth/signup",
                Map.of(
                        "email", email,
                        "password", password),
                JsonNode.class);
        assertEquals(HttpStatus.CREATED, signup.getStatusCode());
        assertNotNull(signup.getBody());
        assertEquals("Your account was created. Sign in to continue.", signup.getBody().path("message").asText());

        ResponseEntity<JsonNode> duplicateSignup = restTemplate.postForEntity(
                "/api/auth/signup",
                Map.of("email", email, "password", password),
                JsonNode.class);
        assertEquals(HttpStatus.CONFLICT, duplicateSignup.getStatusCode());

        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM user_accounts WHERE email = ?",
                String.class,
                email);
        assertNotEquals(password, passwordHash);
        assertTrue(passwordEncoder.matches(password, passwordHash));
        ResponseEntity<JsonNode> badLogin = restTemplate.postForEntity(
                "/api/auth/login",
                Map.of("email", email, "password", "incorrect-password"),
                JsonNode.class);
        assertEquals(HttpStatus.UNAUTHORIZED, badLogin.getStatusCode());
        assertEquals("Invalid email or password.", badLogin.getBody().path("detail").asText());

        ResponseEntity<JsonNode> login = restTemplate.postForEntity(
                "/api/auth/login",
                Map.of("email", email.toUpperCase(java.util.Locale.ROOT), "password", password),
                JsonNode.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        assertEquals("no-store", login.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
        assertEquals(email, login.getBody().path("email").asText());
        String sessionCookie = login.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertNotNull(sessionCookie);
        assertTrue(sessionCookie.contains("HttpOnly"));
        assertTrue(sessionCookie.contains("SameSite=Strict"));
        String sessionToken = sessionCookie.split(";", 2)[0].substring("CAREERMATCH_SESSION=".length());

        HttpHeaders sessionHeaders = new HttpHeaders();
        sessionHeaders.add(HttpHeaders.COOKIE, "CAREERMATCH_SESSION=" + sessionToken);
        HttpEntity<Void> sessionRequest = new HttpEntity<>(sessionHeaders);
        ResponseEntity<JsonNode> session = restTemplate.exchange(
                "/api/auth/session", HttpMethod.GET, sessionRequest, JsonNode.class);
        assertEquals(HttpStatus.OK, session.getStatusCode());
        assertEquals(email, session.getBody().path("email").asText());

        Map<String, Object> cv = Map.of(
                "fullName", "Jordan Taylor",
                "headline", "Product Designer",
                "email", email,
                "phone", phone,
                "experience", java.util.List.of(Map.of(
                        "position", "Designer",
                        "company", "Example Studio")),
                "skills", java.util.List.of("Figma", "Research"));
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> cvRequest = new HttpEntity<>(cv, jsonHeaders);
        ResponseEntity<JsonNode> savedCv = restTemplate.exchange(
                "/api/auth/cv", HttpMethod.PUT, withCookie(cvRequest, sessionToken), JsonNode.class);
        assertEquals(HttpStatus.OK, savedCv.getStatusCode());

        ResponseEntity<JsonNode> loadedCv = restTemplate.exchange(
                "/api/auth/cv", HttpMethod.GET, sessionRequest, JsonNode.class);
        assertEquals(HttpStatus.OK, loadedCv.getStatusCode());
        assertEquals("no-store", loadedCv.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
        assertEquals("Jordan Taylor", loadedCv.getBody().path("fullName").asText());
        assertEquals("Designer", loadedCv.getBody().path("experience").get(0).path("position").asText());

        byte[] pdf = "%PDF-1.7\nCareerMatch account CV\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("cv", namedResource(pdf, "jordan-cv.pdf"));
        HttpHeaders multipartHeaders = new HttpHeaders();
        multipartHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> uploadRequest = new HttpEntity<>(parts, multipartHeaders);
        ResponseEntity<JsonNode> uploadedPdf = restTemplate.postForEntity(
                "/api/auth/cv/pdf",
                withCookie(uploadRequest, sessionToken),
                JsonNode.class);
        assertEquals(HttpStatus.OK, uploadedPdf.getStatusCode());

        ResponseEntity<byte[]> downloadedPdf = restTemplate.exchange(
                "/api/auth/cv/pdf", HttpMethod.GET, sessionRequest, byte[].class);
        assertEquals(HttpStatus.OK, downloadedPdf.getStatusCode());
        assertEquals("no-store", downloadedPdf.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
        assertArrayEquals(pdf, downloadedPdf.getBody());
        assertTrue(downloadedPdf.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("jordan-cv.pdf"));

        ResponseEntity<Void> logout = restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                sessionRequest,
                Void.class);
        assertEquals(HttpStatus.NO_CONTENT, logout.getStatusCode());
        ResponseEntity<JsonNode> expiredSession = restTemplate.getForEntity("/api/auth/session", JsonNode.class);
        assertEquals(HttpStatus.UNAUTHORIZED, expiredSession.getStatusCode());
    }

    private <T> HttpEntity<T> withCookie(HttpEntity<T> request, String sessionToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(request.getHeaders());
        headers.add(HttpHeaders.COOKIE, "CAREERMATCH_SESSION=" + sessionToken);
        return new HttpEntity<>(request.getBody(), headers);
    }

    private ByteArrayResource namedResource(byte[] content, String filename) {
        return new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }
}
