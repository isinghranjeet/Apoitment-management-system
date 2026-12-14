package com.hospital.booking.service;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.dto.VideoConsultationView;
import com.hospital.booking.entity.AppointmentVideoConsultation;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.AppointmentVideoConsultationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.UUID;

@Service
public class VideoConsultationService {
    private final AppointmentRepository appointmentRepository;
    private final AppointmentVideoConsultationRepository consultationRepository;
    private final String jitsiBaseUrl;

    public VideoConsultationService(AppointmentRepository appointmentRepository,
                                    AppointmentVideoConsultationRepository consultationRepository,
                                    @Value("${app.video-calls.base-url:https://meet.jit.si}") String jitsiBaseUrl) {
        this.appointmentRepository = appointmentRepository;
        this.consultationRepository = consultationRepository;
        URI baseUri = URI.create(jitsiBaseUrl.trim()).normalize();
        if (!("https".equalsIgnoreCase(baseUri.getScheme()) || "http".equalsIgnoreCase(baseUri.getScheme()))
                || baseUri.getHost() == null || baseUri.getUserInfo() != null
                || baseUri.getQuery() != null || baseUri.getFragment() != null) {
            throw new IllegalArgumentException("Jitsi base URL must be an HTTP(S) URL without a query or fragment");
        }
        String normalizedBase = baseUri.toString();
        this.jitsiBaseUrl = normalizedBase.endsWith("/")
                ? normalizedBase.substring(0, normalizedBase.length() - 1) : normalizedBase;
    }

    @Transactional
    public VideoConsultationView createOrJoin(Long userId, Long appointmentId) {
        var appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (!appointment.getPatient().getId().equals(userId) && !appointment.getDoctor().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Video visits are available for confirmed appointments");
        }
        var consultation = consultationRepository.findByAppointmentId(appointmentId)
                .orElseGet(() -> consultationRepository.saveAndFlush(new AppointmentVideoConsultation(
                        appointment, "hospital-" + UUID.randomUUID().toString().replace("-", ""))));
        return new VideoConsultationView(appointmentId, jitsiBaseUrl + "/" + consultation.getRoomName(),
                consultation.getCreatedAt());
    }
}
