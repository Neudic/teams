package net.sabio.neudic_teams.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import net.sabio.neudic_teams.ReinforcedAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class LevelMixin {
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void teams$blockWither(BlockPos pos, boolean dropResources, Entity breaker, int updateLimit, CallbackInfoReturnable<Boolean> cir) {
        if (breaker instanceof WitherBoss && ReinforcedAccess.find((Level) (Object) this, pos).isPresent()) {
            cir.setReturnValue(false);
        }
    }
}
