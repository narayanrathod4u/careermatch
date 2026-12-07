package com.careermatch.dto;

import java.util.List;

import com.careermatch.model.Job;

public record JobResponse(
        String id,
        String title,
        String company,
        String mark,
        String markStyle,
        String location,
        String workplace,
        String category,
        String experience,
        String type,
        String salary,
        long salaryValue,
        int postedDays,
        String posted,
        String summary,
        List<String> skills,
        String description,
        String sourceName,
        String sourceUrl) {

    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getCompanyMark(),
                job.getCompanyStyle(),
                job.getLocation(),
                job.getWorkplace(),
                job.getCategory(),
                job.getExperience(),
                job.getEmploymentType(),
                job.getSalary(),
                job.getSalaryValue(),
                job.getPostedDays(),
                job.getPostedLabel(),
                job.getSummary(),
                job.getSkills(),
                job.getDescription(),
                job.getSourceName(),
                job.getSourceUrl());
    }
}
