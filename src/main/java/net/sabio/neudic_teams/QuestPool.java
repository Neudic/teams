package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class QuestPool {
    private static final Predicate<LivingEntity> HOSTILE = m -> m instanceof Enemy;
    private static final Predicate<BlockState> ANY_BLOCK = _ -> true;
    private static final Predicate<BlockState> MATURE_CROP = s -> s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s);

    private QuestPool() {}

    public static QuestTemplate byId(String id) {
        return BY_ID.get(id);
    }

    public static boolean isGatherable(BlockState state) {
        return ALL.stream().anyMatch(t -> t.onBreak() != null && t.onBreak().test(state));
    }

    public static QuestTemplate roll(QuestCategory category, String avoidId, double bump) {
        QuestDifficulty rolled = rollDifficulty();
        QuestDifficulty difficulty = rolled != QuestDifficulty.EXTREME && ThreadLocalRandom.current().nextDouble() < bump
                ? QuestDifficulty.values()[rolled.ordinal() + 1]
                : rolled;
        List<QuestTemplate> options = ALL.stream()
                .filter(t -> t.category() == category && t.difficulty() == difficulty && !t.id().equals(avoidId))
                .toList();
        if (options.isEmpty()) {
            options = ALL.stream().filter(t -> t.category() == category && t.difficulty() == difficulty).toList();
        }
        return options.get(ThreadLocalRandom.current().nextInt(options.size()));
    }

    private static QuestDifficulty rollDifficulty() {
        int total = Arrays.stream(QuestDifficulty.values()).mapToInt(d -> d.weight).sum();
        int roll = ThreadLocalRandom.current().nextInt(total);
        for (QuestDifficulty d : QuestDifficulty.values()) {
            roll -= d.weight;
            if (roll < 0) return d;
        }
        return QuestDifficulty.MEDIUM;
    }

    private static Predicate<LivingEntity> mob(EntityType<?> type) {
        return m -> m.getType() == type;
    }

    private static QuestTemplate kill(String id, QuestDifficulty d, int n, String noun, Predicate<LivingEntity> who) {
        return new QuestTemplate(id, QuestCategory.PVE, d, "Kill %d " + noun, n, d.xp, true, who, null, null);
    }

    private static QuestTemplate killOne(String id, QuestDifficulty d, int reward, String what, Predicate<LivingEntity> who) {
        return new QuestTemplate(id, QuestCategory.PVE, d, "Kill " + what, 1, reward, false, who, null, null);
    }

    private static QuestTemplate gather(String id, QuestDifficulty d, int n, String verb, String noun, Predicate<BlockState> what) {
        return new QuestTemplate(id, QuestCategory.GRINDING, d, verb + " %d " + noun, n, d.xp, true, null, what, null);
    }

    private static QuestTemplate build(String id, QuestDifficulty d, int n, String noun, Predicate<BlockState> what) {
        return new QuestTemplate(id, QuestCategory.BUILDING, d, "Place %d " + noun, n, d.xp, true, null, null, what);
    }

    private static final List<QuestTemplate> ALL = List.of(
            kill("pve_easy_hostile", QuestDifficulty.EASY, 20, "hostile mobs", HOSTILE),
            kill("pve_easy_zombie", QuestDifficulty.EASY, 12, "zombies", mob(EntityTypes.ZOMBIE)),
            kill("pve_easy_skeleton", QuestDifficulty.EASY, 10, "skeletons", mob(EntityTypes.SKELETON)),
            kill("pve_easy_spider", QuestDifficulty.EASY, 10, "spiders", mob(EntityTypes.SPIDER)),
            kill("pve_med_hostile", QuestDifficulty.MEDIUM, 60, "hostile mobs", HOSTILE),
            kill("pve_med_zombie", QuestDifficulty.MEDIUM, 35, "zombies", mob(EntityTypes.ZOMBIE)),
            kill("pve_med_skeleton", QuestDifficulty.MEDIUM, 30, "skeletons", mob(EntityTypes.SKELETON)),
            kill("pve_med_spider", QuestDifficulty.MEDIUM, 30, "spiders", mob(EntityTypes.SPIDER)),
            kill("pve_med_creeper", QuestDifficulty.MEDIUM, 20, "creepers", mob(EntityTypes.CREEPER)),
            kill("pve_hard_hostile", QuestDifficulty.HARD, 200, "hostile mobs", HOSTILE),
            kill("pve_hard_enderman", QuestDifficulty.HARD, 25, "endermen", mob(EntityTypes.ENDERMAN)),
            kill("pve_hard_witch", QuestDifficulty.HARD, 8, "witches", mob(EntityTypes.WITCH)),
            kill("pve_hard_blaze", QuestDifficulty.HARD, 30, "blazes", mob(EntityTypes.BLAZE)),
            kill("pve_hard_drowned", QuestDifficulty.HARD, 40, "drowned", mob(EntityTypes.DROWNED)),
            kill("pve_hard_phantom", QuestDifficulty.HARD, 20, "phantoms", mob(EntityTypes.PHANTOM)),
            kill("pve_ext_wither_skeleton", QuestDifficulty.EXTREME, 20, "wither skeletons", mob(EntityTypes.WITHER_SKELETON)),
            kill("pve_ext_ghast", QuestDifficulty.EXTREME, 12, "ghasts", mob(EntityTypes.GHAST)),
            kill("pve_ext_evoker", QuestDifficulty.EXTREME, 4, "evokers", mob(EntityTypes.EVOKER)),
            kill("pve_ext_ravager", QuestDifficulty.EXTREME, 5, "ravagers", mob(EntityTypes.RAVAGER)),
            kill("pve_ext_elder_guardian", QuestDifficulty.EXTREME, 2, "elder guardians", mob(EntityTypes.ELDER_GUARDIAN)),
            killOne("pve_ext_wither", QuestDifficulty.EXTREME, 4000, "the Wither", mob(EntityTypes.WITHER)),
            killOne("pve_ext_dragon", QuestDifficulty.EXTREME, 5000, "the Ender Dragon", mob(EntityTypes.ENDER_DRAGON)),
            killOne("pve_ext_warden", QuestDifficulty.EXTREME, 3000, "a Warden", mob(EntityTypes.WARDEN)),

            gather("grind_easy_stone", QuestDifficulty.EASY, 64, "Mine", "stone blocks", s -> s.is(BlockTags.BASE_STONE_OVERWORLD)),
            gather("grind_easy_logs", QuestDifficulty.EASY, 32, "Chop", "logs", s -> s.is(BlockTags.LOGS)),
            gather("grind_easy_coal", QuestDifficulty.EASY, 16, "Mine", "coal ore", s -> s.is(BlockItemTags.COAL_ORES.block())),
            gather("grind_easy_crops", QuestDifficulty.EASY, 40, "Harvest", "mature crops", MATURE_CROP),
            gather("grind_easy_dirt", QuestDifficulty.EASY, 64, "Dig", "dirt blocks", s -> s.is(BlockTags.DIRT)),
            gather("grind_easy_sand", QuestDifficulty.EASY, 64, "Dig", "sand", s -> s.is(BlockTags.SAND)),
            gather("grind_med_stone", QuestDifficulty.MEDIUM, 192, "Mine", "stone blocks", s -> s.is(BlockTags.BASE_STONE_OVERWORLD)),
            gather("grind_med_logs", QuestDifficulty.MEDIUM, 100, "Chop", "logs", s -> s.is(BlockTags.LOGS)),
            gather("grind_med_coal", QuestDifficulty.MEDIUM, 48, "Mine", "coal ore", s -> s.is(BlockItemTags.COAL_ORES.block())),
            gather("grind_med_iron", QuestDifficulty.MEDIUM, 32, "Mine", "iron ore", s -> s.is(BlockItemTags.IRON_ORES.block())),
            gather("grind_med_copper", QuestDifficulty.MEDIUM, 48, "Mine", "copper ore", s -> s.is(BlockItemTags.COPPER_ORES.block())),
            gather("grind_med_crops", QuestDifficulty.MEDIUM, 150, "Harvest", "mature crops", MATURE_CROP),
            gather("grind_hard_iron", QuestDifficulty.HARD, 96, "Mine", "iron ore", s -> s.is(BlockItemTags.IRON_ORES.block())),
            gather("grind_hard_redstone", QuestDifficulty.HARD, 64, "Mine", "redstone ore", s -> s.is(BlockItemTags.REDSTONE_ORES.block())),
            gather("grind_hard_lapis", QuestDifficulty.HARD, 40, "Mine", "lapis ore", s -> s.is(BlockItemTags.LAPIS_ORES.block())),
            gather("grind_hard_gold", QuestDifficulty.HARD, 48, "Mine", "gold ore", s -> s.is(BlockItemTags.GOLD_ORES.block())),
            gather("grind_hard_quartz", QuestDifficulty.HARD, 80, "Mine", "nether quartz ore", s -> s.is(ConventionalBlockTags.QUARTZ_ORES)),
            gather("grind_hard_logs", QuestDifficulty.HARD, 320, "Chop", "logs", s -> s.is(BlockTags.LOGS)),
            gather("grind_hard_crops", QuestDifficulty.HARD, 500, "Harvest", "mature crops", MATURE_CROP),
            gather("grind_ext_diamond", QuestDifficulty.EXTREME, 20, "Mine", "diamond ore", s -> s.is(BlockItemTags.DIAMOND_ORES.block())),
            gather("grind_ext_debris", QuestDifficulty.EXTREME, 8, "Mine", "ancient debris", s -> s.is(Blocks.ANCIENT_DEBRIS)),
            gather("grind_ext_emerald", QuestDifficulty.EXTREME, 12, "Mine", "emerald ore", s -> s.is(BlockItemTags.EMERALD_ORES.block())),
            gather("grind_ext_obsidian", QuestDifficulty.EXTREME, 120, "Mine", "obsidian", s -> s.is(Blocks.OBSIDIAN)),

            build("build_easy_any", QuestDifficulty.EASY, 100, "blocks", ANY_BLOCK),
            build("build_easy_planks", QuestDifficulty.EASY, 48, "planks", s -> s.is(BlockTags.PLANKS)),
            build("build_easy_bricks", QuestDifficulty.EASY, 48, "stone bricks", s -> s.is(BlockTags.STONE_BRICKS)),
            build("build_easy_glass", QuestDifficulty.EASY, 32, "glass blocks", s -> s.is(Blocks.GLASS)),
            build("build_med_any", QuestDifficulty.MEDIUM, 350, "blocks", ANY_BLOCK),
            build("build_med_planks", QuestDifficulty.MEDIUM, 150, "planks", s -> s.is(BlockTags.PLANKS)),
            build("build_med_bricks", QuestDifficulty.MEDIUM, 150, "stone bricks", s -> s.is(BlockTags.STONE_BRICKS)),
            build("build_med_glass", QuestDifficulty.MEDIUM, 100, "glass blocks", s -> s.is(Blocks.GLASS)),
            build("build_hard_any", QuestDifficulty.HARD, 1200, "blocks", ANY_BLOCK),
            build("build_hard_planks", QuestDifficulty.HARD, 500, "planks", s -> s.is(BlockTags.PLANKS)),
            build("build_hard_wool", QuestDifficulty.HARD, 300, "wool blocks", s -> s.is(BlockTags.WOOL)),
            build("build_hard_glass", QuestDifficulty.HARD, 300, "glass blocks", s -> s.is(Blocks.GLASS)),
            build("build_ext_any", QuestDifficulty.EXTREME, 3000, "blocks", ANY_BLOCK),
            build("build_ext_bricks", QuestDifficulty.EXTREME, 1200, "stone bricks", s -> s.is(BlockTags.STONE_BRICKS)),
            build("build_ext_planks", QuestDifficulty.EXTREME, 1200, "planks", s -> s.is(BlockTags.PLANKS))
    );

    private static final Map<String, QuestTemplate> BY_ID = ALL.stream()
            .collect(Collectors.toMap(QuestTemplate::id, Function.identity()));
}
