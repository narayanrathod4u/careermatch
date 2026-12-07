package com.careermatch.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.careermatch.dto.ApplicationRequest;
import com.careermatch.dto.ApplicationResponse;
import com.careermatch.service.JobApplicationService;

@RestController
@RequestMapping("/api/jobs")
public class JobApplicationController {

    private final JobApplicationService applicationService;

    public JobApplicationController(JobApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping(value = "/{jobId}/applications", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse applyWithoutResume(
            @PathVariable String jobId,
            @Valid @RequestBody ApplicationRequest request) {
        return applicationService.apply(jobId, request, null);
    }

    @PostMapping(value = "/{jobId}/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse applyWithResume(
            @PathVariable String jobId,
            @Valid @RequestPart("application") ApplicationRequest request,
            @RequestPart(value = "resume", required = false) MultipartFile resume) {
        return applicationService.apply(jobId, request, resume);
    }
}
