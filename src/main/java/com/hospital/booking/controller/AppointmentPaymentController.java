package com.hospital.booking.controller;

import com.hospital.booking.dto.AppointmentPaymentView;
import com.hospital.booking.dto.PaymentOrderView;
import com.hospital.booking.dto.VerifyPaymentRequest;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.RazorpayPaymentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/appointments/{appointmentId}/payment")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('PATIENT')")
public class AppointmentPaymentController {
    private final RazorpayPaymentService paymentService;

    public AppointmentPaymentController(RazorpayPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/order")
    public PaymentOrderView createOrder(@AuthenticationPrincipal AppUserPrincipal principal,
                                        @PathVariable Long appointmentId) {
        return paymentService.createOrder(principal.id(), appointmentId);
    }

    @PostMapping("/verify")
    public AppointmentPaymentView verify(@AuthenticationPrincipal AppUserPrincipal principal,
                                        @PathVariable Long appointmentId,
                                        @Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verify(principal.id(), appointmentId, request);
    }
}
