package com.yowpainter.modules.knowledge.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "knowledge_sheet_section", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeSheetSection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sheet_id", nullable = false)
    private KnowledgeSheet sheet;

    @Column(nullable = false)
    private int position;

    @Column(length = 80)
    private String label;

    @Column(nullable = false)
    private String title;

    /** Paragraphes separes par une ligne vide. */
    @Column(columnDefinition = "TEXT")
    private String body;
}
