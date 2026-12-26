package net.sabio.neudic_teams;

public final class TeamVaultCurve {
    private TeamVaultCurve() {}

    public static int slotsAt(int level) {
        int memberRoom = TeamsConfig.maxMemberCap() - TeamsConfig.initialMemberCap();
        int memberBonus = Team.memberCapAt(level) - TeamsConfig.initialMemberCap();
        int curveSlots = Math.max(0, 26 - memberRoom);
        double progress = Math.min(1.0, (level - 1) / (double) (TeamsConfig.vaultFullLevel() - 1));

        int slots = 1 + (int) Math.floor(curveSlots * Math.pow(progress, 0.7)) + memberBonus;
        return Math.min(27, Math.max(Math.min(level, 5), slots));
    }

    public static int levelForSlot(int slot) {
        for (int level = 1; level <= 1000; level++) {
            if (slotsAt(level) >= slot) return level;
        }
        return 1000;
    }
}
