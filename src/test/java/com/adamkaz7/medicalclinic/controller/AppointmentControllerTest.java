package com.adamkaz7.medicalclinic.controller;

import com.adamkaz7.medicalclinic.command.CreateAppointmentCommand;
import com.adamkaz7.medicalclinic.dto.AppointmentDto;
import com.adamkaz7.medicalclinic.dto.DoctorDto;
import com.adamkaz7.medicalclinic.dto.PatientDto;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentNotFoundException;
import com.adamkaz7.medicalclinic.exception.appointment.AppointmentValidationException;
import com.adamkaz7.medicalclinic.service.AppointmentService;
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
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME;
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

@WebMvcTest(AppointmentController.class)
public class AppointmentControllerTest {
    private static final Long APPOINTMENT_ID = 30L;
    private static final Long DOCTOR_ID = 10L;
    private static final Long PATIENT_ID = 20L;

    private static final LocalDateTime START_TIME = LocalDateTime.of(2050, 1, 10, 10, 0);
    private static final LocalDateTime END_TIME = LocalDateTime.of(2050, 1, 10, 10, 30);
    private static final LocalDateTime SECOND_START_TIME = LocalDateTime.of(2050, 1, 10, 11, 0);
    private static final LocalDateTime SECOND_END_TIME = LocalDateTime.of(2050, 1, 10, 11, 30);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private AppointmentService appointmentService;

    private AppointmentDto appointmentDto;

    @BeforeEach
    void setUp() {
        DoctorDto doctorDto = new DoctorDto(
                DOCTOR_ID, "Kardiologia", Set.of(),
                new UserDto(1L, "jan@example.com", "Jan", "Kowalski")
        );
        appointmentDto = new AppointmentDto(APPOINTMENT_ID, START_TIME, END_TIME, doctorDto, null);
    }

