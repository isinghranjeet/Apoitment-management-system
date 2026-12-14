package com.hospital.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.booking.domain.Role;
import com.hospital.booking.dto.BookAppointmentRequest;
import com.hospital.booking.dto.CreateMedicalRecordRequest;
import com.hospital.booking.dto.CreatePrescriptionRequest;
import com.hospital.booking.dto.CreateDoctorRequest;
import com.hospital.booking.dto.CreateDoctorReviewRequest;
import com.hospital.booking.dto.CreateMedicationReminderRequest;
import com.hospital.booking.dto.LoginRequest;
import com.hospital.booking.dto.RescheduleAppointmentRequest;
import com.hospital.booking.dto.SymptomCheckRequest;
import com.hospital.booking.dto.UpdatePatientProfileRequest;
import com.hospital.booking.entity.*;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.*;
import com.hospital.booking.service.AppointmentService;
import com.hospital.booking.service.MedicationReminderService;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:hospital-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "JWT_SECRET=VGhpc0lzQVRlc3RTZWNyZXRLZXlXaXRoTW9yZVRoYW5UaGlydHlUaHJlZUJ5dGVz",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.medical-reports.directory=./target/test-medical-reports",
        "app.medication-reminders.scan-delay-ms=3600000",
        "app.ai.api-key=",
        "app.payments.razorpay.test-key-id=",
        "app.payments.razorpay.test-key-secret=",
        "app.payments.appointment-amount-paise=",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
class AppointmentApiIntegrationTest {
    private static final String TEST_PASSWORD = "A-strong-password-2026";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private SpecializationRepository specializationRepository;
    @Autowired private AvailabilityRepository availabilityRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private AppointmentRescheduleRepository rescheduleRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private PrescriptionRepository prescriptionRepository;
    @Autowired private WaitlistEntryRepository waitlistEntryRepository;
    @Autowired private DoctorReviewRepository doctorReviewRepository;
    @Autowired private PatientMedicalReportRepository patientMedicalReportRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
    @Autowired private AppointmentVideoConsultationRepository appointmentVideoConsultationRepository;
    @Autowired private AppointmentPaymentRepository appointmentPaymentRepository;
    @Autowired private AppointmentService appointmentService;
    @Autowired private MedicationReminderService medicationReminderService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private PlatformTransactionManager transactionManager;

    private User patientUser;
    private User doctorUser;
    private Doctor doctor;
    private DoctorAvailability availability;

    @BeforeEach
    void setUp() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            medicationReminderRepository.deleteAllInBatch();
            appointmentVideoConsultationRepository.deleteAllInBatch();
            appointmentPaymentRepository.deleteAllInBatch();
            prescriptionRepository.deleteAllInBatch();
            medicalRecordRepository.deleteAllInBatch();
            doctorReviewRepository.deleteAllInBatch();
            patientMedicalReportRepository.deleteAllInBatch();
            waitlistEntryRepository.deleteAllInBatch();
            notificationRepository.deleteAllInBatch();
            rescheduleRepository.deleteAllInBatch();
            appointmentRepository.deleteAllInBatch();
            availabilityRepository.deleteAllInBatch();
            doctorRepository.deleteAllInBatch();
            patientRepository.deleteAllInBatch();
            specializationRepository.deleteAllInBatch();
            userRepository.deleteAllInBatch();

