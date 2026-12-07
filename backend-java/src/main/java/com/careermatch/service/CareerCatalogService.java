package com.careermatch.service;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.careermatch.dto.CareerCatalogEntry;

@Service
public class CareerCatalogService {

    private final JdbcTemplate jdbcTemplate;

    public CareerCatalogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<CareerCatalogEntry> getEntries() {
        return jdbcTemplate.query(
                """
                SELECT entry_type, group_name, label
                FROM career_catalog
                ORDER BY entry_type, group_name, label
                """,
                (resultSet, rowNumber) -> new CareerCatalogEntry(
                        resultSet.getString("entry_type"),
                        resultSet.getString("group_name"),
                        resultSet.getString("label")));
    }
}
