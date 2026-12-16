package net.sabio.neudic_teams;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TeamChat {
    public static final ResourceKey<ChatType> TAGGED = ResourceKey.create(Registries.CHAT_TYPE, Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "tagged"));
    public static final ResourceKey<ChatType> TEAM_CHAT = ResourceKey.create(Registries.CHAT_TYPE, Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "team_chat"));

    private static final Map<UUID, ChatMode> MODES = new HashMap<>();

    public static ChatMode get(UUID player) {
        return MODES.getOrDefault(player, ChatMode.ALL);
    }

    public static void set(UUID player, ChatMode mode) {
        MODES.put(player, mode);
    }

    public static ChatMode effective(ServerPlayer player) {
        ChatMode mode = get(player.getUUID());
        if (mode == ChatMode.TEAM && TeamData.get(player.level().getServer()).teamOf(player.getUUID()).isEmpty()) {
            return ChatMode.ALL;
        }
        return mode;
    }

    public static boolean isGlobalChat(ChatType.Bound bound) {
        return bound.chatType().is(ChatType.CHAT) || bound.chatType().is(TAGGED);
    }

    public static boolean shouldHide(ServerPlayer recipient, ChatType.Bound bound) {
        ChatMode mode = effective(recipient);
        if (bound.chatType().is(TEAM_CHAT)) return mode == ChatMode.GLOBAL;
        if (isGlobalChat(bound)) return mode == ChatMode.TEAM;
        return false;
    }

    public static void sendToTeam(PlayerChatMessage message, ServerPlayer sender) {
        MinecraftServer server = sender.level().getServer();
        Team team = TeamData.get(server).teamOf(sender.getUUID()).orElseThrow();

        Component target = Component.empty()
                .append(Component.literal("(Team) ").withStyle(s -> s.withColor(0x55FFFF).withItalic(true)))
                .append(team.tagComponent()
                        .map(tag -> Component.empty().append(tag).append(" "))
                        .orElse(Component.empty()));

        ChatType.Bound bound = ChatType.bind(TEAM_CHAT, server.registryAccess(), sender.getName()).withTargetName(target);
        OutgoingChatMessage outgoing = OutgoingChatMessage.create(message);

        for (UUID uuid : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member != null) {
                member.sendChatMessage(outgoing, sender.shouldFilterMessageTo(member), bound);
            }
        }
    }
}
