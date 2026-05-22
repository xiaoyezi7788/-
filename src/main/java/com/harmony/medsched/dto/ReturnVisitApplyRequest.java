package com.harmony.medsched.dto;

import jakarta.validation.constraints.NotNull;

public record ReturnVisitApplyRequest(
        @NotNull Long examOrderId,
        @NotNull Long doctorId
) {
}
