package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.sabio.neudic_teams.ReinforcedData.Reinforced;

import java.util.Optional;

public final class ReinforcedAccess {
    private ReinforcedAccess() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, _, hit) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

            boolean placing = player.isSecondaryUseActive() && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty());
            if (placing) {
                return InteractionResult.PASS;
            }

            Reinforced entry = blockedBy(serverPlayer, world, hit.getBlockPos()).orElse(null);
            if (entry == null) {
                return InteractionResult.PASS;
            }

            serverPlayer.sendSystemMessage(Component.literal("Reinforced by " + entry.team()).withStyle(s -> s.withColor(0xFF5555)), true);
            return InteractionResult.FAIL;
        });
    }

    public static Optional<Reinforced> find(Level level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return Optional.empty();
        }

        ReinforcedData data = ReinforcedData.get(server);
        String dimension = ReinforcedData.dimensionOf(level);
        Optional<Reinforced> direct = data.at(dimension, pos);
        if (direct.isPresent()) {
            return direct;
        }
        return ContainerKinds.partner(level.getBlockState(pos), pos).flatMap(other -> data.at(dimension, other));
    }

    public static Optional<Reinforced> blockedBy(ServerPlayer player, Level level, BlockPos pos) {
        return find(level, pos).filter(entry -> {
            MinecraftServer server = level.getServer();
            assert server != null;
            Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
            return team == null || !team.name().equalsIgnoreCase(entry.team());
        });
    }

    public static boolean blocks(ServerPlayer player, Level level, BlockPos pos) {
        return blockedBy(player, level, pos).isPresent();
   }
}
