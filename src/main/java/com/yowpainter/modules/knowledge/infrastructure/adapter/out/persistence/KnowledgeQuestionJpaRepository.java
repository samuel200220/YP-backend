package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface KnowledgeQuestionJpaRepository extends JpaRepository<KnowledgeQuestion, UUID> {

    List<KnowledgeQuestion> findAllByOrderByCreatedAtDesc();

    @Query("SELECT q FROM KnowledgeQuestion q WHERE q.answerText IS NULL AND q.sheetId IS NULL AND q.roadmapId IS NULL ORDER BY q.createdAt DESC")
    List<KnowledgeQuestion> findPending();

    @Query("SELECT q FROM KnowledgeQuestion q WHERE q.answerText IS NOT NULL OR q.sheetId IS NOT NULL OR q.roadmapId IS NOT NULL ORDER BY q.createdAt DESC")
    List<KnowledgeQuestion> findAnswered();

    @Query("SELECT COUNT(q) FROM KnowledgeQuestion q WHERE q.answerText IS NULL AND q.sheetId IS NULL AND q.roadmapId IS NULL")
    long countPending();

    @Query("SELECT COUNT(q) FROM KnowledgeQuestion q WHERE q.answeredBy = :artistId "
            + "AND (q.answerText IS NOT NULL OR q.sheetId IS NOT NULL OR q.roadmapId IS NOT NULL)")
    long countAnsweredBy(@Param("artistId") UUID artistId);
}
