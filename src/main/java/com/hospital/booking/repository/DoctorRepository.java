package com.hospital.booking.repository;

import com.hospital.booking.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

    List<Doctor> findByActiveTrueOrderByUserLastNameAscUserFirstNameAsc();
    List<Doctor> findByActiveTrueAndSpecializationNameIgnoreCaseOrderByUserLastNameAsc(String name);
    long countByActiveTrue();

    @Query("select distinct d.specialization.name from Doctor d where d.active = true order by d.specialization.name")
    List<String> findActiveSpecializationNames();

    @Query("select count(d) from Doctor d where d.specialization.id = :specializationId and d.active = true")
    long countActiveBySpecializationId(@Param("specializationId") Long specializationId);
}
