package net.sabio.neudic_teams;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.Optional;

public final class ContainerKinds {
    private ContainerKinds() {}

    public static boolean supports(BlockState state) {
        Block block = state.getBlock();
        return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock || block instanceof AbstractFurnaceBlock || block instanceof BrewingStandBlock;
    }

    public static Optional<BlockPos> partner(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            return Optional.of(pos.relative(ChestBlock.getConnectedDirection(state)));
        }
        return Optional.empty();
    }

    public static String typeName(BlockState state, boolean doubled) {
        String name = state.getBlock().getName().getString();
        return doubled ? "Double " + name : name;
    }

    public static String itemId(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }
}
