package net.sabio.neudic_teams.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import net.sabio.neudic_teams.ReinforcedAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ServerExplosion.class)
public class ServerExplosionMixin {
    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
    private void teams$protectReinforced(CallbackInfoReturnable<List<BlockPos>> cir) {
        ServerExplosion self = (ServerExplosion) (Object) this;
        cir.getReturnValue().removeIf(pos -> ReinforcedAccess.find(self.level(), pos).isPresent());
    }
}
