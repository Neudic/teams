package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class ReinforcedLabels {
    private ReinforcedLabels() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 100 == 0) {
                sweep(server);
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Display.TextDisplay display && isLabel(display)) {
                dropIfOrphan(display, level);
            }
        });
    }

    private static boolean isLabel(Display.TextDisplay label) {
        return label.getGlowColorOverride() == 0x4E4454;
    }

    private static int version(Component text, Vec3 position) {
        return Objects.hash(text.getString(), Math.round(position.x * 10), Math.round(position.y * 10), Math.round(position.z * 10));
    }

    private static void dropIfOrphan(Display.TextDisplay display, ServerLevel level) {
        MinecraftServer server = level.getServer();
        String dimension = ReinforcedData.dimensionOf(level);
        boolean wanted = ReinforcedData.get(server).all().stream().anyMatch(e -> e.dimension().equals(dimension) && e.pos().distSqr(display.blockPosition()) <= 25);
        if (!wanted) {
            server.execute(display::discard);
        }
    }

    private static void sweep(MinecraftServer server) {
        for (ReinforcedData.Reinforced entry : ReinforcedData.get(server).all()) {
            ServerLevel level = ReinforcedData.levelOf(server, entry.dimension());
            if (level == null || !level.hasChunkAt(entry.pos())) {
                continue;
            }

            ReinforcedData.Reinforced valid = validate(level, entry);
            if (valid != null) {
                check(level, valid);
            }
        }
    }

    static ReinforcedData.Reinforced validate(ServerLevel level, ReinforcedData.Reinforced entry) {
        MinecraftServer server = level.getServer();
        ReinforcedData data = ReinforcedData.get(server);

        boolean primary = ContainerKinds.supports(level.getBlockState(entry.pos()));
        boolean secondary = entry.second().isPresent() && ContainerKinds.supports(level.getBlockState(entry.second().get()));
        if (entry.second().isPresent() && !level.hasChunkAt(entry.second().get())) {
            secondary = true;
        }

        if (!primary && !secondary) {
            data.remove(entry.uuid());
            remove(server, entry);
            return null;
        }
        if (primary && (entry.second().isEmpty() || secondary)) {
            return entry;
        }

        BlockPos survivor = primary ? entry.pos() : entry.second().get();
        BlockState state = level.getBlockState(survivor);
        ReinforcedData.Reinforced updated = new ReinforcedData.Reinforced(entry.uuid(), entry.team(), entry.dimension(), survivor, Optional.empty(), ContainerKinds.typeName(state, false), ContainerKinds.itemId(state));
        remove(server, entry);
        data.replace(entry, updated);
        return updated;
    }

    static void check(ServerLevel level, ReinforcedData.Reinforced entry) {
        Vec3 position = labelPosition(level, entry);
        Component text = text(level.getServer(), entry);
        int version = version(text, position);

        List<Display.TextDisplay> found = labelsNear(level, center(entry));
        if (found.size() == 1 && found.getFirst().getTransformationInterpolationDelay() == version) {
            return;
        }

        found.forEach(Entity::discard);
        spawn(level, position, text, version);
    }

    static void remove(MinecraftServer server, ReinforcedData.Reinforced entry) {
        ServerLevel level = ReinforcedData.levelOf(server, entry.dimension());
        if (level == null || !level.hasChunkAt(entry.pos())) {
            return;
        }
        labelsNear(level, center(entry)).forEach(Entity::discard);
    }

    private static List<Display.TextDisplay> labelsNear(ServerLevel level, Vec3 center) {
        return level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(center, center).inflate(2.5), ReinforcedLabels::isLabel);
    }

    private static Vec3 center(ReinforcedData.Reinforced entry) {
        BlockPos a = entry.pos();
        BlockPos b = entry.second().orElse(a);
        return new Vec3((a.getX() + b.getX()) / 2.0 + 0.5, a.getY() + 0.5, (a.getZ() + b.getZ()) / 2.0 + 0.5);
    }

    private static Vec3 labelPosition(ServerLevel level, ReinforcedData.Reinforced entry) {
        BlockPos a = entry.pos();
        BlockPos b = entry.second().orElse(a);
        Vec3 center = center(entry);
        List<Direction> options = candidates(level.getBlockState(a), a, b);

        for (Direction dir : options) {
            if (clear(level, a, b, dir)) {
                return at(center, dir);
            }
        }
        return at(center, options.getFirst());
    }

    private static List<Direction> candidates(BlockState state, BlockPos a, BlockPos b) {
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;

        List<Direction> order = new ArrayList<>();
        if (facing.getAxis().isHorizontal()) {
            order.add(facing);
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!order.contains(dir)) {
                order.add(dir);
            }
        }
        order.removeIf(dir -> (dir.getStepX() != 0 && a.getX() != b.getX()) || (dir.getStepZ() != 0 && a.getZ() != b.getZ()));
        order.add(Direction.UP);
        return order;
    }

    private static boolean clear(ServerLevel level, BlockPos a, BlockPos b, Direction dir) {
        for (BlockPos pos : new BlockPos[] {a, b}) {
            BlockPos next = pos.relative(dir);
            if (next.equals(a) || next.equals(b)) {
                continue;
            }
            if (level.getBlockState(next).canOcclude()) {
                return false;
            }
        }
        return true;
    }

    private static Vec3 at(Vec3 center, Direction dir) {
        if (dir == Direction.UP) {
            return center.add(0, 0.95, 0);
        }
        return center.add(dir.getStepX() * 0.8, 0.1, dir.getStepZ() * 0.8);
    }

    private static Component text(MinecraftServer server, ReinforcedData.Reinforced entry) {
        MutableComponent owner = Component.empty();
        Team team = TeamData.get(server).find(entry.team()).orElse(null);
        if (team != null) {
            team.tagComponent().ifPresent(tag -> owner.append(tag).append(" "));
            owner.append(Component.literal(team.name()).withStyle(s -> s.withColor(team.color())));
        } else {
            owner.append(Component.literal(entry.team()));
        }

        return Component.empty()
                .append(Icons.item("iron_chestplate")).append(" ")
                .append(Component.literal("Reinforced").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append("\n").append(owner);
    }

    private static void spawn(ServerLevel level, Vec3 position, Component text, int version) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putIntArray("UUID", UUIDUtil.uuidToIntArray(UUID.randomUUID()));

        ListTag pos = new ListTag();
        pos.add(DoubleTag.valueOf(position.x));
        pos.add(DoubleTag.valueOf(position.y));
        pos.add(DoubleTag.valueOf(position.z));
        tag.put("Pos", pos);

        tag.putInt("glow_color_override", 0x4E4454);
        tag.putInt("start_interpolation", version);

        tag.put("text", ComponentSerialization.CODEC.encodeStart(NbtOps.INSTANCE, text).result().orElseThrow());
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putBoolean("see_through", false);
        tag.putInt("line_width", 200);
        tag.putFloat("view_range", 0.3f);

        CompoundTag transformation = new CompoundTag();
        transformation.put("translation", floats(0f, 0f, 0f));
        transformation.put("scale", floats(0.6f, 0.6f, 0.6f));
        transformation.put("left_rotation", floats(0f, 0f, 0f, 1f));
        transformation.put("right_rotation", floats(0f, 0f, 0f, 1f));
        tag.put("transformation", transformation);

        Entity label = EntityType.loadEntityRecursive(tag, level, new EntitySpawnRequest(EntitySpawnReason.COMMAND, false), e -> e);
        if (label != null) {
            level.addFreshEntityWithPassengers(label);
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }
}
