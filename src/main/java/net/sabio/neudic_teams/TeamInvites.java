package net.sabio.neudic_teams;

import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.*;

public final class TeamInvites {
    public record Invite(String team, UUID invitee, String inviteeName, UUID inviter, String inviterName, long expiresAt) {}

    private static final Map<UUID, Map<String, Invite>> RECEIVED = new HashMap<>();

    private TeamInvites() {}

    private static String key(String team) {
        return team.toLowerCase(Locale.ROOT);
    }

    public static void send(String team, ServerPlayer inviter, ServerPlayer invitee) {
        Invite invite = new Invite(team, invitee.getUUID(), invitee.getName().getString(), inviter.getUUID(), inviter.getName().getString(), System.currentTimeMillis() + 300000);
        RECEIVED.computeIfAbsent(invitee.getUUID(), _ -> new HashMap<>()).put(key(team), invite);
    }

    public static List<Invite> received(UUID invitee) {
        Map<String, Invite> invites = RECEIVED.get(invitee);
        if (invites == null) return List.of();

        long now = System.currentTimeMillis();
        invites.values().removeIf(i -> i.expiresAt() <= now);
        if (invites.isEmpty()) RECEIVED.remove(invitee);
        return List.copyOf(invites.values());
    }

    public static List<Invite> sent(String team) {
        List<Invite> sent = new ArrayList<>();
        for (UUID invitee : List.copyOf(RECEIVED.keySet())) {
            for (Invite invite : received(invitee)) {
                if (key(invite.team()).equals(key(team))) {
                    sent.add(invite);
                }
            }
        }
        return sent;
    }

    public static boolean has(UUID invitee, String team) {
        return received(invitee).stream().anyMatch(i -> key(i.team()).equals(key(team)));
    }

    public static void remove(UUID invitee, String team) {
        Map<String, Invite> invites = RECEIVED.get(invitee);
        if (invites == null) return;
        invites.remove(key(team));
        if (invites.isEmpty()) RECEIVED.remove(invitee);
    }

    public static boolean revoke(String team, String inviteeName) {
        for (Invite invite : sent(team)) {
            if (invite.inviteeName().equalsIgnoreCase(inviteeName)) {
                remove(invite.invitee(), team);
                return true;
            }
        }
        return false;
    }

    public static void clear(UUID invitee) {
        RECEIVED.remove(invitee);
    }

    public static void clearTeam(String team) {
        RECEIVED.values().forEach(invites -> invites.remove(key(team)));
        RECEIVED.values().removeIf(Map::isEmpty);
    }

    public static List<String> teamNames(@Nullable ServerPlayer player) {
        return player == null ? List.of() : received(player.getUUID()).stream().map(Invite::team).toList();
    }
}
