package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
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

    public List<Team> all(){
        return teams.values().stream()
                .sorted(Comparator.comparing(t -> t.name().toLowerCase(Locale.ROOT)))
                .toList();
    }

    public void create(String name, UUID player) {
        teams.put(name.toLowerCase(Locale.ROOT), new Team(name, player, new LinkedHashSet<>(Set.of(player)), "", TextColor.fromRgb(0xFFFFFF), false, 0));
        setDirty();
    }

    public void setTag(Team team, String tag, TextColor color) {
        teams.put(team.name().toLowerCase(Locale.ROOT), team.withTag(tag, color));
        setDirty();
    }

    public void setFriendlyFire(Team team, boolean enabled) {
        teams.put(team.name().toLowerCase(Locale.ROOT), team.withFriendlyFire(enabled));
        setDirty();
    }

    public void setXp(Team team, int xp) {
        teams.put(team.name().toLowerCase(Locale.ROOT), team.withXp(xp));
        setDirty();
    }

    public static Optional<Component> tagOf(ServerPlayer player) {
        return get(player.level().getServer()).teamOf(player.getUUID()).flatMap(Team::tagComponent);
    }

    public void join(Team team, UUID player) {
        team.members().add(player);
        setDirty();
    }

    public void leave(Team team, UUID player, UUID successor) {
        team.members().remove(player);
        if (team.members().isEmpty()) {
            teams.remove(team.name().toLowerCase(Locale.ROOT));
        } else if (team.owner().equals(player)) {
            UUID next = successor != null ? successor : team.members().iterator().next();
            teams.put(team.name().toLowerCase(Locale.ROOT), team.withOwner(next));
        }
        setDirty();
    }

    public void disband(Team team) {
        teams.remove(team.name().toLowerCase(Locale.ROOT));
        setDirty();
    }

    public void awardPlaytime(MinecraftServer server) {
        MutableComponent gain = Component.empty()
                .append(Component.literal("+10 Team XP ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal("(playtime)").withStyle(s -> s.withColor(0xD4D4D4).withItalic(true)));

        for (Team team : List.copyOf(teams.values())) {
            int online = 0;
            for (UUID uuid : team.members()) {
                ServerPlayer member = server.getPlayerList().getPlayer(uuid);
                if (member == null) continue;
                member.sendSystemMessage(gain);
                online++;
            }
            if (online == 0) continue;
            Team updated = team.withXp(team.xp() + online * 10);
            teams.put(team.name().toLowerCase(Locale.ROOT), updated);
            TeamLevelUps.announce(server, updated, team.level(), updated.level());
        }
        setDirty();
    }
}
