package com.adamkaz7.medicalclinic.controller;

import com.adamkaz7.medicalclinic.command.CreateDoctorCommand;
import com.adamkaz7.medicalclinic.command.UpdateDoctorCommand;
import com.adamkaz7.medicalclinic.dto.DoctorDto;
import com.adamkaz7.medicalclinic.dto.MedicalFacilityDto;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorNotFoundException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorValidationException;
import com.adamkaz7.medicalclinic.service.DoctorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(DoctorController.class)
public class DoctorControllerTest {
    private static final Long DOCTOR_ID = 10L;
    private static final Long USER_ID = 1L;
    private static final Long FACILITY_ID = 20L;
    private static final String EMAIL = "jan@example.com";
    private static final String SPECIALIZATION = "Kardiologia";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private DoctorService doctorService;

    private DoctorDto doctorDto;

    @BeforeEach
    void setUp() {
        doctorDto = new DoctorDto(
                DOCTOR_ID,
                SPECIALIZATION,
                Set.of(),
                new UserDto(USER_ID, EMAIL, "Jan", "Kowalski")
        );
    }

    @Test
    void addDoctor_ValidCommand_ReturnsCreated() throws Exception {
        // given
        CreateDoctorCommand command = new CreateDoctorCommand(USER_ID, SPECIALIZATION);
        when(doctorService.addDoctor(command)).thenReturn(doctorDto);
        // when & then
        mockMvc.perform(post("/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(DOCTOR_ID.intValue()),
                        jsonPath("$.specialization").value(SPECIALIZATION),
                        jsonPath("$.medicalFacilities").isEmpty(),
                        jsonPath("$.user.id").value(USER_ID.intValue()),
                        jsonPath("$.user.email").value(EMAIL),
                        jsonPath("$.user.password").doesNotExist()
                );
        verify(doctorService).addDoctor(command);
    }

    @Test
    void getDoctorById_DoctorExists_ReturnsOk() throws Exception {
        // given
        MedicalFacilityDto facilityDto = new MedicalFacilityDto(
                FACILITY_ID, "Centrum Zdrowia", "Łódź", "90-001", "Piotrkowska", "10"
        );
        DoctorDto doctorWithFacility = new DoctorDto(
                DOCTOR_ID, SPECIALIZATION, Set.of(facilityDto), doctorDto.user()
        );
        when(doctorService.getDoctorById(DOCTOR_ID)).thenReturn(doctorWithFacility);
        // when & then
        mockMvc.perform(get("/doctors/{doctorId}", DOCTOR_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(DOCTOR_ID.intValue()),
                        jsonPath("$.specialization").value(SPECIALIZATION),
                        jsonPath("$.medicalFacilities.length()").value(1),
                        jsonPath("$.medicalFacilities[0].id").value(FACILITY_ID.intValue()),
                        jsonPath("$.medicalFacilities[0].name").value("Centrum Zdrowia"),
                        jsonPath("$.user.email").value(EMAIL),
                        jsonPath("$.user.firstName").value("Jan"),
                        jsonPath("$.user.lastName").value("Kowalski"),
                        jsonPath("$.user.password").doesNotExist()
                );
        verify(doctorService).getDoctorById(DOCTOR_ID);
    }

    @Test
    void getAllDoctors_DoctorExists_ReturnsOk() throws Exception {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        DoctorDto secondDoctorDto = new DoctorDto(
                11L,
                "Dermatologia",
                Set.of(),
                new UserDto(2L, "anna@example.com", "Anna", "Nowak")
        );
        Page<DoctorDto> doctors = new PageImpl<>(List.of(doctorDto, secondDoctorDto), pageable, 6);
        when(doctorService.getAllDoctors(pageable)).thenReturn(doctors);
        // when & then
        mockMvc.perform(get("/doctors")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content").isArray(),
                        jsonPath("$.content.length()").value(2),
                        jsonPath("$.content[0].specialization").value(SPECIALIZATION),
                        jsonPath("$.content[1].specialization").value("Dermatologia"),
                        jsonPath("$.number").value(1),
                        jsonPath("$.size").value(2),
                        jsonPath("$.totalElements").value(6),
                        jsonPath("$.totalPages").value(3)
                );
        verify(doctorService).getAllDoctors(pageable);
    }

    @Test
    void getAllDoctors_NoDoctorsExists_ReturnsEmptyPage() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(doctorService.getAllDoctors(pageable)).thenReturn(Page.empty(pageable));
        // when & then
        mockMvc.perform(get("/doctors")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content").isArray(),
                        jsonPath("$.content").isEmpty(),
                        jsonPath("$.number").value(0),
                        jsonPath("$.size").value(2),
                        jsonPath("$.totalElements").value(0),
                        jsonPath("$.totalPages").value(0)
                );
        verify(doctorService).getAllDoctors(pageable);
    }

    @Test
    void updateDoctorById_ValidCommand_ReturnsOk() throws Exception {
        // given
        UpdateDoctorCommand command = new UpdateDoctorCommand("Neurologia");
        DoctorDto updatedDto = new DoctorDto(
                DOCTOR_ID, "Neurologia", Set.of(), doctorDto.user()
        );
        when(doctorService.updateDoctorById(DOCTOR_ID, command)).thenReturn(updatedDto);
        // when & then
        mockMvc.perform(post("/doctors/{doctorId}", DOCTOR_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(DOCTOR_ID.intValue()),
                        jsonPath("$.specialization").value("Neurologia"),
                        jsonPath("$.user.email").value(EMAIL)
                );
        verify(doctorService).updateDoctorById(DOCTOR_ID, command);
    }

    @Test
    void assignDoctorToMedicalFacility_DoctorIsNotAssigned_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(patch("/doctors/{doctorId}/facilities/{facilityId}", DOCTOR_ID, FACILITY_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(doctorService).assignDoctorToMedicalFacility(DOCTOR_ID, FACILITY_ID);
    }

    @Test
    void deleteDoctor_DoctorExists_ReturnsNoContent() throws Exception {
        // given
        mockMvc.perform(delete("/doctors/{doctorId}", DOCTOR_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(doctorService).deleteDoctor(DOCTOR_ID);
    }

    @Test
    void addDoctor_UserAlreadyHasDoctorProfile_ReturnsConflict() throws Exception {
        // given
        CreateDoctorCommand command = new CreateDoctorCommand(USER_ID, SPECIALIZATION);
        when(doctorService.addDoctor(command)).thenThrow(new DoctorAlreadyExistsException(USER_ID));
        // when & then
        mockMvc.perform(post("/doctors")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("User with id " + USER_ID + " already has a doctor profile")
                );
        verify(doctorService).addDoctor(command);
    }

    @Test
    void getDoctorById_DoctorDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(doctorService.getDoctorById(DOCTOR_ID)).thenThrow(new DoctorNotFoundException(DOCTOR_ID));
        // when & then
        mockMvc.perform(get("/doctors/{doctorId}", DOCTOR_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Doctor with id " + DOCTOR_ID + " was not found")
                );
        verify(doctorService).getDoctorById(DOCTOR_ID);
    }

    @Test
    void assignDoctorToMedicalFacility_DoctorAlreadyAssigned_ReturnsBadRequest() throws Exception {
        // given
        String message = "Doctor is already assigned to this medical facility";
        doThrow(new DoctorValidationException(message))
                .when(doctorService).assignDoctorToMedicalFacility(DOCTOR_ID, FACILITY_ID);
        // when & then
        mockMvc.perform(patch("/doctors/{doctorId}/facilities/{facilityId}", DOCTOR_ID, FACILITY_ID))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value(message)
                );
        verify(doctorService).assignDoctorToMedicalFacility(DOCTOR_ID, FACILITY_ID);
    }
}
