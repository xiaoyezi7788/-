package com.harmony.medsched.repository;

import com.harmony.medsched.entity.ExamOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamOrderRepository extends JpaRepository<ExamOrder, Long> {
    List<ExamOrder> findByAppointmentPatientIdOrderByCreatedAtDesc(Long patientId);
}
