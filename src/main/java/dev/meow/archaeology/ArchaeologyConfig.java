package dev.meow.archaeology;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Settings in config/meow-archaeology.json. Gameplay values belong to the server: a client that joins another server
 * brushes and cleans with that server's values until it leaves.
 */
public final class ArchaeologyConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("meow-archaeology.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Gameplay {
        /** How often this mod's finds turn up in vanilla dig sites, in percent of the normal chance. */
        public int findsChance = 100;
        /** How many Nether and End dig sites new chunks get, in percent. */
        public int otherworldSites = 100;
        /** Seconds the archaeologist's table needs per fragment with a plain brush. */
        public int cleaningSeconds = 2;
        /** The golden brush strokes twice as fast. */
        public boolean fastBrushes = true;
        /** Nether and End finds give way only to a netherite brush. */
        public boolean otherworldlyBrush = true;

        void clamp() {
            findsChance = Math.clamp(findsChance, 0, 300);
            otherworldSites = Math.clamp(otherworldSites, 0, 300);
            cleaningSeconds = Math.clamp(cleaningSeconds, 1, 10);
        }

        private static int flags(Gameplay g) {
            return (g.fastBrushes ? 1 : 0) | (g.otherworldlyBrush ? 2 : 0);
        }

        private static Gameplay of(int finds, int sites, int cleaning, int flags) {
            var g = new Gameplay();
            g.findsChance = finds;
            g.otherworldSites = sites;
            g.cleaningSeconds = cleaning;
            g.fastBrushes = (flags & 1) != 0;
            g.otherworldlyBrush = (flags & 2) != 0;
            g.clamp();
            return g;
        }

        public static final StreamCodec<ByteBuf, Gameplay> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, g -> g.findsChance,
            ByteBufCodecs.VAR_INT, g -> g.otherworldSites,
            ByteBufCodecs.VAR_INT, g -> g.cleaningSeconds,
            ByteBufCodecs.VAR_INT, Gameplay::flags,
            Gameplay::of);
    }

    /** Settings of this game only; servers never change them. */
    public static final class Client {
        /** A found dig site becomes a point in Xaero's Minimap or JourneyMap. */
        public boolean mapMarkers = true;
    }

    public Gameplay gameplay = new Gameplay();
    public Client client = new Client();

    private static ArchaeologyConfig local = new ArchaeologyConfig();
    private static Gameplay remote;

    public static ArchaeologyConfig local() {
        return local;
    }

    /** The gameplay values in force: the server's while connected to one, otherwise this game's own. */
    public static Gameplay gameplay() {
        return remote != null ? remote : local.gameplay;
    }

    public static void useServerValues(Gameplay values) {
        remote = values;
    }

    public static void useOwnValues() {
        remote = null;
    }

    public static void load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var read = GSON.fromJson(reader, ArchaeologyConfig.class);
                if (read != null) local = read;
            } catch (IOException | JsonParseException e) {
                MeowArchaeology.LOGGER.warn("Could not read Archaeology settings, using defaults", e);
            }
        }
        if (local.gameplay == null) local.gameplay = new Gameplay();
        if (local.client == null) local.client = new Client();
        local.gameplay.clamp();
    }

    public static void save() {
        local.gameplay.clamp();
        try {
            Files.createDirectories(FILE.getParent());
            Path temp = Files.createTempFile(FILE.getParent(), "meow-archaeology-", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(local));
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            MeowArchaeology.LOGGER.warn("Could not save Archaeology settings", e);
        }
    }

    /** The server's gameplay values, sent when a player joins and whenever they change. */
    public record Sync(Gameplay values) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(MeowArchaeology.id("gameplay_settings"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = Gameplay.CODEC.map(Sync::new, Sync::values);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }
}
