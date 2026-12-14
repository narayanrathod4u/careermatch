package com.careermatch.service;

import java.math.BigDecimal;
import java.net.URI;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import com.careermatch.config.AdzunaProperties;
import com.careermatch.dto.JobResponse;
import com.careermatch.dto.JobSearchResponse;
import com.careermatch.model.Job;
import com.careermatch.repository.JobRepository;
import com.fasterxml.jackson.databind.JsonNode;

@Service
public class AdzunaJobProvider {

    private static final Logger logger = LoggerFactory.getLogger(AdzunaJobProvider.class);
    private static final int PROVIDER_PAGE_SIZE = 50;
    private static final Duration CACHE_LIFETIME = Duration.ofMinutes(5);
    private static final Map<String, String> CURRENCIES = Map.ofEntries(
            Map.entry("au", "AUD"), Map.entry("at", "EUR"), Map.entry("be", "EUR"),
            Map.entry("br", "BRL"), Map.entry("ca", "CAD"), Map.entry("de", "EUR"),
            Map.entry("es", "EUR"), Map.entry("fr", "EUR"), Map.entry("gb", "GBP"),
            Map.entry("in", "INR"), Map.entry("it", "EUR"), Map.entry("mx", "MXN"),
            Map.entry("nl", "EUR"), Map.entry("nz", "NZD"), Map.entry("pl", "PLN"),
            Map.entry("ru", "RUB"), Map.entry("sg", "SGD"), Map.entry("za", "ZAR"),
            Map.entry("us", "USD"));

    private final RestClient restClient;
    private final AdzunaProperties properties;
    private final JobRepository jobRepository;
    private final ExecutorService executor;
    private final Map<MarketPageKey, CachedMarketPage> pageCache = new ConcurrentHashMap<>();

    public AdzunaJobProvider(
            RestClient adzunaRestClient,
            AdzunaProperties properties,
            JobRepository jobRepository,
            ExecutorService adzunaExecutor) {
        this.restClient = adzunaRestClient;
        this.properties = properties;
        this.jobRepository = jobRepository;
        this.executor = adzunaExecutor;
    }

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Transactional
    public JobSearchResponse search(
            String query,
            String location,
            String category,
            String sortName,
            int page,
            int pageSize) {
        if ("salary".equals(sortName)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Salary sorting is unavailable across markets with different currencies.");
        }

        String what = combineSearchTerms(query, category);
        int firstResult = Math.multiplyExact(page, pageSize);
        int requiredResults = Math.addExact(firstResult, pageSize);
        int providerPages = Math.max(1, (requiredResults + PROVIDER_PAGE_SIZE - 1) / PROVIDER_PAGE_SIZE);
        List<CompletableFuture<MarketPage>> requests = new ArrayList<>();

        for (String country : properties.countries()) {
            for (int providerPage = 1; providerPage <= providerPages; providerPage++) {
                int requestedPage = providerPage;
                requests.add(CompletableFuture.supplyAsync(
                        () -> getMarketPage(country, requestedPage, what, location),
                        executor));
            }
        }

        List<MarketPage> marketPages;
        try {
            marketPages = requests.stream().map(CompletableFuture::join).toList();
        } catch (CompletionException exception) {
            requests.forEach(request -> request.cancel(true));
            if (exception.getCause() instanceof ResponseStatusException responseException) {
                throw responseException;
            }
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The live job provider could not return results from all configured markets. Please try again later.");
        }

        Map<String, Integer> totalByCountry = new HashMap<>();
        List<Job> jobs = new ArrayList<>();
        for (MarketPage marketPage : marketPages) {
            if (marketPage.page() == 1) {
                totalByCountry.put(marketPage.country(), marketPage.total());
            }
            jobs.addAll(marketPage.jobs());
        }

        Comparator<Job> comparator = Comparator.comparingInt(Job::getPostedDays)
                .thenComparing(Job::getId);
        jobs.sort(comparator);

        List<Job> pageJobs = jobs.stream()
                .skip(firstResult)
                .limit(pageSize)
                .toList();
        jobRepository.saveAll(pageJobs);

        long total = totalByCountry.values().stream().mapToLong(Integer::longValue).sum();
        List<JobResponse> items = pageJobs.stream().map(JobResponse::from).toList();
        boolean hasMore = firstResult + pageJobs.size() < total;
        String notice = "Live job listings from Adzuna across " + properties.countries().size()
                + " supported markets, searched within 25 miles of the requested location. Coverage and availability depend on Adzuna; listings open at their source.";
        return new JobSearchResponse(items, page, pageSize, total, hasMore, "adzuna", false, notice);
    }

