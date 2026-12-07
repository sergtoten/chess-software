package software.ulpgc.chess.application.ports;

import software.ulpgc.chess.application.model.HistoryEntry;
import software.ulpgc.chess.application.model.PlayerStats;

import java.util.List;

/** Puerto de salida: convierte los marts al texto de la respuesta. */
public interface MartSerializer {
    String history(List<HistoryEntry> games);

    String stats(PlayerStats stats);
}
