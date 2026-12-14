package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.ExerciseService;
import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.List;

@RestController
@RequestMapping("/api/public/knowledge/sheets/{slug}/exercise")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Devoirs", description = "Devoir pratique d'une fiche et sa correction")
public class KnowledgeExerciseController {

    private final ExerciseService exerciseService;

    public record PigmentRequest(@NotBlank @Size(max = 60) String name, @Min(1) @Max(10) int parts) {
    }

    /** @param canvas PNG de la toile en base64 (640 x 480, fond transparent) */
    public record SubmissionRequest(@NotBlank @Size(max = 2_000_000) String canvas,
                                    @Size(max = 4) List<@Valid PigmentRequest> pigments,
                                    @Size(max = 7) String mixedColor) {
    }

    @GetMapping
    @Operation(summary = "Devoir propose pour une fiche")
    public ResponseEntity<Exercise> exercise(@PathVariable String slug) {
        return ResponseEntity.ok(exerciseService.exerciseFor(slug));
    }

    @PostMapping("/review")
    @Operation(summary = "Corriger le travail rendu")
    public ResponseEntity<ExerciseReview> review(@PathVariable String slug,
                                                 @Valid @RequestBody SubmissionRequest request,
                                                 HttpServletRequest http) {
        byte[] png = Base64.getDecoder().decode(request.canvas().replaceFirst("^data:image/png;base64,", ""));
        // Les dimensions sont lues avant tout decodage : une image enorme saturerait la memoire.
        if (png.length < 24 || java.nio.ByteBuffer.wrap(png, 16, 4).getInt() > 1280
                || java.nio.ByteBuffer.wrap(png, 20, 4).getInt() > 960) {
            throw new IllegalArgumentException("Image de la toile refusee");
        }
        List<ExerciseSubmission.Pigment> pigments = request.pigments() == null ? List.of()
                : request.pigments().stream()
                .map(p -> new ExerciseSubmission.Pigment(p.name(), p.parts()))
                .toList();
        return ResponseEntity.ok(exerciseService.review(slug,
                new ExerciseSubmission(png, pigments, request.mixedColor()), http.getRemoteAddr()));
    }
}
