package com.hospital.booking.service;

import com.hospital.booking.event.NotificationCreatedEvent;

public interface NotificationChannelAdapter {
    String channel();
    boolean supports(NotificationCreatedEvent event);
    void deliver(NotificationCreatedEvent event);
}
