package net.sabio.neudic_teams;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static net.sabio.neudic_teams.TeamCommands.centered;

public final class TeamQuests {
    private TeamQuests() {}

    public static void onKill(ServerPlayer player, LivingEntity killed) {
        advance(player, t -> t.onKill() != null && t.onKill().test(killed));
    }

    public static void onBreak(ServerPlayer player, BlockState state) {
        advance(player, t -> t.onBreak() != null && t.onBreak().test(state));
    }

    public static void onPlace(ServerPlayer player, BlockState state) {
        advance(player, t -> t.onPlace() != null && t.onPlace().test(state));
    }

    private static void advance(ServerPlayer player, Predicate<QuestTemplate> matches) {
        MinecraftServer server = player.level().getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) return;

        TeamQuestData store = TeamQuestData.get(server);
        List<TeamQuestData.ActiveQuest> active = store.activeFor(team.name());
        for (int slot = 0; slot < active.size(); slot++) {
            TeamQuestData.ActiveQuest quest = active.get(slot);
            QuestTemplate template = QuestPool.byId(quest.id());
            if (template == null || !matches.test(template)) continue;

            int progress = quest.progress() + 1;
            if (progress >= template.target()) {
                finish(server, team, store, slot, template);
                continue;
            }
            boolean half = quest.halfDone();
            if (!half && progress * 2 >= template.target()) {
                half = true;
                broadcast(server, team, halfwayMessage(template, progress));
            }
            store.set(team.name(), slot, new TeamQuestData.ActiveQuest(quest.id(), progress, half));
        }
    }

    private static void finish(MinecraftServer server, Team team, TeamQuestData store, int slot, QuestTemplate done) {
        TeamData data = TeamData.get(server);
        int reward = done.reward();
        data.find(team.name()).ifPresent(t -> data.setXp(t, Math.clamp((long) t.xp() + reward, 0, Integer.MAX_VALUE)));

        QuestTemplate next = QuestPool.roll(done.category(), done.id());
        store.set(team.name(), slot, TeamQuestData.ActiveQuest.fresh(next));
        broadcast(server, team, completeMessage(done, next));
    }

    private static void broadcast(MinecraftServer server, Team team, Component message) {
        Component framed = TeamCommands.framed(message);
        for (UUID uuid : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member != null) {
                member.sendSystemMessage(framed);
            }
        }
    }

    private static MutableComponent tag(QuestDifficulty d) {
        return Component.literal("[" + d.label + "]").withStyle(s -> s.withColor(d.color));
    }

    private static Component halfwayMessage(QuestTemplate t, int progress) {
        return Component.empty()
                .append(Component.literal("Quest halfway! ").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(tag(t.difficulty()))
                .append(Component.literal(" " + t.text() + " (" + progress + "/" + t.target() + ")").withStyle(s -> s.withColor(0xAAAAAA)));
    }

    private static Component completeMessage(QuestTemplate done, QuestTemplate next) {
        return Component.empty()
                .append(Component.literal("Quest complete! ").withStyle(s -> s.withColor(0x55FF55).withBold(true)))
                .append(tag(done.difficulty()))
                .append(Component.literal(" " + done.text() + " ").withStyle(s -> s.withColor(0xAAAAAA)))
                .append(Component.literal("+" + done.reward() + " XP").withStyle(s -> s.withColor(0xFFAA00)))
                .append(Component.literal("\nNew quest: ").withStyle(s -> s.withColor(0xAAAAAA)))
                .append(tag(next.difficulty()))
                .append(Component.literal(" " + next.text()).withStyle(s -> s.withColor(0xFFFFFF)));
    }

    public static Component summary(MinecraftServer server, Team team) {
        MutableComponent header = Component.empty()
                .append(Component.literal(">> ").withStyle(s -> s.withColor(0xAAAAAA)))
                .append(Component.literal("Team Quests").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(Component.literal(" <<").withStyle(s -> s.withColor(0xAAAAAA)));

        MutableComponent message = Component.empty().append(centered(header, 11));

        for (TeamQuestData.ActiveQuest quest : TeamQuestData.get(server).activeFor(team.name())) {
            QuestTemplate t = QuestPool.byId(quest.id());
            message.append(Component.literal("\n- ").withStyle(s -> s.withColor(0xAAAAAA)))
                    .append(tag(t.difficulty()))
                    .append(Component.literal(" " + t.text() + " ").withStyle(s -> s.withColor(0xFFFFFF)))
                    .append(Component.literal(quest.progress() + "/" + t.target()).withStyle(s -> s.withColor(0x55FF55)))
                    .append(Component.literal(" (+" + t.reward() + " XP)").withStyle(s -> s.withColor(0xFFAA00)));
        }
        return message;
    }
}
