package com.yowpainter.modules.knowledge.domain.model;

/**
 * Cycle de vie d'un contenu (fiche ou roadmap) :
 * DRAFT -> REVIEW -> PUBLISHED | REJECTED ; PUBLISHED -> ARCHIVED (par l'auteur).
 * Toute modification d'un contenu le renvoie en DRAFT.
 */
public enum ContentStatus {
    DRAFT,
    REVIEW,
    PUBLISHED,
    REJECTED,
    ARCHIVED
}
