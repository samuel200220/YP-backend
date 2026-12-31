package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeSheetJpaRepository extends JpaRepository<KnowledgeSheet, UUID>,
        JpaSpecificationExecutor<KnowledgeSheet> {

    Optional<KnowledgeSheet> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<KnowledgeSheet> findByAuthorIdOrderByUpdatedAtDesc(UUID authorId);

    List<KnowledgeSheet> findByStatusOrderBySubmittedAtAsc(ContentStatus status);

    @Query("select s from KnowledgeSheet s join s.relatedSheets r where r.id = :sheetId")
    List<KnowledgeSheet> findReferencing(@Param("sheetId") UUID sheetId);

    @Query("select s from KnowledgeSheet s where s.category.id = :categoryId and s.id <> :excludedId "
            + "and s.status = com.yowpainter.modules.knowledge.domain.model.ContentStatus.PUBLISHED "
            + "order by s.viewCount desc")
    List<KnowledgeSheet> findPublishedInCategory(@Param("categoryId") UUID categoryId,
                                                 @Param("excludedId") UUID excludedId,
                                                 Pageable pageable);

    long countByCategory_Id(UUID categoryId);

    @Query("select s.category.id, count(s) from KnowledgeSheet s "
            + "where s.status = com.yowpainter.modules.knowledge.domain.model.ContentStatus.PUBLISHED "
            + "group by s.category.id")
    List<Object[]> countPublishedGroupedByCategory();

    @Modifying
    @Query("update KnowledgeSheet s set s.viewCount = s.viewCount + 1 where s.id = :id")
    void incrementViewCount(@Param("id") UUID id);
}
