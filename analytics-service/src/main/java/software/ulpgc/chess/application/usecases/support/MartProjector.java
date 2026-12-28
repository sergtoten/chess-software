package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.domain.rules.MartProjection;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.EventLog;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public class MartProjector {

    private final EventLog log;
    private final AnalyticsStore store;
    private final MartProjection projection;

    public MartProjector(EventLog log, AnalyticsStore store, MartProjection projection) {
        this.log = log;
        this.store = store;
        this.projection = projection;
    }

    public synchronized void catchUp() {
        Set<String> done = store.processedEventIds();
        for (LakeEvent event : log.readAll())
            if (!done.contains(event.eventId())) project(event);
    }

    private void project(LakeEvent event) {
        Optional<GameRecord> game = projection.apply(store.findGame(event.gameId()), event);
        List<PlayerStats> stats = event instanceof GameFinished
                ? game.map(finished -> projection.statsAfter(finished, this::statsOf)).orElse(List.of())
                : List.of();
        store.apply(event.eventId(), game, stats);
    }

    private PlayerStats statsOf(String playerId) {
        return store.findStats(playerId).orElse(PlayerStats.empty(playerId));
    }
}
