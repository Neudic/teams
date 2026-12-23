package net.sabio.neudic_teams;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class ProgressBar {
    private ProgressBar() {}

    public static MutableComponent render(double fraction, int length, int color) {
        int filled = (int) Math.round(Math.clamp(fraction, 0.0, 1.0) * length);
        return Component.literal("■".repeat(filled)).withStyle(s -> s.withColor(color))
                .append(Component.literal("□".repeat(length - filled)).withStyle(s -> s.withColor(color)));
    }
}
