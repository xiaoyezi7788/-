package com.harmony.medsched.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DoctorCreateRequest(
        @NotBlank String name,
        @NotNull Long departmentId,
        @NotBlank String username,
        @NotBlank String password
) {
}
