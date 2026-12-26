package com.medical.pancreatic.service;

import com.medical.pancreatic.dto.AnalysisDtos.DashboardSummaryResponse;
import com.medical.pancreatic.dto.AnalysisDtos.ScanAnalysisResponse;
import com.medical.pancreatic.entity.ScanAnalysis;
import com.medical.pancreatic.repository.PatientRepository;
import com.medical.pancreatic.repository.ScanAnalysisRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final ScanAnalysisRepository analysisRepository;
    private final PatientRepository patientRepository;
    private final ScanAnalysisService scanAnalysisService;
    private final AiInferenceClient aiInferenceClient;

    public DashboardService(
            ScanAnalysisRepository analysisRepository,
            PatientRepository patientRepository,
            ScanAnalysisService scanAnalysisService,
            AiInferenceClient aiInferenceClient) {
        this.analysisRepository = analysisRepository;
        this.patientRepository = patientRepository;
        this.scanAnalysisService = scanAnalysisService;
        this.aiInferenceClient = aiInferenceClient;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        List<ScanAnalysis> all = analysisRepository.findAllWithDetailsOrderByAnalyzedAtDesc();
        long totalScans = all.size();
        long totalPatients = patientRepository.count();
        long tumorCount = analysisRepository.countByPredictionContainingIgnoreCase("tumor");
        long normalCount = analysisRepository.countByPredictionContainingIgnoreCase("normal");
        long pendingReviewCount = analysisRepository.countByRequiresReviewTrueAndReviewStatus("PENDING_REVIEW");
        long highRiskCount = analysisRepository.countByRiskLevelIgnoreCase("HIGH");

        double avgConfidence = all.stream()
                .mapToDouble(s -> s.getConfidence() != null ? s.getConfidence() : 0.0)
                .average()
                .orElse(0.0);

        Map<String, Object> aiHealth = aiInferenceClient.checkHealth();
        boolean aiOnline = "UP".equalsIgnoreCase(String.valueOf(aiHealth.get("status")))
                || Boolean.TRUE.equals(aiHealth.get("model_ready"));

        List<ScanAnalysisResponse> recent = all.stream()
                .limit(6)
                .map(scanAnalysisService::toResponse)
                .toList();

        return new DashboardSummaryResponse(
                totalScans,
                totalPatients,
                tumorCount,
                normalCount,
                pendingReviewCount,
                highRiskCount,
                Math.round(avgConfidence * 100.0) / 100.0,
                aiOnline,
                aiHealth,
                recent
        );
    }
}

