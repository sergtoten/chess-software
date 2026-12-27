package software.ulpgc.chess.application.model.game;

import software.ulpgc.chess.application.model.board.Color;

import java.util.Optional;

public record Seat(Optional<Player> white, Optional<Player> black) {

    public static Seat of(Player creator, Color color) {
        return color == Color.White
                ? new Seat(Optional.of(creator), Optional.empty())
                : new Seat(Optional.empty(), Optional.of(creator));
    }

    public Seat join(Player guest) {
        return new Seat(fill(white, guest), fill(black, guest));
    }

    public Optional<Color> colorOf(String playerId) {
        if (sits(white, playerId)) return Optional.of(Color.White);
        if (sits(black, playerId)) return Optional.of(Color.Black);
        return Optional.empty();
    }

    private static Optional<Player> fill(Optional<Player> seat, Player guest) {
        return seat.isEmpty() ? Optional.of(guest) : seat;
    }

    private static boolean sits(Optional<Player> seat, String playerId) {
        return seat.map(player -> player.id().equals(playerId)).orElse(false);
    }
}
