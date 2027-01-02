package net.sabio.neudic_teams;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NeudicTeams implements ModInitializer {
	public static final String MOD_ID = "neudic_teams";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		TeamsConfig.load();
		ReinforcedLabels.register();
		ReinforcedAccess.register();
		ReinforcedMining.register();
		FriendlyFire.register();
		TeammateLocator.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> TeamCommands.register(dispatcher));
		ServerPlayConnectionEvents.JOIN.register((listener, _, _) -> TeamNametags.update(listener.getPlayer()));
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((_, killer, killed, _) -> {
			if (killer instanceof ServerPlayer player) TeamQuests.onKill(player, killed);
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, _) -> {
			// how did this bs code even compile?
			if (!(level instanceof ServerLevel serverLevel && PlacedBlocks.get(serverLevel).remove(serverLevel, pos)) && player instanceof ServerPlayer serverPlayer) {
				TeamQuests.onBreak(serverPlayer, state);
			}
			Reinforcements.onBlockBroken(level, pos);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 12000 == 0) TeamData.get(server).awardPlaytime(server);
		});
	}
}
