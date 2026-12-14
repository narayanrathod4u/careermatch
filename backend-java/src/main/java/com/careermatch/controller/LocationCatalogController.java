package com.careermatch.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.careermatch.dto.LocationCatalogEntry;
import com.careermatch.service.LocationCatalogService;

@RestController
@RequestMapping("/api/locations")
public class LocationCatalogController {

    private final LocationCatalogService locationCatalogService;

    public LocationCatalogController(LocationCatalogService locationCatalogService) {
        this.locationCatalogService = locationCatalogService;
    }

    @GetMapping
    public List<LocationCatalogEntry> getLocations() {
        return locationCatalogService.getEntries();
    }
}
