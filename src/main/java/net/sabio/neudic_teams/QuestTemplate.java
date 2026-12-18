package net.sabio.neudic_teams;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

public record QuestTemplate(String id, QuestCategory category, QuestDifficulty difficulty, String text, int target, int reward,
                            boolean scales, Predicate<LivingEntity> onKill, Predicate<BlockState> onBreak, Predicate<BlockState> onPlace) {
    public String describe(int amount) {
        return String.format(text, amount);
    }
}
