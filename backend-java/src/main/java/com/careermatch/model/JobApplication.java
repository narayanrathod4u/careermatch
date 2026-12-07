package com.careermatch.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "job_applications")
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "applicant_name", nullable = false, length = 120)
    private String applicantName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 30)
    private String phone;

    @Lob
    @Column(name = "resume_pdf")
    private byte[] resumePdf;

    @Column(name = "portfolio_url", length = 500)
    private String portfolioUrl;

    @Column(name = "cover_letter", length = 4000)
    private String coverLetter;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    protected JobApplication() {
    }

    public JobApplication(
            Job job,
            String applicantName,
            String email,
            String phone,
            byte[] resumePdf,
            String portfolioUrl,
            String coverLetter) {
        this.job = job;
        this.applicantName = applicantName;
        this.email = email;
        this.phone = phone;
        this.resumePdf = resumePdf == null ? null : resumePdf.clone();
        this.portfolioUrl = portfolioUrl;
        this.coverLetter = coverLetter;
        this.submittedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getJobId() {
        return job.getId();
    }
}
