package com.adamkaz7.medicalclinic.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateDoctorCommand(
        @NotNull Long userId,
        @NotBlank String specialization
) {
}
