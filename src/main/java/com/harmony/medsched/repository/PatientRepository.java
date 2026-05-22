package com.harmony.medsched.repository;

import com.harmony.medsched.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPhone(String phone);

    List<Patient> findAllByOrderByIdAsc();
}
