package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.MartSerializer;
import software.ulpgc.chess.application.usecases.input.PlayerIdReader;
import software.ulpgc.chess.application.usecases.support.MartProjector;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

import java.util.Optional;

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
        return getPlayerStats(playerId);
    }

    private UseCaseOutput getPlayerStats(String playerId) {
        projector.catchUp();
        PlayerStats stats = store.findStats(playerId).orElse(PlayerStats.empty(playerId));
        return UseCaseOutput.json(200, serializer.stats(stats));
    }
}
