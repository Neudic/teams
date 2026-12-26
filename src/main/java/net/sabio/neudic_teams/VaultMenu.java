package net.sabio.neudic_teams;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;

public class VaultMenu extends ChestMenu {
    private final TeamVault vault;

    public VaultMenu(int containerId, Inventory inventory, TeamVault vault) {
        super(MenuType.GENERIC_9x3, containerId, inventory, vault, 3);
        this.vault = vault;
    }

    public TeamVault vault() {
        return vault;
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        if (slotIndex >= 0 && slotIndex < 27 && vault.isLocked(slotIndex)) return;
        super.clicked(slotIndex, buttonNum, containerInput, player);
    }
}
