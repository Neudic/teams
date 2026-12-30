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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

public final class ReinforcedMining {
    private static final Map<UUID, Integer> SLOWED = new HashMap<>();

    private ReinforcedMining() {}

    public static void register() {
        AttackBlockCallback.EVENT.register((player, level, _, pos, _) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                if (ReinforcedAccess.blocks(serverPlayer, level, pos)) {
                    slow(serverPlayer);
                } else {
                    release(serverPlayer);
                }
            }
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(ReinforcedMining::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (lookingAtReinforced(player)) {
                slow(player);
                continue;
            }
            Integer ticksLeft = SLOWED.get(player.getUUID());
            if (ticksLeft == null) {
                continue;
            }
            if (ticksLeft <= 1) {
                release(player);
            } else {
                SLOWED.put(player.getUUID(), ticksLeft - 1);
            }
        }
        SLOWED.keySet().removeIf(uuid -> server.getPlayerList().getPlayer(uuid) == null);
    }

    private static boolean lookingAtReinforced(ServerPlayer player) {
        HitResult hit = player.pick(player.blockInteractionRange() + 1.5, 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && ReinforcedAccess.blocks(player, player.level(), block.getBlockPos());
    }

    private static void slow(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed == null) {
            return;
        }

        SLOWED.put(player.getUUID(), 10);
        if (speed.hasModifier(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced_mining"))) {
            return;
        }
        double factor = 7d/15 * 20 * TeamsConfig.reinforcedMiningSeconds();
        speed.addOrUpdateTransientModifier(new AttributeModifier(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced_mining"), -(1.0 - 1.0 / factor), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void release(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed != null) speed.removeModifier(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "reinforced_mining"));
        SLOWED.remove(player.getUUID());
    }
}
