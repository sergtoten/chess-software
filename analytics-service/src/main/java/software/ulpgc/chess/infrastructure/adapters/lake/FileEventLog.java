package software.ulpgc.chess.infrastructure.adapters.lake;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.application.ports.EventLog;
import software.ulpgc.chess.infrastructure.adapters.dto.EventJson;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Lee el data lake: ficheros {@code AAAA-MM-DD.jsonl} con una línea JSON por evento.
 * Ordenar los ficheros por nombre es ordenarlos por fecha; dentro de cada uno, las líneas ya van en orden.
 *
 * Una línea que no se entiende se salta y se apunta en el log: suele ser la última,
 * a medio escribir por game-service; en la siguiente lectura ya estará completa.
 */
public class FileEventLog implements EventLog {

    private static final Logger LOG = LoggerFactory.getLogger(FileEventLog.class);

    private final File root;
    private final Gson gson = new Gson();

    public FileEventLog(File root) {
        this.root = root;
    }

    @Override
    public List<LakeEvent> readAll() {
        List<LakeEvent> events = new ArrayList<>();
        for (File file : lakeFiles())
            for (String line : linesOf(file))
                parse(line).ifPresent(events::add);
        return events;
    }

    private List<File> lakeFiles() {
        File[] files = root.listFiles((dir, name) -> name.endsWith(".jsonl"));
        if (files == null) return List.of();
        return Arrays.stream(files).sorted(Comparator.comparing(File::getName)).toList();
    }

    private List<String> linesOf(File file) {
        try {
            return Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private Optional<LakeEvent> parse(String line) {
        if (line.isBlank()) return Optional.empty();
        try {
            return toEvent(gson.fromJson(line, EventJson.class));
        } catch (JsonParseException | IllegalArgumentException | NullPointerException e) {
            LOG.warn("línea del data lake ignorada: {}", line);
            return Optional.empty();
        }
    }

    private Optional<LakeEvent> toEvent(EventJson json) {
        Instant at = Instant.parse(json.occurredAt());
        return switch (json.type()) {
            case "GameCreated" -> Optional.of(new GameCreated(json.eventId(), json.gameId(), at, json.playerId(), Color.valueOf(json.color())));
            case "PlayerJoined" -> Optional.of(new PlayerJoined(json.eventId(), json.gameId(), at, json.playerId(), Color.valueOf(json.color())));
            case "MoveMade" -> Optional.of(new MoveMade(json.eventId(), json.gameId(), at, json.move(), json.status()));
            case "GameFinished" -> Optional.of(new GameFinished(json.eventId(), json.gameId(), at, GameResult.valueOf(json.result()), json.reason()));
            default -> {
                LOG.warn("tipo de evento desconocido en el data lake: {}", json.type());
                yield Optional.empty();
            }
        };
    }
}
