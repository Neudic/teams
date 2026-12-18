package net.sabio.neudic_teams;

public enum QuestCategory {
    PVE("PvE"),
    GRINDING("Grinding"),
    BUILDING("Building");

    public final String label;

    QuestCategory(String label) {
        this.label = label;
    }
}
