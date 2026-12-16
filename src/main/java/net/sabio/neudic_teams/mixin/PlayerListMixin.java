package net.sabio.neudic_teams.mixin;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.sabio.neudic_teams.ChatMode;
import net.sabio.neudic_teams.TeamChat;
import net.sabio.neudic_teams.TeamData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public class PlayerListMixin {
    @ModifyVariable(
            method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"),
            argsOnly = true, name = "chatType")
    private ChatType.Bound teams$addTag(ChatType.Bound chatType, PlayerChatMessage message, ServerPlayer sender) {
        if (!chatType.chatType().is(ChatType.CHAT)) return chatType;
        return TeamData.tagOf(sender)
                .map(tag -> ChatType.bind(TeamChat.TAGGED, sender.level().getServer().registryAccess(), sender.getName()).withTargetName(tag))
                .orElse(chatType);
    }

    @Inject(
            method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void teams$teamChat(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound, CallbackInfo ci) {
        if (!TeamChat.isGlobalChat(bound)) return;
        if (TeamChat.effective(sender) != ChatMode.TEAM) return;
        TeamChat.sendToTeam(message, sender);
        ci.cancel();
    }
}
