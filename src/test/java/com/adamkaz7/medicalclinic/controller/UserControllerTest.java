package com.adamkaz7.medicalclinic.controller;

import com.adamkaz7.medicalclinic.command.ChangeUserPasswordCommand;
import com.adamkaz7.medicalclinic.command.CreateUserCommand;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.user.UserAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.user.UserNotFoundException;
import com.adamkaz7.medicalclinic.exception.user.UserValidationException;
import com.adamkaz7.medicalclinic.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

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

@WebMvcTest(UserController.class)
public class UserControllerTest {
    private static final String EMAIL = "john@example.com";
    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private UserService userService;
    private UserDto userDto;

    @BeforeEach
    void setUp() {
        userDto = new UserDto(USER_ID, EMAIL, "Jan", "Kowalski");
    }

    @Test
    void addUser_ValidCommand_ReturnsCreated() throws Exception {
        // given
        CreateUserCommand command = new CreateUserCommand(EMAIL, "test-password", "Jan", "Kowalski");
        when(userService.addUser(command)).thenReturn(userDto);
        // when & then
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentType(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(USER_ID.intValue()),
                        jsonPath("$.email").value(EMAIL),
                        jsonPath("$.firstName").value("Jan"),
                        jsonPath("$.lastName").value("Kowalski"),
                        jsonPath("$.password").doesNotExist()
                );
        verify(userService).addUser(command);
    }

    @Test
    void getUserById_UserExists_ReturnsOk() throws Exception {
        // given
        when(userService.getUserById(USER_ID)).thenReturn(userDto);
        // when & then
        mockMvc.perform(get("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(USER_ID.intValue()),
                        jsonPath("$.email").value(EMAIL),
                        jsonPath("$.firstName").value("Jan"),
                        jsonPath("$.lastName").value("Kowalski"),
                        jsonPath("$.password").doesNotExist()
                );
        verify(userService).getUserById(USER_ID);
    }

    @Test
    void deleteUser_UserExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(userService).deleteUserById(USER_ID);
    }

    @Test
    void changeUserPassword_ValidCommand_ReturnsNoContent() throws Exception {
        // given
        ChangeUserPasswordCommand command = new ChangeUserPasswordCommand("new-test-password");
        // when & then
        mockMvc.perform(patch("/users/{userId}/password", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(userService).changeUserPassword(USER_ID, command.password());
    }

    @Test
    void addUser_EmailAlreadyExists_ReturnsConflict() throws Exception {
        // given
        CreateUserCommand command = new CreateUserCommand(EMAIL, "test-password", "Jan", "Kowalski");
        when(userService.addUser(command)).thenThrow(new UserAlreadyExistsException(EMAIL));
        // when & then
        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(command)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("User with email " + EMAIL + " already exists")
                );
        verify(userService).addUser(command);
    }

    @Test
    void getUserById_UserDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(userService.getUserById(USER_ID)).thenThrow(new UserNotFoundException(USER_ID));
        // when & then
        mockMvc.perform(get("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("User with id " + USER_ID + " was not found")
                );
        verify(userService).getUserById(USER_ID);
    }

    @Test
    void deleteUser_UserAssignedToDoctor_ReturnsBadRequest() throws Exception {
        // given
        String message = "Cannot delete user assigned to a doctor";
        doThrow(new UserValidationException(message)).when(userService).deleteUserById(USER_ID);
        // when & then
        mockMvc.perform(delete("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value(message)
                );
        verify(userService).deleteUserById(USER_ID);
    }
}
