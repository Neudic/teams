package net.sabio.neudic_teams;

import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public final class TeammateLocator {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private TeammateLocator() {}

    static String describe(ServerPlayer viewer, ServerPlayer target) {
        if (viewer.level() != target.level()) {
            return "in " + dimensionName(target);
        }
        double dx = target.getX() - viewer.getX();
        double dz = target.getZ() - viewer.getZ();
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        int arrow = Math.floorMod((int) Math.round((yaw - viewer.getYRot()) / 45), 8);
        return ARROWS[arrow] + " " + distance(Math.hypot(dx, dz));
    }

    private static String distance(double m) {
        return m < 1000 ? Math.round(m) + "m" : String.format(Locale.ROOT, "%.1fkm", m / 1000);
    }

    private static String dimensionName(ServerPlayer player) {
        return switch (player.level().dimension().identifier().toString()) {
            case "minecraft:overworld" -> "the Overworld";
            case "minecraft:the_nether" -> "the Nether";
            case "minecraft:the_end" -> "The End";
            default -> "another dimension";
        };
    }
}
