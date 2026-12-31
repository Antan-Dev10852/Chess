package antan.cobblemonchess.config;

import antan.cobblemonchess.CobblemonChess;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

public final class JsonConfigFile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private JsonConfigFile() {
    }

    public static <T extends ConfigSection> T load(Path path, Class<T> type, Supplier<T> defaults) {
        T value = null;
        boolean writable = true;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                value = GSON.fromJson(reader, type);
            } catch (IOException | JsonParseException exception) {
                CobblemonChess.LOGGER.error("Could not read {}, using defaults and leaving the file untouched", path, exception);
                writable = false;
            }
        }
        if (value == null) {
            value = defaults.get();
        }
        value.validate();
        if (writable) {
            save(path, value);
        }
        return value;
    }

    public static <T> boolean isReadable(Path path, Class<T> type) {
        if (!Files.exists(path)) {
            return true;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            GSON.fromJson(reader, type);
            return true;
        } catch (IOException | JsonParseException exception) {
            CobblemonChess.LOGGER.warn("Not overwriting unreadable {}", path, exception);
            return false;
        }
    }

    static void save(Path path, ConfigSection value) {
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temporary, GSON.toJson(value), StandardCharsets.UTF_8);
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            CobblemonChess.LOGGER.error("Could not save {}", path, exception);
        }
    }
}
