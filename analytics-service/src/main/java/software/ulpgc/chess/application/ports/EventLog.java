package software.ulpgc.chess.application.ports;

import software.ulpgc.chess.application.model.event.LakeEvent;

import java.util.List;

/** Puerto de salida: lectura del data lake (solo lectura; lo escribe game-service). */
public interface EventLog {

    /** Todos los eventos del lago, del más antiguo al más reciente. */
    List<LakeEvent> readAll();
}
