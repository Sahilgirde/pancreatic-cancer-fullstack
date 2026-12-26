package com.medical.pancreatic.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.pancreatic.config.AppProperties;
import com.medical.pancreatic.dto.AnalysisDtos.AiPredictionResponse;
import com.medical.pancreatic.dto.AnalysisDtos.ReviewUpdateRequest;
import com.medical.pancreatic.dto.AnalysisDtos.ScanAnalysisResponse;
import com.medical.pancreatic.entity.Patient;
import com.medical.pancreatic.entity.ScanAnalysis;
import com.medical.pancreatic.entity.User;
import com.medical.pancreatic.exception.BadRequestException;
import com.medical.pancreatic.exception.ResourceNotFoundException;
import com.medical.pancreatic.repository.PatientRepository;
import com.medical.pancreatic.repository.ScanAnalysisRepository;
import com.medical.pancreatic.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ScanAnalysisService {

    private final ScanAnalysisRepository analysisRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AiInferenceClient aiInferenceClient;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public ScanAnalysisService(
            ScanAnalysisRepository analysisRepository,
            PatientRepository patientRepository,
            UserRepository userRepository,
            AiInferenceClient aiInferenceClient,
            AppProperties appProperties,
            ObjectMapper objectMapper) {
        this.analysisRepository = analysisRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.aiInferenceClient = aiInferenceClient;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ScanAnalysisResponse analyzeAndSave(
            Long patientId,
            MultipartFile file,
            boolean skipValidation,
            String doctorNotes,
            String username) {

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CT scan image file is required");
        }

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + patientId));

        User doctor = username != null ? userRepository.findByUsername(username).orElse(null) : null;

        byte[] imageBytes;
        try {
            imageBytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded image bytes");
        }

        AiPredictionResponse ai = aiInferenceClient.predict(imageBytes, file.getOriginalFilename(), skipValidation);
        if (ai.error() || !ai.success()) {
            String msg = ai.error_message() != null ? ai.error_message() : "CT scan validation failed";
            throw new BadRequestException(msg);
        }

        String storedPath = storeImage(imageBytes, file.getOriginalFilename());

        ScanAnalysis entity = new ScanAnalysis();
        entity.setPatient(patient);
        entity.setAnalyzedBy(doctor);
        entity.setOriginalFilename(file.getOriginalFilename() != null ? file.getOriginalFilename() : "ct_scan.png");
        entity.setStoredImagePath(storedPath);
        entity.setPrediction(ai.prediction());
        entity.setConfidence(ai.confidence());
        entity.setConfidenceLevel(ai.confidence_level());
        entity.setNormalProbability(ai.normal_probability());
        entity.setTumorProbability(ai.tumor_probability());
        entity.setUncertainty(ai.uncertainty());
        entity.setRawProbability(ai.raw_probability());
        entity.setRiskLevel(ai.risk_level());
        entity.setRequiresReview(ai.requires_review());
        entity.setReviewStatus(ai.requires_review() ? "PENDING_REVIEW" : "AUTO_CLEARED");
        entity.setDoctorNotes(doctorNotes != null ? doctorNotes.trim() : null);
        entity.setModelType(ai.model_type());
        entity.setDemoMode(ai.demo_mode());
        entity.setRecommendations(serializeRecommendations(ai.recommendations()));

        ScanAnalysis saved = analysisRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ScanAnalysisResponse> listAnalyses(String query, String riskLevel, String reviewStatus) {
        List<ScanAnalysis> list = ((query == null || query.isBlank())
                && (riskLevel == null || riskLevel.isBlank())
                && (reviewStatus == null || reviewStatus.isBlank()))
                ? analysisRepository.findAllWithDetailsOrderByAnalyzedAtDesc()
                : analysisRepository.searchAnalyses(query, riskLevel, reviewStatus);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ScanAnalysisResponse> listByPatient(Long patientId) {
        return analysisRepository.findByPatientIdOrderByAnalyzedAtDesc(patientId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ScanAnalysisResponse getAnalysis(Long id) {
        ScanAnalysis analysis = analysisRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scan analysis not found with ID: " + id));
        return toResponse(analysis);
    }

    @Transactional(readOnly = true)
    public ScanAnalysis getAnalysisEntity(Long id) {
        return analysisRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scan analysis not found with ID: " + id));
    }

    @Transactional
    public ScanAnalysisResponse updateReview(Long id, ReviewUpdateRequest request) {
        ScanAnalysis analysis = analysisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scan analysis not found with ID: " + id));

        if (request.reviewStatus() != null && !request.reviewStatus().isBlank()) {
            analysis.setReviewStatus(request.reviewStatus().trim().toUpperCase());
        }
        if (request.doctorNotes() != null) {
            analysis.setDoctorNotes(request.doctorNotes().trim());
        }
        return toResponse(analysisRepository.save(analysis));
    }

    @Transactional
    public void deleteAnalysis(Long id) {
        ScanAnalysis analysis = analysisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scan analysis not found with ID: " + id));
        try {
            if (analysis.getStoredImagePath() != null) {
                Files.deleteIfExists(Paths.get(analysis.getStoredImagePath()));
            }
        } catch (IOException ignored) {
        }
        analysisRepository.delete(analysis);
    }

    public byte[] loadImageBytes(Long id) {
        ScanAnalysis analysis = getAnalysisEntity(id);
        Path path = Paths.get(analysis.getStoredImagePath());
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("Stored CT image not found for analysis ID: " + id);
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new BadRequestException("Failed to read stored image");
        }
    }

    private String storeImage(byte[] bytes, String originalFilename) {
        try {
            Path dir = Paths.get(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String ext = ".png";
            if (originalFilename != null && originalFilename.contains(".")) {
                ext = originalFilename.substring(originalFilename.lastIndexOf('.')).replaceAll("[^a-zA-Z0-9.]", "");
            }
            String filename = "scan_" + UUID.randomUUID() + ext;
            Path target = dir.resolve(filename);
            Files.write(target, bytes);
            return target.toString();
        } catch (IOException e) {
            throw new BadRequestException("Failed to store CT scan image: " + e.getMessage());
        }
    }

    private String serializeRecommendations(List<String> recommendations) {
        try {
            return objectMapper.writeValueAsString(recommendations != null ? recommendations : Collections.emptyList());
        } catch (Exception e) {
            return "[]";
        }
    }

    public List<String> deserializeRecommendations(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of(json);
        }
    }

    public ScanAnalysisResponse toResponse(ScanAnalysis s) {
        return new ScanAnalysisResponse(
                s.getId(),
                s.getPatient().getId(),
                s.getPatient().getPatientCode(),
                s.getPatient().getFullName(),
                s.getPatient().getAge(),
                s.getPatient().getGender(),
                s.getAnalyzedBy() != null ? s.getAnalyzedBy().getFullName() : "System",
                s.getOriginalFilename(),
                "/api/analyses/" + s.getId() + "/image",
                s.getPrediction(),
                s.getConfidence(),
                s.getConfidenceLevel(),
                s.getNormalProbability(),
                s.getTumorProbability(),
                s.getUncertainty(),
                s.getRawProbability(),
                s.getRiskLevel(),
                s.isRequiresReview(),
                s.getReviewStatus(),
                s.getDoctorNotes(),
                deserializeRecommendations(s.getRecommendations()),
                s.getModelType(),
                s.isDemoMode(),
                s.getAnalyzedAt()
        );
    }
}

