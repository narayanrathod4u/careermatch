package com.careermatch;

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

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.careermatch.model.Job;
import com.careermatch.repository.JobApplicationRepository;
import com.careermatch.repository.JobRepository;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CareerMatchApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void rootServesTheBackendLandingPage() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity("/", String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML));
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("CareerMatch — Find work that fits"));
        assertTrue(response.getBody().contains("id=\"role-search\""));
        assertTrue(response.getBody().contains("id=\"career-search-suggestions\""));
        assertTrue(response.getBody().contains("id=\"location-search-suggestions\""));
        assertTrue(response.getBody().contains("id=\"candidate-skills\""));
        assertTrue(response.getBody().contains("/js/app.js?v=6"));
        assertTrue(response.getBody().contains("id=\"account-access\""));
        assertTrue(response.getBody().contains("id=\"account-login-form\""));
        assertTrue(response.getBody().contains("id=\"account-signup-form\""));
        assertTrue(response.getBody().contains("id=\"account-login-email\""));
        assertFalse(response.getBody().contains("id=\"account-verify-form\""));
        assertTrue(response.getBody().contains("id=\"cv-builder\""));
        assertTrue(response.getBody().contains("id=\"match-status\""));
        assertTrue(response.getBody().contains("id=\"job-list\""));
        assertTrue(response.getBody().contains("id=\"empty-message\""));
    }

    @Test
    void frontendStylesAndInteractionsAreServed() {
        ResponseEntity<String> styles = restTemplate.getForEntity("/css/app.css", String.class);
        ResponseEntity<String> script = restTemplate.getForEntity("/js/app.js", String.class);

        assertEquals(HttpStatus.OK, styles.getStatusCode());
        assertEquals(HttpStatus.OK, script.getStatusCode());
        assertNotNull(styles.getBody());
        assertNotNull(script.getBody());
        assertTrue(styles.getBody().contains(".jobs-layout"));
        assertTrue(styles.getBody().contains(".job-match-insight"));
        assertTrue(script.getBody().contains("async function loadJobs"));
        assertTrue(script.getBody().contains("/api/saved-jobs"));
        assertTrue(script.getBody().contains("/api/ai/match-jobs"));
        assertTrue(script.getBody().contains("/api/ai/health"));
        assertTrue(script.getBody().contains("name=\"storageConsent\""));
    }

    @Test
    void careerCatalogIsLoadedFromTheDatabase() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/api/career-catalog", JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isArray());
        assertTrue(response.getBody().toString().contains("Information Technology"));
        assertTrue(response.getBody().toString().contains("Software Developer"));
        assertTrue(response.getBody().toString().contains("Communication Skills"));
        assertTrue(response.getBody().toString().contains("Hybrid"));
    }

    @Test
    void worldwideLocationCatalogIncludesCitiesAndCountries() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/api/locations", JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isArray());
        assertTrue(response.getBody().size() > 100);
        assertTrue(response.getBody().toString().contains("Bengaluru, Karnataka, India"));
        assertTrue(response.getBody().toString().contains("London, England, United Kingdom"));
        assertTrue(response.getBody().toString().contains("\"type\":\"country\""));
    }

    @Test
    void invalidRequestParametersAreRejectedClearly() {
        ResponseEntity<JsonNode> invalidPage = restTemplate.getForEntity(
                "/api/jobs?page=1001",
                JsonNode.class);
        ResponseEntity<JsonNode> invalidVisitorId = restTemplate.exchange(
                "/api/saved-jobs",
                HttpMethod.GET,
                new HttpEntity<>(Map.of(), new HttpHeaders()),
                JsonNode.class);

        assertEquals(HttpStatus.BAD_REQUEST, invalidPage.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, invalidVisitorId.getStatusCode());
    }

    @Test
    void jobSearchUsesDatabaseFiltersAndPagination() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/api/jobs?query={query}&location={location}&workplace=Hybrid&experience=Mid&size=1",
                JsonNode.class,
                "frontend",
                "san francisco");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().path("total").asInt());
        assertEquals(1, response.getBody().path("items").size());
        assertEquals("stripe-frontend-engineer", response.getBody().path("items").get(0).path("id").asText());
        assertEquals("sample", response.getBody().path("source").asText());
    }

    @Test
    void sampleJobsIncludeSpecificCityAndCountryLocations() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/api/jobs?size=50",
                JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        JsonNode items = response.getBody().path("items");
        assertTrue(items.size() >= 6);
        assertTrue(items.toString().contains("New York, NY, United States"));
        assertTrue(items.toString().contains("San Francisco, CA, United States"));
        assertTrue(items.toString().contains("Boston, MA, United States"));
        assertTrue(items.toString().contains("Austin, TX, United States"));
        assertTrue(items.toString().contains("Chicago, IL, United States"));
        assertTrue(items.toString().contains("Seattle, WA, United States"));
    }

    @Test
    void jobSearchFindsSkillsAndDescriptionText() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/api/jobs?query=React&size=6",
                JsonNode.class);
        ResponseEntity<JsonNode> descriptionResponse = restTemplate.getForEntity(
                "/api/jobs?query=concept&size=6",
                JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().path("total").asInt());
        assertEquals("stripe-frontend-engineer", response.getBody().path("items").get(0).path("id").asText());
        assertEquals(HttpStatus.OK, descriptionResponse.getStatusCode());
        assertNotNull(descriptionResponse.getBody());
        assertEquals("stripe-frontend-engineer", descriptionResponse.getBody().path("items").get(0).path("id").asText());
    }

    @Test
    void jobSearchShowsRelatedSampleRolesWhenTheExactLocationHasNoMatch() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                "/api/jobs?query={query}&location={location}&size=6",
                JsonNode.class,
                "Content Design Lead",
                "San Francisco");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().path("locationBroadened").asBoolean());
        assertEquals(1, response.getBody().path("total").asInt());
        assertEquals(
                "notion-content-strategist",
                response.getBody().path("items").get(0).path("id").asText());
        assertTrue(response.getBody().path("items").get(0).path("location").asText().contains("Boston"));
        assertTrue(response.getBody().path("notice").asText().contains("other locations"));
    }

    @Test
    void liveJobApplicationsMustUseTheOriginalListing() {
        Job liveJob = new Job(
                "test-adzuna-job",
                "Test Role",
                "Test Company",
                "TC",
                "adz",
                "London",
                "Not specified",
                "Other",
                "Not specified",
                "Not specified",
                "Salary not listed",
                0,
                0,
                "Recently posted",
                "Test description",
                "Test description",
                java.util.List.of(),
                "Adzuna",
                "https://example.test/jobs/123");
        jobRepository.save(liveJob);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> application = Map.of(
                "applicantName", "Taylor Candidate",
                "email", "taylor.candidate@example.test",
                "phone", "+1 (555) 123-4567");
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                "/api/jobs/test-adzuna-job/applications",
                new HttpEntity<>(application, headers),
                JsonNode.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void savedJobsPersistThroughTheDatabaseApi() {
        UUID visitorId = UUID.randomUUID();
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Visitor-Id", visitorId.toString());
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<Void> saved = restTemplate.exchange(
                "/api/saved-jobs/figma-product-designer", HttpMethod.PUT, request, Void.class);
        ResponseEntity<JsonNode> list = restTemplate.exchange(
                "/api/saved-jobs", HttpMethod.GET, request, JsonNode.class);
        ResponseEntity<Void> removed = restTemplate.exchange(
                "/api/saved-jobs/figma-product-designer", HttpMethod.DELETE, request, Void.class);

        assertEquals(HttpStatus.NO_CONTENT, saved.getStatusCode());
        assertEquals(HttpStatus.OK, list.getStatusCode());
        JsonNode listBody = Objects.requireNonNull(list.getBody());
        assertEquals(1, listBody.path("total").asInt());
        assertEquals("figma-product-designer", listBody.path("items").get(0).path("id").asText());
        assertEquals(HttpStatus.NO_CONTENT, removed.getStatusCode());
    }

    @Test
    void validApplicationIsSavedAndInvalidApplicationIsRejected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> validApplication = Map.of(
                "applicantName", "Taylor Candidate",
                "email", "taylor.candidate@example.test",
                "phone", "+1 (555) 123-4567",
                "portfolioUrl", "https://example.test/portfolio",
                "coverLetter", "I am interested in this role.");

        ResponseEntity<JsonNode> created = restTemplate.postForEntity(
                "/api/jobs/figma-product-designer/applications",
                new HttpEntity<>(validApplication, headers),
                JsonNode.class);
        ResponseEntity<JsonNode> invalid = restTemplate.postForEntity(
                "/api/jobs/figma-product-designer/applications",
                new HttpEntity<>(Map.of(
                        "applicantName", "Taylor Candidate",
                        "email", "not-an-email",
                        "phone", "invalid"), headers),
                JsonNode.class);

        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        assertTrue(created.getBody().path("applicationId").asLong() > 0);
        assertEquals(HttpStatus.BAD_REQUEST, invalid.getStatusCode());
        assertEquals(1, applicationRepository.countByJob_IdAndEmail(
                "figma-product-designer", "taylor.candidate@example.test"));
    }

    @Test
    void applicationAcceptsPdfAndRejectsOtherFileTypes() {
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> application = Map.of(
                "applicantName", "PDF Candidate",
                "email", "pdf.candidate@example.test",
                "phone", "+1 555 123 4567",
                "portfolioUrl", "https://example.test/portfolio",
                "coverLetter", "I am interested in this role.");
        byte[] pdf = "%PDF-1.7\nCareerMatch test PDF\n%%EOF".getBytes(StandardCharsets.US_ASCII);

        MultiValueMap<String, Object> validParts = new LinkedMultiValueMap<>();
        validParts.add("application", new HttpEntity<>(application, jsonHeaders));
        validParts.add("resume", namedResource(pdf, "resume.pdf"));
        HttpHeaders multipartHeaders = new HttpHeaders();
        multipartHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);
        ResponseEntity<JsonNode> accepted = restTemplate.postForEntity(
                "/api/jobs/figma-product-designer/applications",
                new HttpEntity<>(validParts, multipartHeaders),
                JsonNode.class);

        MultiValueMap<String, Object> invalidParts = new LinkedMultiValueMap<>();
        invalidParts.add("application", new HttpEntity<>(application, jsonHeaders));
        invalidParts.add("resume", namedResource("not a PDF".getBytes(StandardCharsets.US_ASCII), "resume.txt"));
        ResponseEntity<JsonNode> rejected = restTemplate.postForEntity(
                "/api/jobs/figma-product-designer/applications",
                new HttpEntity<>(invalidParts, multipartHeaders),
                JsonNode.class);

        assertEquals(HttpStatus.CREATED, accepted.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, rejected.getStatusCode());
        assertNotNull(accepted.getBody());
        long applicationId = accepted.getBody().path("applicationId").asLong();
        assertEquals("PDF Candidate", jdbcTemplate.queryForObject(
                "SELECT applicant_name FROM job_applications WHERE id = ?",
                String.class,
                applicationId));
        assertEquals("pdf.candidate@example.test", jdbcTemplate.queryForObject(
                "SELECT email FROM job_applications WHERE id = ?",
                String.class,
                applicationId));
        assertEquals("+1 555 123 4567", jdbcTemplate.queryForObject(
                "SELECT phone FROM job_applications WHERE id = ?",
                String.class,
                applicationId));
        assertEquals("https://example.test/portfolio", jdbcTemplate.queryForObject(
                "SELECT portfolio_url FROM job_applications WHERE id = ?",
                String.class,
                applicationId));
        assertEquals("I am interested in this role.", jdbcTemplate.queryForObject(
                "SELECT cover_letter FROM job_applications WHERE id = ?",
                String.class,
                applicationId));
        assertArrayEquals(pdf, jdbcTemplate.queryForObject(
                "SELECT resume_pdf FROM job_applications WHERE id = ?",
                (resultSet, rowNumber) -> resultSet.getBytes(1),
                applicationId));
    }

    private ByteArrayResource namedResource(byte[] content, String filename) {
        return new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    @Test
    void healthEndpointReportsTheDatabaseAsUp() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/api/health", JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().path("status").asText());
        assertEquals("careermatch-backend", response.getBody().path("service").asText());
        assertEquals("UP", response.getBody().path("database").asText());
    }
}
