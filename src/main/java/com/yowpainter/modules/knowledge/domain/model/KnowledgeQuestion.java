package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Question posee par un visiteur (anonyme). Elle est repondue quand un artiste la relie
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
        return sheetId != null || roadmapId != null;
    }

    public QuestionStatus getStatus() {
        return isAnswered() ? QuestionStatus.ANSWERED : QuestionStatus.PENDING;
    }
}
