package com.yowpainter.modules.knowledge.application.service;

import com.sun.net.httpserver.HttpServer;
import com.yowpainter.modules.knowledge.domain.model.Exercise;
import com.yowpainter.modules.knowledge.domain.model.ExerciseReview;
import com.yowpainter.modules.knowledge.domain.model.ExerciseSubmission;
import com.yowpainter.modules.knowledge.infrastructure.adapter.out.tutor.GeminiExerciseTutor;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AtelierTutorTest {

    @Test
    void chaqueDevoirRedigeEstLisible() {
        Exercise mix = new AuthoredExercises().find("outremer").orElseThrow();
        assertThat(mix.kind()).isEqualTo(Exercise.Kind.MIX);
        assertThat(mix.colors()).hasSize(2);
    }

    /** Le faux serveur reproduit la forme de reponse documentee de l'API Interactions. */
    @Test
    void geminiEnvoieLImageEtLitLaCorrection() throws Exception {
        AtomicReference<String> received = new AtomicReference<>();
        AtomicReference<String> key = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/i", exchange -> {
            received.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            key.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            byte[] body = """
                    {"status":"completed","steps":[{"type":"thought"},{"type":"model_output","content":[{"type":"text",
                    "text":"{\\"score\\":80,\\"appreciation\\":\\"Bien\\",\\"comprehension\\":\\"Acquise\\",\\"strengths\\":[\\"a\\"],\\"improvements\\":[]}"}]}]}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            GeminiExerciseTutor tutor = new GeminiExerciseTutor("cle-test", "modele",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/i");
            ExerciseReview review = tutor.review("Fiche", new AuthoredExercises().find("sfumato").orElseThrow(),
                    new ExerciseSubmission(new byte[]{1, 2, 3}, List.of(), null));

            assertThat(review.score()).isEqualTo(80);
            assertThat(review.byAi()).isTrue();
            assertThat(key.get()).isEqualTo("cle-test");
            assertThat(received.get()).contains("\"image/png\"", "AQID", "\"store\":false");
        } finally {
            server.stop(0);
        }
    }
}
