package com.harmony.medsched.dto;

public record DoctorDto(
        Long id,
        String name,
        Long departmentId,
        String departmentName
) {
}
