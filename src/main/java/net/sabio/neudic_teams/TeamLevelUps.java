package net.sabio.neudic_teams;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.UUID;

public final class TeamLevelUps {
    private TeamLevelUps() {}

    public static void announce(MinecraftServer server, Team team, int from, int to) {
        if (to <= from) return;

        int vaultGain = TeamVaultCurve.slotsAt(to) - TeamVaultCurve.slotsAt(from);
        int memberGain = Team.memberCapAt(to) - Team.memberCapAt(from);
        int reinforceGain = ReinforceCurve.capAt(to) - ReinforceCurve.capAt(from);
        if (vaultGain > 0) {
            TeamVaultData.get(server).vault(team);
        }

        MutableComponent message = Component.empty()
                .append(Component.literal("Level up! ").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(Component.literal(team.name()).withStyle(s -> s.withColor(team.color()).withBold(true)))
                .append(Component.literal(" reached level " + to).withStyle(s -> s.withColor(0xD4D4D4)));
        if (vaultGain > 0) {
            message.append(Component.literal("\n+" + vaultGain + (vaultGain == 1 ? " vault slot" : " vault slots") + " (" + TeamVaultCurve.slotsAt(to) + "/27)").withStyle(s -> s.withColor(0x55FF55)));
        }
        if (memberGain > 0) {
            message.append(Component.literal("\n+" + memberGain + (memberGain == 1 ? " member slot" : " member slots") + " (" + Team.memberCapAt(to) + " max)").withStyle(s -> s.withColor(0x55FF55)));
        }
        if (reinforceGain > 0) {
            message.append(Component.literal("\n+" + reinforceGain + (reinforceGain == 1 ? " reinforced container" : " reinforced containers") + " (" + ReinforceCurve.capAt(to) + " max)").withStyle(s -> s.withColor(0x55FF55)));
        }
        if (vaultGain > 0) {
            message.append(Component.literal("\nOpen it with /teams vault").withStyle(s -> s.withColor(0xD4D4D4)));
        }

        Component framed = TeamCommands.framed(message);
        SoundEvent sound = vaultGain > 0 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP;
        for (UUID uuid : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member == null) continue;
            member.sendSystemMessage(framed);
            member.playSound(sound, 1.0f, 1.0f);
        }
    }
}