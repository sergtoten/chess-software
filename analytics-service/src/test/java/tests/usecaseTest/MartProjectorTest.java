package tests.usecaseTest;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.rules.MartProjection;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.usecases.support.MartProjector;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static tests.usecaseTest.TestEvents.finished;
import static tests.usecaseTest.TestEvents.foolsMate;
import static tests.usecaseTest.TestEvents.move;

public class MartProjectorTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");

    private final InMemoryEventLog lake = new InMemoryEventLog();
    private final InMemoryAnalyticsStore store = new InMemoryAnalyticsStore();
    private final MartProjector projector = new MartProjector(lake, store, new MartProjection());

    @Test
    public void aFullGameInTheLakeFillsHistoryAndStats() {
        lake.add(foolsMate("g1", "ana", "bob", T0));

        projector.catchUp();

        GameRecord game = store.games.get("g1");
        assertThat(game.status()).isEqualTo("Checkmate");
        assertThat(game.movesCount()).isEqualTo(4);
        assertThat(game.result()).contains(GameResult.BlackWins);
        assertThat(game.finishedAt()).contains(T0.plusSeconds(5));
        assertThat(store.stats.get("ana")).isEqualTo(new PlayerStats("ana", 1, 0, 1, 0));
        assertThat(store.stats.get("bob")).isEqualTo(new PlayerStats("bob", 1, 1, 0, 0));
        assertThat(store.processed).hasSize(7);
    }

    @Test
    public void catchingUpTwiceDoesNotCountAnythingTwice() {
        lake.add(foolsMate("g1", "ana", "bob", T0));

        projector.catchUp();
        projector.catchUp();

        assertThat(store.games.get("g1").movesCount()).isEqualTo(4);
        assertThat(store.stats.get("ana")).isEqualTo(new PlayerStats("ana", 1, 0, 1, 0));
        assertThat(store.stats.get("bob")).isEqualTo(new PlayerStats("bob", 1, 1, 0, 0));
    }

    @Test
    public void eventsOfUnknownGamesAreMarkedAsProcessedWithoutChangingTheMarts() {
        MoveMade oldMove = move("old", "e2e4", "Ongoing", T0);
        GameFinished oldEnd = finished("old", GameResult.WhiteWins, "Resigned", T0);
        lake.add(oldMove, oldEnd);

        projector.catchUp();

        assertThat(store.games).isEmpty();
        assertThat(store.stats).isEmpty();
        assertThat(store.processed).containsExactlyInAnyOrder(oldMove.eventId(), oldEnd.eventId());
    }
}
