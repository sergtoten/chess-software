package software.ulpgc.chess.application.usecases.support;

public enum Failure {
    MALFORMED_ID(400, "missing or malformed id"),
    MALFORMED_PLAYER(400, "missing or malformed playerId or playerName"),
    MALFORMED_MOVE(400, "missing or malformed move or promotion"),
    MALFORMED_ROOM_CODE(400, "missing or malformed roomCode"),
    NOT_A_PLAYER(403, "not a player of this game"),
    GAME_NOT_FOUND(404, "game not found"),
    ROOM_NOT_FOUND(404, "room not found"),
    NOT_IN_PROGRESS(409, "game is not in progress"),
    NOT_WAITING(409, "game is not waiting for a player"),
    ALREADY_IN_GAME(409, "player is already in this game"),
    NOT_YOUR_TURN(409, "not your turn"),
    FIFTY_MOVE_NOT_REACHED(409, "fifty-move rule not reached"),
    ILLEGAL_MOVE(422, "illegal move");

    private final int status;
    private final String message;

    Failure(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public UseCaseOutput output() {
        return UseCaseOutput.error(status, message);
    }
}
