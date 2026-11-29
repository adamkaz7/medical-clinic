package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateDoctorCommand;
import com.adamkaz7.medicalclinic.command.UpdateDoctorCommand;
import com.adamkaz7.medicalclinic.dto.DoctorDto;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorNotFoundException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorValidationException;
import com.adamkaz7.medicalclinic.mapper.DoctorMapper;
import com.adamkaz7.medicalclinic.model.Doctor;
import com.adamkaz7.medicalclinic.model.MedicalFacility;
import com.adamkaz7.medicalclinic.model.User;
import com.adamkaz7.medicalclinic.repository.DoctorRepository;
import com.adamkaz7.medicalclinic.repository.MedicalFacilityRepository;
import com.adamkaz7.medicalclinic.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DoctorServiceTest {
    private static final Long DOCTOR_ID = 10L;
    private static final Long USER_ID = 1L;
    private static final Long FACILITY_ID = 20L;
    private static final String EMAIL = "jan@example.com";
    private static final String SPECIALIZATION = "Kardiologia";

    private DoctorRepository doctorRepository;
    private DoctorMapper doctorMapper;
    private MedicalFacilityRepository medicalFacilityRepository;
    private UserRepository userRepository;
    private DoctorService doctorService;
    private User user;
    private Doctor doctor;
    private MedicalFacility facility;
    private DoctorDto expectedDto;

    @BeforeEach
    public void setUp() {
        doctorRepository = mock(DoctorRepository.class);
        doctorMapper = mock(DoctorMapper.class);
        medicalFacilityRepository = mock(MedicalFacilityRepository.class);
        userRepository = mock(UserRepository.class);
        doctorService = new DoctorService(doctorRepository, doctorMapper, medicalFacilityRepository, userRepository);
        user = new User(USER_ID, EMAIL, "test-password", "Jan", "Kowalski");
        doctor = Doctor.builder()
                .id(DOCTOR_ID)
                .user(user)
                .specialization(SPECIALIZATION)
                .build();
        facility = MedicalFacility.builder()
                .id(FACILITY_ID)
                .name("Centrum Zdrowia")
                .doctors(new HashSet<>())
                .build();
        expectedDto = new DoctorDto(
                DOCTOR_ID,
                SPECIALIZATION,
                Set.of(),
                new UserDto(USER_ID, EMAIL, "Jan", "Kowalski")
        );
    }

    @Test
    void addDoctor_ValidCommand_ReturnsDoctorDto() {
        // given
        CreateDoctorCommand command = new CreateDoctorCommand(USER_ID, SPECIALIZATION);
        Doctor doctorToSave = Doctor.builder()
                .specialization(SPECIALIZATION)
                .build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(doctorMapper.toEntity(command)).thenReturn(doctorToSave);
        when(doctorRepository.save(doctorToSave)).thenReturn(doctor);
        when(doctorMapper.toDto(doctor)).thenReturn(expectedDto);
        // when
        DoctorDto result = doctorService.addDoctor(command);
        // then
        assertAll(
                () -> assertEquals(expectedDto, result),
                () -> assertEquals(user, doctorToSave.getUser()),
                () -> verify(doctorRepository).save(doctorToSave)
        );
    }

    @Test
    void getDoctorById_DoctorExists_ReturnsDoctorDto() {
        // given
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(doctorMapper.toDto(doctor)).thenReturn(expectedDto);
        // when
        DoctorDto result = doctorService.getDoctorById(DOCTOR_ID);
        // then
        assertEquals(expectedDto, result);
    }

    @Test
    void getAllDoctors_DoctorExist_ReturnsDoctorDtoPage() {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        User secondUser = new User(2L, "anna@example.com", "test-password", "Anna", "Nowak");
        Doctor secondDoctor = Doctor.builder()
                .id(11L)
                .user(secondUser)
                .specialization("Dermatologia")
                .build();
        DoctorDto secondDto = new DoctorDto(
                11L,
                "Dermatologia",
                Set.of(),
                new UserDto(2L, "anna@example.com", "Anna", "Nowak")
        );
        Page<Doctor> doctors = new PageImpl<>(List.of(doctor, secondDoctor), pageable, 6);
        when(doctorRepository.findAll(pageable)).thenReturn(doctors);
        when(doctorMapper.toDto(doctor)).thenReturn(expectedDto);
        when(doctorMapper.toDto(secondDoctor)).thenReturn(secondDto);
        // when
        Page<DoctorDto> result = doctorService.getAllDoctors(pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(expectedDto, secondDto), result.getContent()),
                () -> assertEquals(1, result.getNumber()),
                () -> assertEquals(2, result.getSize()),
                () -> assertEquals(6L, result.getTotalElements()),
                () -> assertEquals(3, result.getTotalPages()),
                () -> verify(doctorRepository).findAll(pageable)
        );
    }

    @Test
    void getAllDoctors_NoDoctorExist_ReturnsEmptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(doctorRepository.findAll(pageable)).thenReturn(Page.empty(pageable));
        // when
        Page<DoctorDto> result = doctorService.getAllDoctors(pageable);
        // then
        assertAll(
                () -> assertTrue(result.isEmpty()),
                () -> assertEquals(0L, result.getTotalElements()),
                () -> assertEquals(0, result.getTotalPages()),
                () -> verify(doctorRepository).findAll(pageable)
        );
    }

    @Test
    void updateDoctorById_ValidCommand_ReturnsUpdatedDoctorDto() {
        // given
        UpdateDoctorCommand command = new UpdateDoctorCommand("Neurologia");
        DoctorDto updateDto = new DoctorDto(
                DOCTOR_ID, "Neurologia", Set.of(), expectedDto.user()
        );
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(doctorRepository.save(doctor)).thenReturn(doctor);
        when(doctorMapper.toDto(doctor)).thenReturn(updateDto);
        // when
        DoctorDto result = doctorService.updateDoctorById(DOCTOR_ID, command);
        // then
        assertAll(
                () -> assertEquals(updateDto, result),
                () -> assertEquals("Neurologia", doctor.getSpecialization()),
                () -> verify(doctorRepository).save(doctor)
        );
    }

    @Test
    void assignDoctorToMedicalFacility_DoctorIsNotAssigned_AssignsDoctor() {
        // given
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        when(medicalFacilityRepository.existsByIdAndDoctors_Id(FACILITY_ID, DOCTOR_ID)).thenReturn(false);
        // when
        doctorService.assignDoctorToMedicalFacility(DOCTOR_ID, FACILITY_ID);
        // then
        assertAll(
                () -> assertTrue(facility.getDoctors().contains(doctor)),
                () -> verify(medicalFacilityRepository).save(facility)
        );
    }

    @Test
    void deleteDoctor_DoctorExists_DeleteDoctor() {
        // given
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        // when
        doctorService.deleteDoctor(DOCTOR_ID);
        // then
        verify(doctorRepository).delete(doctor);
    }

    @Test
    void addDoctor_UserAlreadyHasDoctorProfile_ThrowsDoctorAlreadyExistsException() {
        // given
        CreateDoctorCommand command = new CreateDoctorCommand(USER_ID, SPECIALIZATION);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(doctorRepository.existsByUser_Id(USER_ID)).thenReturn(true);
        // when & then
        DoctorAlreadyExistsException exception = assertThrows(
                DoctorAlreadyExistsException.class,
                () -> doctorService.addDoctor(command)
        );
        assertAll(
                () -> assertEquals("User with id " + USER_ID + " already has a doctor profile", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus())
        );
    }

    @Test
    void getDoctorById_DoctorDoesNotExist_ThrowsDoctorNotFoundException() {
        // given
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.empty());
        // when & then
        DoctorNotFoundException exception = assertThrows(
                DoctorNotFoundException.class,
                () -> doctorService.getDoctorById(DOCTOR_ID)
        );
        assertAll(
                () -> assertEquals("Doctor with id " + DOCTOR_ID + " was not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void assignDoctorMedicalFacility_DoctorAlreadyAssigned_ThrowsDoctorValidationException() {
        // given
        facility.assignDoctor(doctor);
        when(doctorRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        when(medicalFacilityRepository.existsByIdAndDoctors_Id(FACILITY_ID, DOCTOR_ID)).thenReturn(true);
        // when & then
        DoctorValidationException exception = assertThrows(
                DoctorValidationException.class,
                () -> doctorService.assignDoctorToMedicalFacility(DOCTOR_ID, FACILITY_ID)
        );
        assertAll(
                () -> assertEquals("Doctor is already assigned to this medical facility", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(medicalFacilityRepository, never()).save(any(MedicalFacility.class))
        );
    }
}
