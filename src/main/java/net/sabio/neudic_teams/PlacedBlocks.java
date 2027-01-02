package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

// positions holding player placed blocks to counter gathering quests from being exploited by breaking and replacing the target block.
public class PlacedBlocks extends SavedData {
    private final Map<String, Set<Long>> positions = new HashMap<>();

    private static final Codec<PlacedBlocks> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG.listOf()).fieldOf("positions").forGetter(PlacedBlocks::toLists)
    ).apply(i, PlacedBlocks::new));

    private static final SavedDataType<PlacedBlocks> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "placed_blocks"),
            PlacedBlocks::new,
            CODEC,
            null
    );

    public PlacedBlocks() {}

    private PlacedBlocks(Map<String, List<Long>> loaded) {
        loaded.forEach((dimension, list) -> positions.put(dimension, new HashSet<>(list)));
    }

    private Map<String, List<Long>> toLists() {
        Map<String, List<Long>> lists = new HashMap<>();
        positions.forEach((dimension, set) -> lists.put(dimension, List.copyOf(set)));
        return lists;
    }

    public static PlacedBlocks get(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(TYPE);
    }

    public void add(ServerLevel level, BlockPos pos) {
        if (positions.computeIfAbsent(ReinforcedData.dimensionOf(level), _ -> new HashSet<>()).add(pos.asLong())) {
            setDirty();
        }
    }

    public boolean contains(ServerLevel level, BlockPos pos) {
        return positions.getOrDefault(ReinforcedData.dimensionOf(level), Set.of()).contains(pos.asLong());
    }

    public boolean remove(ServerLevel level, BlockPos pos) {
        Set<Long> set = positions.get(ReinforcedData.dimensionOf(level));
        boolean removed = set != null && set.remove(pos.asLong());
        if (removed) {
            setDirty();
        }
        return removed;
    }
}
