package com.careermatch.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.careermatch.dto.CareerCatalogEntry;
import com.careermatch.service.CareerCatalogService;

@RestController
@RequestMapping("/api/career-catalog")
public class CareerCatalogController {

    private final CareerCatalogService careerCatalogService;

    public CareerCatalogController(CareerCatalogService careerCatalogService) {
        this.careerCatalogService = careerCatalogService;
    }

    @GetMapping
    public List<CareerCatalogEntry> getCareerCatalog() {
        return careerCatalogService.getEntries();
    }
}
