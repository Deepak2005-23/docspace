package com.docspace.service;

import com.docspace.dto.*;
import com.docspace.entity.Document;
import com.docspace.entity.DocumentShare;
import com.docspace.entity.Permission;
import com.docspace.entity.User;
import com.docspace.exception.BadRequestException;
import com.docspace.exception.ForbiddenException;
import com.docspace.exception.NotFoundException;
import com.docspace.repository.DocumentRepository;
import com.docspace.repository.DocumentShareRepository;
import com.docspace.repository.UserRepository;
import com.docspace.util.TextToTiptapConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * All business rules live here. Every method receives the logged-in user's id
 * and checks permission on the BACKEND (frontend hiding buttons is not security).
 *
 * Rules:
 *   OWNER      -> read, edit, rename, delete, share
 *   EDIT share -> read, edit, rename
 *   VIEW share -> read only
 *   others     -> 403 Forbidden
 */
@Service
@Transactional
public class DocumentService {

    public static final String OWNER = "OWNER";
    private static final String EMPTY_DOC = "{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\"}]}";

    private final DocumentRepository documentRepository;
    private final DocumentShareRepository shareRepository;
    private final UserRepository userRepository;

    public DocumentService(DocumentRepository documentRepository,
                           DocumentShareRepository shareRepository,
                           UserRepository userRepository) {
        this.documentRepository = documentRepository;
        this.shareRepository = shareRepository;
        this.userRepository = userRepository;
    }

    // ---------------------------------------------------------------- create

    public DocumentResponse create(Long userId, DocumentRequest req) {
        User owner = getUser(userId);
        Document doc = new Document();
        doc.setTitle(cleanTitle(req.title()));
        doc.setContent(req.content() == null || req.content().isBlank() ? EMPTY_DOC : req.content());
        doc.setOwner(owner);
        return DocumentResponse.from(documentRepository.save(doc), OWNER);
    }

    // ------------------------------------------------------------------ list

    @Transactional(readOnly = true)
    public DocumentListResponse list(Long userId, String search) {
        String q = (search == null || search.isBlank()) ? null : search.trim();
        List<Document> ownedDocs = (q == null)
                ? documentRepository.findOwned(userId)
                : documentRepository.searchOwned(userId, q);
        List<DocumentShare> sharedDocs = (q == null)
                ? shareRepository.findSharedWithUser(userId)
                : shareRepository.searchSharedWithUser(userId, q);

        List<DocumentSummary> mine = ownedDocs.stream()
                .map(d -> DocumentSummary.from(d, OWNER))
                .toList();
        List<DocumentSummary> shared = sharedDocs.stream()
                .map(s -> DocumentSummary.from(s.getDocument(), s.getPermission().name()))
                .toList();
        return new DocumentListResponse(mine, shared);
    }

    // ------------------------------------------------------------------- get

    @Transactional(readOnly = true)
    public DocumentResponse get(Long userId, Long documentId) {
        Document doc = getDocument(documentId);
        String role = roleOf(doc, userId);
        if (role == null) {
            throw new ForbiddenException("You do not have access to this document");
        }
        return DocumentResponse.from(doc, role);
    }

    // ---------------------------------------------------------------- update

    public DocumentResponse update(Long userId, Long documentId, DocumentRequest req) {
        Document doc = getDocument(documentId);
        String role = requireEditAccess(doc, userId);
        if (req.title() != null) {
            doc.setTitle(cleanTitle(req.title()));
        }
        if (req.content() != null) {
            doc.setContent(req.content());
        }
        return DocumentResponse.from(documentRepository.save(doc), role);
    }

    public DocumentResponse rename(Long userId, Long documentId, RenameRequest req) {
        Document doc = getDocument(documentId);
        String role = requireEditAccess(doc, userId);
        doc.setTitle(cleanTitle(req.title()));
        return DocumentResponse.from(documentRepository.save(doc), role);
    }

    // ---------------------------------------------------------------- delete

