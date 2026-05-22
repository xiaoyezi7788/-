package com.harmony.medsched.dto;

import com.harmony.medsched.entity.ReturnRequestStatus;

import java.time.LocalDateTime;

public record ReturnVisitRequestDto(
        Long id,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        Long examOrderId,
        ReturnRequestStatus status,
        String rejectReason,
        LocalDateTime createdAt
) {
}
