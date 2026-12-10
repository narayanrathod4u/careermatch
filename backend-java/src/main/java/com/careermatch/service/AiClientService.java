package com.careermatch.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.RestClient;

@Service
public class AiClientService {

    private final RestClient restClient;
    private final String apiKey;

    public AiClientService(
            @Value("${careermatch.ai.base-url:http://127.0.0.1:8001}") String baseUrl,
            @Value("${careermatch.ai.api-key:}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public Map<?, ?> post(String path, byte[] body) {
        try {
            RestClient.RequestBodySpec request = restClient.post().uri(path).contentType(MediaType.APPLICATION_JSON);
            if (!apiKey.isBlank()) {
                request = request.header("X-API-Key", apiKey);
            }
            return request.body(body).retrieve().body(Map.class);
        } catch (RestClientException exception) {
            throw translateError(exception);
        }
    }

    public Map<?, ?> get(String path) {
        try {
            return restClient.get().uri(path).retrieve().body(Map.class);
        } catch (RestClientException exception) {
            throw translateError(exception);
        }
    }

    public Map<?, ?> analyzeResume(MultipartFile file) {
        try {
            ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
            MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
            form.add("file", resource);

            RestClient.RequestBodySpec request = restClient.post()
                    .uri("/api/ai/analyze-resume")
                    .contentType(MediaType.MULTIPART_FORM_DATA);
            if (!apiKey.isBlank()) {
                request = request.header("X-API-Key", apiKey);
            }
            return request.body(form).retrieve().body(Map.class);
        } catch (RestClientException | java.io.IOException exception) {
            throw translateError(exception);
        }
    }

    private ResponseStatusException translateError(Exception exception) {
        if (exception instanceof RestClientResponseException responseException) {
            return new ResponseStatusException(
                    HttpStatusCode.valueOf(responseException.getStatusCode().value()),
                    "Python AI service request failed.");
        }
        return new ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_GATEWAY,
                "Python AI service is unavailable.");
    }
}
