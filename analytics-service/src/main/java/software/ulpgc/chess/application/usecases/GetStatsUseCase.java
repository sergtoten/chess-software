package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.MartSerializer;

import java.util.Optional;

/** Estadísticas del jugador de la sesión, leídas del mart player_stats. */
public class GetStatsUseCase implements UseCase {

    private final MartProjector projector;
    private final AnalyticsStore store;
    private final MartSerializer serializer;

    public GetStatsUseCase(MartProjector projector, AnalyticsStore store, MartSerializer serializer) {
        this.projector = projector;
        this.store = store;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> player = PlayerIdReader.from(input);
        if (player.isEmpty()) return UseCaseOutput.error(400, "missing playerId");
        String playerId = player.get();
        projector.catchUp();
        PlayerStats stats = store.findStats(playerId).orElse(PlayerStats.empty(playerId));
        return UseCaseOutput.json(200, serializer.stats(stats));
    }
}
