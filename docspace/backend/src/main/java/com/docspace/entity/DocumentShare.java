package com.docspace.entity;

import jakarta.persistence.*;

/** Maps to "document_shares". One row = one document shared with one user. */
@Entity
@Table(name = "document_shares",
        uniqueConstraints = @UniqueConstraint(columnNames = {"document_id", "user_id"}))
public class DocumentShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Permission permission;

    public DocumentShare() {
    }

    public DocumentShare(Document document, User user, Permission permission) {
        this.document = document;
        this.user = user;
        this.permission = permission;
    }

    public Long getId() { return id; }
    public Document getDocument() { return document; }
    public void setDocument(Document document) { this.document = document; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Permission getPermission() { return permission; }
    public void setPermission(Permission permission) { this.permission = permission; }
}
