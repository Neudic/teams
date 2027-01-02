package net.sabio.neudic_teams.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.sabio.neudic_teams.PlacedBlocks;
import net.sabio.neudic_teams.ReinforcedAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonStructureResolver.class)
public class PistonStructureResolverMixin {
    @Shadow @Final private Level level;

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void teams$protectReinforced(CallbackInfoReturnable<Boolean> cir) {
        PistonStructureResolver self = (PistonStructureResolver) (Object) this;
        if (cir.getReturnValueZ() && self.getToDestroy().stream().anyMatch(pos -> ReinforcedAccess.find(level, pos).isPresent())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "resolve", at = @At("RETURN"))
    private void teams$movePlacedMarks(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        PistonStructureResolver self = (PistonStructureResolver) (Object) this;
        PlacedBlocks placed = PlacedBlocks.get(serverLevel);
        self.getToPush().stream().filter(pos -> placed.contains(serverLevel, pos)).toList().forEach(pos -> placed.add(serverLevel, pos.relative(self.getPushDirection())));
    }
}