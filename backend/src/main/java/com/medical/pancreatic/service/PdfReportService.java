package com.medical.pancreatic.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.medical.pancreatic.entity.ScanAnalysis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfReportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ScanAnalysisService scanAnalysisService;

    public PdfReportService(ScanAnalysisService scanAnalysisService) {
        this.scanAnalysisService = scanAnalysisService;
    }

    @Transactional(readOnly = true)
    public byte[] generateAnalysisReportPdf(Long analysisId) {
        ScanAnalysis analysis = scanAnalysisService.getAnalysisEntity(analysisId);
        List<String> recommendations = scanAnalysisService.deserializeRecommendations(analysis.getRecommendations());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 76, 129));
            Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(100, 116, 139));
            Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD, new Color(15, 76, 129));
            Font labelFont = new Font(Font.HELVETICA, 10, Font.BOLD, new Color(30, 41, 59));
            Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(51, 65, 85));

            Paragraph title = new Paragraph("Pancreatic Cancer AI Diagnostic Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Quantum-Classical Hybrid Deep Learning Clinical Support System | Report #" + analysis.getId(),
                    subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(14);
            document.add(subtitle);

            // Patient & Metadata Table
            PdfPTable patientTable = new PdfPTable(2);
            patientTable.setWidthPercentage(100);
            patientTable.setSpacingAfter(12);
            addTableHeader(patientTable, "Patient Information", sectionFont);
            addRow(patientTable, "Patient Name", analysis.getPatient().getFullName(), labelFont, valueFont);
            addRow(patientTable, "Patient Code", analysis.getPatient().getPatientCode(), labelFont, valueFont);
            addRow(patientTable, "Age / Gender",
                    analysis.getPatient().getAge() + " yrs / " + analysis.getPatient().getGender(), labelFont, valueFont);
            addRow(patientTable, "Scan File", analysis.getOriginalFilename(), labelFont, valueFont);
            addRow(patientTable, "Analyzed At", analysis.getAnalyzedAt().format(DATE_FMT), labelFont, valueFont);
            addRow(patientTable, "Reviewed By",
                    analysis.getAnalyzedBy() != null ? analysis.getAnalyzedBy().getFullName() : "Clinical AI",
                    labelFont, valueFont);
            document.add(patientTable);

            // AI Result Summary
            boolean isTumor = analysis.getPrediction() != null && analysis.getPrediction().toLowerCase().contains("tumor");
            Color diagColor = isTumor ? new Color(185, 28, 28) : new Color(21, 128, 61);
            Font diagFont = new Font(Font.HELVETICA, 12, Font.BOLD, diagColor);

            PdfPTable resultTable = new PdfPTable(2);
            resultTable.setWidthPercentage(100);
            resultTable.setSpacingAfter(12);
            addTableHeader(resultTable, "AI Diagnostic Assessment", sectionFont);
            addRowStyled(resultTable, "Primary Prediction", analysis.getPrediction(), labelFont, diagFont);
            addRow(resultTable, "Confidence Score",
                    String.format("%.2f%% (%s)", analysis.getConfidence(), analysis.getConfidenceLevel()),
                    labelFont, valueFont);
            addRow(resultTable, "Tumor Probability", String.format("%.2f%%", analysis.getTumorProbability()), labelFont, valueFont);
            addRow(patientOrResult(resultTable), "Normal Tissue Probability",
                    String.format("%.2f%%", analysis.getNormalProbability()), labelFont, valueFont);
            addRow(resultTable, "Clinical Risk Level", analysis.getRiskLevel(), labelFont, valueFont);
            addRow(resultTable, "Review Status", analysis.getReviewStatus(), labelFont, valueFont);
            addRow(resultTable, "Model Engine",
                    (analysis.getModelType() != null ? analysis.getModelType() : "MedicalGradeHybridCNN")
                            + (analysis.isDemoMode() ? " (Demo Mode)" : ""),
                    labelFont, valueFont);
            document.add(resultTable);

            // Embedded CT Scan Thumbnail if available
            if (analysis.getStoredImagePath() != null) {
                Path imgPath = Paths.get(analysis.getStoredImagePath());
                if (Files.exists(imgPath)) {
                    try {
                        Image ctImage = Image.getInstance(Files.readAllBytes(imgPath));
                        Paragraph imgHeading = new Paragraph("Analyzed CT Scan Image", sectionFont);
                        imgHeading.setSpacingAfter(6);
                        document.add(imgHeading);
                        ctImage.scaleToFit(200, 200);
                        ctImage.setAlignment(Element.ALIGN_CENTER);
                        ctImage.setSpacingAfter(10);
                        document.add(ctImage);
                    } catch (Exception ignored) {
                        // Skip image embedding if file format is unreadable by OpenPDF
                    }
                }
            }

            // Clinical Recommendations
            Paragraph recHeading = new Paragraph("Clinical Recommendations & Next Steps", sectionFont);
            recHeading.setSpacingAfter(6);
            document.add(recHeading);
            for (String rec : recommendations) {
                Paragraph p = new Paragraph("• " + rec, valueFont);
                p.setIndentationLeft(12);
                p.setSpacingAfter(3);
                document.add(p);
            }

            if (analysis.getDoctorNotes() != null && !analysis.getDoctorNotes().isBlank()) {
                Paragraph notesHeading = new Paragraph("Physician Notes", sectionFont);
                notesHeading.setSpacingBefore(10);
                notesHeading.setSpacingAfter(4);
                document.add(notesHeading);
                document.add(new Paragraph(analysis.getDoctorNotes(), valueFont));
            }

            Paragraph disclaimer = new Paragraph(
                    "\nDisclaimer: This AI report is a clinical decision-support tool and must be interpreted by a qualified radiologist or oncologist.",
                    subtitleFont);
            disclaimer.setSpacingBefore(14);
            document.add(disclaimer);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF report: " + e.getMessage(), e);
        }
    }

    private PdfPTable patientOrResult(PdfPTable table) {
        return table;
    }

    private void addTableHeader(PdfPTable table, String title, Font font) {
        PdfPCell header = new PdfPCell(new Phrase(title, font));
        header.setColspan(2);
        header.setBackgroundColor(new Color(241, 245, 249));
        header.setPadding(8);
        table.addCell(header);
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        addRowStyled(table, label, value, labelFont, valueFont);
    }

    private void addRowStyled(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setPadding(6);
        PdfPCell c2 = new PdfPCell(new Phrase(value != null ? value : "N/A", valueFont));
        c2.setPadding(6);
        table.addCell(c1);
        table.addCell(c2);
    }
}