    public void delete(Long userId, Long documentId) {
        Document doc = getDocument(documentId);
        requireOwner(doc, userId, "Only the owner can delete this document");
        shareRepository.deleteByDocumentId(documentId);
        documentRepository.delete(doc);
    }

    // ----------------------------------------------------------------- share

    public ShareResponse share(Long userId, Long documentId, ShareRequest req) {
        Document doc = getDocument(documentId);
        requireOwner(doc, userId, "Only the owner can share this document");

        User target = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new NotFoundException("No user registered with email " + req.email().trim()));
        if (target.getId().equals(userId)) {
            throw new BadRequestException("You already own this document");
        }

        // If already shared, just update the permission (no duplicate rows).
        DocumentShare share = shareRepository.findByDocumentIdAndUserId(documentId, target.getId())
                .orElseGet(() -> new DocumentShare(doc, target, req.permission()));
        share.setPermission(req.permission());
        return ShareResponse.from(shareRepository.save(share));
    }

    @Transactional(readOnly = true)
    public List<ShareResponse> listShares(Long userId, Long documentId) {
        Document doc = getDocument(documentId);
        requireOwner(doc, userId, "Only the owner can see who has access");
        return shareRepository.findByDocumentId(documentId).stream().map(ShareResponse::from).toList();
    }

    public void removeShare(Long userId, Long documentId, Long targetUserId) {
        Document doc = getDocument(documentId);
        requireOwner(doc, userId, "Only the owner can remove access");
        DocumentShare share = shareRepository.findByDocumentIdAndUserId(documentId, targetUserId)
                .orElseThrow(() -> new NotFoundException("This document is not shared with that user"));
        shareRepository.delete(share);
    }

    // ---------------------------------------------------------------- upload

    public DocumentResponse upload(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please choose a file");
        }
        String filename = file.getOriginalFilename() == null ? "Untitled" : file.getOriginalFilename();
        String lower = filename.toLowerCase(Locale.ROOT);
        boolean isMarkdown = lower.endsWith(".md") || lower.endsWith(".markdown");
        boolean isText = lower.endsWith(".txt");
        if (!isMarkdown && !isText) {
            throw new BadRequestException("Only .txt and .md files are supported");
        }

        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BadRequestException("Could not read the file");
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1); // strip BOM
        }

        String content = isMarkdown
                ? TextToTiptapConverter.fromMarkdown(text)
                : TextToTiptapConverter.fromPlainText(text);
        String title = filename.contains(".") ? filename.substring(0, filename.lastIndexOf('.')) : filename;

        Document doc = new Document();
        doc.setTitle(cleanTitle(title));
        doc.setContent(content);
        doc.setOwner(getUser(userId));
        return DocumentResponse.from(documentRepository.save(doc), OWNER);
    }

    // --------------------------------------------------------------- helpers

    private Document getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Document not found"));
    }

    private User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    /** Returns OWNER, EDIT, VIEW, or null when the user has no access. */
    private String roleOf(Document doc, Long userId) {
        if (doc.getOwner().getId().equals(userId)) {
            return OWNER;
        }
        return shareRepository.findByDocumentIdAndUserId(doc.getId(), userId)
                .map(s -> s.getPermission().name())
                .orElse(null);
    }

    private String requireEditAccess(Document doc, Long userId) {
        String role = roleOf(doc, userId);
        if (role == null) {
            throw new ForbiddenException("You do not have access to this document");
        }
        if (Permission.VIEW.name().equals(role)) {
            throw new ForbiddenException("You have view-only access to this document");
        }
        return role;
    }

    private void requireOwner(Document doc, Long userId, String message) {
        if (!doc.getOwner().getId().equals(userId)) {
            // Distinguish "no access at all" from "has access but not owner" is unnecessary; both are 403.
            throw new ForbiddenException(message);
        }
    }

    private String cleanTitle(String title) {
        return (title == null || title.isBlank()) ? "Untitled document" : title.trim();
    }
}
