package com.docspace.dto;

import com.docspace.entity.DocumentShare;
import com.docspace.entity.Permission;

public record ShareResponse(Long userId, String name, String email, Permission permission) {
    public static ShareResponse from(DocumentShare s) {
        return new ShareResponse(s.getUser().getId(), s.getUser().getName(), s.getUser().getEmail(), s.getPermission());
    }
}
