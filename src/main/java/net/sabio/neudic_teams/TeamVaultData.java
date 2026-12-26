package net.sabio.neudic_teams;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TeamVaultData extends SavedData {
    private record Stored(int unlocked, List<ItemStack> items) {
        static final Codec<Stored> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("unlocked", 1).forGetter(Stored::unlocked),
                ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(Stored::items)
        ).apply(i, Stored::new));
    }

    private final Map<String, Stored> stored = new HashMap<>();
    private final Map<String, TeamVault> live = new HashMap<>();

    private static final Codec<TeamVaultData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Stored.CODEC).fieldOf("vaults").forGetter(TeamVaultData::snapshot)
    ).apply(i, TeamVaultData::new));

    public static final SavedDataType<TeamVaultData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "vaults"),
            TeamVaultData::new,
            CODEC,
            null
    );

    public TeamVaultData() {}

    private TeamVaultData(Map<String, Stored> loaded) {
        stored.putAll(loaded);
    }

    public static TeamVaultData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    private Map<String, Stored> snapshot() {
        Map<String, Stored> out = new HashMap<>(stored);
        live.forEach((key, vault) -> out.put(key, new Stored(vault.unlocked(), vault.snapshot())));
        return out;
    }

    public TeamVault vault(Team team) {
        String key = team.name().toLowerCase(Locale.ROOT);
        int slots = TeamVaultCurve.slotsAt(team.level());

        TeamVault vault = live.get(key);
        if (vault != null) {
            vault.unlockTo(slots);
            return vault;
        }

        Stored saved = stored.get(key);
        vault = new TeamVault(Math.max(saved == null ? 1 : saved.unlocked(), slots), this::setDirty);
        if (saved != null) {
            vault.restore(saved.items());
        }
        live.put(key, vault);
        setDirty();
        return vault;
    }

    public void open(ServerPlayer player, Team team) {
        TeamVault vault = vault(team);
        Component title = Component.literal(team.name() + " Vault ").append(Component.literal("(" + vault.unlocked() + "/27)").withStyle(s -> s.withColor(0x777777)));
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new VaultMenu(id, inventory, vault), title));
    }

    public int release(Team team, ServerPlayer recipient) {
        String key = team.name().toLowerCase(Locale.ROOT);
        if (!live.containsKey(key) && !stored.containsKey(key)) {
            return 0;
        }

        TeamVault vault = vault(team);
        for (ServerPlayer viewer : recipient.level().getServer().getPlayerList().getPlayers()) {
            if (viewer.containerMenu instanceof VaultMenu menu && menu.vault() == vault) {
                viewer.closeContainer();
            }
        }

        int stacks = 0;
        for (ItemStack stack : vault.snapshot()) {
            if (stack.isEmpty()) continue;
            stacks++;
            ItemStack rest = stack.copy();
            recipient.getInventory().add(rest);
            if (!rest.isEmpty()) recipient.drop(rest, false);
        }
        live.remove(key);
        stored.remove(key);
        setDirty();
        return stacks;
    }
}
