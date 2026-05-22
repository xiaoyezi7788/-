package com.harmony.medsched.websocket;

public record QueueEventMessage(
        Long doctorId,
        String visitDate,
        String eventType,
        Long appointmentId,
        String message
) {
}