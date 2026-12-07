package com.careermatch.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.careermatch.model.JobApplication;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    long countByJob_IdAndEmail(String jobId, String email);
}
