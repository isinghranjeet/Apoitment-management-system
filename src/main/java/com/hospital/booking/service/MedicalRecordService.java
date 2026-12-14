package com.hospital.booking.service;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.dto.*;
import com.hospital.booking.entity.MedicalRecord;
import com.hospital.booking.entity.Prescription;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.MedicalRecordRepository;
import com.hospital.booking.repository.PrescriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MedicalRecordService {
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final NotificationService notificationService;

    public MedicalRecordService(AppointmentRepository appointmentRepository,
                                MedicalRecordRepository medicalRecordRepository,
                                PrescriptionRepository prescriptionRepository,
                                NotificationService notificationService) {
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public MedicalRecordView createRecord(Long doctorUserId, Long appointmentId,
                                          CreateMedicalRecordRequest request) {
        var appointment = appointmentRepository.findByIdAndDoctorIdForUpdate(appointmentId, doctorUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Medical records require a confirmed or completed appointment");
        }
        if (medicalRecordRepository.findByAppointmentId(appointmentId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "A medical record already exists for this appointment");
        }

        MedicalRecord record = new MedicalRecord();
        record.setAppointment(appointment);
        record.setPatient(appointment.getPatient());
        record.setDoctor(appointment.getDoctor());
        record.setDiagnosis(request.diagnosis().trim());
        record.setConsultationNotes(request.consultationNotes().trim());
        record.setTreatmentPlan(trimToNull(request.treatmentPlan()));
        record.setFollowUpRecommendations(trimToNull(request.followUpRecommendations()));
        return toView(medicalRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordView> patientRecords(Long patientId) {
        return medicalRecordRepository.findByPatientIdOrderByCreatedAtDesc(patientId).stream()
                .map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordView> doctorPatientRecords(Long doctorId, Long patientId) {
        if (!appointmentRepository.existsByDoctorIdAndPatientId(doctorId, patientId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Patient record not found");
        }
        return medicalRecordRepository.findByDoctorIdAndPatientIdOrderByCreatedAtDesc(doctorId, patientId).stream()
                .map(this::toView).toList();
    }

    @Transactional
    public PrescriptionView createPrescription(Long doctorId, Long recordId, CreatePrescriptionRequest request) {
        MedicalRecord record = medicalRecordRepository.findById(recordId)
                .filter(existing -> existing.getDoctor().getId().equals(doctorId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medical record not found"));
        Prescription prescription = new Prescription();
        prescription.setMedicalRecord(record);
        prescription.setPatient(record.getPatient());
        prescription.setDoctor(record.getDoctor());
        prescription.setMedicineName(request.medicineName().trim());
        prescription.setDosage(request.dosage().trim());
        prescription.setFrequency(request.frequency().trim());
        prescription.setDuration(request.duration().trim());
        prescription.setInstructions(trimToNull(request.instructions()));
        Prescription saved = prescriptionRepository.save(prescription);
        notificationService.notifyAppointment(record.getPatient().getId(), record.getAppointment(),
                "PRESCRIPTION_AVAILABLE", "Prescription available",
                "A new prescription is available in your patient portal.");
        return toView(saved);
    }

    @Transactional(readOnly = true)
    public List<PrescriptionView> patientPrescriptions(Long patientId) {
        return prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(patientId).stream()
                .map(this::toView).toList();
    }

    private MedicalRecordView toView(MedicalRecord record) {
        return new MedicalRecordView(record.getId(), record.getAppointment().getId(),
                record.getPatient().getId(), record.getDoctor().getId(), record.getDiagnosis(),
                record.getConsultationNotes(), record.getTreatmentPlan(),
                record.getFollowUpRecommendations(), record.getCreatedAt());
    }

    private PrescriptionView toView(Prescription prescription) {
        return new PrescriptionView(prescription.getId(), prescription.getMedicalRecord().getId(),
                prescription.getMedicalRecord().getAppointment().getId(), prescription.getPatient().getId(),
                prescription.getDoctor().getId(), prescription.getMedicalRecord().getDiagnosis(),
                prescription.getMedicineName(), prescription.getDosage(), prescription.getFrequency(),
                prescription.getDuration(), prescription.getInstructions(), prescription.getCreatedAt());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
