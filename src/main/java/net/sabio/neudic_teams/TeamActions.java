package net.sabio.neudic_teams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TeamActions {
    private static final CommandDispatcher<CommandSourceStack> ACTIONS = new CommandDispatcher<>();

    static {
        TeamCommands.register(ACTIONS);
    }

    private TeamActions() {}

    static ClickEvent click(String command) {
        CompoundTag payload = new CompoundTag();
        payload.putString("command", command);
        return new ClickEvent.Custom(Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "command"), Optional.of(payload));
    }

    public static void handle(ServerPlayer player, Optional<Tag> payload) {
        if (payload.isEmpty() || !(payload.get() instanceof CompoundTag data)) {
            return;
        }
        String command = data.getStringOr("command", "");
        command = Pattern.compile("\\$\\((\\w+)\\)").matcher(command).replaceAll(match -> Matcher.quoteReplacement(data.getStringOr(match.group(1), "")));

        CommandSourceStack source = player.createCommandSourceStack();
        try {
            ACTIONS.execute(command, source);
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
        }
    }
}
