package software.ulpgc.chess.application.usecases.input;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.game.Player;

import java.util.Optional;

public final class PlayerReader {

     static final String ID = "playerId";
     static final String NAME = "playerName";
     static final int MAX_NAME_LENGTH = 30;

     public static Optional<Player> from(UseCase.Input input) {
         String name = input.get(NAME);
         String id = input.get(ID);
         return name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH || id == null || id.isBlank()
                 ? Optional.empty() : Optional.of(new Player(id, name));
     }

}
