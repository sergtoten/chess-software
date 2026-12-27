package software.ulpgc.chess.application.model.board;

import java.util.Arrays;
import java.util.Optional;

public record Square(File file, Rank rank) {

    public static Square at(String square) {
        return new Square(fileIn(square), rankIn(square));
    }

    public static Square at(int i, int j) {
        return new Square(File.values()[i], Rank.values()[j]);
    }

    public String name() { return "" + file.symbol() + rank.symbol(); }
    public static boolean isInside(int file, int rank) {
        return (file >= 0 && file < 8) && (rank >= 0 && rank < 8);
    }
    public Optional<File> fileShift(int delta) {return file.shift(delta);}
    public Optional<Rank> rankShift(int delta) {return rank.shift(delta);}

    private static Rank rankIn(String square) {
        return rankIn(square.charAt(1));
    }

    private static Rank rankIn(char c) {
        return Arrays.stream(Rank.values())
                .filter(rank -> rank.symbol() == c)
                .findFirst()
                .orElse(null);
    }

    private static File fileIn(String square) {
        return fileIn(square.charAt(0));
    }

    private static File fileIn(char c ) {
        return Arrays.stream(File.values())
                .filter(file -> file.symbol() == c)
                .findFirst()
                .orElse(null);
    }
}
