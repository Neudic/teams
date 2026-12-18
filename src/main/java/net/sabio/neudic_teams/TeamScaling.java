package net.sabio.neudic_teams;

public final class TeamScaling {
    private TeamScaling() {}

    private static double crew(Team team) {
        return Math.max(1, team.members().size()) / (double) 3;
    }

    public static double quantity(Team team) {
        double byLevel = Math.min(2.0, 1 + 0.02 * (team.level() - 1));
        return Math.pow(crew(team), 0.75) * byLevel;
    }

    public static double reward(Team team, boolean scales) {
        double curve = Math.pow(2 * team.level() - 1, 0.25);
        return scales ? quantity(team) * curve : curve;
    }

    public static double tierBump(Team team) {
        double bySize = 0.06 * Math.max(0, team.members().size() - 3);
        double byLevel = 0.005 * (team.level() - 1);
        return Math.min(0.30, bySize + byLevel);
    }
}
