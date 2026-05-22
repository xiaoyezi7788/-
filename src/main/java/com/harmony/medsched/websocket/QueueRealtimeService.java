package com.harmony.medsched.websocket;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class QueueRealtimeService {

    private final QueueWebSocketHandler queueWebSocketHandler;

    public QueueRealtimeService(QueueWebSocketHandler queueWebSocketHandler) {
        this.queueWebSocketHandler = queueWebSocketHandler;
    }

    public void notifyQueueChanged(Long doctorId, LocalDate visitDate, String eventType, Long appointmentId) {
        queueWebSocketHandler.broadcast(
                new QueueEventMessage(
                        doctorId,
                        visitDate.toString(),
                        eventType,
                        appointmentId,
                        "QUEUE_CHANGED"
                )
        );
    }
}