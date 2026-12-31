package com.yowpainter.modules.knowledge.domain.model;

import java.util.List;

/**
 * Correction d'un devoir.
 *
 * @param byAi true si un modele a regarde le travail ; false pour le controle automatique par mesures
 */
public record ExerciseReview(int score, String appreciation, String comprehension,
                             List<String> strengths, List<String> improvements, boolean byAi) {
}
