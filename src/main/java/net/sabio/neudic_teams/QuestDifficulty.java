package net.sabio.neudic_teams;

public enum QuestDifficulty {
    EASY("Easy", 0x55FF55, 50, 25),
    MEDIUM("Medium", 0xFFFF55, 150, 40),
    HARD("Hard", 0xFF5555, 600, 30),
    EXTREME("Extreme", 0xAA00AA, 2000, 5);

    public final String label;
    public final int color;
    public final int xp;
    public final int weight;

    QuestDifficulty(String label, int color, int xp, int weight) {
        this.label = label;
        this.color = color;
        this.xp = xp;
        this.weight = weight;
    }
}
