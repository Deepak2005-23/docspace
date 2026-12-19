package com.docspace.repository;

import com.docspace.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    @Query("""
            select d from Document d join fetch d.owner
            where d.owner.id = :userId
            order by d.updatedAt desc
            """)
    List<Document> findOwned(@Param("userId") Long userId);

    @Query("""
            select d from Document d join fetch d.owner
            where d.owner.id = :userId
              and lower(d.title) like lower(concat('%', :q, '%'))
            order by d.updatedAt desc
            """)
    List<Document> searchOwned(@Param("userId") Long userId, @Param("q") String q);
}
