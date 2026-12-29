package net.sabio.neudic_teams;

public final class ReinforceCurve {
    private ReinforceCurve() {}

    public static int capAt(int level) {
        int max = TeamsConfig.reinforcedMax();
        double progress = Math.min(1.0, (level - 1) / (double) (TeamsConfig.vaultFullLevel() - 1));
        int fromCurve = 1 + (int) Math.floor((max - 1) * Math.pow(progress, 0.7));
        return Math.min(max, Math.max(Math.min(level, 3), fromCurve));
    }

    public static int levelForCap(int cap) {
        for (int level = 1; level <= 1000; level++) {
            if (capAt(level) >= cap) {
                return level;
            }
        }
        return 1000;
    }
}
