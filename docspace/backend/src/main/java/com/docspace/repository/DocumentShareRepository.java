package com.docspace.repository;

import com.docspace.entity.DocumentShare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DocumentShareRepository extends JpaRepository<DocumentShare, Long> {

    Optional<DocumentShare> findByDocumentIdAndUserId(Long documentId, Long userId);

    @Query("select s from DocumentShare s join fetch s.user where s.document.id = :documentId")
    List<DocumentShare> findByDocumentId(@Param("documentId") Long documentId);

    @Query("""
            select s from DocumentShare s
            join fetch s.document d join fetch d.owner
            where s.user.id = :userId
            order by d.updatedAt desc
            """)
    List<DocumentShare> findSharedWithUser(@Param("userId") Long userId);

    @Query("""
            select s from DocumentShare s
            join fetch s.document d join fetch d.owner
            where s.user.id = :userId
              and lower(d.title) like lower(concat('%', :q, '%'))
            order by d.updatedAt desc
            """)
    List<DocumentShare> searchSharedWithUser(@Param("userId") Long userId, @Param("q") String q);

    void deleteByDocumentId(Long documentId);
}
