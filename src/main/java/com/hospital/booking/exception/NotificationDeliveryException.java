package com.hospital.booking.exception;

public class NotificationDeliveryException extends RuntimeException {
    private final String channel;

    public NotificationDeliveryException(String channel, Throwable cause) {
        super(channel + " notification delivery failed", cause);
        this.channel = channel;
    }

    public String getChannel() {
        return channel;
    }
}
