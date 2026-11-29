package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateUserCommand;
import com.adamkaz7.medicalclinic.dto.UserDto;
import com.adamkaz7.medicalclinic.exception.user.UserAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.user.UserNotFoundException;
import com.adamkaz7.medicalclinic.exception.user.UserValidationException;
import com.adamkaz7.medicalclinic.mapper.UserMapper;
import com.adamkaz7.medicalclinic.model.User;
import com.adamkaz7.medicalclinic.repository.DoctorRepository;
import com.adamkaz7.medicalclinic.repository.PatientRepository;
import com.adamkaz7.medicalclinic.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserServiceTest {
    private static final String EMAIL = "john@example.com";
    private static final Long USER_ID = 1L;

    private UserRepository userRepository;
    private UserMapper userMapper;
    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private UserService userService;
    private User user;
    private UserDto expectedDto;

    @BeforeEach
    public void setUp() {
        userRepository = mock(UserRepository.class);
        userMapper = mock(UserMapper.class);
        patientRepository = mock(PatientRepository.class);
        doctorRepository = mock(DoctorRepository.class);
        userService = new UserService(userRepository, userMapper, patientRepository, doctorRepository);
        user = new User(USER_ID, EMAIL, "test-password", "Jan", "Kowalski");
        expectedDto = new UserDto(USER_ID, EMAIL, "Jan", "Kowalski");
    }

    @Test
    void addUser_ValidCommand_ReturnsUserDto() {
        // given
        CreateUserCommand command = new CreateUserCommand(EMAIL, "test-password", "Jan", "Kowalski");
        when(userMapper.toEntity(command)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toDto(user)).thenReturn(expectedDto);
        // when
        UserDto result = userService.addUser(command);
        // then
        assertAll(
                () -> assertEquals(expectedDto, result),
                () -> verify(userRepository).save(user)
        );
    }

    @Test
    void getUserById_UserExists_ReturnsUserDto() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userMapper.toDto(user)).thenReturn(expectedDto);
        // when
        UserDto result = userService.getUserById(USER_ID);
        // then
        assertEquals(expectedDto, result);
    }

    @Test
    void deleteUserById_UserIsNotAssigned_DeletesUser() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(patientRepository.existsById(USER_ID)).thenReturn(false);
        when(doctorRepository.existsById(USER_ID)).thenReturn(false);
        // when
        userService.deleteUserById(USER_ID);
        // then
        verify(userRepository).delete(user);
    }

    @Test
    void changeUserPassword_UserExists_ChangesPassword() {
        // given
        String newPassword = "newPassword";
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        // when
        userService.changeUserPassword(USER_ID, newPassword);
        // then
        assertAll(
                () -> assertEquals(newPassword, user.getPassword()),
                () -> verify(userRepository).save(user)
        );
    }

    @Test
    void addUser_EmailAlreadyExists_ThrowsUserAlreadyExistsException() {
        // given
        CreateUserCommand command = new CreateUserCommand(EMAIL, "test-password", "Jan", "Kowalski");
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        // when & then
        UserAlreadyExistsException exception = assertThrows(
                UserAlreadyExistsException.class,
                () -> userService.addUser(command)
        );
        assertAll(
                () -> assertEquals("User with email " + EMAIL + " already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus())
        );
    }

    @Test
    void getUserById_UserDoesNotExist_ThrowsUserNotFoundException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());
        // when & then
        UserNotFoundException exception = assertThrows(
                UserNotFoundException.class,
                () -> userService.getUserById(USER_ID)
        );
        assertAll(
                () -> assertEquals("User with id " + USER_ID + " was not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void deleteUserById_UserAssignedToPatient_ThrowsUserAlreadyExistsException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(patientRepository.existsByUser_Id(USER_ID)).thenReturn(true);
        // when & then
        UserValidationException exception = assertThrows(
                UserValidationException.class,
                () -> userService.deleteUserById(USER_ID));
        assertAll(
                () -> assertEquals("Cannot delete user assigned to a patient", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(userRepository, never()).delete(any(User.class))
        );
    }

    @Test
    void deleteUserById_UserAssignedToDoctor_ThrowsUserValidationException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(patientRepository.existsByUser_Id(USER_ID)).thenReturn(false);
        when(doctorRepository.existsByUser_Id(USER_ID)).thenReturn(true);
        // when & then
        UserValidationException exception = assertThrows(
                UserValidationException.class,
                () -> userService.deleteUserById(USER_ID)
        );
        assertAll(
                () -> assertEquals("Cannot delete user assigned to a doctor", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(userRepository, never()).delete(any(User.class))
        );
    }
}
