package com.harmony.medsched.repository;

import com.harmony.medsched.entity.Appointment;
import com.harmony.medsched.entity.QueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctorIdAndVisitDateAndStatusOrderByCreatedAtAsc(Long doctorId, LocalDate visitDate, QueueStatus status);

    List<Appointment> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    @Query("select coalesce(max(a.queueNumber), 0) from Appointment a where a.doctor.id = :doctorId and a.visitDate = :visitDate")
    Integer findMaxQueueNumber(@Param("doctorId") Long doctorId, @Param("visitDate") LocalDate visitDate);

    Optional<Appointment> findTopByDoctorIdAndVisitDateAndStatusOrderByCalledAtDesc(Long doctorId, LocalDate visitDate, QueueStatus status);

    @Query("select count(a) from Appointment a where a.visitDate = :visitDate and a.status = :status")
    Long countByVisitDateAndStatus(@Param("visitDate") LocalDate visitDate, @Param("status") QueueStatus status);

    @Query("select count(a) from Appointment a where a.visitDate = :visitDate and a.type = com.harmony.medsched.entity.AppointmentType.INITIAL")
    Long countInitialByDate(@Param("visitDate") LocalDate visitDate);

    @Query("select count(a) from Appointment a where a.visitDate = :visitDate and a.type = com.harmony.medsched.entity.AppointmentType.RETURN")
    Long countReturnByDate(@Param("visitDate") LocalDate visitDate);

    boolean existsByDoctorId(Long doctorId);
}
