package net.sabio.neudic_teams;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TeamsConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("neudic_teams.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static int initialMemberCap = 3;
    private static int maxMemberCap = 12;
    private static int vaultFullLevel = 50;
    private static int reinforcedMax = 12;
    private static int reinforcedMiningSeconds = 60;

    private static final class Data {
        @SerializedName("initial_member_cap")
        int initialMemberCap = 3;
        @SerializedName("max_member_cap")
        int maxMemberCap = 12;
        @SerializedName("vault_full_level")
        int vaultFullLevel = 50;
        @SerializedName("reinforced_max_containers")
        int reinforcedMax = 12;
        @SerializedName("reinforced_mining_seconds")
        int reinforcedMiningSeconds = 60;
    }

    private TeamsConfig() {}

    public static int initialMemberCap() {
        return initialMemberCap;
    }

    public static int maxMemberCap() {
        return maxMemberCap;
    }

    public static int vaultFullLevel() {
        return vaultFullLevel;
    }

    public static int reinforcedMax() {
        return reinforcedMax;
    }

    public static int reinforcedMiningSeconds() {
        return reinforcedMiningSeconds;
    }

    public static void load() {
        Data data = new Data();
        boolean exists = Files.exists(FILE);
        if (exists) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                Data read = GSON.fromJson(reader, Data.class);
                if (read != null) {
                    data = read;
                }
            } catch (IOException | JsonParseException e) {
                NeudicTeams.LOGGER.warn("Failed to load config!!! (using Default values)", e);
            }
        }

        initialMemberCap = Math.max(1, data.initialMemberCap);
        maxMemberCap = Math.max(initialMemberCap, data.maxMemberCap);
        vaultFullLevel = Math.max(2, data.vaultFullLevel);
        reinforcedMax = Math.max(1, data.reinforcedMax);
        reinforcedMiningSeconds = Math.max(1, data.reinforcedMiningSeconds);
        if (initialMemberCap != data.initialMemberCap || maxMemberCap != data.maxMemberCap) {
            NeudicTeams.LOGGER.warn("The custom config isn't valid!!!! (using Fixed values)");
        }

        if (!exists) {
            try {
                Files.writeString(FILE, GSON.toJson(data));
            } catch (IOException e) {
                NeudicTeams.LOGGER.warn("Couldn't write default config!", e);
            }
        }
    }
}
