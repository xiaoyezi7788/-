package com.harmony.medsched.dto;

import java.time.LocalDate;

public record QueueStatsDto(
        LocalDate date,
        long waitingCount,
        long calledCount,
        long completedCount,
        long initialCount,
        long returnCount
) {
}
