package com.careermatch.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.careermatch.dto.JobResponse;
import com.careermatch.dto.JobSearchResponse;
import com.careermatch.model.Job;
import com.careermatch.repository.JobRepository;

@Service
public class JobService {

    private static final Set<String> WORKPLACES = Set.of("Remote", "Hybrid", "On-site");
    private static final Set<String> EXPERIENCES = Set.of("Entry", "Mid", "Senior");
    private final JobRepository jobRepository;
    private final AdzunaJobProvider adzunaJobProvider;

    public JobService(JobRepository jobRepository, AdzunaJobProvider adzunaJobProvider) {
        this.jobRepository = jobRepository;
        this.adzunaJobProvider = adzunaJobProvider;
    }

    @Transactional(readOnly = true)
    public JobSearchResponse search(
            String query,
            String location,
            String category,
            boolean remoteOnly,
            List<String> workplaces,
            List<String> experiences,
            String sortName,
            int page,
            int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and page size must be between 1 and 50.");
        }
        if (adzunaJobProvider.isConfigured()) {
            if (remoteOnly || (workplaces != null && !workplaces.isEmpty())
                    || (experiences != null && !experiences.isEmpty())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Workplace and experience filters are not provided by the live job source.");
            }
            return adzunaJobProvider.search(query, location, category, sortName, page, pageSize);
        }

        validateValues(workplaces, WORKPLACES, "workplace");
        validateValues(experiences, EXPERIENCES, "experience");

        Sort sort = switch (sortName == null ? "recommended" : sortName) {
            case "recommended", "newest" -> Sort.by(Sort.Direction.ASC, "postedDays").and(Sort.by("id"));
            case "salary" -> Sort.by(Sort.Direction.DESC, "salaryValue").and(Sort.by("id"));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown job sort order.");
        };
        Pageable pageable = PageRequest.of(page, pageSize, sort);
        Specification<Job> specification = buildSpecification(
                query, location, category, remoteOnly, workplaces, experiences);
        Page<Job> result = jobRepository.findAll(specification, pageable);
        boolean locationBroadened = false;
        if (result.getTotalElements() == 0 && query != null && !query.isBlank()
                && location != null && !location.isBlank()) {
            specification = buildSpecification(
                    query, null, category, remoteOnly, workplaces, experiences);
            result = jobRepository.findAll(specification, pageable);
            locationBroadened = result.getTotalElements() > 0;
        }
        List<JobResponse> items = result.getContent().stream().map(JobResponse::from).toList();
        return new JobSearchResponse(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.hasNext(),
                "sample",
                locationBroadened,
                locationBroadened
                        ? "No sample role matched that exact location. Showing matching sample roles in other locations; configure Adzuna for live nearby listings."
                        : "Showing illustrative sample roles only. Set ADZUNA_APP_ID and ADZUNA_APP_KEY to enable live job listings.");
    }

    @Transactional(readOnly = true)
    public JobResponse get(String jobId) {
        return jobRepository.findById(jobId)
                .map(JobResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
    }

    public Job requireJob(String jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
    }

    private Specification<Job> buildSpecification(
            String query,
            String location,
            String category,
            boolean remoteOnly,
            List<String> workplaces,
            List<String> experiences) {
        return (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                var skill = root.<Job, String>join("skills", JoinType.LEFT);
                criteriaQuery.distinct(true);
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern),
                        builder.like(builder.lower(root.get("company")), pattern),
                        builder.like(builder.lower(root.get("category")), pattern),
                        builder.like(builder.lower(root.get("location")), pattern),
                        builder.like(builder.lower(root.get("summary")), pattern),
                        builder.like(builder.lower(root.get("description")), pattern),
                        builder.like(builder.lower(root.get("experience")), pattern),
                        builder.like(builder.lower(root.get("employmentType")), pattern),
                        builder.like(builder.lower(root.get("workplace")), pattern),
                        builder.like(builder.lower(skill), pattern)));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(builder.like(
                        builder.lower(root.get("location")),
                        "%" + location.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(builder.like(
                        builder.lower(root.get("category")),
                        "%" + category.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (remoteOnly) {
                predicates.add(builder.equal(root.get("workplace"), "Remote"));
            }
            if (workplaces != null && !workplaces.isEmpty()) {
                predicates.add(root.get("workplace").in(workplaces));
            }
            if (experiences != null && !experiences.isEmpty()) {
                predicates.add(root.get("experience").in(experiences));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private void validateValues(List<String> values, Set<String> allowed, String parameterName) {
        if (values != null && values.stream().anyMatch(value -> !allowed.contains(value))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown " + parameterName + " filter.");
        }
    }
}
