package tests.usecaseTest;

import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.ports.EventLog;

import java.util.ArrayList;
import java.util.List;

/** Doble del lago: una lista en memoria a la que el test va añadiendo eventos. */
class InMemoryEventLog implements EventLog {

    private final List<LakeEvent> events = new ArrayList<>();

    void add(LakeEvent... newEvents) {
        events.addAll(List.of(newEvents));
    }

    @Override
    public List<LakeEvent> readAll() {
        return List.copyOf(events);
    }
}
