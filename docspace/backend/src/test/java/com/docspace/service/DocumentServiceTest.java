package com.docspace.service;

import com.docspace.dto.*;
import com.docspace.entity.Document;
import com.docspace.entity.DocumentShare;
import com.docspace.entity.Permission;
import com.docspace.entity.User;
import com.docspace.exception.ForbiddenException;
import com.docspace.exception.NotFoundException;
import com.docspace.repository.DocumentRepository;
import com.docspace.repository.DocumentShareRepository;
import com.docspace.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the business rules in DocumentService.
 * Repositories are mocked, so no database is needed.
 */
@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock private DocumentRepository documentRepository;
    @Mock private DocumentShareRepository shareRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private DocumentService service;

    private User deepak;   // owner
    private User ajay;     // someone the document is shared with
    private User stranger; // has no access
    private Document doc;

    @BeforeEach
    void setUp() {
        deepak = user(1L, "Deepak", "deepak@test.com");
        ajay = user(2L, "Ajay", "ajay@test.com");
        stranger = user(3L, "Stranger", "stranger@test.com");

        doc = new Document();
        doc.setId(10L);
        doc.setTitle("Java Notes");
        doc.setContent("{\"type\":\"doc\"}");
        doc.setOwner(deepak);
    }

    // ---------------------------------------------------------------- create

    @Test
    void create_savesDocumentOwnedByCurrentUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(deepak));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentResponse res = service.create(1L, new DocumentRequest("  Java Notes  ", "hello"));

        assertEquals("Java Notes", res.title());          // title is trimmed
        assertEquals("hello", res.content());
        assertEquals("OWNER", res.role());
        assertEquals(1L, res.ownerId());
    }

    @Test
    void create_withBlankTitle_usesDefaultTitle() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(deepak));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentResponse res = service.create(1L, new DocumentRequest("   ", null));

        assertEquals("Untitled document", res.title());
        assertNotNull(res.content()); // empty Tiptap doc is filled in
    }

    // ---------------------------------------------------------------- update

    @Test
    void update_byOwner_changesTitleAndContent() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentResponse res = service.update(1L, 10L, new DocumentRequest("New title", "new content"));

        assertEquals("New title", res.title());
        assertEquals("new content", res.content());
    }

    @Test
    void update_byUserWithEditPermission_isAllowed() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(shareRepository.findByDocumentIdAndUserId(10L, 2L))
                .thenReturn(Optional.of(new DocumentShare(doc, ajay, Permission.EDIT)));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentResponse res = service.update(2L, 10L, new DocumentRequest(null, "edited by Ajay"));

        assertEquals("edited by Ajay", res.content());
        assertEquals("EDIT", res.role());
    }

    @Test
    void update_byUserWithViewPermission_isForbidden() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(shareRepository.findByDocumentIdAndUserId(10L, 2L))
                .thenReturn(Optional.of(new DocumentShare(doc, ajay, Permission.VIEW)));

        assertThrows(ForbiddenException.class,
                () -> service.update(2L, 10L, new DocumentRequest(null, "hacked")));

        verify(documentRepository, never()).save(any());
        assertEquals("{\"type\":\"doc\"}", doc.getContent()); // unchanged
    }

    // ------------------------------------------------ unauthorized access

    @Test
    void get_byUserWithNoAccess_isForbidden() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(shareRepository.findByDocumentIdAndUserId(10L, 3L)).thenReturn(Optional.empty());

        assertThrows(ForbiddenException.class, () -> service.get(3L, 10L));
    }

    @Test
    void get_byUserWithViewPermission_returnsDocumentWithViewRole() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(shareRepository.findByDocumentIdAndUserId(10L, 2L))
                .thenReturn(Optional.of(new DocumentShare(doc, ajay, Permission.VIEW)));

        DocumentResponse res = service.get(2L, 10L);

        assertEquals("VIEW", res.role());
    }

    @Test
    void get_missingDocument_isNotFound() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(1L, 99L));
    }

    @Test
    void delete_byEditor_isForbidden() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));

        assertThrows(ForbiddenException.class, () -> service.delete(2L, 10L));

        verify(documentRepository, never()).delete(any());
    }

    // ----------------------------------------------------------------- share

    @Test
    void share_byOwner_savesShareForTargetUser() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(userRepository.findByEmailIgnoreCase("ajay@test.com")).thenReturn(Optional.of(ajay));
        when(shareRepository.findByDocumentIdAndUserId(10L, 2L)).thenReturn(Optional.empty());
        when(shareRepository.save(any(DocumentShare.class))).thenAnswer(inv -> inv.getArgument(0));

        ShareResponse res = service.share(1L, 10L, new ShareRequest("ajay@test.com", Permission.EDIT));

        assertEquals(2L, res.userId());
        assertEquals(Permission.EDIT, res.permission());
    }

    @Test
    void share_byNonOwner_isForbidden() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));

        assertThrows(ForbiddenException.class,
                () -> service.share(2L, 10L, new ShareRequest("stranger@test.com", Permission.VIEW)));

        verify(shareRepository, never()).save(any());
    }

    @Test
    void share_withUnknownEmail_isNotFound() {
        when(documentRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(userRepository.findByEmailIgnoreCase("nobody@test.com")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.share(1L, 10L, new ShareRequest("nobody@test.com", Permission.VIEW)));
    }

    // --------------------------------------------------------------- helpers

    private static User user(Long id, String name, String email) {
        User u = new User(name, email, "hash");
        u.setId(id);
        return u;
    }
}
