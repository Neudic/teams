package net.sabio.neudic_teams;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class TeamChat {
    public static final ResourceKey<ChatType> TAGGED = ResourceKey.create(Registries.CHAT_TYPE, Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "tagged"));

    public static void sendToTeam(ServerPlayer sender, String text) {
        MinecraftServer server = sender.level().getServer();
        Team team = TeamData.get(server).teamOf(sender.getUUID()).orElseThrow();

        Component line = Component.empty()
                .append(Component.literal("[Team] ").withStyle(s -> s.withColor(0xAAAAAA).withItalic(true)))
                .append(Component.literal("<").append(sender.getName()).append("> "))
                .append(Component.literal(text));

        for (UUID uuid : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member != null) member.sendSystemMessage(line);
        }
    }
}
