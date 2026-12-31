package com.yowpainter.modules.knowledge.domain.exception;

/**
 * Action interdite par les regles metier (ex: artiste non valide qui tente de publier).
 * Traduite en HTTP 403.
 */
public class KnowledgePermissionException extends RuntimeException {
    public KnowledgePermissionException(String message) {
        super(message);
    }
}
