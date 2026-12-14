package com.careermatch.dto;

public record LocationCatalogEntry(
        String label,
        String city,
        String region,
        String country,
        String countryCode,
        String type) {
}
