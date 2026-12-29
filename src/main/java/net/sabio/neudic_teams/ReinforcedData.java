package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class ReinforcedData extends SavedData {
    public record Reinforced(UUID uuid, String team, String dimension, BlockPos pos, Optional<BlockPos> second, String type, String item) {
        static final Codec<Reinforced> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Reinforced::uuid),
                Codec.STRING.fieldOf("team").forGetter(Reinforced::team),
                Codec.STRING.fieldOf("dimension").forGetter(Reinforced::dimension),
                BlockPos.CODEC.fieldOf("pos").forGetter(Reinforced::pos),
                BlockPos.CODEC.optionalFieldOf("second").forGetter(Reinforced::second),
                Codec.STRING.fieldOf("type").forGetter(Reinforced::type),
                Codec.STRING.fieldOf("item").forGetter(Reinforced::item)
        ).apply(i, Reinforced::new));
    }

    private final List<Reinforced> entries = new ArrayList<>();
    private final Map<String, Reinforced> byPos = new HashMap<>();

    private static final Codec<ReinforcedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Reinforced.CODEC.listOf().fieldOf("entries").forGetter(d -> d.entries)
    ).apply(i, ReinforcedData::new));

    public static final SavedDataType<ReinforcedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced"),
            ReinforcedData::new,
            CODEC,
            null
    );

    public ReinforcedData() {}

    private ReinforcedData(List<Reinforced> loaded) {
        entries.addAll(loaded);
        reindex();
    }

    public static ReinforcedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static String dimensionOf(Level level) {
        return level.dimension().identifier().toString();
    }

    public static ServerLevel levelOf(MinecraftServer server, String dimension) {
        for (ServerLevel level : server.getAllLevels()) {
            if (dimensionOf(level).equals(dimension)) {
                return level;
            }
        }
        return null;
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "@" + pos.asLong();
    }

    private void reindex() {
        byPos.clear();
        for (Reinforced entry : entries) {
            byPos.put(key(entry.dimension(), entry.pos()), entry);
            entry.second().ifPresent(other -> byPos.put(key(entry.dimension(), other), entry));
        }
    }

    public Optional<Reinforced> at(String dimension, BlockPos pos) {
        return Optional.ofNullable(byPos.get(key(dimension, pos)));
    }

    public Optional<Reinforced> byId(UUID uuid) {
        return entries.stream().filter(e -> e.uuid().equals(uuid)).findFirst();
    }

    public List<Reinforced> all() {
        return List.copyOf(entries);
    }

    public List<Reinforced> forTeam(String team) {
        return entries.stream().filter(e -> e.team().equalsIgnoreCase(team)).toList();
    }

    public int count(String team) {
        return forTeam(team).size();
    }

    public void add(Reinforced entry) {
        entries.add(entry);
        reindex();
        setDirty();
    }

    public void replace(Reinforced old, Reinforced updated) {
        entries.replaceAll(e -> e.uuid().equals(old.uuid()) ? updated : e);
        reindex();
        setDirty();
    }

    public void remove(UUID uuid) {
        entries.removeIf(e -> e.uuid().equals(uuid));
        reindex();
        setDirty();
    }

    public List<Reinforced> removeTeam(String team) {
        List<Reinforced> removed = forTeam(team);
        entries.removeAll(removed);
        reindex();
        setDirty();
        return removed;
    }
}
