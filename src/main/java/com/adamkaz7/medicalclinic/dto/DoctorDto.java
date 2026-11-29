package com.adamkaz7.medicalclinic.dto;

import java.util.Set;

public record DoctorDto(
        Long id,
        String specialization,
        Set<MedicalFacilityDto> medicalFacilities,
        UserDto user
) {
}
