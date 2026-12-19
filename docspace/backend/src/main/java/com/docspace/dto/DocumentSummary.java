package com.docspace.dto;

import com.docspace.entity.Document;

import java.time.LocalDateTime;

/** Light version for dashboard lists (no content). */
public record DocumentSummary(
        Long id,
        String title,
        String ownerName,
        String ownerEmail,
        String role,
        LocalDateTime updatedAt) {

    public static DocumentSummary from(Document d, String role) {
        return new DocumentSummary(d.getId(), d.getTitle(), d.getOwner().getName(),
                d.getOwner().getEmail(), role, d.getUpdatedAt());
    }
}
