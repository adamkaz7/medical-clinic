package com.adamkaz7.medicalclinic.exception.doctor;

import com.adamkaz7.medicalclinic.exception.MedicalClinicException;
import org.springframework.http.HttpStatus;

public class DoctorAlreadyExistsException extends MedicalClinicException {
    public DoctorAlreadyExistsException(Long userId) {
        super("User with id " + userId + " already has a doctor profile", HttpStatus.CONFLICT);
    }
}
