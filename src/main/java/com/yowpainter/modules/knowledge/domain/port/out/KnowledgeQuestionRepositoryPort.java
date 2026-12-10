package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeQuestion;
import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeQuestionRepositoryPort {
    KnowledgeQuestion save(KnowledgeQuestion question);
    Optional<KnowledgeQuestion> findById(UUID id);
    /** Du plus recent au plus ancien ; {@code status} null = toutes. */
    List<KnowledgeQuestion> findAll(QuestionStatus status);
    /** Les {@code limit} questions les plus recentes. */
    List<KnowledgeQuestion> findRecent(int limit);
    long countPending();
    long countAnsweredBy(UUID artistId);
    void delete(KnowledgeQuestion question);
}
