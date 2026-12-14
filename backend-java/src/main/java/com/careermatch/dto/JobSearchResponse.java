package com.careermatch.dto;

import java.util.List;

public record JobSearchResponse(
        List<JobResponse> items,
        int page,
        int pageSize,
        long total,
        boolean hasMore,
        String source,
        boolean locationBroadened,
        String notice) {
}
