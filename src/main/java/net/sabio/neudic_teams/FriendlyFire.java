package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;

public final class FriendlyFire {
    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, _) -> {
            if (!(entity instanceof ServerPlayer victim)) return true;
            if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == victim) return true;

            return TeamData.get(victim.level().getServer())
                    .teamOf(victim.getUUID())
                    .filter(team -> !team.friendlyFire() && team.members().contains(attacker.getUUID()))
                    .isEmpty();
        });
    }
}
