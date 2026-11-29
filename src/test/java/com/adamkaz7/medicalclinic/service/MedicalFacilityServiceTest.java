package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateMedicalFacilityCommand;
import com.adamkaz7.medicalclinic.command.UpdateMedicalFacilityCommand;
import com.adamkaz7.medicalclinic.dto.MedicalFacilityDto;
import com.adamkaz7.medicalclinic.exception.facility.MedicalFacilityAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.facility.MedicalFacilityNotFoundException;
import com.adamkaz7.medicalclinic.mapper.MedicalFacilityMapper;
import com.adamkaz7.medicalclinic.model.MedicalFacility;
import com.adamkaz7.medicalclinic.repository.MedicalFacilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MedicalFacilityServiceTest {
    private static final Long FACILITY_ID = 1L;
    private static final String FACILITY_NAME = "Centrum Zdrowia";

    private MedicalFacilityRepository medicalFacilityRepository;
    private MedicalFacilityMapper medicalFacilityMapper;
    private MedicalFacilityService medicalFacilityService;
    private MedicalFacility facility;
    private MedicalFacilityDto expectedDto;

    @BeforeEach
    public void setUp() {
        medicalFacilityRepository = Mockito.mock(MedicalFacilityRepository.class);
        medicalFacilityMapper = Mockito.mock(MedicalFacilityMapper.class);
        medicalFacilityService = new MedicalFacilityService(medicalFacilityRepository, medicalFacilityMapper);
        facility = MedicalFacility.builder()
                .id(FACILITY_ID)
                .name(FACILITY_NAME)
                .city("Łódź")
                .postalCode("90-001")
                .street("Piotrkowska")
                .buildingNumber("10")
                .build();
        expectedDto = new MedicalFacilityDto(
                FACILITY_ID, FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
    }

    @Test
    void addMedicalFacility_ValidCommand_ReturnsMedicalFacilityDto() {
        // given
        CreateMedicalFacilityCommand command = new CreateMedicalFacilityCommand(
                FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
        when(medicalFacilityMapper.toEntity(command)).thenReturn(facility);
        when(medicalFacilityRepository.save(facility)).thenReturn(facility);
        when(medicalFacilityMapper.toDto(facility)).thenReturn(expectedDto);
        // when
        MedicalFacilityDto result = medicalFacilityService.addMedicalFacility(command);
        // then
        assertAll(
                () -> assertEquals(expectedDto, result),
                () -> verify(medicalFacilityRepository).save(facility)
        );
    }

    @Test
    void getMedicalFacilityById_MedicalFacilityExists_ReturnsMedicalFacilityDto() {
        // given
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        when(medicalFacilityMapper.toDto(facility)).thenReturn(expectedDto);
        // when
        MedicalFacilityDto result = medicalFacilityService.getMedicalFacilityById(FACILITY_ID);
        // then
        assertEquals(expectedDto, result);
    }

    @Test
    void getAllMedicalFacilities_MedicalFacilitiesExists_ReturnsAllMedicalFacilitiesDtoPage() {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        MedicalFacility secondFacility = MedicalFacility.builder()
                .id(2L)
                .name("Przychodnia Północ")
                .city("Łódź")
                .postalCode("91-001")
                .street("Zgierska")
                .buildingNumber("20")
                .build();
        MedicalFacilityDto secondDto = new MedicalFacilityDto(
                2L, "Przychodnia Północ", "Łódź", "91-001", "Zgierska", "20"
        );
        Page<MedicalFacility> facilities = new PageImpl<>(List.of(facility, secondFacility), pageable, 6);
        when(medicalFacilityRepository.findAll(pageable)).thenReturn(facilities);
        when(medicalFacilityMapper.toDto(facility)).thenReturn(expectedDto);
        when(medicalFacilityMapper.toDto(secondFacility)).thenReturn(secondDto);
        // when
        Page<MedicalFacilityDto> result = medicalFacilityService.getAllMedicalFacilities(pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(expectedDto, secondDto), result.getContent()),
                () -> assertEquals(1, result.getNumber()),
                () -> assertEquals(2, result.getSize()),
                () -> assertEquals(6L, result.getTotalElements()),
                () -> assertEquals(3, result.getTotalPages()),
                () -> verify(medicalFacilityRepository).findAll(pageable)
        );
    }

    @Test
    void getAllMedicalFacilities_MedicalFacilitiesExist_ReturnsEmptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(medicalFacilityRepository.findAll(pageable)).thenReturn(Page.empty(pageable));
        // when
        Page<MedicalFacilityDto> result = medicalFacilityService.getAllMedicalFacilities(pageable);
        // then
        assertAll(
                () -> assertTrue(result.isEmpty()),
                () -> assertEquals(0L, result.getTotalElements()),
                () -> assertEquals(0, result.getTotalPages()),
                () -> verify(medicalFacilityRepository).findAll(pageable)
        );
    }

    @Test
    void updateMedicalFacility_ValidCommand_ReturnsUpdatedMedicalFacilityDto() {
        // given
        UpdateMedicalFacilityCommand command = new UpdateMedicalFacilityCommand(
                "Centrum Zdrowia Plus", "Łódź", "90-002", "Sienkiewicza", "15"
        );
        MedicalFacilityDto updatedDto = new MedicalFacilityDto(
                FACILITY_ID, "Centrum Zdrowia Plus", "Łódź", "90-002", "Sienkiewicza", "15"
        );
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        when(medicalFacilityRepository.existsByName(command.name())).thenReturn(false);
        when(medicalFacilityRepository.save(facility)).thenReturn(facility);
        when(medicalFacilityMapper.toDto(facility)).thenReturn(updatedDto);
        // when
        MedicalFacilityDto result = medicalFacilityService.updateMedicalFacility(FACILITY_ID, command);
        assertAll(
                () -> assertEquals(updatedDto, result),
                () -> assertEquals(command.name(), facility.getName()),
                () -> assertEquals(command.postalCode(), facility.getPostalCode()),
                () -> assertEquals(command.street(), facility.getStreet()),
                () -> assertEquals(command.buildingNumber(), facility.getBuildingNumber()),
                () -> verify(medicalFacilityRepository).save(facility)
        );
    }

    @Test
    void deleteMedicalFacility_MedicalFacilityExists_DeleteMedicalFacility() {
        // given
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        // when
        medicalFacilityService.deleteMedicalFacility(FACILITY_ID);
        // then
        verify(medicalFacilityRepository).delete(facility);
    }

    @Test
    void addMedicalFacility_NameAlreadyExists_ThrowsMedicalFacilityAlreadyExistsException() {
        // given
        CreateMedicalFacilityCommand command = new CreateMedicalFacilityCommand(
                FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
        when(medicalFacilityRepository.existsByName(FACILITY_NAME)).thenReturn(true);
        // when & then
        MedicalFacilityAlreadyExistsException exception = assertThrows(
                MedicalFacilityAlreadyExistsException.class,
                () -> medicalFacilityService.addMedicalFacility(command)
        );
        assertAll(
                () -> assertEquals("Medical facility with name " + FACILITY_NAME + " already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus())
        );
    }

    @Test
    void updateMedicalFacility_NewNameAlreadyExists_ThrowsMedicalFacilityAlreadyExistsException() {
        // given
        String existingName = "Przychodnia abc";
        UpdateMedicalFacilityCommand command = new UpdateMedicalFacilityCommand(
                existingName, "Łódź", "90-001", "Sienkiewicza", "15"
        );
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.of(facility));
        when(medicalFacilityRepository.existsByName(existingName)).thenReturn(true);
        // when & then
        MedicalFacilityAlreadyExistsException exception = assertThrows(
                MedicalFacilityAlreadyExistsException.class,
                () -> medicalFacilityService.updateMedicalFacility(FACILITY_ID, command)
        );
        assertAll(
                () -> assertEquals("Medical facility with name " + existingName + " already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(medicalFacilityRepository, never()).save(any(MedicalFacility.class))
        );
    }

    @Test
    void deleteMedicalFacility_MedicalFacilityDoesNotExist_ThrowsMedicalFacilityNotFoundException() {
        // given
        when(medicalFacilityRepository.findById(FACILITY_ID)).thenReturn(Optional.empty());
        // when & then
        MedicalFacilityNotFoundException exception = assertThrows(
                MedicalFacilityNotFoundException.class,
                () -> medicalFacilityService.deleteMedicalFacility(FACILITY_ID)
        );
        assertAll(
                () -> assertEquals("Medical facility with id " + FACILITY_ID + " was not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(medicalFacilityRepository, never()).delete(any(MedicalFacility.class))
        );
    }
}
