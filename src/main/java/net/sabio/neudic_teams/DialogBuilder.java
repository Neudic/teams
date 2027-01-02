package net.sabio.neudic_teams;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;

import java.awt.*;
import java.util.List;

public final class DialogBuilder {
    public record Option(String id, Component display, boolean initial) {}

    private final JsonObject root = new JsonObject();
    private final JsonArray body = new JsonArray();
    private final JsonArray inputs = new JsonArray();
    private final JsonArray actions = new JsonArray();
    private final JsonArray plainBody = new JsonArray();
    private boolean hasItemRows;
    private int buttonWidth = 150;

    private DialogBuilder(Component title) {
        root.addProperty("type", "multi_action");
        root.add("title", json(title));
        root.addProperty("can_close_with_escape", true);
        root.addProperty("pause", false);
        root.addProperty("after_action", "close");
        root.addProperty("columns", 2);
    }

    public static DialogBuilder create(Component title) {
        return new DialogBuilder(title);
    }

    public DialogBuilder columns(int columns) {
        root.addProperty("columns", columns);
        return this;
    }

    public DialogBuilder buttonWidth(int width) {
        buttonWidth = width;
        return this;
    }

    public DialogBuilder text(Component contents) {
        JsonObject message = plainMessage(contents);
        body.add(message);
        plainBody.add(message);
        return this;
    }

    public DialogBuilder itemRow(String itemId, Component description) {
        JsonObject stack = new JsonObject();
        stack.addProperty("id", itemId);
        stack.addProperty("count", 1);

        JsonObject text = new JsonObject();
        text.add("contents", json(description));
        text.addProperty("width", 220);

        JsonObject item = new JsonObject();
        item.addProperty("type", "item");
        item.add("item", stack);
        item.add("description", text);
        item.addProperty("show_decorations", false);
        item.addProperty("show_tooltip", false);

        body.add(item);
        plainBody.add(plainMessage(description));
        hasItemRows = true;
        return this;
    }

    private static JsonObject plainMessage(Component contents) {
        JsonObject message = new JsonObject();
        message.addProperty("type", "plain_message");
        message.add("contents", json(contents));
        message.addProperty("width", 280);
        return message;
    }

    public DialogBuilder textInput(String key, Component label, int maxLength, String initial) {
        JsonObject input = new JsonObject();
        input.addProperty("type", "text");
        input.addProperty("key", key);
        input.add("label", json(label));
        input.addProperty("width", 250);
        input.addProperty("max_length", maxLength);
        input.addProperty("initial", initial);
        inputs.add(input);
        return this;
    }

    public DialogBuilder options(String key, Component label, List<Option> options) {
        JsonObject input = new JsonObject();
        input.addProperty("type", "single_option");
        input.addProperty("key", key);
        input.add("label", json(label));
        input.addProperty("width", 250);
        JsonArray entries = new JsonArray();
        for (Option option : options) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", option.id());
            entry.add("display", json(option.display()));
            entry.addProperty("initial", option.initial());
            entries.add(entry);
        }
        input.add("options", entries);
        inputs.add(input);
        return this;
    }

    public DialogBuilder button(Component label, String tooltip, String command) {
        actions.add(buttonJson(label, tooltip, customAction("custom", "payload", "command", command)));
        return this;
    }

    public DialogBuilder button(String label, String tooltip, String command) {
        return button(Component.literal(label), tooltip, command);
    }

    public DialogBuilder templateButton(Component label, String tooltip, String template) {
        actions.add(buttonJson(label, tooltip, customAction("dynamic/custom", "additions", "command", template)));
        return this;
    }

    public DialogBuilder templateButton(String label, String tooltip, String template) {
        return templateButton(Component.literal(label), tooltip, template);
    }

    public DialogBuilder exit(String label, String command) {
        JsonObject action = command == null ? null : customAction("custom", "payload", "command", command);
        root.add("exit_action", buttonJson(Component.literal(label), null, action));
        return this;
    }

    public void send(ServerPlayer player) {
        if (!inputs.isEmpty()) {
            root.add("inputs", inputs);
        }
        root.add("actions", actions);

        Dialog dialog = parse(body);
        if (dialog == null & hasItemRows) {
            dialog = parse(plainBody);
        }
        if (dialog == null) {
            return;
        }
        player.connection.send(new ClientboundShowDialogPacket(Holder.direct(dialog)));
    }

    private Dialog parse(JsonArray bodyElements) {
        root.add("body", bodyElements);
        DataResult<Dialog> parsed = Dialog.DIRECT_CODEC.parse(JsonOps.INSTANCE, root);
        Dialog dialog = parsed.result().orElse(null);
        if (dialog == null) {
            NeudicTeams.LOGGER.error("Couldn't build dialog!!!");
        }
        return dialog;
    }

    private static JsonObject customAction(String type, String field, String key, String value) {
        JsonObject data = new JsonObject();
        data.addProperty(key, value);
        JsonObject action = new JsonObject();
        action.addProperty("type", type);
        action.addProperty("id", Identifier.fromNamespaceAndPath(NeudicTeams.MOD_ID, "command").toString());
        action.add(field, data);
        return action;
    }

    private JsonObject buttonJson(Component label, String tooltip, JsonObject action) {
        JsonObject button = new JsonObject();
        button.add("label", json(label));
        if (tooltip != null) {
            button.add("tooltip", json(Component.literal(tooltip).withStyle(s -> s.withColor(0xFFFFFF))));
        }
        button.addProperty("width", buttonWidth);
        if (action != null) {
            button.add("action", action);
        }
        return button;
    }

    private static JsonElement json(Component component) {
        DataResult<JsonElement> encoded = ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component);
        return encoded.result().orElseGet(() -> new JsonPrimitive(component.getString()));
    }
}
