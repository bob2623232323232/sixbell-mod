package dev.packtoggles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Colour themes for the Sixbell Studios screen. Each theme has a background effect (Kind) drawn by FX.
 * Colours are ARGB.
 */
public record Theme(String id, String name, String sub, int bg, int card, int line, int accent, int accent2, Kind kind) {

    /** Background effect drawn behind the panel by FX. */
    public enum Kind { NONE, STARS, VOID, RAIN, SNOW, PETAL, EMBER, BUBBLES, LEAF, DIGITAL, GOLD, FOG, FIREFLY, GRID }

    private static final List<Theme> BASE = List.of(
            new Theme("ember",    "Ember",     "Warm coal glow",        0xFF1A1210, 0xFF2A1E1A, 0xFF3D2C26, 0xFFF2762B, 0xFFFFD23F, Kind.EMBER),
            new Theme("midnight", "Midnight",  "Stars over a dark sky", 0xFF0C1020, 0xFF161C33, 0xFF252D4D, 0xFF6C8CFF, 0xFFB38CFF, Kind.STARS),
            new Theme("void",     "Void",      "Drifting deep space",   0xFF07060C, 0xFF13111C, 0xFF221E30, 0xFF9B5CFF, 0xFF5CE1FF, Kind.VOID),
            new Theme("storm",    "Storm",     "Rain and lightning",    0xFF10161C, 0xFF1B242D, 0xFF2B3744, 0xFF4FB3E8, 0xFFA6E3FF, Kind.RAIN),
            new Theme("frost",    "Frost",     "Gentle snowfall",       0xFF121A22, 0xFF1E2A36, 0xFF2F3F50, 0xFF8FD3FF, 0xFFFFFFFF, Kind.SNOW),
            new Theme("sakura",   "Sakura",    "Falling petals",        0xFF1E1418, 0xFF2E1F25, 0xFF473039, 0xFFFF8FB8, 0xFFFFD1E0, Kind.PETAL),
            new Theme("ocean",    "Ocean",     "Rising bubbles",        0xFF081A1E, 0xFF10282E, 0xFF1C3D45, 0xFF1BC9B0, 0xFF5CE1FF, Kind.BUBBLES),
            new Theme("forest",   "Forest",    "Drifting leaves",       0xFF0F1810, 0xFF1A271B, 0xFF2B3D2C, 0xFF58D26F, 0xFFC6E86B, Kind.LEAF),
            new Theme("slate",    "Slate",     "Plain and calm",        0xFF16171A, 0xFF222428, 0xFF33363C, 0xFFE0E0E0, 0xFF9AA0A6, Kind.NONE),
            new Theme("matrix",   "Matrix",    "Falling green code",    0xFF040A06, 0xFF0B1A10, 0xFF143323, 0xFF2BFF7A, 0xFF9CFFC4, Kind.DIGITAL),
            new Theme("royal",    "Royal",     "Gold sparkle on navy",  0xFF0D1024, 0xFF171B3A, 0xFF2A3066, 0xFFFFC83D, 0xFFFFE9A6, Kind.GOLD),
            new Theme("neon",     "Neon",      "Synthwave grid",        0xFF0E0618, 0xFF1A0E2E, 0xFF35185A, 0xFFFF3DDC, 0xFF3DF2FF, Kind.GRID),
            new Theme("dusk",     "Dusk",      "Soft purple haze",      0xFF16111F, 0xFF211A30, 0xFF352A4D, 0xFFB57CFF, 0xFFFFA8D6, Kind.FOG),
            new Theme("aurora",   "Aurora",    "Glowing night lights",  0xFF07131A, 0xFF0E2230, 0xFF1A3A4D, 0xFF4DFFC3, 0xFF8C7CFF, Kind.FIREFLY),
            new Theme("crimson",  "Crimson",   "Deep red embers",       0xFF150809, 0xFF241012, 0xFF3F1A1D, 0xFFFF3B4A, 0xFFFF9A6B, Kind.EMBER),
            new Theme("lavender", "Lavender",  "Gentle purple petals",  0xFF17141F, 0xFF241F31, 0xFF3A3250, 0xFFC4A4FF, 0xFFEAD9FF, Kind.PETAL),
            new Theme("mint",     "Mint",      "Cool fresh bubbles",    0xFF0C1815, 0xFF14261F, 0xFF21402F, 0xFF6BFFC0, 0xFFD3FFEA, Kind.BUBBLES),
            new Theme("autumn",   "Autumn",    "Orange falling leaves", 0xFF1A120B, 0xFF281C12, 0xFF42301C, 0xFFFF8A2B, 0xFFE8C14A, Kind.LEAF),
            new Theme("glacier",  "Glacier",   "Icy blue snow",         0xFF0B1620, 0xFF132432, 0xFF21394D, 0xFF5CC8FF, 0xFFD6F3FF, Kind.SNOW),
            new Theme("abyss",    "Abyss",     "Deep dark space",       0xFF03050A, 0xFF0A0F1A, 0xFF152033, 0xFF3D7BFF, 0xFF8FE3FF, Kind.VOID),
            new Theme("storm2",   "Thunder",   "Heavy purple rain",     0xFF110E1A, 0xFF1C1829, 0xFF302943, 0xFF9D7BFF, 0xFFE0D4FF, Kind.RAIN),
            new Theme("mocha",    "Mocha",     "Warm coffee tones",     0xFF1A1411, 0xFF281F1A, 0xFF3F3128, 0xFFD9A066, 0xFFF0D2A8, Kind.NONE),
            new Theme("graphite", "Graphite",  "Dark with a blue edge", 0xFF0F1114, 0xFF1A1D22, 0xFF2A2F37, 0xFF4F8CFF, 0xFFA3C2FF, Kind.GRID)
    );

