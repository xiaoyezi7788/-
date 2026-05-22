package com.harmony.medsched.dto;

import jakarta.validation.constraints.NotBlank;

public record ExamCreateRequest(
        @NotBlank String itemName
) {
}
