package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class BasicExerciseTutorTest {

    private final BasicExerciseTutor tutor = new BasicExerciseTutor();

    private static byte[] canvas(Consumer<Graphics2D> drawing) throws IOException {
        BufferedImage image = new BufferedImage(640, 480, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        drawing.accept(g);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private int score(Exercise exercise, byte[] png, ExerciseSubmission.Pigment... pigments) {
        return tutor.review(exercise, new ExerciseSubmission(png, List.of(pigments), null)).score();
    }

    @Test
    void toileVideVautZero() throws IOException {
        Exercise drawing = tutor.propose("sfumato", "Sfumato", "technique");
        assertThat(score(drawing, canvas(g -> {
        }))).isZero();
    }

    @Test
    void compteLesTraitsDemandes() throws IOException {
        Exercise lines = tutor.propose("perspective-lineaire", "Perspective", "dessin");
        byte[] three = canvas(g -> {
            g.setColor(new Color(0x1d1b19)); // Noir d'ivoire, couleur demandee
            g.setStroke(new BasicStroke(6));
            for (int y : new int[]{100, 220, 340}) g.drawLine(50, y, 500, y);
        });
        byte[] one = canvas(g -> {
            g.setColor(new Color(0x1d1b19)); // Noir d'ivoire, couleur demandee
            g.setStroke(new BasicStroke(6));
            g.drawLine(50, 100, 500, 100);
        });
        assertThat(score(lines, three)).isEqualTo(100);
        assertThat(score(lines, one)).isLessThan(100);
    }

    @Test
    void verifieLesPigmentsEtLeDosage() throws IOException {
        Exercise mix = tutor.propose("outremer", "Outremer", "pigment");
        byte[] flat = canvas(g -> {
            g.setColor(Color.GREEN);
            g.fillRect(0, 0, 200, 200);
        });
        var blue = mix.colors().get(0);
        var yellow = mix.colors().get(1);
        assertThat(score(mix, flat, new ExerciseSubmission.Pigment(blue, 3), new ExerciseSubmission.Pigment(yellow, 1)))
                .isEqualTo(100);
        assertThat(score(mix, flat, new ExerciseSubmission.Pigment(blue, 1), new ExerciseSubmission.Pigment(yellow, 3)))
                .isLessThan(100);
    }

    @Test
    void verifieLesCouleursImposees() throws IOException {
        Exercise drawing = new Exercise(Exercise.Kind.DRAWING, "t", "i", List.of(),
                List.of("Rouge de cadmium", "Bleu outremer"), 0);
        byte[] both = canvas(g -> {
            g.setColor(new Color(0xd8261c));
            g.fillRect(0, 0, 100, 100);
            g.setColor(new Color(0x2a3a9f));
            g.fillRect(200, 0, 100, 100);
        });
        byte[] redOnly = canvas(g -> {
            g.setColor(new Color(0xd8261c));
            g.fillRect(0, 0, 100, 100);
        });
        assertThat(score(drawing, both)).isEqualTo(100);
        assertThat(score(drawing, redOnly)).isLessThan(100);
    }
}
