package com.yowpainter.modules.knowledge.domain.model;

import java.util.List;

/**
 * Devoir pratique tire d'une fiche.
 *
 * @param kind     nature du travail demande
 * @param colors   pigments a melanger, avec leurs noms dans le melangeur (devoir MIX uniquement)
 * @param minItems nombre de traits attendus (devoir LINE uniquement)
 */
public record Exercise(Kind kind, String title, String instructions, List<String> criteria,
                       List<String> colors, int minItems) {

    public enum Kind { DRAWING, LINE, MIX }
}
