-- MySQL 8.0 Schema for Pancreatic Cancer Detection Full Stack System
CREATE DATABASE IF NOT EXISTS pancreatic_ai_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE pancreatic_ai_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'DOCTOR',
    specialization VARCHAR(120) DEFAULT 'Radiology & Oncology',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_code VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    age INT NOT NULL,
    gender VARCHAR(20) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(120),
    medical_history TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS scan_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    analyzed_by_user_id BIGINT,
    original_filename VARCHAR(255) NOT NULL,
    stored_image_path VARCHAR(500) NOT NULL,
    prediction VARCHAR(80) NOT NULL,
    confidence DOUBLE NOT NULL,
    confidence_level VARCHAR(30) NOT NULL,
    normal_probability DOUBLE NOT NULL,
    tumor_probability DOUBLE NOT NULL,
    uncertainty DOUBLE NOT NULL,
    raw_probability DOUBLE,
    risk_level VARCHAR(20) NOT NULL,
    requires_review BOOLEAN NOT NULL DEFAULT FALSE,
    review_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    doctor_notes TEXT,
    recommendations TEXT,
    model_type VARCHAR(80),
    demo_mode BOOLEAN NOT NULL DEFAULT FALSE,
    analyzed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scan_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_scan_user FOREIGN KEY (analyzed_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_scan_patient ON scan_analyses(patient_id);
CREATE INDEX idx_scan_prediction ON scan_analyses(prediction);
CREATE INDEX idx_scan_risk_level ON scan_analyses(risk_level);
CREATE INDEX idx_scan_analyzed_at ON scan_analyses(analyzed_at);

