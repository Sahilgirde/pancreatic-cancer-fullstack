package com.medical.pancreatic.controller;

import com.medical.pancreatic.dto.PatientDtos.PatientRequest;
import com.medical.pancreatic.dto.PatientDtos.PatientResponse;
import com.medical.pancreatic.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @GetMapping
    public List<PatientResponse> searchOrList(@RequestParam(value = "q", required = false) String query) {
        return service.listPatients(query);
    }

    @GetMapping("/{id}")
    public PatientResponse findOne(@PathVariable("id") Long id) {
        return service.getPatient(id);
    }

    @PostMapping
    public ResponseEntity<PatientResponse> registerPatient(@Valid @RequestBody PatientRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPatient(payload));
    }

    @PutMapping("/{id}")
    public PatientResponse updateRecord(
            @PathVariable("id") Long id,
            @Valid @RequestBody PatientRequest payload) {
        return service.updatePatient(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removePatient(@PathVariable("id") Long id) {
        service.deletePatient(id);
        return ResponseEntity.noContent().build();
    }
}

