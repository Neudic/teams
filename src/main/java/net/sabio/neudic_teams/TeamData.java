package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class TeamData extends SavedData {
    private final Map<String, Team> teams = new HashMap<>();

    private static final Codec<TeamData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Team.CODEC.listOf().fieldOf("teams").forGetter(d -> List.copyOf(d.teams.values()))
    ).apply(i, TeamData::new));

    public static final SavedDataType<TeamData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "teams"),
            TeamData::new,
            CODEC,
            null
    );

    public TeamData() {}

    private TeamData(List<Team> loaded) {
        loaded.forEach(t -> teams.put(t.name().toLowerCase(Locale.ROOT), t));
    }

    public static TeamData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<Team> find(String name) {
        return Optional.ofNullable(teams.get(name.toLowerCase(Locale.ROOT)));
    }

    public Optional<Team> teamOf(UUID player) {
        return teams.values().stream().filter(t -> t.members().contains(player)).findFirst();
    }

    public List<String> names() {
        return teams.values().stream().map(Team::name).toList();
    }

    public void create(String name, UUID player) {
        teams.put(name.toLowerCase(Locale.ROOT), new Team(name, new HashSet<>(Set.of(player))));
        setDirty();
    }

    public void join(Team team, UUID player) {
        team.members().add(player);
        setDirty();
    }

    public void leave(Team team, UUID player) {
        team.members().remove(player);
        if (team.members().isEmpty()) teams.remove(team.name().toLowerCase(Locale.ROOT));
        setDirty();
    }
}
