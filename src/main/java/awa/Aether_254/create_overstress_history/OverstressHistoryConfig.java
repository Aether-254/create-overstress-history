package awa.Aether_254.create_overstress_history;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

public final class OverstressHistoryConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("create_overstress_history.json");
    private static Data data = new Data();

    private OverstressHistoryConfig() {
    }

    public static Data get() {
        return data;
    }

    public static void load() {
        try {
            if (Files.isRegularFile(PATH)) {
                Data loaded = GSON.fromJson(Files.readString(PATH), Data.class);
                data = loaded == null ? new Data() : loaded;
            }
        } catch (IOException | RuntimeException ignored) {
            data = new Data();
        }
        save();
    }

    public static void save() {
        data.bufferSeconds = Math.max(5, Math.min(300, data.bufferSeconds));
        data.maxHistoryRecords = Math.max(1, Math.min(100, data.maxHistoryRecords));
        data.topConsumerCount = Math.max(1, Math.min(20, data.topConsumerCount));
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(data));
        } catch (IOException ignored) {
        }
    }

    public static final class Data {
        public boolean enabled = true;
        public int bufferSeconds = 5;
        public int maxHistoryRecords = 16;
        public int topConsumerCount = 5;
    }
}
