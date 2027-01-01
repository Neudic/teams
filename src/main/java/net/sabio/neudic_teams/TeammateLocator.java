package net.sabio.neudic_teams;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class TeammateLocator {
    private static final String[] ARROWS = {"↑", "↑→", "→", "→↓", "↓", "←↓", "←", "←↑"};

    private TeammateLocator() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 == 0) {
                server.getPlayerList().getPlayers().forEach(player -> {
                    update(server, player);
                    showDistance(server, player);
                });
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && targetOf(item.getItem()) != null) {
                level.getServer().execute(item::discard);
            }
        });
    }

    static boolean give(ServerPlayer holder, UUID target, String name) {
        var inventory = holder.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (target.equals(targetOf(inventory.getItem(i)))) {
                return true;
            }
        }

        ItemStack stack = new ItemStack(Items.POISONOUS_POTATO);
        stack.remove(DataComponents.FOOD);
        stack.remove(DataComponents.CONSUMABLE);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("compass"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name + "'s Compass").withStyle(s -> s.withColor(0xFFAA00).withItalic(false)));
        CompoundTag tag = new CompoundTag();
        tag.putString("neudic_teams:locator_target", target.toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.LODESTONE_TRACKER, tracker(holder.level().getServer().getPlayerList().getPlayer(target)));
        return inventory.add(stack);
    }

    private static UUID targetOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        String id = data.copyTag().getStringOr("neudic_teams:locator_target", "");
        return id.isEmpty() ? null : UUID.fromString(id);
    }

    private static void showDistance(MinecraftServer server, ServerPlayer holder) {
        UUID uuid = targetOf(holder.getMainHandItem());
        if (uuid == null) {
            uuid = targetOf(holder.getOffhandItem());
        }
        if (uuid == null) { // if the holder doesn't have uuid (how?) or by some chance cant get the main hand or offhand item (what?)
            return;
        }
        ServerPlayer target = server.getPlayerList().getPlayer(uuid);
        String message = target == null ? "Teammate is offline" : target.getName().getString() + ": " + describe(holder, target);
        holder.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(message)));
    }

    private static LodestoneTracker tracker(ServerPlayer target) {
        Optional<GlobalPos> pos = target == null ? Optional.empty() : Optional.of(GlobalPos.of(target.level().dimension(), target.blockPosition()));
        return new LodestoneTracker(pos, false);
    }

    private static void update(MinecraftServer server, ServerPlayer holder) {
        Team team = TeamData.get(server).teamOf(holder.getUUID()).orElse(null);
        var inventory = holder.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            UUID target = targetOf(stack);
            if (target == null) {
                continue;
            }
            if (team == null || target.equals(holder.getUUID()) || !team.members().contains(target)) {
                inventory.setItem(i, ItemStack.EMPTY);
                continue;
            }
            LodestoneTracker next = tracker(server.getPlayerList().getPlayer(target));
            if (!next.equals(stack.get(DataComponents.LODESTONE_TRACKER))) {
                stack.set(DataComponents.LODESTONE_TRACKER, next);
            }
        }
    }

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
