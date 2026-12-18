package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class TeamQuestData extends SavedData {
    public record ActiveQuest(String id, int progress, boolean halfDone) {
        static final Codec<ActiveQuest> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(ActiveQuest::id),
                Codec.INT.optionalFieldOf("progress", 0).forGetter(ActiveQuest::progress),
                Codec.BOOL.optionalFieldOf("half_done", false).forGetter(ActiveQuest::halfDone)
        ).apply(i, ActiveQuest::new));

        static ActiveQuest fresh(QuestTemplate template) {
            return new ActiveQuest(template.id(), 0, false);
        }
    }

    private final Map<String, List<ActiveQuest>> quests = new HashMap<>();

    private static final Codec<TeamQuestData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, ActiveQuest.CODEC.listOf()).fieldOf("quests").forGetter(d -> d.quests)
    ).apply(i, TeamQuestData::new));

    private static final SavedDataType<TeamQuestData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "quests"),
            TeamQuestData::new,
            CODEC,
            null
    );

    public TeamQuestData() {}

    private TeamQuestData(Map<String, List<ActiveQuest>> loaded) {
        loaded.forEach((team, list) -> quests.put(team, new ArrayList<>(list)));
    }

    public static TeamQuestData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public List<ActiveQuest> activeFor(String team) {
        List<ActiveQuest> active = quests.computeIfAbsent(team.toLowerCase(Locale.ROOT), _ -> new ArrayList<>());
        QuestCategory[] categories = QuestCategory.values();
        boolean changed = false;

        for (int slot = 0; slot < categories.length; slot++) {
            if (slot >= active.size()) {
                active.add(ActiveQuest.fresh(QuestPool.roll(categories[slot], null)));
                changed = true;
            } else if (QuestPool.byId(active.get(slot).id()) == null) {
                active.set(slot, ActiveQuest.fresh(QuestPool.roll(categories[slot], null)));
                changed = true;
            }
        }
        if (changed) setDirty();
        return List.copyOf(active);
    }

    public void set(String team, int slot, ActiveQuest quest) {
        quests.get(team.toLowerCase(Locale.ROOT)).set(slot, quest);
        setDirty();
    }

    public void clear(String team) {
        quests.remove(team.toLowerCase(Locale.ROOT));
        setDirty();
    }
}
