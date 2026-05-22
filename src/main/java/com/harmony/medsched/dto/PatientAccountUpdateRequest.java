package com.harmony.medsched.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PatientAccountUpdateRequest(
        @NotBlank String name,
        @NotBlank
        @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
        String phone,
        @NotBlank
        @Size(min = 4, max = 32)
        String username,
        @Size(min = 3, max = 32)
        String password
) {
}
