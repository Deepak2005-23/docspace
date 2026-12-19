package com.docspace.dto;

import com.docspace.entity.Permission;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ShareRequest(
        @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
        @NotNull(message = "Permission is required (VIEW or EDIT)") Permission permission) {
}
