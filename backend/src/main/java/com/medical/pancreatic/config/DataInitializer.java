package com.medical.pancreatic.config;

import com.medical.pancreatic.entity.Patient;
import com.medical.pancreatic.entity.User;
import com.medical.pancreatic.repository.PatientRepository;
import com.medical.pancreatic.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            PatientRepository patientRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("dr.sharma")) {
            User doctor = new User();
            doctor.setUsername("dr.sharma");
            doctor.setEmail("dr.sharma@pancreatic-ai.org");
            doctor.setFullName("Dr. Aarav Sharma, MD");
            doctor.setRole("DOCTOR");
            doctor.setSpecialization("Gastrointestinal Oncology & Radiology");
            doctor.setPasswordHash(passwordEncoder.encode("Doctor@123"));
            userRepository.save(doctor);
        }

        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@pancreatic-ai.org");
            admin.setFullName("Clinical System Administrator");
            admin.setRole("ADMIN");
            admin.setSpecialization("Hospital IT & Medical AI Governance");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
            userRepository.save(admin);
        }

        if (patientRepository.count() == 0) {
            Patient p1 = new Patient();
            p1.setPatientCode("PT-2026-001");
            p1.setFullName("John Doe");
            p1.setAge(54);
            p1.setGender("Male");
            p1.setPhone("+91-9876543210");
            p1.setEmail("john.doe@example.com");
            p1.setMedicalHistory("Routine abdominal screening; mild epigastric discomfort.");

            Patient p2 = new Patient();
            p2.setPatientCode("PT-2026-002");
            p2.setFullName("Priya Nair");
            p2.setAge(61);
            p2.setGender("Female");
            p2.setPhone("+91-9811223344");
            p2.setEmail("priya.nair@example.com");
            p2.setMedicalHistory("Elevated CA 19-9 follow-up; referred for contrast CT review.");

            Patient p3 = new Patient();
            p3.setPatientCode("PT-2026-003");
            p3.setFullName("Rohan Verma");
            p3.setAge(47);
            p3.setGender("Male");
            p3.setPhone("+91-9822334455");
            p3.setEmail("rohan.verma@example.com");
            p3.setMedicalHistory("Family history of pancreatic disorder; annual preventive CT.");

            patientRepository.saveAll(List.of(p1, p2, p3));
        }
    }
}

