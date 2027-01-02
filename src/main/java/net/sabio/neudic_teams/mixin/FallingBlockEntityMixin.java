package net.sabio.neudic_teams.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.sabio.neudic_teams.PlacedBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FallingBlockEntity.class)
public class FallingBlockEntityMixin {
    @Inject(method = "fall", at = @At("HEAD"))
    private static void teams$movePlacedMark(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<FallingBlockEntity> cir) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        PlacedBlocks placed = PlacedBlocks.get(serverLevel);
        if (!placed.remove(serverLevel, pos)) {
            return;
        }

        BlockPos.MutableBlockPos landing = pos.mutable();
        while (landing.getY() > level.getMinY() && FallingBlock.isFree(level.getBlockState(landing.below()))) {
            landing.move(0, -1, 0);
        }
        placed.add(serverLevel, landing);
    }
}