    @Test
    void addAppointment_ValidCommand_ReturnsCreated() throws Exception {
        // given
        CreateAppointmentCommand command = new CreateAppointmentCommand(DOCTOR_ID, START_TIME, END_TIME);
        when(appointmentService.addAppointment(command)).thenReturn(appointmentDto);
        // when & then
        mockMvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(APPOINTMENT_ID.intValue()),
                        jsonPath("$.startTime").value(START_TIME.format(ISO_LOCAL_DATE_TIME)),
                        jsonPath("$.endTime").value(END_TIME.format(ISO_LOCAL_DATE_TIME)),
                        jsonPath("$.doctor.id").value(DOCTOR_ID.intValue()),
                        jsonPath("$.patient").doesNotExist()
                );
        verify(appointmentService).addAppointment(command);
    }

    @Test
    void getAppointment_AppointmentExists_ReturnsOk() throws Exception {
        // given
        PatientDto patientDto = new PatientDto(
                "TEST08", "123456789", LocalDate.of(2000, 1, 10),
                new UserDto(2L, "anna@example.com", "Anna", "Kowalski")
        );
        AppointmentDto bookedAppointment = new AppointmentDto(
                APPOINTMENT_ID, START_TIME, END_TIME, appointmentDto.doctor(), patientDto
        );
        when(appointmentService.getAppointmentById(APPOINTMENT_ID)).thenReturn(bookedAppointment);
        // when & then
        mockMvc.perform(get("/appointments/{appointmentId}", APPOINTMENT_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(APPOINTMENT_ID.intValue()),
                        jsonPath("$.startTime").value(START_TIME.format(ISO_LOCAL_DATE_TIME)),
                        jsonPath("$.endTime").value(END_TIME.format(ISO_LOCAL_DATE_TIME)),
                        jsonPath("$.doctor.specialization").value("Kardiologia"),
                        jsonPath("$.patient.idCardNo").value("TEST08"),
                        jsonPath("$.patient.user.email").value("anna@example.com")
                );
        verify(appointmentService).getAppointmentById(APPOINTMENT_ID);
    }

    @Test
    void getAllAppointments_AvailableAppointmentsExists_ReturnsOk() throws Exception {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        AppointmentDto secondAppointmentDto = new AppointmentDto(
                31L, SECOND_START_TIME, SECOND_END_TIME, appointmentDto.doctor(), null
        );
        Page<AppointmentDto> appointments = new PageImpl<>(
                List.of(appointmentDto, secondAppointmentDto), pageable, 6
        );
        when(appointmentService.getAllAppointments(pageable)).thenReturn(appointments);
        mockMvc.perform(get("/appointments")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content").isArray(),
                        jsonPath("$.content.length()").value(2),
                        jsonPath("$.content[0].id").value(APPOINTMENT_ID.intValue()),
                        jsonPath("$.content[1].id").value(31),
                        jsonPath("$.content[0].patient").doesNotExist(),
                        jsonPath("$.content[1].patient").doesNotExist(),
                        jsonPath("$.number").value(1),
                        jsonPath("$.size").value(2),
                        jsonPath("$.totalElements").value(6),
                        jsonPath("$.totalPages").value(3)
                );
        verify(appointmentService).getAllAppointments(pageable);
    }

    @Test
    void getAllAppointments_NoAvailableAppointmentsExist_ReturnsEmptyPage() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        when(appointmentService.getAllAppointments(pageable)).thenReturn(Page.empty(pageable));
        // when & then
        mockMvc.perform(get("/appointments")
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
        verify(appointmentService).getAllAppointments(pageable);
    }

    @Test
    void assignPatientToAppointment_AppointmentIsAvailable_ReturnsOk() throws Exception {
        // when & then
        mockMvc.perform(patch("/appointments/{appointmentId}/patient/{patientId}", APPOINTMENT_ID, PATIENT_ID))
                .andExpectAll(
                        status().isOk(),
                        content().string("")
                );
        verify(appointmentService).assignPatientToAppointment(APPOINTMENT_ID, PATIENT_ID);
    }

    @Test
    void deleteAppointment_AppointmentIsAvailable_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/appointments/{appointmentId}", APPOINTMENT_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(appointmentService).deleteAppointment(APPOINTMENT_ID);
    }

    @Test
    void addAppointment_DoctorHasOverlappingAppointment_ReturnsConflict() throws Exception {
        // given
        CreateAppointmentCommand command = new CreateAppointmentCommand(DOCTOR_ID, START_TIME, END_TIME);
        when(appointmentService.addAppointment(command))
                .thenThrow(new AppointmentAlreadyExistsException(DOCTOR_ID));
        // when & then
        mockMvc.perform(post("/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value(
                                "Doctor with id " + DOCTOR_ID + " already has an appointment in this time range"
                        )
                );
        verify(appointmentService).addAppointment(command);
    }

    @Test
    void getAppointmentById_AppointmentDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(appointmentService.getAppointmentById(APPOINTMENT_ID))
                .thenThrow(new AppointmentNotFoundException(APPOINTMENT_ID));
        // when & then
        mockMvc.perform(get("/appointments/{appointmentId}", APPOINTMENT_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Appointment with id " + APPOINTMENT_ID + " was not found")
                );
        verify(appointmentService).getAppointmentById(APPOINTMENT_ID);
    }

    @Test
    void assignPatientToAppointment_AppointmentIsAlreadyBooked_ReturnsBadRequest() throws Exception {
        // given
        String message = "Appointment is already booked";
        doThrow(new AppointmentValidationException(message))
                .when(appointmentService).assignPatientToAppointment(APPOINTMENT_ID, PATIENT_ID);
        // when & then
        mockMvc.perform(patch("/appointments/{appointmentId}/patient/{patientId}", APPOINTMENT_ID, PATIENT_ID))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value(message)
                );
        verify(appointmentService).assignPatientToAppointment(APPOINTMENT_ID, PATIENT_ID);
    }
}
