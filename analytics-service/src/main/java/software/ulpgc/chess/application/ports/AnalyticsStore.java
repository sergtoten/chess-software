package software.ulpgc.chess.application.ports;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Puerto de salida: los data marts (games_history y player_stats) y los eventos ya aplicados. */
public interface AnalyticsStore {

    Set<String> processedEventIds();

    Optional<GameRecord> findGame(String gameId);

    Optional<PlayerStats> findStats(String playerId);

    /**
     * Aplica un evento de forma atómica: lo marca como procesado y guarda la partida
     * (si la hay) y las estadísticas. O se guarda todo o nada.
     */
    void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> stats);

    /** Partidas en las que juega {@code playerId}, de la más reciente a la más antigua. */
    List<GameRecord> gamesOf(String playerId);
}
