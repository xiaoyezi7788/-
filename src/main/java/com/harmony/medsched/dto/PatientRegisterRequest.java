package com.harmony.medsched.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PatientRegisterRequest(
        @NotBlank String name,
        @NotBlank
        @Size(min = 4, max = 32)
        String username,
        @NotBlank
        @Size(min = 3, max = 32)
        String password,
        @NotBlank
        @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
        String phone
) {
}
