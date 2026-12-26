package com.medical.pancreatic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "scan_analyses")
public class ScanAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analyzed_by_user_id")
    private User analyzedBy;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "stored_image_path", nullable = false, length = 500)
    private String storedImagePath;

    @Column(nullable = false, length = 80)
    private String prediction;

    @Column(nullable = false)
    private Double confidence;

    @Column(name = "confidence_level", nullable = false, length = 30)
    private String confidenceLevel;

    @Column(name = "normal_probability", nullable = false)
    private Double normalProbability;

    @Column(name = "tumor_probability", nullable = false)
    private Double tumorProbability;

    @Column(nullable = false)
    private Double uncertainty;

    @Column(name = "raw_probability")
    private Double rawProbability;

    @Column(name = "risk_level", nullable = false, length = 20)
    private String riskLevel;

    @Column(name = "requires_review", nullable = false)
    private boolean requiresReview;

    @Column(name = "review_status", nullable = false, length = 30)
    private String reviewStatus = "PENDING_REVIEW";

    @Column(name = "doctor_notes", columnDefinition = "TEXT")
    private String doctorNotes;

    @Column(columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "model_type", length = 80)
    private String modelType;

    @Column(name = "demo_mode", nullable = false)
    private boolean demoMode;

    @Column(name = "analyzed_at", nullable = false, updatable = false)
    private LocalDateTime analyzedAt;

    @PrePersist
    protected void onCreate() {
        if (analyzedAt == null) {
            analyzedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public User getAnalyzedBy() { return analyzedBy; }
    public void setAnalyzedBy(User analyzedBy) { this.analyzedBy = analyzedBy; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getStoredImagePath() { return storedImagePath; }
    public void setStoredImagePath(String storedImagePath) { this.storedImagePath = storedImagePath; }
    public String getPrediction() { return prediction; }
    public void setPrediction(String prediction) { this.prediction = prediction; }
    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }
    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }
    public Double getNormalProbability() { return normalProbability; }
    public void setNormalProbability(Double normalProbability) { this.normalProbability = normalProbability; }
    public Double getTumorProbability() { return tumorProbability; }
    public void setTumorProbability(Double tumorProbability) { this.tumorProbability = tumorProbability; }
    public Double getUncertainty() { return uncertainty; }
    public void setUncertainty(Double uncertainty) { this.uncertainty = uncertainty; }
    public Double getRawProbability() { return rawProbability; }
    public void setRawProbability(Double rawProbability) { this.rawProbability = rawProbability; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public boolean isRequiresReview() { return requiresReview; }
    public void setRequiresReview(boolean requiresReview) { this.requiresReview = requiresReview; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getDoctorNotes() { return doctorNotes; }
    public void setDoctorNotes(String doctorNotes) { this.doctorNotes = doctorNotes; }
    public String getRecommendations() { return recommendations; }
    public void setRecommendations(String recommendations) { this.recommendations = recommendations; }
    public String getModelType() { return modelType; }
    public void setModelType(String modelType) { this.modelType = modelType; }
    public boolean isDemoMode() { return demoMode; }
    public void setDemoMode(boolean demoMode) { this.demoMode = demoMode; }
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(LocalDateTime analyzedAt) { this.analyzedAt = analyzedAt; }
}

