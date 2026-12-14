package com.hospital.booking.service;

import com.hospital.booking.event.NotificationCreatedEvent;
import com.hospital.booking.exception.NotificationDeliveryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
public class NotificationDeliveryListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationDeliveryListener.class);
    private final List<NotificationChannelAdapter> adapters;

    public NotificationDeliveryListener(List<NotificationChannelAdapter> adapters) {
        this.adapters = adapters;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void deliver(NotificationCreatedEvent event) {
        for (NotificationChannelAdapter adapter : adapters) {
            if (!adapter.supports(event)) continue;
            try {
                adapter.deliver(event);
            } catch (NotificationDeliveryException exception) {
                log.error("{} notification delivery failed", adapter.channel(), exception);
            }
        }
    }
}
