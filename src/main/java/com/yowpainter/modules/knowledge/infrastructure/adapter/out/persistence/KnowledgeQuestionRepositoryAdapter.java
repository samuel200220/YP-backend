package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeQuestion;
import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeQuestionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeQuestionRepositoryAdapter implements KnowledgeQuestionRepositoryPort {

    private final KnowledgeQuestionJpaRepository jpaRepository;

    @Override
    public KnowledgeQuestion save(KnowledgeQuestion question) {
        return jpaRepository.save(question);
    }

    @Override
    public Optional<KnowledgeQuestion> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<KnowledgeQuestion> findAll(QuestionStatus status) {
        if (status == null) {
            return jpaRepository.findAllByOrderByCreatedAtDesc();
        }
        return status == QuestionStatus.PENDING ? jpaRepository.findPending() : jpaRepository.findAnswered();
    }

    @Override
    public List<KnowledgeQuestion> findRecent(int limit) {
        return jpaRepository.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();
    }

    @Override
    public long countPending() {
        return jpaRepository.countPending();
    }

    @Override
    public long countAnsweredBy(UUID artistId) {
        return jpaRepository.countAnsweredBy(artistId);
    }

    @Override
    public void delete(KnowledgeQuestion question) {
        jpaRepository.delete(question);
    }
}
