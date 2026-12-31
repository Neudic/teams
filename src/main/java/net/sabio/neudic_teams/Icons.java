package net.sabio.neudic_teams;

import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.UUID;

public final class Icons {
    private static boolean warned;

    private Icons() {}

    public static Component head(UUID uuid, String name) {
        JsonObject profile = new JsonObject();
        profile.addProperty("uuid", uuid.toString());
        if (name != null) {
            profile.addProperty("name", name);
        }

        JsonObject json = new JsonObject();
        json.addProperty("type", "object");
        json.addProperty("object", "player");
        json.add("player", profile);
        return parse(json);
    }

    public static Component item(String sprite) {
        return atlas("minecraft:items", "minecraft:item/" + sprite);
    }

    public static Component block(String sprite) {
        return atlas("minecraft:blocks", "minecraft:block/" + sprite);
    }

    private static Component atlas(String atlas, String sprite) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "object");
        json.addProperty("object", "atlas");
        json.addProperty("atlas", atlas);
        json.addProperty("sprite", sprite);
        return parse(json);
    }

    private static Component parse(JsonObject json) {
        DataResult<Component> parsed = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json);
        Component component = parsed.result().orElse(null);
        if (component == null) {
            if (!warned) {
                warned = true;
                NeudicTeams.LOGGER.warn("Couldn't build icon, dialogs will show without icons! (Report to GitHub!!!)");
            }
            return Component.empty();
        }
        return component;
    }
}
