package com.adamkaz7.medicalclinic.repository;

import com.adamkaz7.medicalclinic.model.Appointment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    @EntityGraph(attributePaths = "doctor.medicalFacilities")
    @Query("""
        SELECT a FROM Appointment a
        WHERE a.patient IS NULL
            AND a.startTime > :now
        ORDER BY a.startTime
    """)
    Page<Appointment> findAvailableAppointments(@Param("now") LocalDateTime now, Pageable pageable);
    @Query("""
         SELECT COUNT(a) > 0
         FROM Appointment a
         WHERE a.doctor.id = :doctorId
             AND a.startTime < :endTime
             AND a.endTime > :startTime
    """)
    boolean existsOverlappingAppointment(
            @Param("doctorId") Long doctorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
            );
}
