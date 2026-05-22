package com.harmony.medsched.dto;

import com.harmony.medsched.entity.AppointmentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AppointmentCreateRequest(
        @NotNull Long doctorId,
        @NotNull LocalDate visitDate,
        AppointmentType type,
        @NotNull @Min(-90) @Max(90) Double latitude,
        @NotNull @Min(-180) @Max(180) Double longitude
) {
}
