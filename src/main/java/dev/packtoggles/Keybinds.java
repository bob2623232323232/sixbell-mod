package dev.packtoggles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Extra hotkeys set on the Keybinds tab (config/sixbell-keys.json). They only fire while no screen is open. */
public final class Keybinds {
    public static final String[] LABELS = {"Open Overview", "Open Trims", "Open Discord", "Open Goals", "Open Settings",
            "Refresh balance", "Refresh team", "Copy trim /give", "Send trim to Discord", "Bot on / off", "Money HUD on / off"};
    private static final String[] IDS = {"overview", "trims", "discord", "goals", "settings",
            "balance", "team", "give", "sendtrim", "bot", "hud"};

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-keys.json");
    private static final int[] KEYS = new int[IDS.length];
    private static final boolean[] DOWN = new boolean[IDS.length];
    private static boolean loaded;

    private Keybinds() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (int i = 0; i < IDS.length; i++) if (o.has(IDS[i])) KEYS[i] = o.get(IDS[i]).getAsInt();
        } catch (Exception ignored) {
            dev.esscodes.SafeFiles.keepBroken(FILE);
        }
    }

    public static int get(int i) {
        load();
        return KEYS[i];
    }

    /** Binds a key (0 clears). A key can only do one thing, so it is removed from other actions. */
    public static void set(int i, int key) {
        load();
        if (key != 0) for (int k = 0; k < KEYS.length; k++) if (KEYS[k] == key) KEYS[k] = 0;
        KEYS[i] = key;
        DOWN[i] = true; // the key is still held right now: don't fire until it is pressed again
        try {
            JsonObject o = new JsonObject();
            for (int k = 0; k < IDS.length; k++) o.addProperty(IDS[k], KEYS[k]);
            dev.esscodes.SafeFiles.write(FILE, o.toString());
        } catch (Exception ignored) {
        }
    }

    public static String name(int key) {
        if (key == 0) return "-";
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return "Num " + (key - GLFW.GLFW_KEY_KP_0);
        if (key > 32 && key < 97) return String.valueOf((char) key).toUpperCase(Locale.ROOT);
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "Space";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_INSERT -> "Insert";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_PAGE_UP -> "Page Up";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "Page Down";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            case GLFW.GLFW_KEY_LEFT_ALT -> "Left Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "Right Alt";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "Left Ctrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "Right Ctrl";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "Left Shift";
            default -> "Key " + key;
        };
    }

    /** Called every client tick. */
    public static void tick(class_310 mc) {
        load();
        long window = mc.method_22683().method_4490();
        for (int i = 0; i < KEYS.length; i++) {
            boolean down = KEYS[i] != 0 && GLFW.glfwGetKey(window, KEYS[i]) == GLFW.GLFW_PRESS;
            boolean pressed = down && !DOWN[i];
            DOWN[i] = down;
            if (pressed && mc.field_1755 == null && mc.field_1724 != null) ToggleScreen.runKey(mc, i);
        }
    }
}
