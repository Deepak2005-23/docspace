package com.docspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameRequest(
        @NotBlank(message = "Title is required") @Size(max = 255, message = "Title too long") String title) {
}
