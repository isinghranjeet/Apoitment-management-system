package com.hospital.booking.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.hospital.booking.domain.PaymentStatus;
import com.hospital.booking.dto.AppointmentPaymentView;
import com.hospital.booking.dto.PaymentOrderView;
import com.hospital.booking.dto.VerifyPaymentRequest;
import com.hospital.booking.entity.AppointmentPayment;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentPaymentRepository;
import com.hospital.booking.repository.AppointmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

@Service
public class RazorpayPaymentService {
    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentService.class);
    private static final String CURRENCY = "INR";
    private final RestClient restClient;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentPaymentRepository paymentRepository;
    private final String keyId;
    private final String keySecret;
    private final String configuredAmountPaise;

    public RazorpayPaymentService(RestClient.Builder restClientBuilder,
                                  AppointmentRepository appointmentRepository,
                                  AppointmentPaymentRepository paymentRepository,
                                  @Value("${app.payments.razorpay.base-url:https://api.razorpay.com/v1}") String baseUrl,
                                  @Value("${app.payments.razorpay.test-key-id:}") String keyId,
                                  @Value("${app.payments.razorpay.test-key-secret:}") String keySecret,
                                  @Value("${app.payments.appointment-amount-paise:}") String configuredAmountPaise,
                                  @Value("${app.payments.razorpay.connect-timeout-ms:5000}") int connectTimeoutMs,
                                  @Value("${app.payments.razorpay.read-timeout-ms:20000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.keyId = keyId.trim();
        this.keySecret = keySecret;
        this.configuredAmountPaise = configuredAmountPaise.trim();
    }

    @Transactional
    public PaymentOrderView createOrder(Long patientUserId, Long appointmentId) {
        var appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .filter(item -> item.getPatient().getId().equals(patientUserId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        ensureTestModeConfigured();

        var existingPayment = paymentRepository.findByAppointmentId(appointmentId);
        if (existingPayment.isPresent()) {
            return toOrderView(existingPayment.get());
        }
        long amountPaise = amountPaise();
        JsonNode response = providerRequest("orders", Map.of(
                "amount", amountPaise,
                "currency", CURRENCY,
                "receipt", "appointment-" + appointmentId,
                "notes", Map.of("appointmentId", appointmentId.toString())
        ), null);
        String orderId = requiredProviderText(response, "id");
        if (!CURRENCY.equals(response.path("currency").asText())
                || response.path("amount").asLong(-1) != amountPaise) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay returned an order with unexpected payment details");
        }
        var payment = paymentRepository.saveAndFlush(
                new AppointmentPayment(appointment, orderId, amountPaise, CURRENCY));
        return toOrderView(payment);
    }

    @Transactional
    public AppointmentPaymentView verify(Long patientUserId, Long appointmentId, VerifyPaymentRequest request) {
        AppointmentPayment payment = paymentRepository
                .findByAppointmentIdAndAppointmentPatientId(appointmentId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment order not found"));
        ensureTestModeConfigured();
        if (!payment.getProviderOrderId().equals(request.orderId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment order does not match this appointment");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            if (!request.paymentId().equals(payment.getProviderPaymentId())) {
                throw new ApiException(HttpStatus.CONFLICT, "This appointment has already been paid");
            }
            return toPaymentView(payment);
        }
        if (!signatureMatches(request.orderId(), request.paymentId(), request.signature())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        JsonNode providerPayment = providerRequest("payments/" + request.paymentId(), null, "GET");
        if (!request.orderId().equals(providerPayment.path("order_id").asText())
                || !"captured".equals(providerPayment.path("status").asText())
                || providerPayment.path("amount").asLong(-1) != payment.getAmountPaise()
                || !payment.getCurrency().equals(providerPayment.path("currency").asText())) {
            throw new ApiException(HttpStatus.CONFLICT, "Razorpay has not confirmed this payment");
        }
        payment.setProviderPaymentId(request.paymentId());
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        return toPaymentView(payment);
    }

    private JsonNode providerRequest(String endpoint, Object body, String method) {
        try {
            var request = restClient.method(method == null ? org.springframework.http.HttpMethod.POST
                            : org.springframework.http.HttpMethod.valueOf(method))
                    .uri(endpoint)
                    .headers(headers -> headers.setBasicAuth(keyId, keySecret));
            if (body != null) {
                request.body(body);
            }
            JsonNode response = request.retrieve().body(JsonNode.class);
            if (response == null || !response.isObject()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay returned an incomplete response");
            }
            return response;
        } catch (RestClientException exception) {
            log.warn("Razorpay test API request failed: {}", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Razorpay could not complete this request. Please try again later");
        }
    }

    private void ensureTestModeConfigured() {
        if (!keyId.startsWith("rzp_test_") || keySecret.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Razorpay test payments are unavailable until test credentials are configured");
        }
    }

    private long amountPaise() {
        try {
            long amount = Long.parseLong(configuredAmountPaise);
            if (amount <= 0 || amount > 100_000_000) {
                throw new NumberFormatException();
            }
            return amount;
        } catch (NumberFormatException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Set APPOINTMENT_AMOUNT_PAISE to a valid positive test amount before enabling payments");
        }
    }

    private boolean signatureMatches(String orderId, String paymentId, String signature) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(
                    hmac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                    signature.getBytes(StandardCharsets.US_ASCII));
        } catch (java.security.GeneralSecurityException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not verify the payment signature");
        }
    }

    private String requiredProviderText(JsonNode response, String field) {
        String value = response.path(field).asText();
        if (value.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay returned an incomplete response");
        }
        return value;
    }

    private PaymentOrderView toOrderView(AppointmentPayment payment) {
        return new PaymentOrderView(payment.getAppointment().getId(), keyId, payment.getProviderOrderId(),
                payment.getAmountPaise(), payment.getCurrency(), payment.getStatus().name());
    }

    private AppointmentPaymentView toPaymentView(AppointmentPayment payment) {
        return new AppointmentPaymentView(payment.getAppointment().getId(), payment.getStatus(),
                payment.getAmountPaise(), payment.getCurrency(), payment.getProviderOrderId(), payment.getPaidAt());
    }
}
