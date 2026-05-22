package com.harmony.medsched.dto;

import java.util.List;

public record QueueSnapshotDto(
        AppointmentDto currentCalled,
        List<AppointmentDto> waiting
) {
}
