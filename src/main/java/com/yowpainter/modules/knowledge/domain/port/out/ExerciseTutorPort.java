package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;

/** Tuteur par IA : propose un devoir a partir d'une fiche et corrige le travail rendu. */
public interface ExerciseTutorPort {

    boolean isAvailable();

    Exercise propose(String sheetContent);

    ExerciseReview review(String sheetContent, Exercise exercise, ExerciseSubmission submission);
}
