package net.sabio.neudic_teams.mixin;

import net.minecraft.server.commands.TeamCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TeamCommand.class)
public class TeamCommandMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void teams$disableVanillaCommand(CallbackInfo ci) {
        ci.cancel();
    }
}
