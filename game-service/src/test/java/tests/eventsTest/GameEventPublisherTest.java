package tests.eventsTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.infrastructure.adapters.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class GameEventPublisherTest {

    private static final GameEvent EVENT =
            new GameCreated("g1", "ABC234", "p1", Color.White, Instant.parse("2026-12-04T10:00:00Z"));

    private final GameEventPublisher publisher = new GameEventPublisher();

    @Test
    @DisplayName("Avisa a todos los suscritos, en el orden en que se suscribieron")
    void notifiesAllListenersInOrder() {
        List<String> calls = new ArrayList<>();
        publisher.subscribe(event -> calls.add("first:" + event.gameId()));
        publisher.subscribe(event -> calls.add("second:" + event.gameId()));

        publisher.publish(EVENT);

        assertThat(calls).containsExactly("first:g1", "second:g1");
    }

    @Test
    @DisplayName("Sin suscritos, publicar no falla")
    void publishWithoutListeners() {
        assertThatCode(() -> publisher.publish(EVENT)).doesNotThrowAnyException();
    }
}
