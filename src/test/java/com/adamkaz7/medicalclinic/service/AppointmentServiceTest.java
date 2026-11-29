package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateAppointmentCommand;
import com.adamkaz7.medicalclinic.dto.AppointmentDto;
import com.adamkaz7.medicalclinic.dto.DoctorDto;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentNotFoundException;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentValidationException;
import com.adamkaz7.medicalclinic.mapper.AppointmentMapper;
import com.adamkaz7.medicalclinic.model.Appointment;
import com.adamkaz7.medicalclinic.model.Doctor;
import com.adamkaz7.medicalclinic.model.Patient;
import com.adamkaz7.medicalclinic.repository.AppointmentRepository;
import com.adamkaz7.medicalclinic.repository.DoctorRepository;
import com.adamkaz7.medicalclinic.repository.PatientRepository;
import com.adamkaz7.medicalclinic.validator.AppointmentValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AppointmentServiceTest {
    private static final LocalDateTime START_TIME = LocalDateTime.of(2050, 1, 10, 10, 0);
    private static final LocalDateTime END_TIME = LocalDateTime.of(2050, 1, 10, 10, 30);
    private static final LocalDateTime SECOND_START_TIME = LocalDateTime.of(2010, 1, 10, 12, 0, 0);
    private static final LocalDateTime SECOND_END_TIME = LocalDateTime.of(2010, 1, 10, 12, 30, 0);
    private static final Long APPOINTMENT_ID = 30L;
    private static final Long DOCTOR_ID = 10L;
    private static final Long PATIENT_ID = 20L;

    private AppointmentRepository appointmentRepository;
    private DoctorRepository doctorRepository;
    private PatientRepository patientRepository;
    private AppointmentMapper appointmentMapper;
    private AppointmentService appointmentService;
    private Appointment appointment;
    private AppointmentDto expectedDto;
    private Doctor doctor;
    private Patient patient;

    @BeforeEach
    public void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        doctorRepository = mock(DoctorRepository.class);
        patientRepository = mock(PatientRepository.class);
        appointmentMapper = mock(AppointmentMapper.class);
        AppointmentValidator appointmentValidator = new AppointmentValidator(appointmentRepository);
        appointmentService = new AppointmentService(
                appointmentRepository, doctorRepository, patientRepository, appointmentMapper, appointmentValidator
        );
        doctor = Doctor.builder()
                .id(DOCTOR_ID)
                .specialization("Kardiologia")
                .build();
        patient = Patient.builder()
                .id(PATIENT_ID)
                .build();
        appointment = new Appointment(APPOINTMENT_ID, START_TIME, END_TIME, doctor, null);
        DoctorDto doctorDto = new DoctorDto(
                DOCTOR_ID, "Kardiologia", Set.of(),
                new UserDto(1L, "jan@example.com", "Jan", "Kowalski")
        );
        expectedDto = new AppointmentDto(APPOINTMENT_ID, START_TIME, END_TIME, doctorDto, null);
    }

    @Test
    void addAppointment_ValidCommand_ReturnsAppointmentDto() {
        // given
        CreateAppointmentCommand command = new CreateAppointmentCommand(DOCTOR_ID, START_TIME, END_TIME);
        Appointment appointmentToSave = new Appointment(null, START_TIME, END_TIME, null, null);
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(appointmentMapper.toEntity(command)).thenReturn(appointmentToSave);
        when(appointmentRepository.save(appointmentToSave)).thenReturn(appointment);
        when(appointmentMapper.toDto(appointment)).thenReturn(expectedDto);
        // when
        AppointmentDto result = appointmentService.addAppointment(command);
        // then
        assertAll(
                () -> assertEquals(expectedDto, result),
                () -> assertEquals(doctor, appointmentToSave.getDoctor()),
                () -> verify(appointmentRepository).save(appointmentToSave)
        );
    }

    @Test
    void getAppointmentById_AppointmentExists_ReturnsAppointmentDto() {
        // given
        when(appointmentRepository.findById(APPOINTMENT_ID)).thenReturn(Optional.of(appointment));
        when(appointmentMapper.toDto(appointment)).thenReturn(expectedDto);
        // when
        AppointmentDto result = appointmentService.getAppointmentById(APPOINTMENT_ID);
        // then
        assertEquals(expectedDto, result);
    }

    @Test
    void getAllAppointments_AvailableAppointmentsExist_ReturnsAppointmentDtoPage() {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        Appointment secondAppointment = new Appointment(
                31L, SECOND_START_TIME, SECOND_END_TIME, doctor, null
        );
        AppointmentDto secondDto = new AppointmentDto(
                31L, SECOND_START_TIME, SECOND_END_TIME, expectedDto.doctor(), null
        );
        Page<Appointment> appointments = new PageImpl<>(List.of(appointment, secondAppointment), pageable, 6);
        when(appointmentRepository.findAvailableAppointments(any(LocalDateTime.class), eq(pageable))).thenReturn(appointments);
        when(appointmentMapper.toDto(appointment)).thenReturn(expectedDto);
        when(appointmentMapper.toDto(secondAppointment)).thenReturn(secondDto);
        // when
        Page<AppointmentDto> result = appointmentService.getAllAppointments(pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(expectedDto, secondDto), result.getContent()),
                () -> assertEquals(1,  result.getNumber()),
                () -> assertEquals(2,  result.getSize()),
                () -> assertEquals(6L,  result.getTotalElements()),
                () -> assertEquals(3,  result.getTotalPages()),
                () -> verify(appointmentRepository).findAvailableAppointments(any(LocalDateTime.class), eq(pageable))
        );
    }

    @Test
    void getAllAppointments_NoAvailableAppointmentsExist_ReturnsEmptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(appointmentRepository.findAvailableAppointments(any(LocalDateTime.class), eq(pageable)))
                .thenReturn(Page.empty(pageable));
        // when
        Page<AppointmentDto> result = appointmentService.getAllAppointments(pageable);
        // then
        assertAll(
                () -> assertTrue(result.isEmpty()),
                () -> assertEquals(0L, result.getTotalElements()),
                () -> assertEquals(0, result.getTotalPages()),
                () -> verify(appointmentRepository).findAvailableAppointments(any(LocalDateTime.class), eq(pageable))
        );
    }

    @Test
    void assignPatientToAppointment_AppointmentIsAvailable_AssignsPatient() {
        // given
        when(appointmentRepository.findById(APPOINTMENT_ID)).thenReturn(Optional.of(appointment));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        // when
        appointmentService.assignPatientToAppointment(APPOINTMENT_ID, PATIENT_ID);
        // then
        assertAll(
                () -> assertEquals(patient, appointment.getPatient()),
                () -> verify(appointmentRepository).save(appointment)
        );
    }

    @Test
    void deleteAppointment_AppointmentIsAvailable_DeletesAppointment() {
        // given
        when(appointmentRepository.findById(APPOINTMENT_ID)).thenReturn(Optional.of(appointment));
        // when
        appointmentService.deleteAppointment(APPOINTMENT_ID);
        // then
        verify(appointmentRepository).delete(appointment);
    }

    @Test
    void addAppointment_DoctorHasOverlappingAppointment_ThrowsAppointmentAlreadyExistsException() {
        // given
        CreateAppointmentCommand command = new CreateAppointmentCommand(DOCTOR_ID, START_TIME, END_TIME);
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(appointmentRepository.existsOverlappingAppointment(DOCTOR_ID, START_TIME, END_TIME)).thenReturn(true);
        // when & then
        AppointmentAlreadyExistsException exception = assertThrows(
                AppointmentAlreadyExistsException.class,
                () -> appointmentService.addAppointment(command)
        );
        assertAll(
                () -> assertEquals(
                        "Doctor with id " + DOCTOR_ID + " already has an appointment in this time range",
                        exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(appointmentRepository, never()).save(any(Appointment.class))
        );
    }

    @Test
    void getAppointmentById_AppointmentDoesNotExist_ThrowsAppointmentNotFoundException() {
        // given
        when(appointmentRepository.findById(APPOINTMENT_ID)).thenReturn(Optional.empty());
        // when & then
        AppointmentNotFoundException exception = assertThrows(
                AppointmentNotFoundException.class,
                () -> appointmentService.getAppointmentById(APPOINTMENT_ID)
        );
        assertAll(
                () -> assertEquals("Appointment with id " + APPOINTMENT_ID + " was not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void assignPatientToAppointment_AppointmentIsAlreadyBooked_ThrowsAppointmentValidationException() {
        // given
        Patient existingPatient = Patient.builder().id(21L).build();
        appointment.assignPatient(existingPatient);
        when(appointmentRepository.findById(APPOINTMENT_ID)).thenReturn(Optional.of(appointment));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        // when & then
        AppointmentValidationException exception = assertThrows(
                AppointmentValidationException.class,
                () -> appointmentService.assignPatientToAppointment(APPOINTMENT_ID, PATIENT_ID)
        );
        assertAll(
                () -> assertEquals("Appointment is already booked", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> assertEquals(existingPatient, appointment.getPatient()),
                () -> verify(appointmentRepository, never()).save(any(Appointment.class))
        );
    }
}
