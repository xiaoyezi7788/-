package com.harmony.medsched.dto;

import com.harmony.medsched.entity.AppointmentType;
import com.harmony.medsched.entity.QueueStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AppointmentDto(
        Long id,
        Long doctorId,
        String doctorName,
        Long patientId,
        String patientName,
        LocalDate visitDate,
        AppointmentType type,
        QueueStatus status,
        Integer queueNumber,
        LocalDateTime createdAt,
        LocalDateTime calledAt,
        LocalDateTime completedAt
) {
}
