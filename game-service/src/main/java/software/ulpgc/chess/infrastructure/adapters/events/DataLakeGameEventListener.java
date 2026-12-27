package software.ulpgc.chess.infrastructure.adapters.events;

import com.google.gson.Gson;
import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.EventListener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.infrastructure.adapters.dto.EventJsonMapper;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class DataLakeGameEventListener implements EventListener {
    private static final Logger LOG = LoggerFactory.getLogger(DataLakeGameEventListener.class);

    private final File root;
    private final Gson gson = new Gson();

    public DataLakeGameEventListener(File root) {
        this.root = root;
    }

    @Override
    public synchronized void on(GameEvent event) {
        String line = gson.toJson(EventJsonMapper.from(event));
        try { append(fileFor(event), line); }
        catch (IOException e) { LOG.error("Cannot write to datalake: {}", line, e); }
    }

    private File fileFor(GameEvent event) {
        LocalDate day = LocalDate.ofInstant(event.occurredAt(), ZoneOffset.UTC);
        return new File(root, day + ".jsonl");
    }

    private void append(File file, String line) throws IOException {
        Files.createDirectories(root.toPath());
        Files.writeString(file.toPath(), line + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
