package com.docspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used for create and update. For update, title/content both optional. */
public record DocumentRequest(
        @Size(max = 255, message = "Title too long") String title,
        String content) {
}
