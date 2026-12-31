package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Question posee par un visiteur (anonyme). Un artiste y repond par un texte, ou en la reliant
 * a une fiche ou a une roadmap ; si ce contenu est supprime, elle redevient en attente
 * (cle etrangere ON DELETE SET NULL).
 */
@Entity
@Table(name = "knowledge_question", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "question_text", nullable = false, length = 500)
    private String text;

    @Column(name = "author_name", length = 100)
    private String authorName;

    /** Reponse redigee directement par un peintre, sans fiche ni roadmap. */
    @Column(name = "answer_text", length = 2000)
    private String answerText;

    @Column(name = "sheet_id")
    private UUID sheetId;

    @Column(name = "roadmap_id")
    private UUID roadmapId;

    @Column(name = "answered_by")
    private UUID answeredBy;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public boolean isAnswered() {
        return answerText != null || sheetId != null || roadmapId != null;
    }

    public QuestionStatus getStatus() {
        return isAnswered() ? QuestionStatus.ANSWERED : QuestionStatus.PENDING;
    }
}
