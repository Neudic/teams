package net.sabio.neudic_teams;

public enum ChatMode {
    ALL("All", "send to everyone, see all messages"),
    GLOBAL("Global", "send to everyone, see only global messages"),
    TEAM("Team", "send to your team, see only team messages");

    public final String label;
    public final String description;

    ChatMode(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
