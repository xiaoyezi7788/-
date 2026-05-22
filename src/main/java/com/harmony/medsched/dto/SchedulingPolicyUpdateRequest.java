package com.harmony.medsched.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record SchedulingPolicyUpdateRequest(
        @Min(1) @Max(10) int initialWeight,
        @Min(1) @Max(10) int returnWeight
) {
}