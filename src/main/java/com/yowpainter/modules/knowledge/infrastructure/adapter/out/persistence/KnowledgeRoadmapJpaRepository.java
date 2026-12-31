package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeRoadmapJpaRepository extends JpaRepository<KnowledgeRoadmap, UUID>,
        JpaSpecificationExecutor<KnowledgeRoadmap> {

    Optional<KnowledgeRoadmap> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<KnowledgeRoadmap> findByAuthorIdOrderByUpdatedAtDesc(UUID authorId);

    List<KnowledgeRoadmap> findByStatusOrderBySubmittedAtAsc(ContentStatus status);

    @Query("select distinct r from KnowledgeRoadmap r join r.steps st join st.sheets s "
            + "where s.id = :sheetId "
            + "and r.status = com.yowpainter.modules.knowledge.domain.model.ContentStatus.PUBLISHED")
    List<KnowledgeRoadmap> findPublishedContainingSheet(@Param("sheetId") UUID sheetId);

    @Modifying
    @Query("update KnowledgeRoadmap r set r.viewCount = r.viewCount + 1 where r.id = :id")
    void incrementViewCount(@Param("id") UUID id);
}
