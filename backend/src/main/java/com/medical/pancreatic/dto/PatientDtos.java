package com.medical.pancreatic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class PatientDtos {

    public record PatientRequest(
            @Size(max = 40) String patientCode,
            @NotBlank @Size(max = 120) String fullName,
            @NotNull @Min(0) @Max(130) Integer age,
            @NotBlank @Size(max = 20) String gender,
            @Size(max = 30) String phone,
            @Email @Size(max = 120) String email,
            String medicalHistory
    ) {}

    public record PatientResponse(
            Long id,
            String patientCode,
            String fullName,
            Integer age,
            String gender,
            String phone,
            String email,
            String medicalHistory,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}

