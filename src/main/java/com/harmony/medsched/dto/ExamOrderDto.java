package com.harmony.medsched.dto;

import com.harmony.medsched.entity.ExamStatus;

import java.time.LocalDateTime;

public record ExamOrderDto(
        Long id,
        Long appointmentId,
        String itemName,
        ExamStatus status,
        LocalDateTime createdAt,
        LocalDateTime finishedAt
) {
}