            patientUser = userRepository.save(user("patient@example.test", Role.PATIENT));
            patientRepository.save(new Patient(patientUser, LocalDate.of(1990, 1, 1), "5550100"));
            doctorUser = userRepository.save(user("doctor@example.test", Role.DOCTOR));
            var specialization = new Specialization();
            specialization.setName("Cardiology");
            specialization = specializationRepository.save(specialization);
            doctor = doctorRepository.save(new Doctor(doctorUser, specialization, "LIC-TEST-1", "Cardiology"));
            availability = availabilityRepository.save(new DoctorAvailability(doctor,
                    LocalDate.now().plusDays(7), LocalTime.of(10, 0), LocalTime.of(10, 30)));
        });
    }

    @Test
    void booksSlotAndPreventsSecondBookingThroughApi() throws Exception {
        String patientToken = login("patient@example.test");
        String request = objectMapper.writeValueAsString(new BookAppointmentRequest(availability.getId(), "Checkup"));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.doctorId").value(doctor.getId()));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The doctor already has an appointment at this time"));

        mockMvc.perform(get("/api/v1/doctors/{id}/availability", doctor.getId())
                        .param("date", availability.getAvailableDate().toString()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void bookingNotifiesBothAccountsAndNotificationsArePrivateAndReadTracked() throws Exception {
        String patientToken = login("patient@example.test");
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated());

        String notifications = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].notificationType").value("APPOINTMENT_BOOKED"))
                .andReturn().getResponse().getContentAsString();
        long notificationId = objectMapper.readTree(notifications).get(0).get("id").asLong();

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", notificationId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + login("doctor@example.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void patientCanUpdateOnlyTheirOwnProfileFields() throws Exception {
        String patientToken = login("patient@example.test");

        mockMvc.perform(patch("/api/v1/patients/me")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new UpdatePatientProfileRequest(
                                "Patricia", "Example", LocalDate.of(1992, 4, 3), "5550198"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Patricia"))
                .andExpect(jsonPath("$.email").value("patient@example.test"))
                .andExpect(jsonPath("$.dateOfBirth").value("1992-04-03"))
                .andExpect(jsonPath("$.phoneNumber").value("5550198"));

        mockMvc.perform(patch("/api/v1/patients/me")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Example\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanReadPracticeAndDepartmentStatistics() throws Exception {
        userRepository.save(user("admin@example.test", Role.ADMIN));

        mockMvc.perform(get("/api/v1/admin/reports/summary")
                        .header("Authorization", "Bearer " + login("admin@example.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patients").value(1))
                .andExpect(jsonPath("$.doctors").value(1))
                .andExpect(jsonPath("$.activeDoctors").value(1))
                .andExpect(jsonPath("$.appointments").value(0))
                .andExpect(jsonPath("$.appointmentsByStatus.PENDING").value(0))
                .andExpect(jsonPath("$.departments[0].name").value("Cardiology"))
                .andExpect(jsonPath("$.departments[0].activeDoctors").value(1));
    }

    @Test
    void adminCanActivateAndDeactivatePatientAccounts() throws Exception {
        userRepository.save(user("admin@example.test", Role.ADMIN));
        String adminToken = login("admin@example.test");

        mockMvc.perform(patch("/api/v1/admin/patients/{id}", patientUser.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(patch("/api/v1/admin/patients/{id}", patientUser.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(get("/api/v1/patients/me")
                        .header("Authorization", "Bearer " + login("patient@example.test")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanSetDoctorExperience() throws Exception {
        userRepository.save(user("admin@example.test", Role.ADMIN));
        var request = new CreateDoctorRequest("Sam", "Example", "sam@example.test", TEST_PASSWORD,
                specializationRepository.findAll().get(0).getId(), "LIC-TEST-3", "Care approach", 12);

        mockMvc.perform(post("/api/v1/admin/doctors")
                        .header("Authorization", "Bearer " + login("admin@example.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.yearsExperience").value(12));
    }

    @Test
    void patientCanJoinWaitlistAndGetsNotifiedWhenAppointmentIsCancelled() throws Exception {
        String firstPatientToken = login("patient@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + firstPatientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User waitingUser = userRepository.save(user("waiting@example.test", Role.PATIENT));
            patientRepository.save(new Patient(waitingUser, LocalDate.of(1993, 5, 6), "5550197"));
        });
        String waitingPatientToken = login("waiting@example.test");
        String waitlistRequest = objectMapper.writeValueAsString(
                new com.hospital.booking.dto.JoinWaitlistRequest(doctor.getId(), availability.getAvailableDate()));

        mockMvc.perform(post("/api/v1/patients/me/waitlist")
                        .header("Authorization", "Bearer " + waitingPatientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(waitlistRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.doctorId").value(doctor.getId()));

        mockMvc.perform(post("/api/v1/patients/me/waitlist")
                        .header("Authorization", "Bearer " + waitingPatientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(waitlistRequest))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/appointments/{id}/cancel", appointmentId)
                        .header("Authorization", "Bearer " + firstPatientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + waitingPatientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].notificationType").value("WAITLIST_SLOT_AVAILABLE"));
        mockMvc.perform(get("/api/v1/patients/me/waitlist")
                        .header("Authorization", "Bearer " + waitingPatientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void appointmentSuggestionsReturnOnlyOpenSlotsWithinRequestedPeriod() throws Exception {
        mockMvc.perform(get("/api/v1/doctors/availability/suggestions")
                        .param("from", LocalDate.now().toString())
                        .param("days", "14")
                        .param("specialization", "Cardiology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].availabilityId").value(availability.getId()))
                .andExpect(jsonPath("$[0].doctorId").value(doctor.getId()));

        String patientToken = login("patient@example.test");
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/doctors/availability/suggestions")
                        .param("from", LocalDate.now().toString())
                        .param("days", "14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyPatientCanReviewTheirCompletedAppointmentOnce() throws Exception {
        String patientToken = login("patient@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();
        String reviewRequest = objectMapper.writeValueAsString(
                new CreateDoctorReviewRequest(4, "The doctor listened and explained the next steps."));

        mockMvc.perform(post("/api/v1/appointments/{id}/review", appointmentId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reviewRequest))
                .andExpect(status().isConflict());

        var appointment = appointmentRepository.findById(appointmentId).orElseThrow();
        appointment.setStatus(com.hospital.booking.domain.AppointmentStatus.COMPLETED);
        appointmentRepository.save(appointment);

        mockMvc.perform(post("/api/v1/appointments/{id}/review", appointmentId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reviewRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4));

        mockMvc.perform(post("/api/v1/appointments/{id}/review", appointmentId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reviewRequest))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/doctors/{id}/reviews", doctor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(4.0))
                .andExpect(jsonPath("$.reviews[0].feedback").value(
                        "The doctor listened and explained the next steps."));

        mockMvc.perform(get("/api/v1/patients/me/reviews")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].appointmentId").value(appointmentId));
    }

    @Test
    void doctorCanCreateAuthorizedMedicalRecordAndPrescriptionForPatient() throws Exception {
        String patientToken = login("patient@example.test");
        String doctorToken = login("doctor@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(patch("/api/v1/appointments/{id}/decision", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken).param("status", "CONFIRMED"))
                .andExpect(status().isOk());

        String recordResponse = mockMvc.perform(post("/api/v1/doctor/appointments/{id}/medical-record", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new CreateMedicalRecordRequest(
                                "Routine examination", "Patient reports seasonal symptoms.",
                                "Supportive care", "Follow up if symptoms continue."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(patientUser.getId()))
                .andReturn().getResponse().getContentAsString();
        long recordId = objectMapper.readTree(recordResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/patients/me/medical-records")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].diagnosis").value("Routine examination"));

        mockMvc.perform(post("/api/v1/doctor/medical-records/{id}/prescriptions", recordId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new CreatePrescriptionRequest(
                                "Example medicine", "10 mg", "Once daily", "5 days", "Take with food"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicineName").value("Example medicine"));

        mockMvc.perform(get("/api/v1/patients/me/prescriptions")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].frequency").value("Once daily"));

        mockMvc.perform(get("/api/v1/doctor/patients/{id}/medical-records", patientUser.getId())
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User otherDoctorUser = userRepository.save(user("other-doctor@example.test", Role.DOCTOR));
            doctorRepository.save(new Doctor(otherDoctorUser, doctor.getSpecialization(),
                    "LIC-TEST-2", "Cardiology"));
        });
        mockMvc.perform(get("/api/v1/doctor/patients/{id}/medical-records", patientUser.getId())
                        .header("Authorization", "Bearer " + login("other-doctor@example.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void patientCanUploadAndDownloadReportsAndOnlyTheirDoctorCanAccessThem() throws Exception {
        String patientToken = login("patient@example.test");
        String doctorToken = login("doctor@example.test");
        byte[] reportContent = "%PDF-1.7\nmedical report".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile report = new MockMultipartFile(
                "file", "../scan.exe", "application/pdf", reportContent);

        String response = mockMvc.perform(multipart("/api/v1/patients/me/reports")
                        .file(report)
                        .param("description", "  MRI results  ")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("scan.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.description").value("MRI results"))
                .andReturn().getResponse().getContentAsString();
        long reportId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/v1/patients/me/reports")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/patients/me/reports/{id}/file", reportId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(reportContent));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/doctor/patients/{id}/reports", patientUser.getId())
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fileName").value("scan.pdf"));

        mockMvc.perform(get("/api/v1/doctor/reports/{id}/file", reportId)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(reportContent));

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User otherDoctorUser = userRepository.save(user("other-doctor@example.test", Role.DOCTOR));
            doctorRepository.save(new Doctor(otherDoctorUser, doctor.getSpecialization(),
                    "LIC-TEST-REPORT", "Cardiology"));
        });
        mockMvc.perform(get("/api/v1/doctor/patients/{id}/reports", patientUser.getId())
                        .header("Authorization", "Bearer " + login("other-doctor@example.test")))
                .andExpect(status().isNotFound());

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User otherPatientUser = userRepository.save(user("other-patient@example.test", Role.PATIENT));
            patientRepository.save(new Patient(otherPatientUser, LocalDate.of(1991, 2, 2), "5550199"));
        });
        mockMvc.perform(get("/api/v1/patients/me/reports/{id}/file", reportId)
                        .header("Authorization", "Bearer " + login("other-patient@example.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsMedicalReportContentThatDoesNotMatchSupportedFileTypes() throws Exception {
        MockMultipartFile invalidReport = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "not a PDF".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/patients/me/reports")
                        .file(invalidReport)
                        .header("Authorization", "Bearer " + login("patient@example.test")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Only PDF, PNG, and JPEG medical reports are supported"));

        mockMvc.perform(get("/api/v1/patients/me/reports")
                        .header("Authorization", "Bearer " + login("patient@example.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aiSymptomCheckerRequiresAConfiguredProviderAndPatientRole() throws Exception {
        String request = objectMapper.writeValueAsString(new SymptomCheckRequest("A mild sore throat"));
        mockMvc.perform(post("/api/v1/ai/symptom-check")
                        .header("Authorization", "Bearer " + login("patient@example.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(
                        "AI symptom checking is unavailable until an AI provider API key is configured"));

        mockMvc.perform(post("/api/v1/ai/symptom-check")
                        .header("Authorization", "Bearer " + login("doctor@example.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/ai/symptom-check")
                        .header("Authorization", "Bearer " + login("patient@example.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SymptomCheckRequest(" "))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmedAppointmentParticipantsShareOnePrivateJitsiRoom() throws Exception {
        String patientToken = login("patient@example.test");
        String doctorToken = login("doctor@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(post("/api/v1/appointments/{id}/video-call", appointmentId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/v1/appointments/{id}/decision", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken).param("status", "CONFIRMED"))
                .andExpect(status().isOk());

        String patientResponse = mockMvc.perform(post("/api/v1/appointments/{id}/video-call", appointmentId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joinUrl").value(org.hamcrest.Matchers.startsWith(
                        "https://meet.jit.si/hospital-")))
                .andReturn().getResponse().getContentAsString();
        String roomUrl = objectMapper.readTree(patientResponse).get("joinUrl").asText();

        mockMvc.perform(post("/api/v1/appointments/{id}/video-call", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joinUrl").value(roomUrl));

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User otherPatientUser = userRepository.save(user("video-outsider@example.test", Role.PATIENT));
            patientRepository.save(new Patient(otherPatientUser, LocalDate.of(1991, 2, 2), "5550199"));
        });
        mockMvc.perform(post("/api/v1/appointments/{id}/video-call", appointmentId)
                        .header("Authorization", "Bearer " + login("video-outsider@example.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void razorpayPaymentOrderIsUnavailableWithoutExplicitTestConfiguration() throws Exception {
        String patientToken = login("patient@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(post("/api/v1/appointments/{id}/payment/order", appointmentId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(
                        "Razorpay test payments are unavailable until test credentials are configured"));

        mockMvc.perform(post("/api/v1/appointments/{id}/payment/order", appointmentId)
                        .header("Authorization", "Bearer " + login("doctor@example.test")))
                .andExpect(status().isForbidden());

        assertTrue(appointmentPaymentRepository.findByAppointmentId(appointmentId).isEmpty());
    }

    @Test
    void patientCanManageDailyMedicationRemindersAndDueRemindersNotifyOnlyOnce() throws Exception {
        String patientToken = login("patient@example.test");
        String doctorToken = login("doctor@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(patch("/api/v1/appointments/{id}/decision", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken).param("status", "CONFIRMED"))
                .andExpect(status().isOk());

        String recordResponse = mockMvc.perform(post("/api/v1/doctor/appointments/{id}/medical-record", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new CreateMedicalRecordRequest(
                                "Routine examination", "Consultation notes", null, null))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long recordId = objectMapper.readTree(recordResponse).get("id").asLong();
        String prescriptionResponse = mockMvc.perform(post("/api/v1/doctor/medical-records/{id}/prescriptions", recordId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new CreatePrescriptionRequest(
                                "Example medicine", "10 mg", "Once daily", "5 days", null))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long prescriptionId = objectMapper.readTree(prescriptionResponse).get("id").asLong();

        LocalDate today = LocalDate.now();
        String reminderRequest = objectMapper.writeValueAsString(new CreateMedicationReminderRequest(
                LocalTime.MIDNIGHT, today, today.plusDays(2)));
        String reminderResponse = mockMvc.perform(post(
                                "/api/v1/patients/me/medication-reminders/prescriptions/{id}", prescriptionId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(reminderRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medicineName").value("Example medicine"))
                .andReturn().getResponse().getContentAsString();
        long reminderId = objectMapper.readTree(reminderResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/patients/me/medication-reminders")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].prescriptionId").value(prescriptionId));

        Integer dueReminderCount = new TransactionTemplate(transactionManager)
                .execute(status -> medicationReminderRepository.findDueForUpdate(today, LocalTime.MAX).size());
        assertEquals(1, dueReminderCount);
        medicationReminderService.dispatchDueRemindersAt(today, LocalTime.MAX);
        medicationReminderService.dispatchDueRemindersAt(today, LocalTime.MAX);
        var notifications = objectMapper.readTree(mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long reminderNotifications = 0;
        for (var notification : notifications) {
            if ("MEDICATION_REMINDER".equals(notification.path("notificationType").asText())) {
                reminderNotifications++;
            }
        }
        assertEquals(1, reminderNotifications);

        mockMvc.perform(delete("/api/v1/patients/me/medication-reminders/{id}", reminderId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/patients/me/medication-reminders")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void patientCanRescheduleAndReadAppointmentHistory() throws Exception {
        String patientToken = login("patient@example.test");
        var nextAvailability = availabilityRepository.save(new DoctorAvailability(doctor,
                LocalDate.now().plusDays(8), LocalTime.of(11, 0), LocalTime.of(11, 30)));
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(put("/api/v1/appointments/{id}/reschedule", appointmentId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(
                                new RescheduleAppointmentRequest(nextAvailability.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.date").value(nextAvailability.getAvailableDate().toString()));

        mockMvc.perform(get("/api/v1/appointments/{id}/reschedule-history", appointmentId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].previousDate").value(availability.getAvailableDate().toString()))
                .andExpect(jsonPath("$[0].newDate").value(nextAvailability.getAvailableDate().toString()));

        mockMvc.perform(get("/api/v1/appointments/{id}/reschedule-history", appointmentId)
                        .header("Authorization", "Bearer " + login("doctor@example.test")))
                .andExpect(status().isForbidden());

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User otherUser = userRepository.save(user("other-patient@example.test", Role.PATIENT));
            patientRepository.save(new Patient(otherUser, LocalDate.of(1991, 2, 2), "5550199"));
        });
        mockMvc.perform(get("/api/v1/appointments/{id}/reschedule-history", appointmentId)
                        .header("Authorization", "Bearer " + login("other-patient@example.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void serializesConcurrentBookingsForTheSameDoctor() throws Exception {
        long patientId = patientUser.getId();
        var request = new BookAppointmentRequest(availability.getId(), "Concurrent booking");
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> tryBook(start, patientId, request));
            var second = executor.submit(() -> tryBook(start, patientId, request));
            start.countDown();
            assertNotEquals(first.get(), second.get(), "exactly one concurrent booking must succeed");
            assertEquals(1, appointmentRepository.count());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void doctorCanConfirmAndSeePatientDetails() throws Exception {
        String patientToken = login("patient@example.test");
        String doctorToken = login("doctor@example.test");
        String bookingResponse = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookAppointmentRequest(availability.getId(), null))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long appointmentId = objectMapper.readTree(bookingResponse).get("id").asLong();

        mockMvc.perform(patch("/api/v1/appointments/{id}/decision", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.patientEmail").value("patient@example.test"));

        mockMvc.perform(get("/api/v1/patients/me")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("patient@example.test"));
    }

    private boolean tryBook(CountDownLatch start, long patientId, BookAppointmentRequest request) throws Exception {
        start.await();
        try {
            appointmentService.book(patientId, request);
            return true;
        } catch (ApiException exception) {
            assertEquals(409, exception.getStatus().value());
            return false;
        }
    }

    private String login(String email) throws Exception {
        var login = new LoginRequest(email, TEST_PASSWORD);
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(login)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private User user(String email, Role role) {
        User user = new User();
        user.setFirstName(role.name());
        user.setLastName("Test");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(TEST_PASSWORD));
        user.setRole(role);
        return user;
    }
}
