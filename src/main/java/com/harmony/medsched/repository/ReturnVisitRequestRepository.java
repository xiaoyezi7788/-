package com.harmony.medsched.repository;

import com.harmony.medsched.entity.ReturnRequestStatus;
import com.harmony.medsched.entity.ReturnVisitRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReturnVisitRequestRepository extends JpaRepository<ReturnVisitRequest, Long> {
    List<ReturnVisitRequest> findByDoctorIdAndStatusOrderByCreatedAtAsc(Long doctorId, ReturnRequestStatus status);
    List<ReturnVisitRequest> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    boolean existsByDoctorId(Long doctorId);
}
