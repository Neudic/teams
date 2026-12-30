package net.sabio.neudic_teams.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.sabio.neudic_teams.ReinforcedAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnderDragon.class)
public class EnderDragonMixin {
    @Redirect(method = "checkWalls", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean teams$protectReinforced(ServerLevel level, BlockPos pos, boolean movedByPiston) {
        return ReinforcedAccess.find(level, pos).isEmpty() && level.removeBlock(pos, movedByPiston);
    }
}