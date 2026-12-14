package com.hospital.booking;

import com.hospital.booking.dto.BookAppointmentRequest;
import com.hospital.booking.entity.*;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.AvailabilityRepository;
import com.hospital.booking.repository.DoctorRepository;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.service.AppointmentService;
import com.hospital.booking.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private AvailabilityRepository availabilityRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks private AppointmentService appointmentService;

    private Doctor doctor;
    private DoctorAvailability slot;

    @BeforeEach
    void setUp() {
        User doctorUser = user(10L, "doctor@example.test", "Doctor", "One");
        doctor = new Doctor();
        doctor.setId(10L);
        doctor.setUser(doctorUser);
        doctor.setActive(true);
        Specialization specialization = new Specialization();
        specialization.setName("Cardiology");
        doctor.setSpecialization(specialization);

        slot = new DoctorAvailability();
        slot.setId(25L);
        slot.setDoctor(doctor);
        slot.setAvailableDate(LocalDate.now().plusDays(2));
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(10, 30));

        when(availabilityRepository.findById(25L)).thenReturn(Optional.of(slot));
        when(doctorRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findByUserId(20L)).thenReturn(Optional.of(patient(20L)));
    }

    @Test
    void booksAvailableSlotAsPending() {
        when(appointmentRepository.hasConflict(10L, slot.getAvailableDate(),
                slot.getStartTime(), slot.getEndTime())).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = appointmentService.book(20L, new BookAppointmentRequest(25L, "Annual checkup"));

        assertEquals(10L, result.doctorId());
        assertEquals(20L, result.patientId());
        assertEquals("PENDING", result.status().name());
        assertEquals("Annual checkup", result.reason());
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void rejectsConflictingBookingWithoutSaving() {
        when(appointmentRepository.hasConflict(10L, slot.getAvailableDate(),
                slot.getStartTime(), slot.getEndTime())).thenReturn(true);

        assertThrows(RuntimeException.class,
                () -> appointmentService.book(20L, new BookAppointmentRequest(25L, null)));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void rejectsSlotThatHasAlreadyStarted() {
        slot.setAvailableDate(LocalDate.now().minusDays(1));

        assertThrows(RuntimeException.class,
                () -> appointmentService.book(20L, new BookAppointmentRequest(25L, null)));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    private Patient patient(Long id) {
        Patient patient = new Patient();
        patient.setId(id);
        patient.setUser(user(id, "patient@example.test", "Patient", "One"));
        return patient;
    }

    private User user(Long id, String email, String firstName, String lastName) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        return user;
    }
}
