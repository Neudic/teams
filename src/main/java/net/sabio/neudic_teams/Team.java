package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.*;

public record Team(String name, UUID owner, Set<UUID> members, String tag, TextColor color, boolean friendlyFire, int xp) {
    public static final Codec<Team> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(Team::name),
            UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter(t -> Optional.of(t.owner())),
            UUIDUtil.STRING_CODEC.listOf().fieldOf("members").forGetter(t -> List.copyOf(t.members())),
            Codec.STRING.optionalFieldOf("tag", "").forGetter(Team::tag),
            TextColor.CODEC.optionalFieldOf("color", TextColor.fromRgb(0xFFFFFF)).forGetter(Team::color),
            Codec.BOOL.optionalFieldOf("friendly_fire", false).forGetter(Team::friendlyFire),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(Team::xp)
    ).apply(i, (name, owner, members, tag, color, friendlyFire, xp) -> new Team(name, owner.orElseGet(members::getFirst), new HashSet<>(members), tag, color, friendlyFire, xp)));

    public Team withTag(String tag, TextColor color) {
        return new Team(name, owner, members, tag, color, friendlyFire, xp);
    }
    
    public Team withOwner(UUID owner) {
        return new Team(name, owner, members, tag, color, friendlyFire, xp);
    }

    public Team withFriendlyFire(boolean friendlyFire) {
        return new Team(name, owner, members, tag, color, friendlyFire, xp);
    }

    public Team withXp(int xp) {
        return new Team(name, owner, members, tag, color, friendlyFire, xp);
    }

    public int level() {
        return 1 + (int) Math.sqrt(xp / (double) 60);
    }

    public int nextLevelXp() {
        return 60 * level() * level();
    }

    public static int xpForLevel(int level) {
        long steps = (long) (level - 1) * (level - 1);
        return (int) Math.min(Integer.MAX_VALUE, 60 * steps);
    }

    public double levelProgress() {
        int start = 60 * (level() - 1) * (level() - 1);
        return (xp - start) / (double) (nextLevelXp() - start);
    }

    public int currentLevelXp() {
        return Math.max(0, xp - xpForLevel(level()));
    }

    public int levelXpNeeded() {
        return Math.toIntExact(Math.clamp(nextLevelXp() - xpForLevel(level()), 1L, Integer.MAX_VALUE));
    }

    public String levelLabel() {
        return "Level " + level() + " (" + currentLevelXp() + "/" + levelXpNeeded() + " XP)";
    }

    public static int memberCapAt(int level) {
        return Math.min(TeamsConfig.maxMemberCap(), TeamsConfig.initialMemberCap() + (level - 1) / 3);
    }

    public int memberCap() {
        return memberCapAt(level());
    }

    public boolean isFull() {
        return members.size() >= memberCap();
    }

    public int nextSlotLevel() {
        int cap = memberCap();
        return cap >= TeamsConfig.maxMemberCap() ? -1 : 1 + 3 * (cap - TeamsConfig.initialMemberCap() + 1);
    }

    public Optional<Component> tagComponent() {
        if (tag.isEmpty()) return Optional.empty();
        return Optional.of(Component.literal("[" + tag + "]").withStyle(style -> style.withColor(color)));
    }
}
