package com.careermatch.controller;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.careermatch.dto.JobResponse;
import com.careermatch.dto.JobSearchResponse;
import com.careermatch.service.JobService;

@RestController
@Validated
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public JobSearchResponse search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean remoteOnly,
            @RequestParam(required = false) List<String> workplace,
            @RequestParam(required = false) List<String> experience,
            @RequestParam(defaultValue = "recommended") String sort,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return jobService.search(query, location, category, remoteOnly, workplace, experience, sort, page, size);
    }

    @GetMapping("/{jobId}")
    public JobResponse get(@PathVariable String jobId) {
        return jobService.get(jobId);
    }
}
