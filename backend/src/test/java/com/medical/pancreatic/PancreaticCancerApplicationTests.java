package com.medical.pancreatic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.pancreatic.dto.AnalysisDtos.AiPredictionResponse;
import com.medical.pancreatic.service.AiInferenceClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PancreaticCancerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AiInferenceClient aiInferenceClient;

    @Test
    void fullWorkflow_loginPatientScanPdfAndReview() throws Exception {
        when(aiInferenceClient.checkHealth()).thenReturn(Map.of(
                "status", "UP",
                "model_ready", true,
                "model_type", "MedicalGradeHybridCNN"
        ));
        when(aiInferenceClient.predict(any(), anyString(), anyBoolean())).thenReturn(
                new AiPredictionResponse(
                        true,
                        false,
                        null,
                        "Pancreatic Tumor",
                        91.4,
                        "VERY HIGH",
                        0.914,
                        0.731,
                        8.6,
                        91.4,
                        8.6,
                        "HIGH",
                        false,
                        true,
                        false,
                        "MedicalGradeHybridCNN",
                        Map.of("is_valid", true),
                        List.of("Schedule contrast MRI", "Refer to oncology")
                )
        );

        // 1. Login with seeded doctor
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "dr.sharma", "password": "Doctor@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Create patient
        MvcResult patientRes = mockMvc.perform(post("/api/patients")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Test Patient Alpha",
                                  "age": 58,
                                  "gender": "Female",
                                  "email": "alpha@example.com",
                                  "medicalHistory": "Abdominal pain"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();

        long patientId = objectMapper.readTree(patientRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Upload a real in-memory PNG scan and trigger AI prediction
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream pngOut = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", pngOut);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "ct_slice.png",
                MediaType.IMAGE_PNG_VALUE,
                pngOut.toByteArray()
        );

        MvcResult scanRes = mockMvc.perform(multipart("/api/analyses/predict")
                        .file(file)
                        .param("patientId", String.valueOf(patientId))
                        .param("doctorNotes", "Initial screening")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prediction").value("Pancreatic Tumor"))
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andReturn();

        JsonNode scanJson = objectMapper.readTree(scanRes.getResponse().getContentAsString());
        long analysisId = scanJson.get("id").asLong();

        // 4. Update clinical review
        mockMvc.perform(patch("/api/analyses/" + analysisId + "/review")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reviewStatus": "CONFIRMED", "doctorNotes": "Confirmed by radiologist"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewStatus").value("CONFIRMED"));

        // 5. Export PDF report
        mockMvc.perform(get("/api/analyses/" + analysisId + "/report/pdf")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 6. Dashboard summary
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScans").value(1))
                .andExpect(jsonPath("$.aiServiceOnline").value(true));
    }
}
