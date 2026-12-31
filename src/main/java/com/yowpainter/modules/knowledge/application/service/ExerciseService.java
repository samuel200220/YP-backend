package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import com.yowpainter.modules.knowledge.domain.port.out.ExerciseTutorPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Devoir d'une fiche, exercice final d'une roadmap, et correction. Le devoir reste cote serveur :
 * le navigateur n'envoie que le travail, jamais la consigne ni les criteres.
 * <p>Ordre de priorite : devoir redige par le peintre, devoir redige a l'avance (devoirs.json),
 * proposition de l'IA, devoir generique.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExerciseService {

    static final int MAX_AI_REVIEWS_PER_HOUR = 10;
    private static final int MAX_CONTENT_CHARS = 6000;
    private static final String ROADMAP_KEY = "roadmap:";

    private final KnowledgeSheetService sheetService;
    private final KnowledgeRoadmapService roadmapService;
    private final List<ExerciseTutorPort> tutors;
    private final AuthoredExercises authoredExercises;
    private final BasicExerciseTutor basicTutor;

    private final Map<String, Exercise> exercises = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> aiReviews = new ConcurrentHashMap<>();

    public Exercise exerciseFor(String slug) {
        SheetResponse sheet = sheetService.getPublishedBySlug(slug, false);
        if (sheet.getExercise() != null) {
            return sheet.getExercise();
        }
        Optional<Exercise> authored = authoredExercises.find(slug);
        if (authored.isPresent()) {
            return authored.get();
        }
        String category = sheet.getCategory() == null ? null : sheet.getCategory().getSlug();
        return proposed(slug + "@" + sheet.getUpdatedAt(), describe(sheet),
                () -> basicTutor.propose(slug, sheet.getTitle(), category));
    }

    public Exercise finalExerciseFor(String slug) {
        RoadmapResponse roadmap = roadmapService.getPublishedBySlug(slug, false);
        if (roadmap.getExercise() != null) {
            return roadmap.getExercise();
        }
        Optional<Exercise> authored = authoredExercises.find(ROADMAP_KEY + slug);
        if (authored.isPresent()) {
            return authored.get();
        }
        return proposed(ROADMAP_KEY + slug + "@" + roadmap.getUpdatedAt(), describe(roadmap), () -> compose(roadmap));
    }

    /** @param client identifiant de l'appelant, pour limiter les appels payants a l'IA */
    public ExerciseReview review(String slug, ExerciseSubmission submission, String client) {
        return review(exerciseFor(slug), describe(sheetService.getPublishedBySlug(slug, false)), submission, client);
    }

    public ExerciseReview reviewFinal(String slug, ExerciseSubmission submission, String client) {
        return review(finalExerciseFor(slug), describe(roadmapService.getPublishedBySlug(slug, false)), submission, client);
    }

    private ExerciseReview review(Exercise exercise, String content, ExerciseSubmission submission, String client) {
        Optional<ExerciseTutorPort> tutor = availableTutor();
        if (tutor.isPresent() && allowAiReview(client)) {
            try {
                return tutor.get().review(content, exercise, submission);
            } catch (RuntimeException ex) {
                log.warn("Correction IA indisponible : {}", ex.getMessage());
            }
        }
        return basicTutor.review(exercise, submission);
    }

    private Exercise proposed(String cacheKey, String content, java.util.function.Supplier<Exercise> fallback) {
        Exercise cached = exercises.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        Optional<ExerciseTutorPort> tutor = availableTutor();
        if (tutor.isPresent()) {
            try {
                Exercise proposed = tutor.get().propose(content);
                exercises.put(cacheKey, proposed);
                return proposed;
            } catch (RuntimeException ex) {
                // Non mis en cache : on reessaiera l'IA a la prochaine demande.
                log.warn("Devoir IA indisponible : {}", ex.getMessage());
                return fallback.get();
            }
        }
        Exercise basic = fallback.get();
        exercises.put(cacheKey, basic);
        return basic;
    }

    /** Exercice final sans devoir redige : une etude qui reprend les couleurs des fiches du parcours. */
    private Exercise compose(RoadmapResponse roadmap) {
        LinkedHashSet<String> colors = new LinkedHashSet<>();
        for (var step : roadmap.getSteps()) {
            for (SheetResponse sheet : step.getSheets()) {
                Exercise exercise = sheet.getExercise() != null ? sheet.getExercise()
                        : authoredExercises.find(sheet.getSlug()).orElse(null);
                if (exercise != null) {
                    colors.addAll(exercise.colors());
                }
            }
        }
        List<String> picked = new ArrayList<>(colors.stream().filter(c -> !c.startsWith("Blanc")).limit(3).toList());
        return new Exercise(Exercise.Kind.DRAWING, "Exercice final",
                "Dessinez une petite étude qui réunit ce que vous avez appris dans ce parcours.\n"
                        + (picked.isEmpty() ? "Utilisez au moins deux couleurs." : "Utilisez les couleurs indiquées."),
                List.of("Une étude qui réunit les notions du parcours"), picked, 0);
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
        return cut(text);
    }

    private String describe(RoadmapResponse roadmap) {
        StringBuilder text = new StringBuilder("Parcours : ").append(roadmap.getTitle());
        if (roadmap.getSummary() != null) {
            text.append("\n").append(roadmap.getSummary());
        }
        roadmap.getSteps().forEach(step -> {
            text.append("\n## Etape ").append(step.getPosition()).append(" : ").append(step.getTitle());
            step.getSheets().forEach(sheet -> text.append("\n- ").append(sheet.getTitle())
                    .append(" : ").append(sheet.getQuestion()));
        });
        return cut(text);
    }

    private static String cut(StringBuilder text) {
        return text.length() > MAX_CONTENT_CHARS ? text.substring(0, MAX_CONTENT_CHARS) : text.toString();
    }
}
