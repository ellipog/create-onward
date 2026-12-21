package com.zurrtum.create.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

import static com.zurrtum.create.Create.MOD_ID;

public class AllKeys {
    public static final List<KeyMapping> ALL = new ArrayList<>();
    public static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "binding"));
    public static final KeyMapping TOOL_MENU = register("toolmenu", InputConstants.KEY_LALT);
    public static final KeyMapping TOOLBELT = register("toolbelt", InputConstants.KEY_LALT);
    public static final KeyMapping ROTATE_MENU = register("rotate_menu", InputConstants.UNKNOWN.getValue());
    public static final KeyMapping SHIFT_MODIFIER = register(new ModifierKeyMapping("shift_modifier", InputConstants.KEY_LSHIFT));
    public static final KeyMapping CTRL_MODIFIER = register(new ModifierKeyMapping("ctrl_modifier", InputConstants.KEY_LCONTROL));
    public static final KeyMapping ALT_MODIFIER = register(new ModifierKeyMapping("alt_modifier", InputConstants.KEY_LALT));

    private static KeyMapping register(String name, int code) {
        return register(new KeyMapping("create.keyinfo." + name, code, CATEGORY));
    }

    private static KeyMapping register(KeyMapping key) {
        ALL.add(key);
        return key;
    }

    public static void register() {
    }

    public static boolean shiftDown() {
        return isDown(SHIFT_MODIFIER, Minecraft.getInstance().hasShiftDown());
    }

    public static boolean ctrlDown() {
        return isDown(CTRL_MODIFIER, Minecraft.getInstance().hasControlDown());
    }

    public static boolean altDown() {
        return isDown(ALT_MODIFIER, Minecraft.getInstance().hasAltDown());
    }

    private static boolean isDown(KeyMapping modifier, boolean standard) {
        if (modifier.isDefault()) {
            return standard;
        }
        if (modifier.key.getType() == InputConstants.Type.KEYBOARD) {
            return !modifier.isUnbound() && InputConstants.isKeyDown(modifier.key.getValue());
        }
        return modifier.isDown();
    }

    /**
     * Shares its key with other mappings without showing a conflict
     */
    public static class ModifierKeyMapping extends KeyMapping {
        private ModifierKeyMapping(String name, int code) {
            super("create.keyinfo." + name, code, CATEGORY);
        }

        @Override
        public boolean same(KeyMapping that) {
            return false;
        }
    }
}
