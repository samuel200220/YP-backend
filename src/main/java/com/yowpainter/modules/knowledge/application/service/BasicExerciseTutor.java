package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Devoirs et controle sans IA : des mesures objectives (surface peinte, nombre de traits, de teintes
 * et de valeurs, pigments doses). Il ne juge pas la qualite artistique, et le dit.
 */
@Component
public class BasicExerciseTutor {

    private static final Map<String, List<String>> MIXES = Map.of(
            "couleurs-complementaires", List.of("Rouge de cadmium", "Vert émeraude"),
            "cercle-chromatique", List.of("Jaune de cadmium", "Rouge de cadmium"),
            "outremer", List.of("Bleu outremer", "Jaune de cadmium"),
            "bleu-de-prusse", List.of("Bleu de Prusse", "Blanc de titane"),
            "alizarine", List.of("Alizarine cramoisie", "Blanc de titane"),
            "ocre-jaune", List.of("Ocre jaune", "Bleu outremer"),
            "terre-sienne", List.of("Terre de Sienne brûlée", "Bleu outremer"),
            "vert-emeraude", List.of("Vert émeraude", "Jaune de cadmium"),
            "blanc-titane", List.of("Blanc de titane", "Rouge de cadmium"));

    public Exercise propose(String slug, String title, String categorySlug) {
        if (MIXES.containsKey(slug) || "pigment".equals(categorySlug)) {
            List<String> colors = MIXES.getOrDefault(slug, List.of("Jaune de cadmium", "Bleu outremer"));
            return new Exercise(Exercise.Kind.MIX, "Un mélange",
                    "Onglet « Mélanger » : 2 parts de " + colors.get(0) + " + 1 part de " + colors.get(1) + ".\n"
                            + "Cliquez « Peindre avec cette couleur ».\nDessinez un grand rond plein.",
                    List.of("2 parts de " + colors.get(0), "1 part de " + colors.get(1)), colors, 0);
        }
        if ("dessin".equals(categorySlug)) {
            return new Exercise(Exercise.Kind.LINE, "3 longs traits",
                    "Tracez 3 longs traits.\nIls ne doivent pas se toucher.",
                    List.of("3 traits longs et séparés"), List.of("Noir d’ivoire"), 3);
        }
        return new Exercise(Exercise.Kind.DRAWING, "Une forme en 2 couleurs",
                "Dessinez une forme en Bleu outremer.\nAjoutez-en une en Ocre jaune.",
                List.of("Une forme bleue", "Une forme ocre"), List.of("Bleu outremer", "Ocre jaune"), 0);
    }

    public ExerciseReview review(Exercise exercise, ExerciseSubmission submission) {
        Measures m = measure(submission.canvasPng());
        List<String> strengths = new ArrayList<>();
        List<String> improvements = new ArrayList<>();

        switch (exercise.kind()) {
            case MIX -> {
                List<String> used = submission.pigments().stream().map(ExerciseSubmission.Pigment::name).toList();
                boolean rightColors = used.size() == exercise.colors().size() && used.containsAll(exercise.colors());
                check(rightColors, "Les bons pigments ont été choisis.",
                        "Utilisez exactement : " + String.join(" et ", exercise.colors()) + ".", strengths, improvements);
                Map<String, Integer> parts = new HashMap<>();
                submission.pigments().forEach(p -> parts.merge(p.name(), p.parts(), Integer::sum));
                int first = parts.getOrDefault(exercise.colors().get(0), 0);
                boolean dosed = rightColors && exercise.colors().stream().skip(1)
                        .allMatch(c -> first > parts.getOrDefault(c, 0));
                check(dosed, "Le dosage respecte la consigne.",
                        "Mettez davantage de " + exercise.colors().get(0) + ".", strengths, improvements);
                check(m.coverage() >= 0.02, "Votre mélange est posé sur la toile.",
                        "Posez un aplat de votre mélange sur la toile.", strengths, improvements);
            }
            case LINE -> {
                check(m.strokes() >= exercise.minItems(), "Vous avez tracé " + m.strokes() + " formes distinctes.",
                        "Tracez au moins " + exercise.minItems() + " traits séparés (" + m.strokes() + " détectés).",
                        strengths, improvements);
                check(m.longStrokes() >= exercise.minItems(), "Vos traits sont amples.",
                        "Allongez vos traits : au moins un quart de la toile chacun.", strengths, improvements);
            }
            case DRAWING -> {
                if (exercise.colors().isEmpty()) {
                    check(m.coverage() >= 0.10, "La toile est bien occupée.",
                            "Peignez une plus grande surface.", strengths, improvements);
                    check(m.values() >= 3, "Vous avez utilisé " + m.values() + " niveaux de valeur.",
                            "Variez clair, moyen et sombre : au moins 3 valeurs.", strengths, improvements);
                } else {
                    check(m.coverage() >= 0.01, "Le dessin est posé sur la toile.",
                            "Dessinez plus grand.", strengths, improvements);
                }
            }
        }
        if (exercise.kind() != Exercise.Kind.MIX) {
            for (String color : exercise.colors()) {
                check(uses(submission.canvasPng(), color), "Couleur utilisée : " + color + ".",
                        "Utilisez la couleur " + color + " (cliquez sur sa pastille).", strengths, improvements);
            }
        }

        int total = strengths.size() + improvements.size();
        int score = m.coverage() == 0 ? 0 : Math.round(100f * strengths.size() / total);
        String appreciation = score == 0 ? "Je ne vois pas encore de travail répondant à la consigne."
                : score == 100 ? "Bravo, tous les points vérifiables de la consigne sont remplis."
                : "Bon début : " + strengths.size() + " point(s) sur " + total + " remplis.";
        String comprehension = (score == 100 ? "La consigne tirée de la fiche est bien appliquée."
                : "Relisez la fiche puis reprenez les points à améliorer.")
                + " Sans IA, les critères propres à la fiche sont à vérifier par vous-même.";
        return new ExerciseReview(score, appreciation, comprehension, strengths, improvements, false);
    }

