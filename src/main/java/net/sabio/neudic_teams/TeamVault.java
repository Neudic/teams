package net.sabio.neudic_teams;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class TeamVault extends SimpleContainer {
    private final Runnable onChange;
    private int unlocked;

    public TeamVault(int unlocked, Runnable onChange) {
        super(27);
        this.onChange = onChange;
        this.unlocked = Math.clamp(unlocked, 1, 27);
        showLocked();
    }

    public int unlocked() {
        return unlocked;
    }

    public boolean isLocked(int slot) {
        return slot >= unlocked;
    }

    @Override
    public boolean canPlaceItem(int slot, @NonNull ItemStack stack) {
        return !isLocked(slot);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        onChange.run();
    }

    public void unlockTo(int slots) {
        int target = Math.clamp(slots, unlocked, 27);
        if (target == unlocked) return;

        for (int i = unlocked; i < target; i++) {
            super.setItem(i, ItemStack.EMPTY);
        }
        unlocked = target;
        showLocked();
    }

    public void restore(List<ItemStack> items) {
        for (int i = 0; i < Math.min(unlocked, items.size()); i++) {
            super.setItem(i, items.get(i).copy());
        }
    }

    public List<ItemStack> snapshot() {
        List<ItemStack> items = new ArrayList<>(27);
        for (int i = 0; i < 27; i++) {
            items.add(i < unlocked ? getItem(i).copy() : ItemStack.EMPTY);
        }
        return items;
    }

    private void showLocked() {
        for (int i = unlocked; i < 27; i++) {
            super.setItem(i, placeholder(i, i == unlocked));
        }
    }

    private static ItemStack placeholder(int slot, boolean next) {
        int level = TeamVaultCurve.levelForSlot(slot + 1);
        ItemStack stack = new ItemStack(next ? Items.STAINED_GLASS_PANE.orange() : Items.STAINED_GLASS_PANE.gray());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal((next ? "Next slot - lv " : "Locked - lv ") + level).withStyle(s -> s.withColor(next ? 0xFFAA00 : 0x777777).withItalic(true)));
        return stack;
    }
}
