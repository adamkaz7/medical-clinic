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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    @Transactional
    public UserDto addUser(CreateUserCommand command) {
        log.info("Creating user account");
        if (userRepository.existsByEmail(command.email())) {
            throw new UserAlreadyExistsException(command.email());
        }
        User user = userMapper.toEntity(command);
        user = userRepository.save(user);
        log.info("User account created: userId={}", user.getId());
        return userMapper.toDto(user);
    }

    public UserDto getUserById(Long userId) {
        User user = findUserById(userId);
        return userMapper.toDto(user);
    }

    @Transactional
    public void deleteUserById(Long userId) {
        log.info("Deleting user account: userId={}", userId);
        User user = findUserById(userId);
        if (patientRepository.existsByUser_Id(userId)) {
            throw new UserValidationException("Cannot delete user assigned to a patient");
        }
        if (doctorRepository.existsByUser_Id(userId)) {
            throw new UserValidationException("Cannot delete user assigned to a doctor");
        }
        userRepository.delete(user);
        log.info("User account deleted: userId={}", userId);
    }

    @Transactional
    public void changeUserPassword(Long userId, String newPassword) {
        log.info("Changing user password: userId={}", userId);
        User user = findUserById(userId);
        user.changePassword(newPassword);
        userRepository.save(user);
        log.info("User password changed: userId={}", userId);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
