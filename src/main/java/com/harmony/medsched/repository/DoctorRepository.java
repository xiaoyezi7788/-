package com.harmony.medsched.repository;

import com.harmony.medsched.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByDepartmentId(Long departmentId);
}
