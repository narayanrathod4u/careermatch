package com.careermatch.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.careermatch.dto.ApplicationRequest;
import com.careermatch.dto.ApplicationResponse;
import com.careermatch.model.JobApplication;
import com.careermatch.repository.JobApplicationRepository;

@Service
public class JobApplicationService {

    private static final long MAX_RESUME_BYTES = 5 * 1024 * 1024;
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PDF_END_MARKER = "%%EOF".getBytes(StandardCharsets.US_ASCII);

    private final JobService jobService;
    private final JobApplicationRepository applicationRepository;

    public JobApplicationService(JobService jobService, JobApplicationRepository applicationRepository) {
        this.jobService = jobService;
        this.applicationRepository = applicationRepository;
    }

    @Transactional
    public ApplicationResponse apply(String jobId, ApplicationRequest request, MultipartFile resume) {
        var job = jobService.requireJob(jobId);
        if (job.getSourceUrl() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Apply using the original listing link; live applications are not stored by CareerMatch.");
        }
        byte[] resumePdf = validatedResume(resume);
        JobApplication application = new JobApplication(
                job,
                request.applicantName().trim(),
                request.email().trim().toLowerCase(Locale.ROOT),
                request.phone().trim(),
                resumePdf,
                emptyToNull(request.portfolioUrl()),
                emptyToNull(request.coverLetter()));
        JobApplication saved = applicationRepository.save(application);
        return new ApplicationResponse(
                saved.getId(),
                saved.getJobId(),
                resumePdf == null
                        ? "Your demo application was saved. It has not been sent to an employer."
                        : "Your demo application and PDF CV were saved locally. They have not been sent to an employer.");
    }

    private byte[] validatedResume(MultipartFile resume) {
        if (resume == null || resume.getOriginalFilename() == null || resume.getOriginalFilename().isBlank()) {
            return null;
        }
        if (resume.isEmpty()) {
            throw invalidResume("The selected CV file is empty.");
        }
        if (resume.getSize() > MAX_RESUME_BYTES) {
            throw invalidResume("The CV must be 5 MB or smaller.");
        }
        if (!resume.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw invalidResume("The CV must be a PDF file.");
        }

        try {
            byte[] content = resume.getBytes();
            int headerEnd = Math.min(content.length, 1024);
            int trailerStart = Math.max(0, content.length - 1024);
            if (!contains(content, PDF_HEADER, 0, headerEnd)
                    || !contains(content, PDF_END_MARKER, trailerStart, content.length)) {
                throw invalidResume("The selected file is not a valid PDF.");
            }
            return content;
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The CV file could not be read.", exception);
        }
    }

    private ResponseStatusException invalidResume(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private boolean contains(byte[] content, byte[] sequence, int start, int end) {
        for (int offset = start; offset <= end - sequence.length; offset++) {
            boolean matches = true;
            for (int index = 0; index < sequence.length; index++) {
                if (content[offset + index] != sequence[index]) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return true;
            }
        }
        return false;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
