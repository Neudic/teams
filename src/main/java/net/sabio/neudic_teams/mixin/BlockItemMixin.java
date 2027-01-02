package net.sabio.neudic_teams.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.sabio.neudic_teams.PlacedBlocks;
import net.sabio.neudic_teams.QuestPool;
import net.sabio.neudic_teams.TeamQuests;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public class BlockItemMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void teams$countPlacement(BlockPlaceContext placeContext, CallbackInfoReturnable<InteractionResult> cir) {
        if (!cir.getReturnValue().consumesAction()) return;
        if (!(placeContext.getPlayer() instanceof ServerPlayer player)) return;
        if (placeContext.getLevel() instanceof ServerLevel level && QuestPool.isGatherable(level.getBlockState(placeContext.getClickedPos()))) {
            PlacedBlocks.get(level).add(level, placeContext.getClickedPos());
        }
        TeamQuests.onPlace(player, ((BlockItem) (Object) this).getBlock().defaultBlockState());
    }
}
