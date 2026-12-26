package net.sabio.neudic_teams;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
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
        List<TeamQuestData.ActiveQuest> active = store.activeFor(team);
        for (int slot = 0; slot < active.size(); slot++) {
            TeamQuestData.ActiveQuest quest = active.get(slot);
            QuestTemplate template = QuestPool.byId(quest.id());
            if (template == null || !matches.test(template)) continue;

            int target = quest.targetFor(template);
            int progress = quest.progress() + 1;
            if (progress >= target) {
                finish(server, team, store, slot, quest, template);
                continue;
            }
            boolean half = quest.halfDone();
            if (!half && progress * 2 >= target) {
                half = true;
                broadcast(server, team, halfwayMessage(template, progress, target));
            }
            store.set(team.name(), slot, quest.withProgress(progress, half));
        }
    }

    private static void finish(MinecraftServer server, Team team, TeamQuestData store, int slot, TeamQuestData.ActiveQuest done, QuestTemplate template) {
        TeamData data = TeamData.get(server);
        int reward = done.rewardFor(template);
        int levelBefore = team.level();
        data.find(team.name()).ifPresent(t -> data.setXp(t, Math.clamp((long) t.xp() + reward, 0, Integer.MAX_VALUE)));

        Team updated = data.find(team.name()).orElse(team);
        QuestTemplate next = QuestPool.roll(template.category(), template.id(), TeamScaling.tierBump(updated));
        TeamQuestData.ActiveQuest fresh = TeamQuestData.ActiveQuest.fresh(next, updated);
        store.set(team.name(), slot, fresh);
        broadcast(server, updated, completeMessage(template, done.targetFor(template), reward, next, fresh.targetFor(next), updated));
        TeamLevelUps.announce(server, updated, levelBefore, updated.level());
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

    private static Component halfwayMessage(QuestTemplate t, int progress, int target) {
        return Component.empty()
                .append(Component.literal("Quest halfway! ").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(tag(t.difficulty()))
                .append(Component.literal(" " + t.describe(target) + " (" + progress + "/" + target + ")").withStyle(s -> s.withColor(0xD4D4D4)));
    }

    private static Component completeMessage(QuestTemplate done, int doneTarget, int reward, QuestTemplate next, int nextTarget, Team team) {
        return Component.empty()
                .append(Component.literal("Quest complete! ").withStyle(s -> s.withColor(0x55FF55).withBold(true)))
                .append(Component.literal("+" + reward + " XP").withStyle(s -> s.withColor(0xFFAA00)))
                .append("\n").append(tag(done.difficulty()))
                .append(Component.literal(" " + done.describe(doneTarget)).withStyle(s -> s.withColor(0xD4D4D4)))
                .append("\n").append(TeamCommands.xpBar(team))
                .append(Component.literal("\nNew quest: ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(tag(next.difficulty()))
                .append(Component.literal(" " + next.describe(nextTarget)).withStyle(s -> s.withColor(0xFFFFFF)));
    }

    public static Component summary(MinecraftServer server, Team team) {
        MutableComponent header = Component.empty()
                .append(Component.literal(">> ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal("Team Quests").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(Component.literal(" <<").withStyle(s -> s.withColor(0xD4D4D4)));

        MutableComponent message = Component.empty().append(centered(header, 11));

        for (TeamQuestData.ActiveQuest quest : TeamQuestData.get(server).activeFor(team)) {
            QuestTemplate t = QuestPool.byId(quest.id());
            int target = quest.targetFor(t);
            message.append("\n").append(tag(t.difficulty()))
                    .append(Component.literal(" " + t.describe(target)).withStyle(s -> s.withColor(0xFFFFFF)))
                    .append("\n  ")
                    .append(ProgressBar.render((double) quest.progress() / target, 12, t.difficulty().color))
                    .append(Component.literal(" " + quest.progress() + "/" + target).withStyle(s -> s.withColor(t.difficulty().color)))
                    .append(Component.literal(" (+" + quest.rewardFor(t) + " XP)").withStyle(s -> s.withColor(0xFFAA00)));
        }
        return message;
    }

    public static List<Component> blocks(MinecraftServer server, Team team) {
        List<Component> blocks = new ArrayList<>();
        for (TeamQuestData.ActiveQuest quest : TeamQuestData.get(server).activeFor(team)) {
            QuestTemplate t = QuestPool.byId(quest.id());
            int target = quest.targetFor(t);
            blocks.add(Component.empty()
                    .append(tag(t.difficulty()))
                    .append(Component.literal(" " + t.describe(target)).withStyle(s -> s.withColor(0xFFFFFF)))
                    .append("\n")
                    .append(ProgressBar.render((double) quest.progress() / target, 16, t.difficulty().color))
                    .append(Component.literal(" " + quest.progress() + "/" + target).withStyle(s -> s.withColor(t.difficulty().color)))
                    .append(Component.literal("  +" + quest.rewardFor(t) + " XP").withStyle(s -> s.withColor(0xFFAA00))));
        }
        return blocks;
    }
}
