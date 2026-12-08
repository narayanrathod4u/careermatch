package com.careermatch.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.careermatch.service.AiClientService;

@RestController
@RequestMapping("/api/ai")
public class AiProxyController {

    private final AiClientService aiClientService;

    public AiProxyController(AiClientService aiClientService) {
        this.aiClientService = aiClientService;
    }

    @PostMapping("/match-jobs")
    public Map<?, ?> matchJobs(@RequestBody Map<String, Object> body) {
        return aiClientService.post("/api/ai/match-jobs", body);
    }

    @PostMapping("/analyze-resume")
    public Map<?, ?> analyzeResume(@RequestParam("file") MultipartFile file) {
        return aiClientService.analyzeResume(file);
    }

    @PostMapping("/skill-gap")
    public Map<?, ?> skillGap(@RequestBody Map<String, Object> body) {
        return aiClientService.post("/api/ai/skill-gap", body);
    }

    @PostMapping("/salary-prediction")
    public Map<?, ?> salaryPrediction(@RequestBody Map<String, Object> body) {
        return aiClientService.post("/api/ai/salary-prediction", body);
    }

    @PostMapping("/career-recommendations")
    public Map<?, ?> careerRecommendations(@RequestBody Map<String, Object> body) {
        return aiClientService.post("/api/ai/career-recommendations", body);
    }
}
