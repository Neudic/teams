package net.sabio.neudic_teams.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.sabio.neudic_teams.NeudicTeams;
import net.sabio.neudic_teams.TeamData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerList.class)
public class PlayerListMixin {
    @Unique
    private static final ResourceKey<ChatType> TAGGED = ResourceKey.create(
            Registries.CHAT_TYPE,
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "tagged"));

    @ModifyVariable(
            method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"),
            argsOnly = true, name = "chatType")
    private ChatType.Bound teams$addTag(ChatType.Bound chatType, PlayerChatMessage message, ServerPlayer sender) {
        if (!chatType.chatType().is(ChatType.CHAT)) return chatType;
        return TeamData.tagOf(sender)
                .map(tag -> ChatType.bind(TAGGED, sender.level().getServer().registryAccess(), sender.getName()).withTargetName(tag))
                .orElse(chatType);
    }
}
