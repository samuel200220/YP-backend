package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Fiche de connaissance : unite de savoir autonome qui repond a une question precise.
 */
@Entity
@Table(name = "knowledge_sheet", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeSheet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(nullable = false)
    private String title;

    /** La question a laquelle la fiche repond. */
    @Column(nullable = false, length = 500)
    private String question;

    @Column(columnDefinition = "TEXT")
    private String summary;

    /** Outil / medium principal (ex: "Peinture a l'huile"). */
    @Column(length = 120)
    private String tool;

    @Column(name = "reading_time_minutes")
    private Integer readingTimeMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private KnowledgeLevel level;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private KnowledgeCategory category;

    /** Identifiant de l'artiste auteur (app_user.id). */
    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "cover_image_url", length = 1000)
    private String coverImageUrl;

    @Column(name = "pigment_code", length = 40)
    private String pigmentCode;

    /** Devoir de la fiche (JSON), redige par le peintre. */
    @Column(name = "exercise_json", columnDefinition = "TEXT")
    private String exerciseJson;

    /** Couleurs hexadecimales separees par des virgules. */
    @Column(name = "swatch_colors")
    private String swatchColors;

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
    @OneToMany(mappedBy = "sheet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<KnowledgeSheetSection> sections = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "sheet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<KnowledgeSheetMedia> media = new ArrayList<>();

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "knowledge_sheet_tag",
            schema = "public",
            joinColumns = @JoinColumn(name = "sheet_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<KnowledgeTag> tags = new LinkedHashSet<>();

    /** Fiches liees declarees par l'auteur (index de fiches). */
    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "knowledge_sheet_relation",
            schema = "public",
            joinColumns = @JoinColumn(name = "sheet_id"),
            inverseJoinColumns = @JoinColumn(name = "related_sheet_id"))
    private Set<KnowledgeSheet> relatedSheets = new LinkedHashSet<>();

    public boolean isPublished() {
        return status == ContentStatus.PUBLISHED;
    }

    public void replaceSections(List<KnowledgeSheetSection> newSections) {
        sections.clear();
        int position = 0;
        for (KnowledgeSheetSection section : newSections) {
            section.setSheet(this);
            section.setPosition(position++);
            sections.add(section);
        }
    }

    public void replaceMedia(List<KnowledgeSheetMedia> newMedia) {
        media.clear();
        int position = 0;
        for (KnowledgeSheetMedia item : newMedia) {
            item.setSheet(this);
            item.setPosition(position++);
            media.add(item);
        }
    }
}
