package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgePermissionException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeQuestionServiceTest {

    @Mock private KnowledgeQuestionRepositoryPort questionRepository;
    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @Mock private AuditLogService auditLogService;

    private KnowledgeQuestionService service;
    private Artist artist;

    @BeforeEach
    void setUp() {
        service = new KnowledgeQuestionService(questionRepository, sheetRepository, roadmapRepository, auditLogService);
        artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setStatus("ACTIVE");
        lenient().when(questionRepository.save(any(KnowledgeQuestion.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void anonymousVisitorQuestionIsStoredPendingWithDefaultAuthorName() {
        QuestionRequest request = new QuestionRequest();
        request.setText("  Comment diluer la gouache ?  ");

        QuestionResponse response = service.ask(request);

        assertThat(response.getText()).isEqualTo("Comment diluer la gouache ?");
        assertThat(response.getAuthorName()).isEqualTo("Visiteur anonyme");
        assertThat(response.getStatus()).isEqualTo(QuestionStatus.PENDING);
        assertThat(response.getSheetId()).isNull();
    }

    @Test
    void visitorNameIsKeptWhenProvided() {
        QuestionRequest request = new QuestionRequest();
        request.setText("Quel pinceau ?");
        request.setAuthorName(" Paul ");

        assertThat(service.ask(request).getAuthorName()).isEqualTo("Paul");
    }

    @Test
    void artistAnswersByLinkingOneOfTheirSheets() {
        KnowledgeQuestion question = pending();
        KnowledgeSheet sheet = KnowledgeSheet.builder().id(UUID.randomUUID()).slug("gouache")
                .authorId(artist.getId()).build();
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setSheetId(sheet.getId());

        QuestionResponse response = service.link(artist, question.getId(), request);

        assertThat(response.getStatus()).isEqualTo(QuestionStatus.ANSWERED);
        assertThat(response.getSheetSlug()).isEqualTo("gouache");
        assertThat(response.getAnsweredAt()).isNotNull();
        assertThat(question.getAnsweredBy()).isEqualTo(artist.getId());
    }

    @Test
    void artistAnswersByLinkingOneOfTheirRoadmaps() {
        KnowledgeQuestion question = pending();
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder().id(UUID.randomUUID()).slug("parcours")
                .authorId(artist.getId()).build();
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setRoadmapId(roadmap.getId());

        QuestionResponse response = service.link(artist, question.getId(), request);

        assertThat(response.getRoadmapSlug()).isEqualTo("parcours");
        assertThat(response.getSheetId()).isNull();
    }

    @Test
    void artistAnswersWithAText() {
        KnowledgeQuestion question = pending();
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setAnswerText("  Oui, en couches fines.  ");

        QuestionResponse response = service.link(artist, question.getId(), request);

        assertThat(response.getStatus()).isEqualTo(QuestionStatus.ANSWERED);
        assertThat(response.getAnswerText()).isEqualTo("Oui, en couches fines.");
        assertThat(question.getAnsweredBy()).isEqualTo(artist.getId());
    }

    @Test
    void linkRequiresExactlyOneTarget() {
        QuestionLinkRequest none = new QuestionLinkRequest();
        QuestionLinkRequest both = new QuestionLinkRequest();
        both.setSheetId(UUID.randomUUID());
        both.setRoadmapId(UUID.randomUUID());

        assertThatThrownBy(() -> service.link(artist, UUID.randomUUID(), none))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.link(artist, UUID.randomUUID(), both))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void artistCannotAnswerWithSomeoneElsesSheet() {
        KnowledgeQuestion question = pending();
        KnowledgeSheet foreign = KnowledgeSheet.builder().id(UUID.randomUUID()).authorId(UUID.randomUUID()).build();
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(sheetRepository.findById(foreign.getId())).thenReturn(Optional.of(foreign));
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setSheetId(foreign.getId());

        assertThatThrownBy(() -> service.link(artist, question.getId(), request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("n'appartient pas");
        verify(questionRepository, never()).save(question);
    }

    @Test
    void anAnsweredQuestionCannotBeAnsweredAgain() {
        KnowledgeQuestion question = pending();
        question.setSheetId(UUID.randomUUID());
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setRoadmapId(UUID.randomUUID());

        assertThatThrownBy(() -> service.link(artist, question.getId(), request))
                .isInstanceOf(KnowledgeWorkflowException.class);
    }

    @Test
    void onlyActiveArtistsCanAnswer() {
        artist.setStatus("PENDING");
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setSheetId(UUID.randomUUID());

        assertThatThrownBy(() -> service.link(artist, UUID.randomUUID(), request))
                .isInstanceOf(KnowledgePermissionException.class);
    }

    @Test
    void unknownQuestionIsReportedAsNotFound() {
        UUID id = UUID.randomUUID();
        when(questionRepository.findById(id)).thenReturn(Optional.empty());
        QuestionLinkRequest request = new QuestionLinkRequest();
        request.setSheetId(UUID.randomUUID());

        assertThatThrownBy(() -> service.link(artist, id, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    void questionWhoseLinkedContentWasDeletedIsPendingAgain() {
        // ON DELETE SET NULL remet sheet_id a null : le statut est deduit des liens.
        KnowledgeQuestion question = pending();
        question.setAnsweredAt(java.time.LocalDateTime.now());
        when(questionRepository.findAll(null)).thenReturn(List.of(question));

        QuestionResponse response = service.list(null).get(0);

        assertThat(response.getStatus()).isEqualTo(QuestionStatus.PENDING);
        assertThat(response.getAnsweredAt()).isNull();
    }

    @Test
    void publicListShowsAnswersOnlyForPublishedContentAndCapsTheLimit() {
        KnowledgeSheet published = KnowledgeSheet.builder().id(UUID.randomUUID()).slug("gouache")
                .status(com.yowpainter.modules.knowledge.domain.model.ContentStatus.PUBLISHED).build();
        KnowledgeSheet draft = KnowledgeSheet.builder().id(UUID.randomUUID()).slug("brouillon")
                .status(com.yowpainter.modules.knowledge.domain.model.ContentStatus.DRAFT).build();
        KnowledgeQuestion answered = pending();
        answered.setSheetId(published.getId());
        KnowledgeQuestion answeredByDraft = pending();
        answeredByDraft.setSheetId(draft.getId());
        KnowledgeQuestion open = pending();
        when(questionRepository.findRecent(50)).thenReturn(List.of(answered, answeredByDraft, open));
        when(sheetRepository.findById(published.getId())).thenReturn(Optional.of(published));
        when(sheetRepository.findById(draft.getId())).thenReturn(Optional.of(draft));

        List<QuestionResponse> responses = service.listPublic(5000);

        assertThat(responses).extracting(QuestionResponse::getStatus)
                .containsExactly(QuestionStatus.ANSWERED, QuestionStatus.PENDING, QuestionStatus.PENDING);
        assertThat(responses.get(0).getSheetSlug()).isEqualTo("gouache");
        assertThat(responses.get(1).getSheetSlug()).isNull();
        assertThat(responses.get(1).getSheetId()).isNull();
        verify(questionRepository).findRecent(50);
    }

    @Test
    void publicListLimitHasAMinimumOfOne() {
        when(questionRepository.findRecent(1)).thenReturn(List.of());

        assertThat(service.listPublic(-3)).isEmpty();
        verify(questionRepository).findRecent(1);
    }

    @Test
    void adminDeletionIsAudited() {
        KnowledgeQuestion question = pending();
        AppUser admin = AppUser.builder().id(UUID.randomUUID()).build();
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));

        service.delete(admin, question.getId());

        verify(questionRepository).delete(question);
        verify(auditLogService).record(admin, "KNOWLEDGE_QUESTION_DELETED", "KNOWLEDGE_QUESTION",
                question.getId(), question.getText());
    }

    private KnowledgeQuestion pending() {
        return KnowledgeQuestion.builder().id(UUID.randomUUID()).text("Comment diluer la gouache ?")
                .authorName("Paul").build();
    }
}
