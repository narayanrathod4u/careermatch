package com.careermatch.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @Column(length = 80)
    private String id;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 120)
    private String company;

    @Column(name = "company_mark", nullable = false, length = 8)
    private String companyMark;

    @Column(name = "company_style", nullable = false, length = 24)
    private String companyStyle;

    @Column(nullable = false, length = 180)
    private String location;

    @Column(nullable = false, length = 20)
    private String workplace;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 20)
    private String experience;

    @Column(name = "employment_type", nullable = false, length = 30)
    private String employmentType;

    @Column(nullable = false, length = 40)
    private String salary;

    @Column(name = "salary_value", nullable = false)
    private long salaryValue;

    @Column(name = "posted_days", nullable = false)
    private int postedDays;

    @Column(name = "posted_label", nullable = false, length = 40)
    private String postedLabel;

    @Column(nullable = false, length = 600)
    private String summary;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "source_name", nullable = false, length = 80)
    private String sourceName;

    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_skills", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "skill", nullable = false, length = 80)
    @OrderColumn(name = "sort_order")
    private List<String> skills = new ArrayList<>();

    protected Job() {
    }

    public Job(
            String id,
            String title,
            String company,
            String companyMark,
            String companyStyle,
            String location,
            String workplace,
            String category,
            String experience,
            String employmentType,
            String salary,
            long salaryValue,
            int postedDays,
            String postedLabel,
            String summary,
            String description,
            List<String> skills,
            String sourceName,
            String sourceUrl) {
        this.id = id;
        this.title = title;
        this.company = company;
        this.companyMark = companyMark;
        this.companyStyle = companyStyle;
        this.location = location;
        this.workplace = workplace;
        this.category = category;
        this.experience = experience;
        this.employmentType = employmentType;
        this.salary = salary;
        this.salaryValue = salaryValue;
        this.postedDays = postedDays;
        this.postedLabel = postedLabel;
        this.summary = summary;
        this.description = description;
        this.skills = new ArrayList<>(skills);
        this.sourceName = sourceName;
        this.sourceUrl = sourceUrl;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCompany() {
        return company;
    }

    public String getCompanyMark() {
        return companyMark;
    }

    public String getCompanyStyle() {
        return companyStyle;
    }

    public String getLocation() {
        return location;
    }

    public String getWorkplace() {
        return workplace;
    }

    public String getCategory() {
        return category;
    }

    public String getExperience() {
        return experience;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public String getSalary() {
        return salary;
    }

    public long getSalaryValue() {
        return salaryValue;
    }

    public int getPostedDays() {
        return postedDays;
    }

    public String getPostedLabel() {
        return postedLabel;
    }

    public String getSummary() {
        return summary;
    }

    public String getDescription() {
        return description;
    }

    public String getSourceName() {
        return sourceName;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public List<String> getSkills() {
        return Collections.unmodifiableList(skills);
    }
}