    /** Teintes des pastilles de l'atelier (memes valeurs que le melangeur du frontend). */
    private static final Map<String, Integer> PIGMENTS = Map.of(
            "Blanc de titane", 0xf5f5f0, "Jaune de cadmium", 0xfdd10a, "Ocre jaune", 0xc8902f,
            "Rouge de cadmium", 0xd8261c, "Alizarine cramoisie", 0x8e1b32, "Terre de Sienne brûlée", 0x8a3b1f,
            "Bleu outremer", 0x2a3a9f, "Bleu de Prusse", 0x0f3a5f, "Vert émeraude", 0x0f7a5a,
            "Noir d’ivoire", 0x1d1b19);

    private boolean uses(byte[] png, String color) {
        Integer expected = PIGMENTS.get(color);
        if (expected == null) {
            return true; // couleur inconnue du controle automatique : non penalisee
        }
        BufferedImage image = read(png);
        int found = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) > 20
                        && Math.abs(((argb >> 16) & 255) - ((expected >> 16) & 255)) <= 24
                        && Math.abs(((argb >> 8) & 255) - ((expected >> 8) & 255)) <= 24
                        && Math.abs((argb & 255) - (expected & 255)) <= 24
                        && ++found >= 60) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void check(boolean ok, String success, String advice,
                              List<String> strengths, List<String> improvements) {
        (ok ? strengths : improvements).add(ok ? success : advice);
    }

    private record Measures(double coverage, int strokes, int longStrokes, int values) {
    }

    /** La toile est envoyee sur fond transparent : tout pixel opaque a ete peint. */
    private static BufferedImage read(byte[] png) {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        if (image == null) {
            throw new IllegalArgumentException("Image de la toile illisible");
        }
        return image;
    }

    private Measures measure(byte[] png) {
        BufferedImage image = read(png);
        int w = image.getWidth();
        int h = image.getHeight();
        boolean[] painted = new boolean[w * h];
        int[] histogram = new int[5];
        int count = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) > 20) {
                    painted[y * w + x] = true;
                    count++;
                    int luminance = (299 * ((argb >> 16) & 255) + 587 * ((argb >> 8) & 255) + 114 * (argb & 255)) / 1000;
                    histogram[Math.min(4, luminance / 52)]++;
                }
            }
        }
        int strokes = 0;
        int longStrokes = 0;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < painted.length; start++) {
            if (!painted[start]) continue;
            painted[start] = false;
            queue.add(start);
            int size = 0, minX = w, maxX = 0, minY = h, maxY = 0;
            while (!queue.isEmpty()) {
                int i = queue.poll();
                int x = i % w, y = i / w;
                size++;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < w && ny < h && painted[ny * w + nx]) {
                            painted[ny * w + nx] = false;
                            queue.add(ny * w + nx);
                        }
                    }
                }
            }
            if (size < 30) continue; // projections et points isoles
            strokes++;
            if (Math.max(maxX - minX, maxY - minY) >= w / 4) longStrokes++;
        }
        int total = count;
        int values = (int) java.util.Arrays.stream(histogram).filter(n -> total > 0 && n > total * 0.04).count();
        return new Measures((double) count / (w * h), strokes, longStrokes, values);
    }
}
