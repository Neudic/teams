package net.sabio.neudic_teams.mixin;

import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.sabio.neudic_teams.NeudicTeams;
import net.sabio.neudic_teams.TeamActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
public class CustomClickMixin {
    // runs on server thread
    @Inject(method = "handleCustomClickAction", at = @At("TAIL"))
    private void teams$runAction(ServerboundCustomClickActionPacket packet, CallbackInfo ci) {
        if ((Object) this instanceof ServerGamePacketListenerImpl listener && packet.id().equals(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "command"))) {
            TeamActions.handle(listener.player, packet.payload());
        }
    }
}
