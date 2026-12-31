package com.yowpainter.modules.knowledge.domain.exception;

/**
 * Transition de statut invalide pour un contenu (ex: soumettre une fiche deja publiee).
 * Traduite en HTTP 409.
 */
public class KnowledgeWorkflowException extends RuntimeException {
    public KnowledgeWorkflowException(String message) {
        super(message);
    }
}
