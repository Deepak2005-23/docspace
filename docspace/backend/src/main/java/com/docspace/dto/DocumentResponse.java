package com.docspace.dto;

import com.docspace.entity.Document;

import java.time.LocalDateTime;

/** Full document. role = OWNER | EDIT | VIEW (what the current user can do). */
public record DocumentResponse(
        Long id,
        String title,
        String content,
        Long ownerId,
        String ownerName,
        String ownerEmail,
        String role,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static DocumentResponse from(Document d, String role) {
        return new DocumentResponse(d.getId(), d.getTitle(), d.getContent(),
                d.getOwner().getId(), d.getOwner().getName(), d.getOwner().getEmail(),
                role, d.getCreatedAt(), d.getUpdatedAt());
    }
}
