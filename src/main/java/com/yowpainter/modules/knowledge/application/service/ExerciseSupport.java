package com.yowpainter.modules.knowledge.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ExerciseRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Validation et stockage (JSON) des devoirs rediges par les peintres. */
final class ExerciseSupport {

    /** Pigments du melangeur de l'atelier ; les noms doivent correspondre exactement. */
    static final Set<String> PIGMENTS = Set.of("Blanc de titane", "Jaune de cadmium", "Ocre jaune", "Rouge de cadmium",
            "Alizarine cramoisie", "Terre de Sienne brûlée", "Bleu outremer", "Bleu de Prusse", "Vert émeraude", "Noir d’ivoire");

    private static final int MAX_STEPS = 4;
    private static final int MAX_STEP_LENGTH = 140;
    private static final ObjectMapper JSON = new ObjectMapper();

    private ExerciseSupport() {
    }

    /** @return le devoir valide, serialise pour la base */
    static String toStoredJson(ExerciseRequest request) {
        List<String> steps = Arrays.stream(request.getInstructions().split("\\R"))
                .map(String::strip).filter(line -> !line.isEmpty()).toList();
        if (steps.isEmpty() || steps.size() > MAX_STEPS) {
            throw new IllegalArgumentException("Le devoir doit comporter de 1 a " + MAX_STEPS + " etapes courtes (une par ligne)");
        }
        if (steps.stream().anyMatch(step -> step.length() > MAX_STEP_LENGTH)) {
            throw new IllegalArgumentException("Chaque etape du devoir doit tenir en " + MAX_STEP_LENGTH + " caracteres");
        }
        List<String> colors = request.getColors() == null ? List.of()
                : request.getColors().stream().map(String::strip).filter(c -> !c.isEmpty()).distinct().toList();
        if (!PIGMENTS.containsAll(colors)) {
            throw new IllegalArgumentException("Couleur inconnue : choisissez-les parmi les pigments du melangeur");
        }
        if (colors.size() > 4) {
            throw new IllegalArgumentException("Un devoir utilise 4 couleurs au maximum");
        }
        if (request.getKind() == Exercise.Kind.MIX && (colors.size() < 2 || colors.size() > 3)) {
            throw new IllegalArgumentException("Un devoir de melange demande 2 ou 3 pigments");
        }
        if (request.getKind() == Exercise.Kind.LINE && request.getMinItems() < 1) {
            throw new IllegalArgumentException("Un devoir de traits demande au moins 1 trait");
        }
        Exercise exercise = new Exercise(request.getKind(), request.getTitle().strip(), String.join("\n", steps),
                steps, colors, request.getKind() == Exercise.Kind.LINE ? request.getMinItems() : 0);
        try {
            return JSON.writeValueAsString(exercise);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static Optional<Exercise> fromStoredJson(String json) {
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(JSON.readValue(json, Exercise.class));
        } catch (JsonProcessingException ex) {
            return Optional.empty();
        }
    }
}
