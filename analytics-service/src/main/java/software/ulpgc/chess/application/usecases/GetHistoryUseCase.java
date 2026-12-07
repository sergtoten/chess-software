package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.HistoryEntry;
import software.ulpgc.chess.application.model.Outcome;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.MartSerializer;
import software.ulpgc.chess.application.ports.UserDirectory;

import java.util.List;
import java.util.Optional;

/** "Mis partidas": las partidas del jugador de la sesión, leídas del mart games_history. */
public class GetHistoryUseCase implements UseCase {

    private final MartProjector projector;
    private final AnalyticsStore store;
    private final UserDirectory directory;
    private final MartSerializer serializer;

    public GetHistoryUseCase(MartProjector projector, AnalyticsStore store, UserDirectory directory, MartSerializer serializer) {
        this.projector = projector;
        this.store = store;
        this.directory = directory;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> player = PlayerIdReader.from(input);
        if (player.isEmpty()) return UseCaseOutput.error(400, "missing playerId");
        String playerId = player.get();
        projector.catchUp();
        List<HistoryEntry> games = store.gamesOf(playerId).stream()
                .map(game -> entryFor(game, playerId))
                .toList();
        return UseCaseOutput.json(200, serializer.history(games));
    }

    private HistoryEntry entryFor(GameRecord game, String playerId) {
        Color color = game.colorOf(playerId).orElseThrow();   // gamesOf solo devuelve partidas suyas
        return new HistoryEntry(
                game.gameId(),
                color,
                game.opponentOf(playerId).flatMap(directory::usernameOf),
                game.status(),
                game.movesCount(),
                game.result().map(result -> Outcome.of(result, color)),
                game.createdAt(),
                game.finishedAt());
    }
}
