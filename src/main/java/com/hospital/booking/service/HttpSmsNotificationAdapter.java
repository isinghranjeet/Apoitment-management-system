package com.hospital.booking.service;

import com.hospital.booking.event.NotificationCreatedEvent;
import com.hospital.booking.exception.NotificationDeliveryException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.net.URI;

@Component
@ConditionalOnProperty(name = "app.notifications.sms.enabled", havingValue = "true")
public class HttpSmsNotificationAdapter implements NotificationChannelAdapter {
    private final RestClient restClient;
    private final String apiUrl;
    private final String apiToken;
    private final String senderId;

    public HttpSmsNotificationAdapter(RestClient.Builder restClientBuilder,
                                      @Value("${app.notifications.sms.api-url}") String apiUrl,
                                      @Value("${app.notifications.sms.api-token}") String apiToken,
                                      @Value("${app.notifications.sms.sender-id}") String senderId,
                                      @Value("${app.notifications.sms.connect-timeout-ms:5000}") int connectTimeoutMs,
                                      @Value("${app.notifications.sms.read-timeout-ms:20000}") int readTimeoutMs) {
        if (apiUrl.isBlank() || apiToken.isBlank() || senderId.isBlank()) {
            throw new IllegalArgumentException("SMS API URL, token, and sender ID are required when SMS is enabled");
        }
        URI endpoint = URI.create(apiUrl);
        if (!"https".equalsIgnoreCase(endpoint.getScheme()) || endpoint.getHost() == null
                || endpoint.getUserInfo() != null || endpoint.getFragment() != null) {
            throw new IllegalArgumentException("SMS API URL must be an HTTPS endpoint without user information");
        }
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);
        this.restClient = restClientBuilder.requestFactory(requestFactory).build();
        this.apiUrl = apiUrl;
        this.apiToken = apiToken;
        this.senderId = senderId;
    }

    @Override
    public String channel() {
        return "SMS";
    }

    @Override
    public boolean supports(NotificationCreatedEvent event) {
        return event.phoneNumber() != null && !event.phoneNumber().isBlank();
    }

    @Override
    public void deliver(NotificationCreatedEvent event) {
        try {
            restClient.post().uri(apiUrl)
                    .headers(headers -> headers.setBearerAuth(apiToken))
                    .body(Map.of("to", event.phoneNumber(), "senderId", senderId, "message", event.message()))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new NotificationDeliveryException(channel(), exception);
        }
    }
}
