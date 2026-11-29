package com.adamkaz7.medicalclinic.controller;

import com.adamkaz7.medicalclinic.command.CreateMedicalFacilityCommand;
import com.adamkaz7.medicalclinic.command.UpdateMedicalFacilityCommand;
import com.adamkaz7.medicalclinic.dto.MedicalFacilityDto;
import com.adamkaz7.medicalclinic.exception.facility.MedicalFacilityAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.facility.MedicalFacilityNotFoundException;
import com.adamkaz7.medicalclinic.service.MedicalFacilityService;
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

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MedicalFacilityController.class)
public class MedicalFacilityControllerTest {
    private static final Long FACILITY_ID = 1L;
    private static final String FACILITY_NAME = "Centrum Zdrowia";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private MedicalFacilityService medicalFacilityService;

    private MedicalFacilityDto facilityDto;

    @BeforeEach
    void setUp() {
        facilityDto = new MedicalFacilityDto(
                FACILITY_ID, FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
    }

    @Test
    void addMedicalFacility_ValidCommand_ReturnsCreated() throws Exception {
        // given
        CreateMedicalFacilityCommand command = new CreateMedicalFacilityCommand(
                FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
        when(medicalFacilityService.addMedicalFacility(command)).thenReturn(facilityDto);
        // when & then
        mockMvc.perform(post("/facilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentType(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(FACILITY_ID.intValue()),
                        jsonPath("$.name").value(FACILITY_NAME),
                        jsonPath("$.city").value("Łódź"),
                        jsonPath("$.postalCode").value("90-001"),
                        jsonPath("$.street").value("Piotrkowska"),
                        jsonPath("$.buildingNumber").value("10")
                );
        verify(medicalFacilityService).addMedicalFacility(command);
    }

    @Test
    void getMedicalFacilityById_MedicalFacilityExists_ReturnsOk() throws Exception {
        // given
        when(medicalFacilityService.getMedicalFacilityById(FACILITY_ID)).thenReturn(facilityDto);
        // given & then
        mockMvc.perform(get("/facilities/{facilityId}", FACILITY_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(FACILITY_ID.intValue()),
                        jsonPath("$.name").value(FACILITY_NAME),
                        jsonPath("$.city").value("Łódź"),
                        jsonPath("$.postalCode").value("90-001"),
                        jsonPath("$.street").value("Piotrkowska"),
                        jsonPath("$.buildingNumber").value("10")
                );
        verify(medicalFacilityService).getMedicalFacilityById(FACILITY_ID);
    }

    @Test
    void getAllMedicalFacilities_MedicalFacilityExists_ReturnsOk() throws Exception {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        MedicalFacilityDto secondFacilityDto = new MedicalFacilityDto(
                2L, "Przychodnia", "Łódź", "90-001", "Piotrkowska", "10"
        );
        Page<MedicalFacilityDto> facilities = new PageImpl<>(List.of(facilityDto, secondFacilityDto), pageable, 6);
        when(medicalFacilityService.getAllMedicalFacilities(pageable)).thenReturn(facilities);
        // when & then
        mockMvc.perform(get("/facilities")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content").isArray(),
                        jsonPath("$.content.length()").value(2),
                        jsonPath("$.content[0].name").value(FACILITY_NAME),
                        jsonPath("$.content[1].name").value("Przychodnia"),
                        jsonPath("$.number").value(1),
                        jsonPath("$.size").value(2),
                        jsonPath("$.totalElements").value(6),
                        jsonPath("$.totalPages").value(3)
                );
        verify(medicalFacilityService).getAllMedicalFacilities(pageable);
    }

    @Test
    void getAllMedicalFacilities_NoMedicalFacilitiesExist_ReturnsEmptyPage() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(medicalFacilityService.getAllMedicalFacilities(pageable)).thenReturn(Page.empty(pageable));
        // when & then
        mockMvc.perform(get("/facilities")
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
        verify(medicalFacilityService).getAllMedicalFacilities(pageable);
    }

    @Test
    void updateMedicalFacilityById_ValidCommand_ReturnsOk() throws Exception {
        // given
        UpdateMedicalFacilityCommand command = new UpdateMedicalFacilityCommand(
                "Centrum Zdrowia Plus", "Łódź", "90-002", "Sienkiewicza", "15"
        );
        MedicalFacilityDto updateDto = new MedicalFacilityDto(
                FACILITY_ID, "Centrum Zdrowia Plus", "Łódź", "90-002", "Sienkiewicza", "15"
        );
        when(medicalFacilityService.updateMedicalFacility(FACILITY_ID, command)).thenReturn(updateDto);
        // when & then
        mockMvc.perform(post("/facilities/{facilityId}", FACILITY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(FACILITY_ID.intValue()),
                        jsonPath("$.name").value("Centrum Zdrowia Plus"),
                        jsonPath("$.city").value("Łódź"),
                        jsonPath("$.postalCode").value("90-002"),
                        jsonPath("$.street").value("Sienkiewicza"),
                        jsonPath("$.buildingNumber").value("15")
                );
        verify(medicalFacilityService).updateMedicalFacility(FACILITY_ID, command);
    }

    @Test
    void deleteMedicalFacilityById_MedicalFacilityExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/facilities/{facilityId}", FACILITY_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(medicalFacilityService).deleteMedicalFacility(FACILITY_ID);
    }

    @Test
    void addMedicalFacility_NameAlreadyExists_ReturnsConflict() throws Exception {
        // given
        CreateMedicalFacilityCommand command = new CreateMedicalFacilityCommand(
                FACILITY_NAME, "Łódź", "90-001", "Piotrkowska", "10"
        );
        when(medicalFacilityService.addMedicalFacility(command))
                .thenThrow(new MedicalFacilityAlreadyExistsException(FACILITY_NAME));
        // when & then
        mockMvc.perform(post("/facilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("Medical facility with name " + FACILITY_NAME + " already exists")
                );
        verify(medicalFacilityService).addMedicalFacility(command);
    }

    @Test
    void updateMedicalFacilityById_NewNameAlreadyExists_ReturnsConflict() throws Exception {
        // given
        String existingName = "Przychodnia";
        UpdateMedicalFacilityCommand command = new UpdateMedicalFacilityCommand(
                existingName, "Łódź", "90-002", "Sienkiewicza", "15"
        );
        when(medicalFacilityService.updateMedicalFacility(FACILITY_ID, command))
                .thenThrow(new MedicalFacilityAlreadyExistsException(existingName));
        // when & then
        mockMvc.perform(post("/facilities/{facilityId}", FACILITY_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("Medical facility with name " + existingName + " already exists")
                );
        verify(medicalFacilityService).updateMedicalFacility(FACILITY_ID, command);
    }

    @Test
    void deleteMedicalFacilityById_MedicalFacilityDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        doThrow(new MedicalFacilityNotFoundException(FACILITY_ID))
                .when(medicalFacilityService).deleteMedicalFacility(FACILITY_ID);
        // when & then
        mockMvc.perform(delete("/facilities/{facilityId}", FACILITY_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Medical facility with id " + FACILITY_ID + " was not found")
                );
        verify(medicalFacilityService).deleteMedicalFacility(FACILITY_ID);
    }
}
