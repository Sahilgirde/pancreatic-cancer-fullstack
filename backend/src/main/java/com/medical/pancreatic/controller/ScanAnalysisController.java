package com.medical.pancreatic.controller;

import com.medical.pancreatic.dto.AnalysisDtos.ReviewUpdateRequest;
import com.medical.pancreatic.dto.AnalysisDtos.ScanAnalysisResponse;
import com.medical.pancreatic.service.PdfReportService;
import com.medical.pancreatic.service.ScanAnalysisService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/analyses")
public class ScanAnalysisController {

    private final ScanAnalysisService scanService;
    private final PdfReportService pdfService;

    public ScanAnalysisController(ScanAnalysisService scanService, PdfReportService pdfService) {
        this.scanService = scanService;
        this.pdfService = pdfService;
    }

    @PostMapping(value = "/predict", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ScanAnalysisResponse> submitScan(
            @RequestParam("patientId") Long patientId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "skipValidation", defaultValue = "false") boolean skipValidation,
            @RequestParam(value = "doctorNotes", required = false) String doctorNotes,
            Authentication auth) {
        String actor = auth != null ? auth.getName() : null;
        ScanAnalysisResponse result = scanService.analyzeAndSave(
                patientId, file, skipValidation, doctorNotes, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public List<ScanAnalysisResponse> listHistory(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "riskLevel", required = false) String riskLevel,
            @RequestParam(value = "reviewStatus", required = false) String reviewStatus) {
        return scanService.listAnalyses(query, riskLevel, reviewStatus);
    }

    @GetMapping("/patient/{patientId}")
    public List<ScanAnalysisResponse> byPatient(@PathVariable("patientId") Long patientId) {
        return scanService.listByPatient(patientId);
    }

    @GetMapping("/{id}")
    public ScanAnalysisResponse detail(@PathVariable("id") Long id) {
        return scanService.getAnalysis(id);
    }

    @PatchMapping("/{id}/review")
    public ScanAnalysisResponse reviewDecision(
            @PathVariable("id") Long id,
            @RequestBody ReviewUpdateRequest request) {
        return scanService.updateReview(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable("id") Long id) {
        scanService.deleteAnalysis(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> fetchScanImage(@PathVariable("id") Long id) {
        byte[] bytes = scanService.loadImageBytes(id);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(bytes);
    }

    @GetMapping("/{id}/report/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable("id") Long id) {
        byte[] pdfBytes = pdfService.generateAnalysisReportPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=pancreatic-report-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}

