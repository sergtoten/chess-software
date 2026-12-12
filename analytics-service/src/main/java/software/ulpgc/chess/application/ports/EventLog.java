package software.ulpgc.chess.application.ports;

import software.ulpgc.chess.application.model.event.LakeEvent;

import java.util.List;

public interface EventLog {

    List<LakeEvent> readAll();
}
