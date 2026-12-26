package com.medical.pancreatic.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AnalysisDtos {

    public record AiPredictionResponse(
            boolean success,
            boolean error,
            String error_message,
            String prediction,
            Double confidence,
            String confidence_level,
            Double probability,
            Double raw_probability,
            Double normal_probability,
            Double tumor_probability,
            Double uncertainty,
            String risk_level,
            boolean requires_review,
            boolean is_high_confidence,
            boolean demo_mode,
            String model_type,
            Map<String, Object> validation,
            List<String> recommendations
    ) {}

    public record ScanAnalysisResponse(
            Long id,
            Long patientId,
            String patientCode,
            String patientName,
            Integer patientAge,
            String patientGender,
            String analyzedByName,
            String originalFilename,
            String imageUrl,
            String prediction,
            Double confidence,
            String confidenceLevel,
            Double normalProbability,
            Double tumorProbability,
            Double uncertainty,
            Double rawProbability,
            String riskLevel,
            boolean requiresReview,
            String reviewStatus,
            String doctorNotes,
            List<String> recommendations,
            String modelType,
            boolean demoMode,
            LocalDateTime analyzedAt
    ) {}

    public record ReviewUpdateRequest(
            String reviewStatus,
            String doctorNotes
    ) {}

    public record DashboardSummaryResponse(
            long totalScans,
            long totalPatients,
            long tumorDetectedCount,
            long normalTissueCount,
            long pendingReviewCount,
            long highRiskCount,
            double averageConfidence,
            boolean aiServiceOnline,
            Map<String, Object> aiModelInfo,
            List<ScanAnalysisResponse> recentAnalyses
    ) {}
}

