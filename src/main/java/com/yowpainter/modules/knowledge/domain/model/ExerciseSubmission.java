package com.yowpainter.modules.knowledge.domain.model;

import java.util.List;

/**
 * Travail rendu : la toile en PNG et, pour un melange, les pigments doses dans le melangeur.
 */
public record ExerciseSubmission(byte[] canvasPng, List<Pigment> pigments, String mixedColor) {

    public record Pigment(String name, int parts) {
    }
}
