package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Etape ordonnee d'une roadmap, qui renvoie a une liste ordonnee de fiches.
 */
@Entity
@Table(name = "knowledge_roadmap_step", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeRoadmapStep {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roadmap_id", nullable = false)
    private KnowledgeRoadmap roadmap;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "knowledge_roadmap_step_sheet",
            schema = "public",
            joinColumns = @JoinColumn(name = "step_id"),
            inverseJoinColumns = @JoinColumn(name = "sheet_id"))
    @OrderColumn(name = "position")
    private List<KnowledgeSheet> sheets = new ArrayList<>();
}
