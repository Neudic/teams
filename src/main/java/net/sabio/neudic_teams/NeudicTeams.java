package net.sabio.neudic_teams;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;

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
		FriendlyFire.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> TeamCommands.register(dispatcher));
		ServerPlayConnectionEvents.JOIN.register((listener, _, _) -> TeamNametags.update(listener.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 1200 == 0) TeamData.get(server).awardPlaytime(server);
		});
	}
}