    private MarketPage getMarketPage(String country, int page, String what, String location) {
        MarketPageKey key = new MarketPageKey(country, page, what, normalize(location));
        CachedMarketPage cached = pageCache.get(key);
        if (cached != null && cached.fetchedAt().plus(CACHE_LIFETIME).isAfter(Instant.now())) {
            return cached.page();
        }
        if (cached != null) {
            pageCache.remove(key, cached);
        }

        MarketPage response = requestMarketPage(country, page, what, location);
        pageCache.put(key, new CachedMarketPage(response, Instant.now()));
        if (pageCache.size() > 1000) {
            Instant expiredBefore = Instant.now().minus(CACHE_LIFETIME);
            pageCache.entrySet().removeIf(entry -> entry.getValue().fetchedAt().isBefore(expiredBefore));
        }
        return response;
    }

    private MarketPage requestMarketPage(String country, int page, String what, String location) {
        URI uri = UriComponentsBuilder.fromUriString("https://api.adzuna.com/v1/api/jobs/{country}/search/{page}")
                .queryParam("app_id", properties.appId())
                .queryParam("app_key", properties.appKey())
                .queryParam("results_per_page", PROVIDER_PAGE_SIZE)
                .queryParam("sort_by", "date")
                .queryParam("distance", 25)
                .queryParam("content-type", "application/json")
                .queryParamIfPresent("what", what.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(what))
                .queryParamIfPresent("where", normalize(location).isBlank()
                        ? java.util.Optional.empty()
                        : java.util.Optional.of(location.trim()))
                .buildAndExpand(country, page)
                .encode()
                .toUri();

        try {
            JsonNode response = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (response == null || !response.path("results").isArray()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "The live job provider returned an invalid response.");
            }
            List<Job> jobs = new ArrayList<>();
            for (JsonNode result : response.path("results")) {
                Job job = mapJob(country, result);
                if (job != null) {
                    jobs.add(job);
                }
            }
            return new MarketPage(country, page, response.path("count").asInt(jobs.size()), jobs);
        } catch (RestClientResponseException exception) {
            HttpStatusCode status = exception.getStatusCode();
            logger.warn("Adzuna rejected the request for market {} with HTTP {}.", country, status.value());
            String message = status.value() == 401 || status.value() == 403
                    ? "Adzuna rejected the configured credentials. Check ADZUNA_APP_ID and ADZUNA_APP_KEY."
                    : status.value() == 429
                            ? "Adzuna rate-limited the search. Please wait a moment and try again."
                            : "Adzuna could not complete the search in one or more markets.";
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, message);
        } catch (RestClientException exception) {
            logger.warn("Adzuna request failed for market {}.", country);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The live job provider is temporarily unavailable for one or more markets.");
        }
    }

    private Job mapJob(String country, JsonNode result) {
        String providerId = text(result, "id");
        String title = text(result, "title");
        if (providerId.isBlank() || title.isBlank()) {
            return null;
        }

        String company = text(result.path("company"), "display_name");
        if (company.isBlank()) {
            company = "Company not disclosed";
        }
        String category = text(result.path("category"), "label");
        if (category.isBlank()) {
            category = "Other";
        }
        String description = cleanText(text(result, "description"));
        if (description.isBlank()) {
            description = "Open the original listing for more information.";
        }
        String sourceUrl = safeSourceUrl(text(result, "redirect_url"));
        if (sourceUrl.isBlank()) {
            return null;
        }
        String location = text(result.path("location"), "display_name");
        if (location.isBlank()) {
            location = "Location not specified";
        }

        int postedDays = postedDays(text(result, "created"), providerId);
        String postedLabel = postedDays == 0 ? "Posted today" : postedDays == 1
                ? "Posted 1 day ago"
                : "Posted " + postedDays + " days ago";
        long salaryMin = result.path("salary_min").asLong(0);
        long salaryMax = result.path("salary_max").asLong(0);
        long salaryValue = salaryMax > 0 ? salaryMax : salaryMin;
        String employmentType = employmentType(text(result, "contract_time"), text(result, "contract_type"));
        String summary = description.length() <= 590 ? description : description.substring(0, 587) + "...";
        String companyMark = company.substring(0, Math.min(company.length(), 2)).toUpperCase(Locale.ROOT);

        return new Job(
                limit("adzuna-" + country + "-" + providerId, 80),
                limit(title, 180),
                limit(company, 120),
                limit(companyMark, 8),
                "adz",
                limit(location, 180),
                "Not specified",
                limit(category, 60),
                "Not specified",
                limit(employmentType, 30),
                salaryLabel(country, salaryMin, salaryMax),
                salaryValue,
                postedDays,
                limit(postedLabel, 40),
                limit(summary, 600),
                limit(description, 2000),
                List.of(),
                "Adzuna",
                sourceUrl);
    }

    private int postedDays(String created, String providerId) {
        try {
            LocalDate posted = Instant.parse(created).atZone(ZoneOffset.UTC).toLocalDate();
            return Math.max(0, Math.toIntExact(Duration.between(posted.atStartOfDay(ZoneOffset.UTC), LocalDate.now(ZoneOffset.UTC)
                    .atStartOfDay(ZoneOffset.UTC)).toDays()));
        } catch (DateTimeParseException | ArithmeticException exception) {
            logger.debug("Adzuna listing {} did not include a usable creation date.", providerId);
            return 0;
        }
    }

    private String salaryLabel(String country, long salaryMin, long salaryMax) {
        if (salaryMin <= 0 && salaryMax <= 0) {
            return "Salary not listed";
        }
        Currency currency = Currency.getInstance(CURRENCIES.getOrDefault(country, "USD"));
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
        formatter.setCurrency(currency);
        formatter.setMaximumFractionDigits(0);
        formatter.setMinimumFractionDigits(0);
        if (salaryMin > 0 && salaryMax > 0) {
            return formatter.format(BigDecimal.valueOf(salaryMin)) + "–" + formatter.format(BigDecimal.valueOf(salaryMax));
        }
        return (salaryMax > 0 ? "Up to " : "From ")
                + formatter.format(BigDecimal.valueOf(salaryMax > 0 ? salaryMax : salaryMin));
    }

    private String employmentType(String contractTime, String contractType) {
        String time = switch (contractTime) {
            case "full_time" -> "Full-time";
            case "part_time" -> "Part-time";
            default -> "";
        };
        String contract = switch (contractType) {
            case "permanent" -> "Permanent";
            case "contract" -> "Contract";
            default -> "";
        };
        if (!time.isBlank() && !contract.isBlank()) {
            return time + " · " + contract;
        }
        if (!time.isBlank()) {
            return time;
        }
        return contract.isBlank() ? "Not specified" : contract;
    }

    private String safeSourceUrl(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            return uri.isAbsolute() && ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                    ? value
                    : "";
        } catch (IllegalArgumentException exception) {
            return "";
        }
    }

    private String combineSearchTerms(String query, String category) {
        return List.of(normalize(query), normalize(category)).stream()
                .filter(term -> !term.isBlank())
                .distinct()
                .reduce((first, second) -> first + " " + second)
                .orElse("");
    }

    private String cleanText(String value) {
        return value.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String text(JsonNode node, String field) {
        return node.path(field).asText("").trim();
    }

    private String limit(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private record MarketPage(String country, int page, int total, List<Job> jobs) {
    }

    private record MarketPageKey(String country, int page, String what, String location) {
    }

    private record CachedMarketPage(MarketPage page, Instant fetchedAt) {
    }
}
