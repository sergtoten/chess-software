package software.ulpgc.chess.infrastructure.adapters.serializer;

import com.google.gson.Gson;
import software.ulpgc.chess.application.model.HistoryEntry;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.MartSerializer;

import java.time.Instant;
import java.util.List;

/**
 * JSON de las respuestas de analytics-service:
 *   GET /history → {"games":[{"gameId","color","opponent","status","moves","outcome","createdAt","finishedAt"}]}
 *   GET /stats   → {"played","wins","losses","draws"}
 * Gson omite los campos null (sin rival todavía, partida sin terminar...).
 */
public class MartJsonSerializer implements MartSerializer {

    private final Gson gson = new Gson();

    private record HistoryJson(List<EntryJson> games) {}

    private record EntryJson(String gameId, String color, String opponent, String status, int moves,
                             String outcome, String createdAt, String finishedAt) {}

    private record StatsJson(int played, int wins, int losses, int draws) {}

    @Override
    public String history(List<HistoryEntry> games) {
        return gson.toJson(new HistoryJson(games.stream().map(this::toJson).toList()));
    }

    @Override
    public String stats(PlayerStats stats) {
        return gson.toJson(new StatsJson(stats.played(), stats.wins(), stats.losses(), stats.draws()));
    }

    private EntryJson toJson(HistoryEntry entry) {
        return new EntryJson(
                entry.gameId(),
                entry.color().name(),
                entry.opponentName().orElse(null),
                entry.status(),
                entry.movesCount(),
                entry.outcome().map(Enum::name).orElse(null),
                entry.createdAt().toString(),
                entry.finishedAt().map(Instant::toString).orElse(null));
    }
}
