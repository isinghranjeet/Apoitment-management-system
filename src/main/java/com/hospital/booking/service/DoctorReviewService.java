package com.hospital.booking.service;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.dto.CreateDoctorReviewRequest;
import com.hospital.booking.dto.DoctorReviewSummaryView;
import com.hospital.booking.dto.DoctorReviewView;
import com.hospital.booking.dto.PatientReviewView;
import com.hospital.booking.entity.DoctorReview;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.DoctorReviewRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorReviewService {
    private final AppointmentRepository appointmentRepository;
    private final DoctorReviewRepository reviewRepository;

    public DoctorReviewService(AppointmentRepository appointmentRepository,
                               DoctorReviewRepository reviewRepository) {
        this.appointmentRepository = appointmentRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public DoctorReviewView create(Long patientUserId, Long appointmentId, CreateDoctorReviewRequest request) {
        var appointment = appointmentRepository.findByIdAndPatientIdForUpdate(appointmentId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only completed appointments can be reviewed");
        }
        if (reviewRepository.findByAppointmentId(appointmentId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "This appointment has already been reviewed");
        }
        String feedback = request.feedback() == null || request.feedback().isBlank()
                ? null : request.feedback().trim();
        try {
            return toView(reviewRepository.saveAndFlush(new DoctorReview(appointment, appointment.getPatient(),
                    appointment.getDoctor(), request.rating(), feedback)));
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "This appointment has already been reviewed");
        }
    }

    @Transactional(readOnly = true)
    public DoctorReviewSummaryView forDoctor(Long doctorId) {
        List<DoctorReviewView> reviews = reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId)
                .stream().map(this::toView).toList();
        double averageRating = reviews.stream().mapToInt(DoctorReviewView::rating).average().orElse(0);
        return new DoctorReviewSummaryView(reviews.size(), averageRating, reviews);
    }

    @Transactional(readOnly = true)
    public List<PatientReviewView> forPatient(Long patientUserId) {
        return reviewRepository.findByPatientIdOrderByCreatedAtDesc(patientUserId).stream()
                .map(review -> new PatientReviewView(review.getAppointment().getId(),
                        review.getDoctor().getId(), review.getRating(), review.getCreatedAt()))
                .toList();
    }

    private DoctorReviewView toView(DoctorReview review) {
        return new DoctorReviewView(review.getId(), review.getAppointment().getId(), review.getRating(),
                review.getFeedback(), review.getCreatedAt());
    }
}
