package com.careermatch.dto;

import java.util.List;

public record SavedJobsResponse(List<JobResponse> items, int total) {
}
