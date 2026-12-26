package com.medical.pancreatic.repository;

import com.medical.pancreatic.entity.ScanAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ScanAnalysisRepository extends JpaRepository<ScanAnalysis, Long> {

    @Query("SELECT s FROM ScanAnalysis s JOIN FETCH s.patient p LEFT JOIN FETCH s.analyzedBy " +
           "WHERE s.id = :id")
    java.util.Optional<ScanAnalysis> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT s FROM ScanAnalysis s JOIN FETCH s.patient p LEFT JOIN FETCH s.analyzedBy " +
           "ORDER BY s.analyzedAt DESC")
    List<ScanAnalysis> findAllWithDetailsOrderByAnalyzedAtDesc();

    @Query("SELECT s FROM ScanAnalysis s JOIN FETCH s.patient p LEFT JOIN FETCH s.analyzedBy " +
           "WHERE (:q IS NULL OR :q = '' OR " +
           "  LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "  LOWER(p.patientCode) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "  LOWER(s.prediction) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "AND (:riskLevel IS NULL OR :riskLevel = '' OR UPPER(s.riskLevel) = UPPER(:riskLevel)) " +
           "AND (:reviewStatus IS NULL OR :reviewStatus = '' OR UPPER(s.reviewStatus) = UPPER(:reviewStatus)) " +
           "ORDER BY s.analyzedAt DESC")
    List<ScanAnalysis> searchAnalyses(
            @Param("q") String query,
            @Param("riskLevel") String riskLevel,
            @Param("reviewStatus") String reviewStatus);

    @Query("SELECT s FROM ScanAnalysis s JOIN FETCH s.patient p LEFT JOIN FETCH s.analyzedBy " +
           "WHERE p.id = :patientId ORDER BY s.analyzedAt DESC")
    List<ScanAnalysis> findByPatientIdOrderByAnalyzedAtDesc(@Param("patientId") Long patientId);

    long countByPredictionContainingIgnoreCase(String predictionPart);
    long countByRequiresReviewTrueAndReviewStatus(String reviewStatus);
    long countByRiskLevelIgnoreCase(String riskLevel);
}

