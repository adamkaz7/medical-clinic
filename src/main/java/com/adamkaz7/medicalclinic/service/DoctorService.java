package com.adamkaz7.medicalclinic.service;

import com.adamkaz7.medicalclinic.command.CreateDoctorCommand;
import com.adamkaz7.medicalclinic.command.UpdateDoctorCommand;
import com.adamkaz7.medicalclinic.dto.DoctorDto;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorAlreadyExistsException;
import com.adamkaz7.medicalclinic.exception.doctor.DoctorNotFoundException;
import com.adamkaz7.medicalclinic.exception.facility.MedicalFacilityNotFoundException;
import com.adamkaz7.medicalclinic.exception.user.UserNotFoundException;
import com.adamkaz7.medicalclinic.mapper.DoctorMapper;
import com.adamkaz7.medicalclinic.model.Doctor;
import com.adamkaz7.medicalclinic.model.MedicalFacility;
import com.adamkaz7.medicalclinic.model.User;
import com.adamkaz7.medicalclinic.repository.DoctorRepository;
import com.adamkaz7.medicalclinic.repository.MedicalFacilityRepository;
import com.adamkaz7.medicalclinic.repository.UserRepository;
import com.adamkaz7.medicalclinic.validator.DoctorValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final DoctorMapper doctorMapper;
    private final MedicalFacilityRepository medicalFacilityRepository;
    private final UserRepository userRepository;

    @Transactional
    public DoctorDto addDoctor(CreateDoctorCommand command) {
        log.info("Creating doctor profile: userId={}", command.userId());
        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new UserNotFoundException(command.userId()));
        if (doctorRepository.existsByUser_Id(command.userId())) {
            throw new DoctorAlreadyExistsException(command.userId());
        }
        Doctor doctor = doctorMapper.toEntity(command);
        doctor.assignUser(user);
        doctor = doctorRepository.save(doctor);
        log.info("Doctor profile created: doctorId={}, userId={}", doctor.getId(), command.userId());
        return doctorMapper.toDto(doctor);
    }

    @Transactional(readOnly = true)
    public Page<DoctorDto> getAllDoctors(Pageable pageable) {
        return doctorRepository.findAll(pageable)
                .map(doctorMapper::toDto);
    }

    @Transactional
    public void assignDoctorToMedicalFacility(Long doctorId, Long facilityId) {
        log.info("Assigning doctor to medical facility: doctorId={}, facilityId={}",
                doctorId, facilityId);
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
        MedicalFacility facility = medicalFacilityRepository.findById(facilityId)
                .orElseThrow(() -> new MedicalFacilityNotFoundException(facilityId));
        boolean alreadyAssigned = medicalFacilityRepository
                .existsByIdAndDoctors_Id(facilityId, doctorId);
        DoctorValidator.validateMedicalFacilityAssignment(alreadyAssigned);
        facility.assignDoctor(doctor);
        medicalFacilityRepository.save(facility);
        log.info("Doctor assigned to medical facility: doctorId={}, facilityId={}",
                doctorId, facilityId);
    }

    @Transactional(readOnly = true)
    public DoctorDto getDoctorById(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
        return doctorMapper.toDto(doctor);
    }

    @Transactional
    public DoctorDto updateDoctorById(Long doctorId, UpdateDoctorCommand command) {
        log.info("Updating doctor profile: doctorId={}", doctorId);
        Doctor doctor = findDoctorById(doctorId);
        doctor.updateDoctor(command);
        doctor = doctorRepository.save(doctor);
        log.info("Doctor profile updated: doctorId={}", doctorId);
        return doctorMapper.toDto(doctor);
    }

    @Transactional
    public void deleteDoctor(Long doctorId) {
        log.info("Deleting doctor profile: doctorId={}", doctorId);
        Doctor doctor = findDoctorById(doctorId);
        doctorRepository.delete(doctor);
        log.info("Doctor profile deleted: doctorId={}", doctorId);
    }

    private Doctor findDoctorById(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }
}
