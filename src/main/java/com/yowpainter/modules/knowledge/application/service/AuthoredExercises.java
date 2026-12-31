package com.yowpainter.modules.knowledge.application.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.knowledge.domain.model.Exercise;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;

/** Devoirs rediges a l'avance, un par fiche (resources/atelier/devoirs.json, cle = slug). */
@Component
public class AuthoredExercises {

    private final Map<String, Exercise> exercises;

    public AuthoredExercises() {
        try (InputStream in = new ClassPathResource("atelier/devoirs.json").getInputStream()) {
            exercises = new ObjectMapper().readValue(in, new TypeReference<Map<String, Exercise>>() {
            });
        } catch (IOException ex) {
            throw new UncheckedIOException("Devoirs illisibles", ex);
        }
    }

    public Optional<Exercise> find(String slug) {
        return Optional.ofNullable(exercises.get(slug));
    }
}
