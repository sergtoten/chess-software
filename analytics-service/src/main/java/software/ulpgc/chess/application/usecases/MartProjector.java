package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.domain.service.MartProjection;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.EventLog;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pone los marts al día con el lago: aplica, en orden, los eventos que todavía no se han aplicado.
 * Se llama antes de cada consulta (proyección perezosa, como el timeout de game-service): sin hilos.
 *
 * Kappa: para rehacer los marts basta con vaciar las tablas; la siguiente consulta relee el lago entero.
 */
public class MartProjector {

    private final EventLog log;
    private final AnalyticsStore store;
    private final MartProjection projection;

    public MartProjector(EventLog log, AnalyticsStore store, MartProjection projection) {
        this.log = log;
        this.store = store;
        this.projection = projection;
    }

    /** synchronized: dos consultas a la vez no deben aplicar el mismo evento dos veces. */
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
