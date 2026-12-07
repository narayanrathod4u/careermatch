package com.careermatch.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.careermatch.dto.SavedJobsResponse;
import com.careermatch.service.SavedJobService;

@RestController
@RequestMapping("/api/saved-jobs")
public class SavedJobController {

    private final SavedJobService savedJobService;

    public SavedJobController(SavedJobService savedJobService) {
        this.savedJobService = savedJobService;
    }

    @GetMapping
    public SavedJobsResponse getSavedJobs(@RequestHeader("X-Visitor-Id") UUID visitorId) {
        return savedJobService.getSavedJobs(visitorId);
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<Void> save(
            @RequestHeader("X-Visitor-Id") UUID visitorId,
            @PathVariable String jobId) {
        savedJobService.save(visitorId, jobId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> remove(
            @RequestHeader("X-Visitor-Id") UUID visitorId,
            @PathVariable String jobId) {
        savedJobService.remove(visitorId, jobId);
        return ResponseEntity.noContent().build();
    }
}
