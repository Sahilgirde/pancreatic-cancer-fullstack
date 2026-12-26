package com.medical.pancreatic.service;

import com.medical.pancreatic.dto.PatientDtos.PatientRequest;
import com.medical.pancreatic.dto.PatientDtos.PatientResponse;
import com.medical.pancreatic.entity.Patient;
import com.medical.pancreatic.exception.BadRequestException;
import com.medical.pancreatic.exception.ResourceNotFoundException;
import com.medical.pancreatic.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> listPatients(String query) {
        List<Patient> patients = (query == null || query.isBlank())
                ? patientRepository.findAllByOrderByCreatedAtDesc()
                : patientRepository.searchPatients(query.trim());
        return patients.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatient(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));
        return toResponse(patient);
    }

    @Transactional
    public PatientResponse createPatient(PatientRequest request) {
        String code = (request.patientCode() != null && !request.patientCode().isBlank())
                ? request.patientCode().trim().toUpperCase()
                : generatePatientCode();

        if (patientRepository.existsByPatientCode(code)) {
            throw new BadRequestException("Patient code already exists: " + code);
        }

        Patient patient = new Patient();
        patient.setPatientCode(code);
        applyFields(patient, request);
        return toResponse(patientRepository.save(patient));
    }

    @Transactional
    public PatientResponse updatePatient(Long id, PatientRequest request) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));

        if (request.patientCode() != null && !request.patientCode().isBlank()) {
            String newCode = request.patientCode().trim().toUpperCase();
            if (!newCode.equals(patient.getPatientCode()) && patientRepository.existsByPatientCode(newCode)) {
                throw new BadRequestException("Patient code already exists: " + newCode);
            }
            patient.setPatientCode(newCode);
        }

        applyFields(patient, request);
        return toResponse(patientRepository.save(patient));
    }

    @Transactional
    public void deletePatient(Long id) {
        if (!patientRepository.existsById(id)) {
            throw new ResourceNotFoundException("Patient not found with ID: " + id);
        }
        patientRepository.deleteById(id);
    }

    private void applyFields(Patient patient, PatientRequest request) {
        patient.setFullName(request.fullName().trim());
        patient.setAge(request.age());
        patient.setGender(request.gender().trim());
        patient.setPhone(request.phone() != null ? request.phone().trim() : null);
        patient.setEmail(request.email() != null ? request.email().trim() : null);
        patient.setMedicalHistory(request.medicalHistory() != null ? request.medicalHistory().trim() : null);
    }

    private String generatePatientCode() {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PT-" + Year.now().getValue() + "-" + suffix;
    }

    private PatientResponse toResponse(Patient p) {
        return new PatientResponse(
                p.getId(),
                p.getPatientCode(),
                p.getFullName(),
                p.getAge(),
                p.getGender(),
                p.getPhone(),
                p.getEmail(),
                p.getMedicalHistory(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}

