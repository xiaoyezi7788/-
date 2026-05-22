CREATE DATABASE IF NOT EXISTS medsched DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE medsched;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS return_visit_requests;
DROP TABLE IF EXISTS exam_orders;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS user_accounts;
DROP TABLE IF EXISTS doctors;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS departments;

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_departments_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE patients (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_patients_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE doctors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    department_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_doctors_department_id (department_id),
    CONSTRAINT fk_doctors_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    patient_id BIGINT DEFAULT NULL,
    doctor_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_accounts_username (username),
    KEY idx_user_accounts_patient_id (patient_id),
    KEY idx_user_accounts_doctor_id (doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE appointments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    visit_date DATE NOT NULL,
    queue_number INT NOT NULL,
    created_at DATETIME NOT NULL,
    called_at DATETIME DEFAULT NULL,
    completed_at DATETIME DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_appointments_patient_id (patient_id),
    KEY idx_appointments_doctor_id (doctor_id),
    KEY idx_appointments_doctor_visit_status (doctor_id, visit_date, status),
    KEY idx_appointments_patient_created_at (patient_id, created_at),
    CONSTRAINT fk_appointments_patient
        FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appointments_doctor
        FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE exam_orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    item_name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL,
    finished_at DATETIME DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_exam_orders_appointment_id (appointment_id),
    CONSTRAINT fk_exam_orders_appointment
        FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE return_visit_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    exam_order_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL,
    reject_reason VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_return_visit_requests_patient_id (patient_id),
    KEY idx_return_visit_requests_doctor_status (doctor_id, status),
    KEY idx_return_visit_requests_exam_order_id (exam_order_id),
    CONSTRAINT fk_return_visit_requests_patient
        FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_return_visit_requests_doctor
        FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    CONSTRAINT fk_return_visit_requests_exam_order
        FOREIGN KEY (exam_order_id) REFERENCES exam_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- Repository query examples translated from Spring Data JPA / JPQL

-- AppointmentRepository.findByDoctorIdAndVisitDateAndStatusOrderByCreatedAtAsc
-- SELECT * FROM appointments
-- WHERE doctor_id = ? AND visit_date = ? AND status = ?
-- ORDER BY created_at ASC;

-- AppointmentRepository.findByPatientIdOrderByCreatedAtDesc
-- SELECT * FROM appointments
-- WHERE patient_id = ?
-- ORDER BY created_at DESC;

-- AppointmentRepository.findMaxQueueNumber
-- SELECT COALESCE(MAX(queue_number), 0)
-- FROM appointments
-- WHERE doctor_id = ? AND visit_date = ?;

-- AppointmentRepository.countByVisitDateAndStatus
-- SELECT COUNT(*)
-- FROM appointments
-- WHERE visit_date = ? AND status = ?;

-- AppointmentRepository.countInitialByDate
-- SELECT COUNT(*)
-- FROM appointments
-- WHERE visit_date = ? AND type = 'INITIAL';

-- AppointmentRepository.countReturnByDate
-- SELECT COUNT(*)
-- FROM appointments
-- WHERE visit_date = ? AND type = 'RETURN';
