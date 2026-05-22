package com.harmony.medsched.dto;

public record SchedulingPolicyDto(
        int initialWeight,
        int returnWeight
) {
}