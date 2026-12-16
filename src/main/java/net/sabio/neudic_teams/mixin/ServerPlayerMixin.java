package net.sabio.neudic_teams.mixin;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.sabio.neudic_teams.TeamChat;
import net.sabio.neudic_teams.TeamData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void teams$tabName(CallbackInfoReturnable<Component> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        TeamData.tagOf(self).ifPresent(tag -> cir.setReturnValue(
                Component.empty().append(tag).append(" ").append(self.getName())));
    }

    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void teams$filterChat(OutgoingChatMessage message, boolean filtered, ChatType.Bound chatType, CallbackInfo ci) {
        if (TeamChat.shouldHide((ServerPlayer) (Object) this, chatType)) ci.cancel();
    }
}
