package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.*;

public record Team(String name, UUID owner, Set<UUID> members, String tag, TextColor color) {
    public static final Codec<Team> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(Team::name),
            UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter(t -> Optional.of(t.owner())),
            UUIDUtil.STRING_CODEC.listOf().fieldOf("members").forGetter(t -> List.copyOf(t.members())),
            Codec.STRING.optionalFieldOf("tag", "").forGetter(Team::tag),
            TextColor.CODEC.optionalFieldOf("color", TextColor.fromRgb(0xFFFFFF)).forGetter(Team::color)
    ).apply(i, (name, owner, members, tag, color) -> new Team(name, owner.orElseGet(members::getFirst), new HashSet<>(members), tag, color)));

    public Optional<Component> tagComponent() {
        if (tag.isEmpty()) return Optional.empty();
        return Optional.of(Component.literal("[" + tag + "]").withStyle(style -> style.withColor(color)));
    }
}
