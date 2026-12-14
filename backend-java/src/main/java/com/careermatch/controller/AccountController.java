package com.careermatch.controller;

import java.time.Duration;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ContentDisposition;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.careermatch.dto.AccountSessionResponse;
import com.careermatch.dto.LoginRequest;
import com.careermatch.dto.SignupRequest;
import com.careermatch.service.AccountService;

@RestController
@RequestMapping("/api/auth")
public class AccountController {

    static final String SESSION_COOKIE = "CAREERMATCH_SESSION";

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/signup")
    public ResponseEntity<Map<String, String>> signup(@Valid @RequestBody SignupRequest request) {
        accountService.signup(request);
        return ResponseEntity.status(201)
                .cacheControl(CacheControl.noStore())
                .body(Map.of("message", "Your account was created. Sign in to continue."));
    }

    @PostMapping("/login")
    public ResponseEntity<AccountSessionResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        AccountService.SessionGrant grant = accountService.login(request);
        long remainingSeconds = Math.max(
                0,
                Duration.between(java.time.Instant.now(), grant.expiresAt()).toSeconds());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.SET_COOKIE,
                        sessionCookie(grant.sessionToken(), httpRequest, Duration.ofSeconds(remainingSeconds)).toString())
                .body(accountService.getSession(grant.sessionToken()));
    }

    @GetMapping("/session")
    public ResponseEntity<AccountSessionResponse> session(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(accountService.getSession(sessionToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken,
            HttpServletRequest request) {
        accountService.logout(sessionToken);
        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, sessionCookie("", request, Duration.ZERO).toString())
                .build();
    }

    @PutMapping("/cv")
    public ResponseEntity<Map<String, String>> saveCv(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken,
            @RequestBody JsonNode cvData) {
        accountService.saveCv(sessionToken, cvData);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("message", "Your CV was saved to your account."));
    }

    @GetMapping("/cv")
    public ResponseEntity<JsonNode> getCv(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(accountService.getCv(sessionToken));
    }

    @PostMapping(path = "/cv/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> saveCvPdf(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken,
            @RequestParam("cv") MultipartFile cv) throws java.io.IOException {
        String fileName = accountService.saveCvPdf(sessionToken, cv.getOriginalFilename(), cv.getBytes());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("message", "Saved " + fileName + " to your account."));
    }

    @GetMapping("/cv/pdf")
    public ResponseEntity<byte[]> downloadCvPdf(
            @CookieValue(name = SESSION_COOKIE, required = false) String sessionToken) {
        AccountService.CvPdf cv = accountService.getCvPdf(sessionToken);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(cv.fileName(), java.nio.charset.StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(cv.bytes());
    }

    private ResponseCookie sessionCookie(String token, HttpServletRequest request, Duration maxAge) {
        return ResponseCookie.from(SESSION_COOKIE, token)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAge)
                .build();
    }
}
