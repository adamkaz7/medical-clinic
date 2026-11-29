package com.adamkaz7.medicalclinic.controller;

import com.adamkaz7.medicalclinic.command.CreatePatientCommand;
import com.adamkaz7.medicalclinic.command.UpdatePatientCommand;
import com.adamkaz7.medicalclinic.dto.PatientDto;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.patient.PatientAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.patient.PatientNotFoundException;
import com.adamkaz7.medicalclinic.service.PatientService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PatientController.class)
public class PatientControllerTest {
    private static final String EMAIL = "john@example.com";
    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private PatientService patientService;

    private PatientDto patientDto;
    private PatientDto secondPatientDto;

    @BeforeEach
    void setUp() {
        patientDto = new PatientDto(
                "TEST08",
                "123456789",
                LocalDate.of(2000, 1, 10),
                new UserDto(USER_ID, EMAIL, "John", "Doe")
        );
        secondPatientDto = new PatientDto(
                "TEST09",
                "987654321",
                LocalDate.of(1995, 5, 20),
                new UserDto(2L, "jane@example.com", "Jane", "Smith")
        );
    }

    @Test
    void getAllPatients_PatientsExist_ReturnOk() throws Exception {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        Page<PatientDto> patients = new PageImpl<>(
                List.of(patientDto, secondPatientDto),
                pageable,
                6
        );
        when(patientService.getAllPatients(pageable)).thenReturn(patients);
        // when & then
        mockMvc.perform(get("/patients")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content").isArray(),
                        jsonPath("$.content.length()").value(2),
                        jsonPath("$.content[0].user.email").value(EMAIL),
                        jsonPath("$.content[0].idCardNo").value("TEST08"),
                        jsonPath("$.content[0].user.firstName").value("John"),
                        jsonPath("$.content[0].user.lastName").value("Doe"),
                        jsonPath("$.content[0].phoneNumber").value("123456789"),
                        jsonPath("$.content[0].birthday").value("2000-01-10"),
                        jsonPath("$.content[1].user.email").value("jane@example.com"),
                        jsonPath("$.content[0].user.password").doesNotExist(),
                        jsonPath("$.content[1].user.password").doesNotExist(),
                        jsonPath("$.number").value(1),
                        jsonPath("$.size").value(2),
                        jsonPath("$.totalElements").value(6),
                        jsonPath("$.totalPages").value(3)
                );
        verify(patientService).getAllPatients(pageable);
    }

    @Test
    void getAllPatients_NoPatientsExist_ReturnEmptyPage() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(patientService.getAllPatients(pageable)).thenReturn(Page.empty(pageable));
        // when & then
        mockMvc.perform(get("/patients")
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
        verify(patientService).getAllPatients(pageable);
    }

