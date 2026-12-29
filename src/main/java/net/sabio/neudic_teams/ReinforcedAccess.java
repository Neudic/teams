package net.sabio.neudic_teams;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.sabio.neudic_teams.ReinforcedData.Reinforced;

import java.util.Optional;

public final class ReinforcedAccess {
    private ReinforcedAccess() {}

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
