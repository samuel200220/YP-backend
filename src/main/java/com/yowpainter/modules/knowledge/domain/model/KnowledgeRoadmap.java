package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Parcours d'apprentissage : suite ordonnee d'etapes renvoyant a des fiches.
 */
@Entity
@Table(name = "knowledge_roadmap", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeRoadmap {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String summary;

    /** Public vise (ex: "Debutant curieux"). */
    @Column(length = 120)
    private String audience;

    /** Duree indicative en texte libre (ex: "4 semaines"). */
    @Column(name = "duration_label", length = 60)
    private String durationLabel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private KnowledgeLevel level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private KnowledgeCategory category;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    /** Exercice final du parcours (JSON). */
    @Column(name = "exercise_json", columnDefinition = "TEXT")
    private String exerciseJson;

    @Column(name = "cover_image_url", length = 1000)
    private String coverImageUrl;

    @Builder.Default
    @Column(name = "view_count", nullable = false)
    private long viewCount = 0L;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "roadmap", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<KnowledgeRoadmapStep> steps = new ArrayList<>();

    public boolean isPublished() {
        return status == ContentStatus.PUBLISHED;
    }

    public void replaceSteps(List<KnowledgeRoadmapStep> newSteps) {
        steps.clear();
        int position = 0;
        for (KnowledgeRoadmapStep step : newSteps) {
            step.setRoadmap(this);
            step.setPosition(position++);
            steps.add(step);
        }
    }

    /** Nombre de references vers des fiches, toutes etapes confondues. */
    public int countSheetReferences() {
        return steps.stream().mapToInt(step -> step.getSheets().size()).sum();
    }
}