    @Test
    void getPatientByEmail_PatientExist_ReturnOk() throws Exception {
        // given
        when(patientService.getPatientByEmail(EMAIL)).thenReturn(patientDto);
        // when & then
        mockMvc.perform(get("/patients/{email}", EMAIL))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.user.email").value(EMAIL),
                        jsonPath("$.idCardNo").value("TEST08"),
                        jsonPath("$.user.firstName").value("John"),
                        jsonPath("$.user.lastName").value("Doe"),
                        jsonPath("$.phoneNumber").value("123456789"),
                        jsonPath("$.birthday").value("2000-01-10"),
                        jsonPath("$.user.password").doesNotExist()
                );
        verify(patientService).getPatientByEmail(EMAIL);
    }

    @Test
    void addPatient_ValidCommand_ReturnCreated() throws Exception {
        // given
        CreatePatientCommand command = new CreatePatientCommand(
                USER_ID,
                "TEST08",
                "123456789",
                LocalDate.of(2000, 1, 10)
        );
        when(patientService.addPatient(command)).thenReturn(patientDto);
        // when
        mockMvc.perform(post("/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.user.email").value(EMAIL),
                        jsonPath("$.idCardNo").value("TEST08"),
                        jsonPath("$.phoneNumber").value("123456789"),
                        jsonPath("$.user.firstName").value("John"),
                        jsonPath("$.user.lastName").value("Doe"),
                        jsonPath("$.birthday").value("2000-01-10"),
                        jsonPath("$.user.password").doesNotExist()
                );
        verify(patientService).addPatient(command);
    }

    @Test
    void updatePatientByEmail_validCommand_ReturnsOk() throws Exception {
        // given
        UpdatePatientCommand command = new UpdatePatientCommand(
                "TEST08",
                "555666777",
                LocalDate.of(2000, 1, 10)
        );
        PatientDto updatedDto = new PatientDto(
                "TEST08",
                "555666777",
                LocalDate.of(2000, 1, 10),
                patientDto.user()
        );
        when(patientService.updatePatientByEmail(EMAIL, command)).thenReturn(updatedDto);
        // when & then
        mockMvc.perform(post("/patients/{email}", EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.user.email").value(EMAIL),
                        jsonPath("$.idCardNo").value("TEST08"),
                        jsonPath("$.user.firstName").value("John"),
                        jsonPath("$.user.lastName").value("Doe"),
                        jsonPath("$.phoneNumber").value("555666777"),
                        jsonPath("$.birthday").value("2000-01-10"),
                        jsonPath("$.user.password").doesNotExist()
                );
        verify(patientService).updatePatientByEmail(EMAIL, command);
    }

    @Test
    void deletePatient_PatientExist_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/patients/{email}", EMAIL))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(patientService).deletePatientByEmail(EMAIL);
    }

    @Test
    void getPatientByEmail_PatientDoesNotExist_ReturnNotFound() throws Exception {
        // given
        when(patientService.getPatientByEmail(EMAIL)).thenThrow(new PatientNotFoundException(EMAIL));
        // when & then
        mockMvc.perform(get("/patients/{email}", EMAIL))
                .andExpectAll(status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value(
                                "Patient with email " + EMAIL + " was not found"
                        )
                );
        verify(patientService).getPatientByEmail(EMAIL);
    }

    @Test
    void addPatient_IdCardNoAlreadyExists_ReturnsConflict() throws Exception {
        // given
        CreatePatientCommand command = new CreatePatientCommand(
                USER_ID,
                "TEST08",
                "123456789",
                LocalDate.of(2000, 1, 10)
        );
        when(patientService.addPatient(command)).thenThrow(new PatientAlreadyExistsException(command.idCardNo()));
        // when & then
        mockMvc.perform(
                post("/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command))
        ).andExpectAll(
                status().isConflict(),
                content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                jsonPath("$.status").value(409),
                jsonPath("$.detail").value("Patient with id card number TEST08 already exists")
        );
        verify(patientService).addPatient(command);
    }

    @Test
    void updatePatientByEmail_PatientDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        UpdatePatientCommand command = new UpdatePatientCommand(
                "TEST08",
                "555666777",
                LocalDate.of(2000, 1, 10)
        );
        when(patientService.updatePatientByEmail(EMAIL, command)).thenThrow(new PatientNotFoundException(EMAIL));
        // when & then
        mockMvc.perform(
                post("/patients/{email}", EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command))
        ).andExpectAll(
                status().isNotFound(),
                content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                jsonPath("$.status").value(404),
                jsonPath("$.detail").value("Patient with email " + EMAIL + " was not found")
        );
        verify(patientService).updatePatientByEmail(EMAIL, command);
    }

    @Test
    void deletePatient_PatientDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        doThrow(new PatientNotFoundException(EMAIL)).when(patientService).deletePatientByEmail(EMAIL);
        // when & then
        mockMvc.perform(delete("/patients/{email}", EMAIL))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value(
                                "Patient with email " + EMAIL + " was not found"
                        )
                );
        verify(patientService).deletePatientByEmail(EMAIL);
    }

    @Test
    void getAllPatients_UnexpectedError_ReturnsInternalServerError() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(patientService.getAllPatients(pageable)).thenThrow(new RuntimeException("Database connection failed"));
        // when & then
        mockMvc.perform(get("/patients")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpectAll(
                        status().isInternalServerError(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(500),
                        jsonPath("$.detail").value("Unknown error")
                );
        verify(patientService).getAllPatients(pageable);
    }
}
