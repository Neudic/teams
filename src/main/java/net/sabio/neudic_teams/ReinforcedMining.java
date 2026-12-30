package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ReinforcedMining {
    private static final Set<UUID> SLOWED = new HashSet<>();

    private ReinforcedMining() {}

    public static void register() {
        AttackBlockCallback.EVENT.register((player, level, _, pos, _) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && ReinforcedAccess.blocks(serverPlayer, level, pos)) {
                slow(serverPlayer);
            }
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(ReinforcedMining::tick);
    }

    private static void tick(MinecraftServer server) {
        if (SLOWED.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (SLOWED.contains(player.getUUID()) && !lookingAtReinforced(player)) {
                release(player);
            }
        }
        SLOWED.removeIf(uuid -> server.getPlayerList().getPlayer(uuid) == null);
    }

    private static boolean lookingAtReinforced(ServerPlayer player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && ReinforcedAccess.blocks(player, player.level(), block.getBlockPos());
    }

    private static void slow(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed == null) {
            return;
        }

        double factor = 7d/15 * 20 * TeamsConfig.reinforcedMiningSeconds();
        speed.addOrUpdateTransientModifier(new AttributeModifier(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced_mining"), -(1.0 - 1.0 / factor), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        SLOWED.add(player.getUUID());
    }

    private static void release(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed != null) speed.removeModifier(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced_mining"));
        SLOWED.remove(player.getUUID());
    }
}