    /** The themes that come with the mod: the Studio ones first, then all the Ess Codes ones. */
    private static final List<Theme> BUILT_IN = essThemes(BASE);

    /** Themes the player made in Settings > Custom (config/sixbell-themes.json). */
    private static final List<Theme> CUSTOM = new ArrayList<>();
    private static final Path CUSTOM_FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-themes.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String CUSTOM_PREFIX = "custom_";

    /** Every theme the picker shows: the player's own first, then the built-in ones. */
    public static List<Theme> ALL = BUILT_IN;

    static {
        loadCustom();
        rebuild();
    }

    private static void rebuild() {
        List<Theme> all = new ArrayList<>(CUSTOM);
        all.addAll(BUILT_IN);
        ALL = java.util.Collections.unmodifiableList(all);
    }

    public boolean custom() { return id.startsWith(CUSTOM_PREFIX); }

    public static int customCount() { return CUSTOM.size(); }

    public static List<Theme> customs() { return java.util.Collections.unmodifiableList(CUSTOM); }

    private static String hex(int c) { return String.format(Locale.ROOT, "%06X", c & 0xFFFFFF); }

    /** "#RRGGBB", "RRGGBB" or "RGB" -> opaque ARGB colour, or -1 if it isn't a colour. */
    public static int parseHex(String s) {
        if (s == null) return -1;
        s = s.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 3) s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        if (s.length() != 6) return -1;
        try {
            return 0xFF000000 | Integer.parseInt(s, 16);
        } catch (Exception e) {
            return -1;
        }
    }

    private static void loadCustom() {
        try {
            if (!Files.exists(CUSTOM_FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(CUSTOM_FILE)).getAsJsonObject();
            if (!o.has("themes")) return;
            for (var e : o.getAsJsonArray("themes")) {
                JsonObject j = e.getAsJsonObject();
                int bg = parseHex(j.get("bg").getAsString()), card = parseHex(j.get("card").getAsString()), line = parseHex(j.get("line").getAsString());
                int a = parseHex(j.get("accent").getAsString()), a2 = parseHex(j.get("accent2").getAsString());
                if (bg < 0 || card < 0 || line < 0 || a < 0 || a2 < 0) continue;
                Kind k = Kind.NONE;
                try { k = Kind.valueOf(j.get("kind").getAsString()); } catch (Exception ignored) {
            dev.esscodes.SafeFiles.keepBroken(CUSTOM_FILE); }
                String name = j.get("name").getAsString();
                CUSTOM.add(new Theme(j.get("id").getAsString(), name, "Custom theme", bg, card, line, a, a2, k));
            }
        } catch (Exception ignored) {
        }
    }

    private static void saveCustom() {
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (Theme t : CUSTOM) {
                JsonObject j = new JsonObject();
                j.addProperty("id", t.id);
                j.addProperty("name", t.name);
                j.addProperty("bg", hex(t.bg));
                j.addProperty("card", hex(t.card));
                j.addProperty("line", hex(t.line));
                j.addProperty("accent", hex(t.accent));
                j.addProperty("accent2", hex(t.accent2));
                j.addProperty("kind", t.kind.name());
                a.add(j);
            }
            o.add("themes", a);
            dev.esscodes.SafeFiles.write(CUSTOM_FILE, GSON.toJson(o));
        } catch (Exception ignored) {
        }
    }

    /** Makes (or, for the same name, replaces) a custom theme and saves it. Returns it. */
    public static Theme saveCustom(String name, int bg, int card, int line, int accent, int accent2, Kind kind) {
        name = name == null ? "" : name.trim();
        if (name.isEmpty()) name = "My theme";
        if (name.length() > 24) name = name.substring(0, 24);
        String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        Theme t = new Theme(CUSTOM_PREFIX + slug, name, "Custom theme", 0xFF000000 | bg, 0xFF000000 | card, 0xFF000000 | line, 0xFF000000 | accent, 0xFF000000 | accent2, kind);
        CUSTOM.removeIf(x -> x.id.equals(t.id));
        CUSTOM.add(0, t);
        saveCustom();
        rebuild();
        return t;
    }

    public static void deleteCustom(String id) {
        if (CUSTOM.removeIf(x -> x.id.equalsIgnoreCase(id))) {
            saveCustom();
            rebuild();
        }
    }

    /** One line you can paste to a friend: SBT1;name;bg;card;line;accent;accent2;effect */
    public static String code(Theme t) {
        return "SBT1;" + t.name.replace(';', ' ') + ";" + hex(t.bg) + ";" + hex(t.card) + ";" + hex(t.line) + ";" + hex(t.accent) + ";" + hex(t.accent2) + ";" + t.kind.name();
    }

    /** Reads a code made by code(). Returns null if it isn't one. Nothing is saved. */
    public static Theme fromCode(String s) {
        if (s == null) return null;
        String[] p = s.trim().split(";");
        if (p.length != 8 || !p[0].equals("SBT1")) return null;
        int bg = parseHex(p[2]), card = parseHex(p[3]), line = parseHex(p[4]), a = parseHex(p[5]), a2 = parseHex(p[6]);
        if (bg < 0 || card < 0 || line < 0 || a < 0 || a2 < 0) return null;
        Kind k;
        try { k = Kind.valueOf(p[7].trim()); } catch (Exception e) { return null; }
        return new Theme("custom_draft", p[1].trim(), "Custom theme", bg, card, line, a, a2, k);
    }

    private static int blend(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static Kind kindOf(int scene) {
        return switch (scene) {
            case dev.esscodes.Theme.EMBERS -> Kind.EMBER;
            case dev.esscodes.Theme.STARS -> Kind.STARS;
            case dev.esscodes.Theme.SNOW -> Kind.SNOW;
            case dev.esscodes.Theme.RAIN -> Kind.RAIN;
            case dev.esscodes.Theme.FIREFLY -> Kind.FIREFLY;
            case dev.esscodes.Theme.BUBBLES -> Kind.BUBBLES;
            case dev.esscodes.Theme.DRIFT -> Kind.FOG;
            default -> Kind.NONE;
        };
    }

    /** The original Ess Codes themes, converted to this format (names already in the base list are skipped). */
    private static List<Theme> essThemes(List<Theme> base) {
        java.util.ArrayList<Theme> out = new java.util.ArrayList<>(base);
        for (dev.esscodes.Theme.Def d : dev.esscodes.Theme.THEMES) {
            boolean dup = false;
            for (Theme t : base) if (t.name.equalsIgnoreCase(d.name())) dup = true;
            if (dup) continue;
            int bg = blend(d.bgBot(), d.bgTop(), 0.55);
            out.add(new Theme("ess_" + d.name().toLowerCase().replaceAll("[^a-z0-9]+", "_"), d.name(), d.blurb(),
                    bg, blend(bg, 0xFFFFFFFF, 0.07), blend(bg, d.accent(), 0.28), d.accent(), d.accent2(), kindOf(d.scene())));
        }
        return java.util.Collections.unmodifiableList(out);
    }

    /** Finds a theme by its saved id, falling back to the first one. */
    public static Theme byId(String id) {
        if (id != null) for (Theme t : ALL) if (t.id.equalsIgnoreCase(id.trim())) return t;
        return BUILT_IN.get(0);
    }
}
