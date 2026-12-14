package com.hospital.booking.service;

import com.hospital.booking.dto.NotificationView;
import com.hospital.booking.domain.Role;
import com.hospital.booking.entity.Appointment;
import com.hospital.booking.entity.Notification;
import com.hospital.booking.event.NotificationCreatedEvent;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.NotificationRepository;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               PatientRepository patientRepository, ApplicationEventPublisher eventPublisher) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<NotificationView> findForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationView markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(java.time.Instant.now());
        }
        return toView(notification);
    }

    @Transactional
    public void notifyAppointment(Long recipientUserId, Appointment appointment,
                                  String type, String title, String message) {
        var recipient = userRepository.findById(recipientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification recipient not found"));
        notificationRepository.save(new Notification(recipient, appointment, type, title, message));
        publishDeliveryEvent(recipient.getId(), recipient.getRole(), recipient.getEmail(), title, message);
    }

    @Transactional
    public void notifyUser(Long recipientUserId, String type, String title, String message) {
        var recipient = userRepository.findById(recipientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification recipient not found"));
        notificationRepository.save(new Notification(recipient, null, type, title, message));
        publishDeliveryEvent(recipient.getId(), recipient.getRole(), recipient.getEmail(), title, message);
    }

    private void publishDeliveryEvent(Long userId, Role role, String email, String title, String message) {
        String phoneNumber = role == Role.PATIENT
                ? patientRepository.findById(userId).map(patient -> patient.getPhoneNumber()).orElse(null)
                : null;
        eventPublisher.publishEvent(new NotificationCreatedEvent(email, phoneNumber, title, message));
    }

    public String appointmentMessage(String prefix, Appointment appointment) {
        return prefix + " " + appointment.getAvailability().getAvailableDate()
                + " at " + appointment.getAvailability().getStartTime();
    }

    private NotificationView toView(Notification notification) {
        return new NotificationView(notification.getId(), notification.getNotificationType(),
                notification.getTitle(), notification.getMessage(),
                notification.getAppointment() == null ? null : notification.getAppointment().getId(),
                notification.getCreatedAt(), notification.getReadAt());
    }
}
