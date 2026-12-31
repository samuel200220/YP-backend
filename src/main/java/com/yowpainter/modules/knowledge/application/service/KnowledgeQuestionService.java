package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeQuestion;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeQuestionRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionLinkRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireActiveArtist;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.trimToNull;

/**
 * Questions posees par les visiteurs anonymes. Les artistes y repondent en les reliant
 * a une de leurs fiches ou roadmaps.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeQuestionService {

    static final String DEFAULT_AUTHOR = "Visiteur anonyme";
    static final int MAX_PUBLIC_LIMIT = 50;

    private final KnowledgeQuestionRepositoryPort questionRepository;
    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeRoadmapRepositoryPort roadmapRepository;
    private final AuditLogService auditLogService;

    /** Public : aucune authentification requise. */
    @Transactional
    public QuestionResponse ask(QuestionRequest request) {
        KnowledgeQuestion question = questionRepository.save(KnowledgeQuestion.builder()
                .text(request.getText().trim())
                .authorName(trimToNull(request.getAuthorName()) != null ? request.getAuthorName().trim() : DEFAULT_AUTHOR)
                .build());
        return toResponse(question);
    }

    /** @param status null = toutes les questions, les plus recentes d'abord */
    @Transactional(readOnly = true)
    public List<QuestionResponse> list(QuestionStatus status) {
        return questionRepository.findAll(status).stream().map(this::toResponse).toList();
    }

    /**
     * Questions recentes affichees publiquement. Une reponse n'est exposee que si le contenu
     * lie est publie ; sinon la question apparait comme encore en attente.
     */
    @Transactional(readOnly = true)
    public List<QuestionResponse> listPublic(int limit) {
        int size = Math.min(Math.max(1, limit), MAX_PUBLIC_LIMIT);
        return questionRepository.findRecent(size).stream().map(this::toPublicResponse).toList();
    }

    /**
     * Repond a une question en la reliant a une fiche ou une roadmap de l'artiste
     * (quel que soit son statut : la reponse n'est visible qu'une fois le contenu publie).
     */
    @Transactional
    public QuestionResponse link(Artist artist, UUID questionId, QuestionLinkRequest request) {
        String answerText = trimToNull(request.getAnswerText()) == null ? null : request.getAnswerText().strip();
        long answers = Stream.of(answerText, request.getSheetId(), request.getRoadmapId())
                .filter(Objects::nonNull)
                .count();
        if (answers != 1) {
            throw new IllegalArgumentException("Indiquez une seule reponse : un texte, sheetId ou roadmapId");
        }
        requireActiveArtist(artist);
        KnowledgeQuestion question = requireQuestion(questionId);
        if (question.isAnswered()) {
            throw new KnowledgeWorkflowException("Cette question a deja recu une reponse");
        }
        if (answerText != null) {
            question.setAnswerText(answerText);
        } else if (request.getSheetId() != null) {
            KnowledgeSheet sheet = sheetRepository.findById(request.getSheetId())
                    .orElseThrow(() -> new IllegalArgumentException("Fiche introuvable : " + request.getSheetId()));
            if (!Objects.equals(sheet.getAuthorId(), artist.getId())) {
                throw new IllegalArgumentException("Cette fiche n'appartient pas a votre compte");
            }
            question.setSheetId(sheet.getId());
        } else {
            KnowledgeRoadmap roadmap = roadmapRepository.findById(request.getRoadmapId())
                    .orElseThrow(() -> new IllegalArgumentException("Roadmap introuvable : " + request.getRoadmapId()));
            if (!Objects.equals(roadmap.getAuthorId(), artist.getId())) {
                throw new IllegalArgumentException("Cette roadmap n'appartient pas a votre compte");
            }
            question.setRoadmapId(roadmap.getId());
        }
        question.setAnsweredBy(artist.getId());
        question.setAnsweredAt(LocalDateTime.now());
        return toResponse(questionRepository.save(question));
    }

    /** Admin : supprime une question abusive. */
    @Transactional
    public void delete(AppUser admin, UUID questionId) {
        KnowledgeQuestion question = requireQuestion(questionId);
        questionRepository.delete(question);
        auditLogService.record(admin, "KNOWLEDGE_QUESTION_DELETED", "KNOWLEDGE_QUESTION", questionId, question.getText());
    }

    private KnowledgeQuestion requireQuestion(UUID id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Question introuvable : " + id));
    }

    private QuestionResponse toPublicResponse(KnowledgeQuestion question) {
        KnowledgeSheet sheet = question.getSheetId() == null ? null
                : sheetRepository.findById(question.getSheetId()).filter(KnowledgeSheet::isPublished).orElse(null);
        KnowledgeRoadmap roadmap = question.getRoadmapId() == null ? null
                : roadmapRepository.findById(question.getRoadmapId()).filter(KnowledgeRoadmap::isPublished).orElse(null);
        boolean answered = question.getAnswerText() != null || sheet != null || roadmap != null;
        return QuestionResponse.builder()
                .id(question.getId())
                .text(question.getText())
                .authorName(question.getAuthorName())
                .status(answered ? QuestionStatus.ANSWERED : QuestionStatus.PENDING)
                .answerText(question.getAnswerText())
                .sheetId(sheet != null ? sheet.getId() : null)
                .sheetSlug(sheet != null ? sheet.getSlug() : null)
                .roadmapId(roadmap != null ? roadmap.getId() : null)
                .roadmapSlug(roadmap != null ? roadmap.getSlug() : null)
                .createdAt(question.getCreatedAt())
                .answeredAt(answered ? question.getAnsweredAt() : null)
                .build();
    }

    private QuestionResponse toResponse(KnowledgeQuestion question) {
        String sheetSlug = question.getSheetId() == null ? null
                : sheetRepository.findById(question.getSheetId()).map(KnowledgeSheet::getSlug).orElse(null);
        String roadmapSlug = question.getRoadmapId() == null ? null
                : roadmapRepository.findById(question.getRoadmapId()).map(KnowledgeRoadmap::getSlug).orElse(null);
        return QuestionResponse.builder()
                .id(question.getId())
                .text(question.getText())
                .authorName(question.getAuthorName())
                .status(question.getStatus())
                .answerText(question.getAnswerText())
                .sheetId(question.getSheetId())
                .sheetSlug(sheetSlug)
                .roadmapId(question.getRoadmapId())
                .roadmapSlug(roadmapSlug)
                .createdAt(question.getCreatedAt())
                .answeredAt(question.isAnswered() ? question.getAnsweredAt() : null)
                .build();
    }
}
