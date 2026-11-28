package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateAppointmentCommand;
import com.adamkaz7.medicalclinic.dto.AppointmentDto;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentNotFoundException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorNotFoundException;
import com.adamkaz7.medicalclinic.exception.patient.PatientNotFoundException;
import com.adamkaz7.medicalclinic.mapper.AppointmentMapper;
import com.adamkaz7.medicalclinic.model.Appointment;
import com.adamkaz7.medicalclinic.model.Doctor;
import com.adamkaz7.medicalclinic.model.Patient;
import com.adamkaz7.medicalclinic.repository.AppointmentRepository;
import com.adamkaz7.medicalclinic.repository.DoctorRepository;
import com.adamkaz7.medicalclinic.repository.PatientRepository;
import com.adamkaz7.medicalclinic.validator.AppointmentValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentMapper appointmentMapper;
    private final AppointmentValidator appointmentValidator;

    @Transactional
    public AppointmentDto addAppointment(CreateAppointmentCommand command) {
        log.info("Creating appointment: doctorId={}, startTime={}, endTime={}",
                command.doctorId(), command.startTime(), command.endTime());
        appointmentValidator.validateAppointmentTime(command.startTime(), command.endTime());
        Doctor doctor = doctorRepository.findById(command.doctorId())
                .orElseThrow(() -> new DoctorNotFoundException(command.doctorId()));
        appointmentValidator.validateDoctorAvailability(doctor, command.startTime(), command.endTime());
        Appointment appointment = appointmentMapper.toEntity(command);
        appointment.assignDoctor(doctor);
        appointment = appointmentRepository.save(appointment);
        log.info("Appointment created: appointmentId={}, doctorId={}",
                appointment.getId(), command.doctorId());
        return appointmentMapper.toDto(appointment);
    }

    @Transactional(readOnly = true)
    public Page<AppointmentDto> getAllAppointments(Pageable pageable) {
        return appointmentRepository
                .findAvailableAppointments(LocalDateTime.now(), pageable)
                .map(appointmentMapper::toDto);
    }

    @Transactional
    public void assignPatientToAppointment(Long appointmentId, Long patientId) {
        log.info("Booking appointment: appointmentId={}, patientId={}", appointmentId, patientId);
        Appointment appointment = findAppointmentById(appointmentId);
        Patient patient = findPatientById(patientId);
        appointmentValidator.validatePatientAvailability(appointment);
        appointment.assignPatient(patient);
        appointmentRepository.save(appointment);
        log.info("Appointment booked: appointmentId={}, patientId={}", appointmentId, patientId);
    }

    @Transactional(readOnly = true)
    public AppointmentDto getAppointmentById(Long appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        return appointmentMapper.toDto(appointment);
    }

    @Transactional
    public void deleteAppointment(Long appointmentId) {
        log.info("Deleting appointment: appointmentId={}", appointmentId);
        Appointment appointment = findAppointmentById(appointmentId);
        appointmentValidator.validatePatientAvailability(appointment);
        appointmentRepository.delete(appointment);
        log.info("Appointment deleted: appointmentId={}", appointmentId);
    }

    private Appointment findAppointmentById(Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(appointmentId));
    }

    private Patient findPatientById(Long patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new PatientNotFoundException(patientId));
    }
}
