package software.ulpgc.chess.application.ports.events;

import software.ulpgc.chess.application.model.event.GameEvent;

/** Observador: lo implementa cualquiera que quiera enterarse de los cambios de las partidas. */
public interface GameEventListener {
    void on(GameEvent event);
}
