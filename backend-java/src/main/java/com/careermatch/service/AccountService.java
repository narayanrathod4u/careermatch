package com.careermatch.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.careermatch.dto.AccountSessionResponse;
import com.careermatch.dto.LoginRequest;
import com.careermatch.dto.SignupRequest;

@Service
public class AccountService {

    private static final java.time.Duration USER_SESSION_LIFETIME = java.time.Duration.ofHours(12);
    private static final int MAX_CV_JSON_LENGTH = 250_000;

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        int existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_accounts WHERE email = ?",
                Integer.class,
                email);
        if (existing > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account already uses that email address.");
        }

        try {
            jdbcTemplate.update(
                    """
                    INSERT INTO user_accounts
                        (id, email, password_hash, email_verified, phone_verified, created_at)
                    VALUES (?, ?, ?, TRUE, TRUE, ?)
                    """,
                    UUID.randomUUID().toString(),
                    email,
                    passwordEncoder.encode(request.password()),
                    Timestamp.from(Instant.now()));
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account already uses that email address.");
        }
    }

    @Transactional
    public SessionGrant login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        List<LoginAccount> accounts = jdbcTemplate.query(
                """
                SELECT id, password_hash FROM user_accounts WHERE email = ?
                """,
                (resultSet, rowNumber) -> new LoginAccount(
                        resultSet.getString("id"),
                        resultSet.getString("password_hash")),
                email);
        if (accounts.isEmpty() || !passwordEncoder.matches(request.password(), accounts.get(0).passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        LoginAccount account = accounts.get(0);
        Instant expiresAt = Instant.now().plus(USER_SESSION_LIFETIME);
        String sessionToken = createToken();
        jdbcTemplate.update(
                "INSERT INTO user_sessions (token_hash, user_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
                hashToken(sessionToken),
                account.id(),
                Timestamp.from(Instant.now()),
                Timestamp.from(expiresAt));
        return new SessionGrant(sessionToken, expiresAt);
    }

    @Transactional(readOnly = true)
    public AccountSessionResponse getSession(String sessionToken) {
        AccountSessionResponse response = findSession(sessionToken);
        if (response == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to your CareerMatch account to continue.");
        }
        return response;
    }

    @Transactional
    public void logout(String sessionToken) {
        if (sessionToken != null && !sessionToken.isBlank()) {
            jdbcTemplate.update("DELETE FROM user_sessions WHERE token_hash = ?", hashToken(sessionToken));
        }
    }

    @Transactional
    public void saveCv(String sessionToken, JsonNode cvData) {
        AccountSessionResponse account = getSession(sessionToken);
        if (cvData == null || !cvData.isObject() || cvData.toString().length() > MAX_CV_JSON_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CV data must be an object under 250 KB.");
        }
        if (text(cvData, "fullName").isBlank() || text(cvData, "headline").isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CV name and professional headline are required.");
        }
        if (text(cvData, "fullName").length() > 120 || text(cvData, "headline").length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CV name or headline is too long.");
        }

        try {
            jdbcTemplate.update(
                    "UPDATE user_accounts SET cv_json = ? WHERE id = ?",
                    objectMapper.writeValueAsString(cvData),
                    account.id());
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CV data could not be saved.");
        }
    }

    @Transactional(readOnly = true)
    public JsonNode getCv(String sessionToken) {
        AccountSessionResponse account = getSession(sessionToken);
        List<String> documents = jdbcTemplate.query(
                "SELECT cv_json FROM user_accounts WHERE id = ? AND cv_json IS NOT NULL",
                (resultSet, rowNumber) -> resultSet.getString("cv_json"),
                account.id());
        if (documents.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No saved CV was found.");
        }
        try {
            return objectMapper.readTree(documents.get(0));
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "The saved CV could not be read.");
        }
    }

    @Transactional
    public String saveCvPdf(String sessionToken, String submittedName, byte[] pdf) {
        AccountSessionResponse account = getSession(sessionToken);
        if (pdf == null || pdf.length < 5 || pdf.length > 5 * 1024 * 1024
                || !new String(pdf, 0, Math.min(pdf.length, 5), StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid PDF file up to 5 MB.");
        }
        String fileName = safeFileName(submittedName);
        jdbcTemplate.update(
                "UPDATE user_accounts SET cv_pdf = ?, cv_pdf_name = ? WHERE id = ?",
                pdf,
                fileName,
                account.id());
        return fileName;
    }

    @Transactional(readOnly = true)
    public CvPdf getCvPdf(String sessionToken) {
        AccountSessionResponse account = getSession(sessionToken);
        List<CvPdf> files = jdbcTemplate.query(
                "SELECT cv_pdf, cv_pdf_name FROM user_accounts WHERE id = ? AND cv_pdf IS NOT NULL",
                (resultSet, rowNumber) -> new CvPdf(
                        resultSet.getBytes("cv_pdf"),
                        resultSet.getString("cv_pdf_name")),
                account.id());
        if (files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No PDF CV has been uploaded.");
        }
        return files.get(0);
    }

    private AccountSessionResponse findSession(String sessionToken) {
        if (sessionToken == null || sessionToken.length() < 40 || sessionToken.length() > 64) {
            return null;
        }
        List<AccountSessionResponse> sessions = jdbcTemplate.query(
                """
                SELECT a.id, a.email, a.cv_json, a.cv_pdf_name
                FROM user_sessions s JOIN user_accounts a ON a.id = s.user_id
                WHERE s.token_hash = ? AND s.expires_at > ?
                """,
                (resultSet, rowNumber) -> new AccountSessionResponse(
                        resultSet.getString("id"),
                        resultSet.getString("email"),
                        resultSet.getString("cv_json") != null,
                        resultSet.getString("cv_pdf_name")),
                hashToken(sessionToken),
                Timestamp.from(Instant.now()));
        return sessions.isEmpty() ? null : sessions.get(0);
    }

    private String createToken() {
        byte[] token = new byte[32];
        secureRandom.nextBytes(token);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
    }

    private String hashToken(String token) {
        try {
            return java.util.HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required to protect session tokens.", exception);
        }
    }

    private String text(JsonNode node, String field) {
        return node.path(field).asText("").trim();
    }

    private String safeFileName(String submittedName) {
        String name = submittedName == null ? "" : submittedName.replace('\\', '/');
        int lastSlash = name.lastIndexOf('/');
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            name = "career-match-cv.pdf";
        }
        return name.length() <= 120 ? name : name.substring(name.length() - 120);
    }

    private record LoginAccount(
            String id,
            String passwordHash) {
    }

    public record SessionGrant(String sessionToken, Instant expiresAt) {
    }

    public record CvPdf(byte[] bytes, String fileName) {
    }
}
