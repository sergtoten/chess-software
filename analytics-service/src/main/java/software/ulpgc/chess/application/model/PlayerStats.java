package software.ulpgc.chess.application.model;

/** Una fila del mart player_stats. */
public record PlayerStats(String playerId, int played, int wins, int losses, int draws) {

    public static PlayerStats empty(String playerId) {
        return new PlayerStats(playerId, 0, 0, 0, 0);
    }

    public PlayerStats with(Outcome outcome) {
        return new PlayerStats(playerId, played + 1,
                wins + (outcome == Outcome.Win ? 1 : 0),
                losses + (outcome == Outcome.Loss ? 1 : 0),
                draws + (outcome == Outcome.Draw ? 1 : 0));
    }
}
