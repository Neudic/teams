package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class TeamQuestData extends SavedData {
    public record ActiveQuest(String id, int progress, boolean halfDone, int target, int reward) {
        static final Codec<ActiveQuest> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(ActiveQuest::id),
                Codec.INT.optionalFieldOf("progress", 0).forGetter(ActiveQuest::progress),
                Codec.BOOL.optionalFieldOf("half_done", false).forGetter(ActiveQuest::halfDone),
                Codec.INT.optionalFieldOf("target", 0).forGetter(ActiveQuest::target),
                Codec.INT.optionalFieldOf("reward", 0).forGetter(ActiveQuest::reward)
        ).apply(i, ActiveQuest::new));

        static ActiveQuest fresh(QuestTemplate template, Team team) {
            int target = template.scales()
                    ? Math.max(1, (int) Math.round(template.target() * TeamScaling.quantity(team)))
                    : template.target();
            int reward = (int) Math.min(Integer.MAX_VALUE, Math.round(template.reward() * TeamScaling.reward(team, template.scales())));
            return new ActiveQuest(template.id(), 0, false, target, reward);
        }

        ActiveQuest withProgress(int progress, boolean halfDone) {
            return new ActiveQuest(id, progress, halfDone, target, reward);
        }

        public int targetFor(QuestTemplate template) {
            return target > 0 ? target : template.target();
        }

        public int rewardFor(QuestTemplate template) {
            return reward > 0 ? reward : template.reward();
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

    public List<ActiveQuest> activeFor(Team team) {
        List<ActiveQuest> active = quests.computeIfAbsent(team.name().toLowerCase(Locale.ROOT), _ -> new ArrayList<>());
        QuestCategory[] categories = QuestCategory.values();
        double bump = TeamScaling.tierBump(team);
        boolean changed = false;

        for (int slot = 0; slot < categories.length; slot++) {
            boolean missing = slot >= active.size();
            if (missing || QuestPool.byId(active.get(slot).id()) == null) {
                ActiveQuest fresh = ActiveQuest.fresh(QuestPool.roll(categories[slot], null, bump), team);
                if (missing) {
                    active.add(fresh);
                } else {
                    active.set(slot, fresh);
                }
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
