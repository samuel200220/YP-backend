package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ExerciseRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExerciseSupportTest {

    private static ExerciseRequest request(Exercise.Kind kind, String steps, List<String> colors, int minItems) {
        return ExerciseRequest.builder().kind(kind).title("Mon devoir").instructions(steps)
                .colors(colors).minItems(minItems).build();
    }

    @Test
    void unDevoirValideEstStockePuisRelu() {
        String json = ExerciseSupport.toStoredJson(request(Exercise.Kind.MIX,
                "Mélangez 2 parts de jaune.\n\nPeignez un rond.", List.of("Jaune de cadmium", "Bleu outremer"), 0));

        Exercise exercise = ExerciseSupport.fromStoredJson(json).orElseThrow();
        assertThat(exercise.kind()).isEqualTo(Exercise.Kind.MIX);
        assertThat(exercise.criteria()).containsExactly("Mélangez 2 parts de jaune.", "Peignez un rond.");
        assertThat(exercise.colors()).containsExactly("Jaune de cadmium", "Bleu outremer");
    }

    @Test
    void refuseLesDevoirsIncoherents() {
        assertThatThrownBy(() -> ExerciseSupport.toStoredJson(request(Exercise.Kind.DRAWING, "a\nb\nc\nd\ne", List.of(), 0)))
                .hasMessageContaining("1 a 4 etapes");
        assertThatThrownBy(() -> ExerciseSupport.toStoredJson(request(Exercise.Kind.DRAWING, "a", List.of("Rose bonbon"), 0)))
                .hasMessageContaining("Couleur inconnue");
        assertThatThrownBy(() -> ExerciseSupport.toStoredJson(request(Exercise.Kind.MIX, "a", List.of("Ocre jaune"), 0)))
                .hasMessageContaining("2 ou 3 pigments");
        assertThatThrownBy(() -> ExerciseSupport.toStoredJson(request(Exercise.Kind.LINE, "a", List.of(), 0)))
                .hasMessageContaining("au moins 1 trait");
    }

    @Test
    void unJsonIllisibleNeCassePasLaFiche() {
        assertThat(ExerciseSupport.fromStoredJson("pas du json")).isEmpty();
        assertThat(ExerciseSupport.fromStoredJson(null)).isEmpty();
    }
}
