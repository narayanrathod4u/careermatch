package com.careermatch.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.careermatch.model.SavedJob;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    List<SavedJob> findByVisitorIdOrderByCreatedAtDesc(String visitorId);

    boolean existsByVisitorIdAndJob_Id(String visitorId, String jobId);

    void deleteByVisitorIdAndJob_Id(String visitorId, String jobId);
}
