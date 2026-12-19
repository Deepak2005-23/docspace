package com.docspace.controller;

import com.docspace.config.AuthenticatedUser;
import com.docspace.dto.*;
import com.docspace.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                   @Valid @RequestBody DocumentRequest req) {
        return documentService.create(user.id(), req);
    }

    /** GET /api/documents?q=java  -> { mine: [...], shared: [...] } */
    @GetMapping
    public DocumentListResponse list(@AuthenticationPrincipal AuthenticatedUser user,
                                     @RequestParam(required = false) String q) {
        return documentService.list(user.id(), q);
    }

    @GetMapping("/{id}")
    public DocumentResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return documentService.get(user.id(), id);
    }

    @PutMapping("/{id}")
    public DocumentResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                   @Valid @RequestBody DocumentRequest req) {
        return documentService.update(user.id(), id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        documentService.delete(user.id(), id);
    }

    @PutMapping("/{id}/rename")
    public DocumentResponse rename(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                   @Valid @RequestBody RenameRequest req) {
        return documentService.rename(user.id(), id, req);
    }

    @PostMapping("/{id}/share")
    public ShareResponse share(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @Valid @RequestBody ShareRequest req) {
        return documentService.share(user.id(), id, req);
    }

    @GetMapping("/{id}/shares")
    public List<ShareResponse> shares(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return documentService.listShares(user.id(), id);
    }

    @DeleteMapping("/{id}/share/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeShare(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                            @PathVariable Long userId) {
        documentService.removeShare(user.id(), id, userId);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@AuthenticationPrincipal AuthenticatedUser user,
                                   @RequestParam("file") MultipartFile file) {
        return documentService.upload(user.id(), file);
    }
}
