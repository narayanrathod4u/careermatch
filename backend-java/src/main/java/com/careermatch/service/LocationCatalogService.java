package com.careermatch.service;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.careermatch.dto.LocationCatalogEntry;

@Service
public class LocationCatalogService {

    private final JdbcTemplate jdbcTemplate;

    public LocationCatalogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<LocationCatalogEntry> getEntries() {
        return jdbcTemplate.query(
                """
                SELECT label, city, region, country, country_code, location_type
                FROM location_catalog
                ORDER BY country, CASE location_type WHEN 'city' THEN 0 ELSE 1 END, label
                """,
                (resultSet, rowNumber) -> new LocationCatalogEntry(
                        resultSet.getString("label"),
                        resultSet.getString("city"),
                        resultSet.getString("region"),
                        resultSet.getString("country"),
                        resultSet.getString("country_code").trim(),
                        resultSet.getString("location_type")));
    }
}
