package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import com.yowpainter.modules.knowledge.domain.port.out.ExerciseTutorPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Devoir d'une fiche publiee et correction. Le devoir est garde cote serveur : le navigateur
 * n'envoie que le travail, jamais la consigne ni les criteres.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExerciseService {

    static final int MAX_AI_REVIEWS_PER_HOUR = 10;
    private static final int MAX_SHEET_CHARS = 6000;

    private final KnowledgeSheetService sheetService;
    private final List<ExerciseTutorPort> tutors;
    private final AuthoredExercises authoredExercises;
    private final BasicExerciseTutor basicTutor;

    private final Map<String, Exercise> exercises = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> aiReviews = new ConcurrentHashMap<>();

    public Exercise exerciseFor(String slug) {
        SheetResponse sheet = sheetService.getPublishedBySlug(slug, false);
        // Le devoir redige pour la fiche passe avant ; l'IA ne propose que pour les nouvelles fiches.
        Optional<Exercise> authored = authoredExercises.find(slug);
        if (authored.isPresent()) {
            return authored.get();
        }
        Optional<ExerciseTutorPort> tutor = availableTutor();
        String key = slug + "@" + sheet.getUpdatedAt();
        Exercise cached = exercises.get(key);
        if (cached != null) {
            return cached;
        }
        if (tutor.isPresent()) {
            try {
                Exercise proposed = tutor.get().propose(describe(sheet));
                exercises.put(key, proposed);
                return proposed;
            } catch (RuntimeException ex) {
                // Non mis en cache : on reessaiera l'IA a la prochaine demande.
                log.warn("Devoir IA indisponible pour {} : {}", slug, ex.getMessage());
            }
        }
        String category = sheet.getCategory() == null ? null : sheet.getCategory().getSlug();
        Exercise basic = basicTutor.propose(slug, sheet.getTitle(), category);
        if (tutor.isEmpty()) {
            exercises.put(key, basic);
        }
        return basic;
    }

    /** @param client identifiant de l'appelant, pour limiter les appels payants a l'IA */
    public ExerciseReview review(String slug, ExerciseSubmission submission, String client) {
        Exercise exercise = exerciseFor(slug);
        Optional<ExerciseTutorPort> tutor = availableTutor();
        if (tutor.isPresent() && allowAiReview(client)) {
            try {
                return tutor.get().review(describe(sheetService.getPublishedBySlug(slug, false)), exercise, submission);
            } catch (RuntimeException ex) {
                log.warn("Correction IA indisponible pour {} : {}", slug, ex.getMessage());
            }
        }
        return basicTutor.review(exercise, submission);
    }

    private Optional<ExerciseTutorPort> availableTutor() {
        return tutors.stream().filter(ExerciseTutorPort::isAvailable).findFirst();
    }

    private synchronized boolean allowAiReview(String client) {
        Instant now = Instant.now();
        Deque<Instant> calls = aiReviews.computeIfAbsent(client, k -> new ArrayDeque<>());
        while (!calls.isEmpty() && calls.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) {
            calls.pollFirst();
        }
        if (calls.size() >= MAX_AI_REVIEWS_PER_HOUR) {
            return false;
        }
        calls.addLast(now);
        return true;
    }

    private String describe(SheetResponse sheet) {
        StringBuilder text = new StringBuilder(sheet.getTitle()).append("\n").append(sheet.getQuestion());
        if (sheet.getSummary() != null) {
            text.append("\n").append(sheet.getSummary());
        }
        if (sheet.getSections() != null) {
            sheet.getSections().forEach(section -> text.append("\n## ").append(section.getTitle()).append("\n")
                    .append(String.join("\n", section.getParagraphs())));
        }
        return text.length() > MAX_SHEET_CHARS ? text.substring(0, MAX_SHEET_CHARS) : text.toString();
    }
}
