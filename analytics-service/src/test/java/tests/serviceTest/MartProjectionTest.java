package tests.serviceTest;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.service.MartProjection;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class MartProjectionTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant T1 = T0.plusSeconds(60);

    private final MartProjection projection = new MartProjection();

    private static GameRecord anaWhiteVsBob() {
        return GameRecord.created("g1", "ana", Color.White, T0).withPlayer("bob", Color.Black);
    }

    @Test
    public void gameCreatedStartsAWaitingGameWithTheCreatorInItsColor() {
        GameRecord game = projection.apply(Optional.empty(), new GameCreated("e1", "g1", T0, "ana", Color.Black)).orElseThrow();

        assertThat(game.gameId()).isEqualTo("g1");
        assertThat(game.status()).isEqualTo("Waiting");
        assertThat(game.movesCount()).isZero();
        assertThat(game.blackId()).contains("ana");
        assertThat(game.whiteId()).isEmpty();
        assertThat(game.createdAt()).isEqualTo(T0);
        assertThat(game.result()).isEmpty();
        assertThat(game.finishedAt()).isEmpty();
    }

    @Test
    public void playerJoinedTakesTheOtherColorAndStartsTheGame() {
        GameRecord waiting = GameRecord.created("g1", "ana", Color.White, T0);

        GameRecord game = projection.apply(Optional.of(waiting), new PlayerJoined("e2", "g1", T1, "bob", Color.Black)).orElseThrow();

        assertThat(game.whiteId()).contains("ana");
        assertThat(game.blackId()).contains("bob");
        assertThat(game.status()).isEqualTo("Ongoing");
    }

    @Test
    public void moveMadeAddsOneMoveAndCopiesTheStatus() {
        GameRecord game = projection.apply(Optional.of(anaWhiteVsBob()), new MoveMade("e3", "g1", T1, "e2e4", "Check")).orElseThrow();

        assertThat(game.movesCount()).isEqualTo(1);
        assertThat(game.status()).isEqualTo("Check");
    }

    @Test
    public void gameFinishedStoresResultReasonAndEndTime() {
        GameFinished finished = new GameFinished("e4", "g1", T1, GameResult.BlackWins, "Resigned");

        GameRecord game = projection.apply(Optional.of(anaWhiteVsBob()), finished).orElseThrow();

        assertThat(game.status()).isEqualTo("Resigned");
        assertThat(game.result()).contains(GameResult.BlackWins);
        assertThat(game.reason()).contains("Resigned");
        assertThat(game.finishedAt()).contains(T1);
    }

    @Test
    public void eventsOfAnUnknownGameProduceNothing() {
        assertThat(projection.apply(Optional.empty(), new PlayerJoined("e2", "old", T1, "bob", Color.Black))).isEmpty();
        assertThat(projection.apply(Optional.empty(), new MoveMade("e3", "old", T1, "e2e4", "Ongoing"))).isEmpty();
        assertThat(projection.apply(Optional.empty(), new GameFinished("e4", "old", T1, GameResult.Draw, "Stalemate"))).isEmpty();
    }

    @Test
    public void aWinCountsAsWinForTheWinnerAndLossForTheLoser() {
        GameRecord finished = anaWhiteVsBob().finished(GameResult.WhiteWins, "Checkmate", T1);

        assertThat(projection.statsAfter(finished, PlayerStats::empty)).containsExactlyInAnyOrder(
                new PlayerStats("ana", 1, 1, 0, 0),
                new PlayerStats("bob", 1, 0, 1, 0));
    }

    @Test
    public void statsAccumulateOnTopOfThePreviousOnes() {
        GameRecord finished = anaWhiteVsBob().finished(GameResult.BlackWins, "Checkmate", T1);
        PlayerStats anaBefore = new PlayerStats("ana", 3, 2, 1, 0);

        assertThat(projection.statsAfter(finished, id -> id.equals("ana") ? anaBefore : PlayerStats.empty(id)))
                .containsExactlyInAnyOrder(
                        new PlayerStats("ana", 4, 2, 2, 0),
                        new PlayerStats("bob", 1, 1, 0, 0));
    }
}
