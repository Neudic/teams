package net.sabio.neudic_teams;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Optional;
import java.util.UUID;

public final class Reinforcements {
    public record Result(boolean ok, String message) {}

    private Reinforcements() {}

    private static Result fail(String message) {
        return new Result(false, message);
    }

    static String where(BlockPos pos) {
        return "x " + pos.getX() + ", y " + pos.getY() + ", z " + pos.getZ();
    }

    private static BlockHitResult target(ServerPlayer player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
    }

    public static Result reinforce(ServerPlayer player, Team team) {
        if (!(player.level() instanceof ServerLevel level)) {
            return fail("That isn't possible here.");
        }

        BlockHitResult hit = target(player);
        if (hit == null) {
            return fail("Look at a container to reinforce it.");
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!ContainerKinds.supports(state)) {
            return fail("You can only reinforce a container.");
        }
        if (ReinforcedAccess.find(level, pos).isPresent()) {
            return fail("That container is already reinforced.");
        }

        ReinforcedData data = ReinforcedData.get(level.getServer());
        int cap = ReinforceCurve.capAt(team.level());
        int used = data.count(team.name());
        if (used >= cap) {
            return fail("Your team can only reinforce " + cap + " container" + (cap == 1 ? "" : "s") + (cap < TeamsConfig.reinforcedMax() ? ". The next slot unlocks at Lv " + ReinforceCurve.levelForCap(cap + 1) + "." : "."));
        }

        Optional<BlockPos> second = ContainerKinds.partner(state, pos);
        ReinforcedData.Reinforced entry = new ReinforcedData.Reinforced(UUID.randomUUID(), team.name(), ReinforcedData.dimensionOf(level), pos, second, ContainerKinds.typeName(state, second.isPresent()), ContainerKinds.itemId(state));
        data.add(entry);
        ReinforcedLabels.check(level, entry);
        return new Result(true, "Reinforced " + entry.type() + " at " + where(pos) + " (" + (used + 1) + "/" + cap + ").");
    }

    public static Result unreinforce(ServerPlayer player, Team team) {
        if (!(player.level() instanceof ServerLevel level)) return fail("That isn't possible here.");

        BlockHitResult hit = target(player);
        if (hit == null) {
            return fail("Look at a reinforced container.");
        }

        ReinforcedData.Reinforced entry = ReinforcedAccess.find(level, hit.getBlockPos()).orElse(null);
        if (entry == null) {
            return fail("That container isn't reinforced.");
        }
        return release(level.getServer(), team, entry);
    }

    public static Result remove(MinecraftServer server, Team team, UUID uuid) {
        ReinforcedData.Reinforced entry = ReinforcedData.get(server).byId(uuid).orElse(null);
        if (entry == null) {
            return fail("That container is no longer reinforced.");
        }
        return release(server, team, entry);
    }

    private static Result release(MinecraftServer server, Team team, ReinforcedData.Reinforced entry) {
        if (!entry.team().equalsIgnoreCase(team.name())) {
            return fail("That container is reinforced by another team.");
        }
        ReinforcedData.get(server).remove(entry.uuid());
        ReinforcedLabels.remove(server, entry);
        return new Result(true, "Removed the reinforcement from " + entry.type() + " at " + where(entry.pos()) + ".");
    }

    public static void clearTeam(MinecraftServer server, String team) {
        for (ReinforcedData.Reinforced entry : ReinforcedData.get(server).removeTeam(team)) {
            ReinforcedLabels.remove(server, entry);
        }
    }

    public static void onBlockBroken(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ReinforcedData.get(serverLevel.getServer()).at(ReinforcedData.dimensionOf(level), pos).ifPresent(entry -> {
            ReinforcedData.Reinforced valid = ReinforcedLabels.validate(serverLevel, entry);
            if (valid != null) {
                ReinforcedLabels.check(serverLevel, valid);
            }
        });
    }
}
