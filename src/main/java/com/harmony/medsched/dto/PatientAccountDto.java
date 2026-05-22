package com.harmony.medsched.dto;

public record PatientAccountDto(
        Long patientId,
        String name,
        String phone,
        Long accountId,
        String username,
        String displayName
) {
}
