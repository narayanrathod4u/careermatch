package com.careermatch.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.careermatch.dto.JobResponse;
import com.careermatch.dto.SavedJobsResponse;
import com.careermatch.model.SavedJob;
import com.careermatch.repository.SavedJobRepository;

@Service
public class SavedJobService {

    private final SavedJobRepository savedJobRepository;
    private final JobService jobService;

    public SavedJobService(SavedJobRepository savedJobRepository, JobService jobService) {
        this.savedJobRepository = savedJobRepository;
        this.jobService = jobService;
    }

    @Transactional(readOnly = true)
    public SavedJobsResponse getSavedJobs(UUID visitorId) {
        List<JobResponse> items = savedJobRepository.findByVisitorIdOrderByCreatedAtDesc(visitorId.toString())
                .stream()
                .map(SavedJob::getJob)
                .map(JobResponse::from)
                .toList();
        return new SavedJobsResponse(items, items.size());
    }

    @Transactional
    public void save(UUID visitorId, String jobId) {
        String owner = visitorId.toString();
        if (!savedJobRepository.existsByVisitorIdAndJob_Id(owner, jobId)) {
            savedJobRepository.save(new SavedJob(owner, jobService.requireJob(jobId)));
        }
    }

    @Transactional
    public void remove(UUID visitorId, String jobId) {
        savedJobRepository.deleteByVisitorIdAndJob_Id(visitorId.toString(), jobId);
    }
}
