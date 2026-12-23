package dev.packtoggles;

import java.io.ByteArrayOutputStream;
import com.mojang.authlib.GameProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1068;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_124;
import net.minecraft.class_156;
import net.minecraft.class_1304;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_490;
import net.minecraft.class_5321;
import net.minecraft.class_5481;
import net.minecraft.class_638;
import net.minecraft.class_640;
import net.minecraft.class_6880;
import net.minecraft.class_7225;
import net.minecraft.class_745;
import net.minecraft.class_7532;
import net.minecraft.class_7924;
import net.minecraft.class_8053;
import net.minecraft.class_8054;
import net.minecraft.class_8056;
import net.minecraft.class_8685;
import net.minecraft.class_9334;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

/**
 * Sixbell Studios: the one panel for everything. Money overview, combo / team / auction trackers, 3D armor-trim preview,
 * a Discord bot (slash commands, chat bridge, fun games), players, voice chat info, training and settings. Everything is drawn by hand in render(); vanilla Buttons are transparent click areas. Mouse dragging
 * (sliders, preview rotation) is polled each frame.
 */
public class ToggleScreen extends class_437 {
    private static final int TEXT = 0xFFF5E8DD, GREEN = 0xFF58D26F, RED = 0xFFE0564F, AMBER = 0xFFF0B429;
    private static final String[] TABS = {"Overview", "Combo", "Team", "Auctions", "Trims", "Discord", "Players", "Voice Chat", "Training", "Goal", "Season", "Server", "Keybinds", "Badges", "Themes", "Symbols", "Settings"};
    private static final int T_OVERVIEW = 0, T_COMBO = 1, T_TEAM = 2, T_AUCTIONS = 3, T_TRIMS = 4, T_DISCORD = 5, T_PLAYERS = 6, T_VOICE = 7, T_TRAIN = 8, T_GOAL = 9, T_SEASON = 10, T_SERVER = 11, T_KEYS = 12, T_BADGES = 13, T_THEMES = 14, T_SYMBOLS = 15, T_SETTINGS = 16;
    /** Which bitmap in ICONS each tab uses. */
    private static final int[] TAB_ICON = {7, 3, 8, 9, 0, 1, 2, 4, 5, 10, 12, 11, 13, 14, 15, 16, 6};
    private static final String[] INTENSITY = {"Low", "Medium", "High"};
    private static final String[] SET_CHIPS = {"Quick", "Layout", "Theme", "Display", "Money", "Trackers", "Team", "Tabs"};
    /** Page id behind each settings chip (id 3 was the removed Colors page, id 8 is the custom theme editor). */
    private static final int[] SET_CHIP_ID = {9, 0, 1, 2, 4, 5, 6, 7};
    private static final String[] SPEED = {"Slow", "Normal", "Fast"};
    private static final float[] SPEED_MUL = {0.6f, 1f, 1.5f};
    private static final String[] STYLE = {"Solid", "Soft", "Glass"};
    private static final float[] STYLE_A = {1f, 0.88f, 0.7f};
    private static final String[] GLOWS = {"Soft", "Strong"};

    // layouts
    private static final int L_CLASSIC = 0, L_RAIL = 1, L_TABS = 2, L_DOCK = 3, L_RADIAL = 4;
    private static final String[] LAYOUTS = {"Classic", "Rail", "Tabs", "Dock", "Radial"};
    private static final String[] LAYOUT_SUB = {"Sidebar with labels", "Slim icon rail", "Pill tabs across the top",
            "Magnifying dock at the bottom", "Wheel menu, Tab to open"};

    // trims data
    static final String[] PATTERNS = {"Sentry", "Dune", "Coast", "Wild", "Ward", "Eye", "Vex", "Tide", "Snout",
            "Rib", "Spire", "Wayfinder", "Shaper", "Silence", "Raiser", "Host", "Flow", "Bolt"};
    static final String[] MATS = {"Quartz", "Iron", "Netherite", "Redstone", "Copper", "Gold",
            "Emerald", "Diamond", "Lapis", "Amethyst", "Resin"};
    static final int[] MAT_COL = {0xFFE3D4C4, 0xFFCECACA, 0xFF625859, 0xFF971607, 0xFFB4684D, 0xFFDEB12D,
            0xFF11A036, 0xFF6EECD2, 0xFF416E97, 0xFF9A5CC6, 0xFFFC7812};
    static final String[] ARMOR_NAMES = {"Leather", "Chainmail", "Iron", "Gold", "Diamond", "Netherite"};
    static final String[] ARMOR_IDS = {"leather", "chainmail", "iron", "golden", "diamond", "netherite"};
    private static final String[] PIECE_NAMES = {"Helmet", "Chest", "Legs", "Boots", "Showcase", "Random"};
    private static final class_1304[] SLOTS = {class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};

    // session + saved state
    private static int layout = L_RAIL;
    /** The armor / material / pattern the chips show as picked. They apply to the piece in editSlot (4 = all pieces). */
    private static int armorType = 5, material = 0, pattern = 0;
    /** What each piece (helmet, chest, legs, boots) really wears, so every piece can have its own trim. */
    private static final int[] pArmor = {5, 5, 5, 5}, pMat = {0, 0, 0, 0}, pPat = {0, 0, 0, 0};
    private static int editSlot = 4;
    private static final String[] EDIT_NAMES = {"Helmet", "Chest", "Legs", "Boots", "All"};
    private static final boolean[] pieceOn = {true, true, true, true};
    private static boolean showcase = false, sway = true, followCursor = false, glowStrong = false;
    private static int speedIdx = 1, styleIdx = 0;
    private static final boolean customOn = false; // custom colours were removed with the Colors page
    private static int customAccent = 0xFFF2762B, customAccent2 = 0xFFFFB347;
    private static float viewYaw = 0.35f;
    private static boolean equipDirty = true;
    private static final boolean ESSENTIAL = FabricLoader.getInstance().isModLoaded("essential");
    private static boolean prefsLoaded = false;

    private final class_437 parent;
    private final FX fx = new FX();
    private final Map<String, Float> eased = new HashMap<>();
    private final Map<String, class_4185> hits = new HashMap<>();
    private int tab = 0, setChip = 9;
    private int bindingKey = -1, ctSel = 3;
    private float openT = 0, tabT = 1;
    private int tabDir = 1;
    private float selX = Float.NaN, selY = 0, selVX = 0, selVY = 0;
    private long lastNanos = System.nanoTime();
    private float dt = 0.016f, time = 0, partialTick = 0;
    private class_2561 status = class_2561.method_43473();
    private Theme theme = Theme.byId(Config.theme);
    private int cAccent, cAccent2, cBg, cCard, cLine;
    private boolean colorsInit = false;

    // text fields
    private class_342 search, tokenBox, chanBox, userBox, chatBox, chatChanBox;
    private int discPage = 0;   // 0 = bot, 1 = chat (both live on the Discord tab)
    private String chatText = "";
    private final List<class_342> fields = new ArrayList<>();
    private String searchText = "";
    private boolean searchActive = false, building = false, dirty = false, refocus = false;
    private boolean radialOpen = false;

    // layout
    private int px, py, pw, ph, cx, cw, top, bottom, baseCx;
    private int tabStep = 34, tabH = 28;
    private int applyX, applyY, applyW = 150, applyH = 24;
    private int closeX, nameX, nameW, stX, stW, searchX, searchW;

    // trims tab
    private class_745 dummy;
    private boolean worldMissing = false;
    private float showTimer = 0;
    private int[] prevBox = new int[4];
    private boolean prevDrag = false;
    private int lastMx = 0;
    private final List<int[]> rEdit = new ArrayList<>(), rArmor = new ArrayList<>(), rPiece = new ArrayList<>(), rMat = new ArrayList<>(), rPat = new ArrayList<>();
    private final List<Integer> patIdx = new ArrayList<>();
    private int yLE, yLA, yLB, yLC, yLD;

    // shared mouse state (colour sliders)
    private boolean wasPressed = false;
    private int sliderDrag = -1;

    public ToggleScreen(class_437 parent) {
        super(class_2561.method_43471("screen.packtoggles.title"));
        this.parent = parent;
        loadPrefs();
        PackTogglesClient.LOG.info("[Sixbell Studios] screen opened: build 3.1.0, layout={}, essential={}", LAYOUTS[layout], ESSENTIAL);
    }

    // ---------------- saved settings ----------------
    private static Path tokenPath() { return FabricLoader.getInstance().getConfigDir().resolve("sixbell-DISCORD-TOKEN-do-not-share.txt"); }
    private static Path prefsPath() { return FabricLoader.getInstance().getConfigDir().resolve("trim-studio.properties"); }

    private static int geti(Properties p, String k, int d) {
        try { return Integer.parseInt(p.getProperty(k, "" + d).trim()); } catch (Exception e) { return d; }
    }

    private static boolean getb(Properties p, String k, boolean d) { return Boolean.parseBoolean(p.getProperty(k, "" + d).trim()); }

    private static int clampi(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Writes the picked armor / material / pattern into the piece being edited (or all four pieces). */
    private static void commit() {
        for (int i = 0; i < 4; i++) {
            if (editSlot != 4 && editSlot != i) continue;
            pArmor[i] = armorType;
            pMat[i] = material;
            pPat[i] = pattern;
        }
        equipDirty = true;
    }

    /** Sets all four pieces to one look (Discord commands, Fun page, random, showcase). */
    private static void setAll(int armor, int mat, int pat) {
        armorType = clampi(armor, 0, ARMOR_NAMES.length - 1);
        material = clampi(mat, 0, MATS.length - 1);
        pattern = clampi(pat, 0, PATTERNS.length - 1);
        editSlot = 4;
        commit();
    }

    /** Picks which piece the chips edit; the chips then show that piece's current look. */
    private static void selectEdit(int slot) {
        editSlot = slot;
        if (slot < 4) { armorType = pArmor[slot]; material = pMat[slot]; pattern = pPat[slot]; }
    }

    private static boolean mixedSet() {
        for (int i = 1; i < 4; i++) if (pArmor[i] != pArmor[0] || pMat[i] != pMat[0] || pPat[i] != pPat[0]) return true;
        return false;
    }

    static void loadPrefs() {
        if (prefsLoaded) return;
        prefsLoaded = true;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(prefsPath())) { p.load(in); } catch (Exception e) { return; }
        layout = clampi(geti(p, "layout", layout), 0, 4);
        armorType = clampi(geti(p, "armor", armorType), 0, ARMOR_NAMES.length - 1);
        material = clampi(geti(p, "material", material), 0, MATS.length - 1);
        pattern = clampi(geti(p, "pattern", pattern), 0, PATTERNS.length - 1);
        Arrays.fill(pArmor, armorType);
        Arrays.fill(pMat, material);
        Arrays.fill(pPat, pattern);
        for (int i = 0; i < 4; i++) {
            pArmor[i] = clampi(geti(p, "armor" + i, pArmor[i]), 0, ARMOR_NAMES.length - 1);
            pMat[i] = clampi(geti(p, "material" + i, pMat[i]), 0, MATS.length - 1);
            pPat[i] = clampi(geti(p, "pattern" + i, pPat[i]), 0, PATTERNS.length - 1);
        }
        String pcs = p.getProperty("pieces", "1111");
        for (int i = 0; i < 4; i++) pieceOn[i] = pcs.length() <= i || pcs.charAt(i) == '1';
        sway = getb(p, "sway", sway);
        followCursor = getb(p, "follow", followCursor);
        glowStrong = getb(p, "glowStrong", glowStrong);
        speedIdx = clampi(geti(p, "speed", speedIdx), 0, 2);
        styleIdx = clampi(geti(p, "style", styleIdx), 0, 2);
        customAccent = 0xFF000000 | geti(p, "accent", customAccent);
        customAccent2 = 0xFF000000 | geti(p, "accent2", customAccent2);
        String oldToken = p.getProperty("dc.token", ""); // before 1.4.0 the token lived in this file
        DiscordBot.token = oldToken;
        try { if (Files.exists(tokenPath())) DiscordBot.token = Files.readString(tokenPath()).trim(); }
        catch (Exception e) { PackTogglesClient.LOG.warn("Could not read the Discord token file", e); }
        DiscordBot.logPrivate = getb(p, "dc.private", false);
        DiscordBot.channelId = p.getProperty("dc.channel", "");
        DiscordBot.userId = p.getProperty("dc.user", "");
        DiscordBot.listen = getb(p, "dc.listen", true);
        DiscordBot.autoPost = getb(p, "dc.autopost", false);
        DiscordBot.relay = getb(p, "dc.relay", false);
        DiscordBot.chatChannelId = p.getProperty("dc.chatchannel", "");
        DiscordBot.logChat = getb(p, "dc.logchat", false);
        DiscordBot.hourly = getb(p, "dc.hourly", false);
        DiscordBot.sayOn = getb(p, "dc.say", true);
        DiscordBot.chatEmbeds = getb(p, "dc.embeds", true);
        DiscordBot.lockToken = getb(p, "dc.lock", false);
        DiscordBot.autoConnect = getb(p, "dc.auto", true);
        Fun.on = getb(p, "fun.on", true);
        if (!oldToken.isEmpty()) savePrefs(); // moves the token out
    }

    static void savePrefs() {
        Properties p = new Properties();
        p.setProperty("layout", "" + layout);
        p.setProperty("armor", "" + armorType);
        p.setProperty("material", "" + material);
        p.setProperty("pattern", "" + pattern);
        for (int i = 0; i < 4; i++) {
            p.setProperty("armor" + i, "" + pArmor[i]);
            p.setProperty("material" + i, "" + pMat[i]);
            p.setProperty("pattern" + i, "" + pPat[i]);
        }
        StringBuilder pcs = new StringBuilder();
        for (boolean b : pieceOn) pcs.append(b ? '1' : '0');
        p.setProperty("pieces", pcs.toString());
        p.setProperty("sway", "" + sway);
        p.setProperty("follow", "" + followCursor);
        p.setProperty("glowStrong", "" + glowStrong);
        p.setProperty("speed", "" + speedIdx);
        p.setProperty("style", "" + styleIdx);
        p.setProperty("accent", "" + (customAccent & 0xFFFFFF));
        p.setProperty("accent2", "" + (customAccent2 & 0xFFFFFF));
        p.setProperty("dc.private", "" + DiscordBot.logPrivate);
        // If the token file can't be written, keep the token here so it is not lost.
        try { dev.esscodes.SafeFiles.write(tokenPath(), DiscordBot.token); }
        catch (Exception e) { p.setProperty("dc.token", DiscordBot.token); PackTogglesClient.LOG.warn("Could not save the Discord token file", e); }
        p.setProperty("dc.channel", DiscordBot.channelId);
        p.setProperty("dc.user", DiscordBot.userId);
        p.setProperty("dc.listen", "" + DiscordBot.listen);
        p.setProperty("dc.autopost", "" + DiscordBot.autoPost);
        p.setProperty("dc.relay", "" + DiscordBot.relay);
        p.setProperty("dc.chatchannel", DiscordBot.chatChannelId);
        p.setProperty("dc.logchat", "" + DiscordBot.logChat);
        p.setProperty("dc.hourly", "" + DiscordBot.hourly);
        p.setProperty("dc.say", "" + DiscordBot.sayOn);
        p.setProperty("dc.embeds", "" + DiscordBot.chatEmbeds);
        p.setProperty("dc.lock", "" + DiscordBot.lockToken);
        p.setProperty("dc.auto", "" + DiscordBot.autoConnect);
        p.setProperty("fun.on", "" + Fun.on);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            p.store(out, "Sixbell Studios settings");
            dev.esscodes.SafeFiles.write(prefsPath(), out.toByteArray());
        }
        catch (Exception e) { PackTogglesClient.LOG.warn("Could not save Sixbell Studios settings", e); }
    }

    // ---------------- shared logic (also used by the Discord bot) ----------------
    private static final String[] PIECE_IDS = {"_helmet", "_chestplate", "_leggings", "_boots"};

    static String giveCommand() { return giveCommandFor(armorType, material, pattern, editSlot < 4 ? PIECE_IDS[editSlot] : "_chestplate"); }

    static String giveCommandFor(int armor, int mat, int pat) { return giveCommandFor(armor, mat, pat, "_chestplate"); }

    static String giveCommandFor(int armor, int mat, int pat, String piece) {
        return "/give @s " + ARMOR_IDS[armor] + piece + "[trim={pattern:\"" + PATTERNS[pat].toLowerCase(Locale.ROOT)
                + "\",material:\"" + MATS[mat].toLowerCase(Locale.ROOT) + "\"}]";
    }

    /** Puts a loadout into the Trims tab (used by the Fun page's "Wear it"). */
    static void useLoadout(int armor, int mat, int pat) {
        setAll(armor, mat, pat);
    }

    static String loadoutText() {
        if (mixedSet()) {
            StringBuilder sb = new StringBuilder("**Mixed set**");
            String[] pn = {"Helmet", "Chest", "Legs", "Boots"};
            for (int i = 0; i < 4; i++) sb.append("\n").append(pn[i]).append(": **").append(ARMOR_NAMES[pArmor[i]]).append("** + **")
                    .append(PATTERNS[pPat[i]]).append("** in **").append(MATS[pMat[i]]).append("**");
            return sb.toString();
        }
        return "**" + ARMOR_NAMES[armorType] + "** armor with the **" + PATTERNS[pattern] + "** trim in **" + MATS[material] + "**\n`" + giveCommand() + "`";
    }

    static String randomTrim() {
        Random r = new Random();
        setAll(r.nextInt(ARMOR_NAMES.length), r.nextInt(MATS.length), r.nextInt(PATTERNS.length));
        return loadoutText();
    }

    static String setLoadout(String args) {
        int a = -1, m = -1, p = -1;
        for (String w : args.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
            for (int i = 0; i < ARMOR_NAMES.length; i++) if (w.equals(ARMOR_NAMES[i].toLowerCase(Locale.ROOT)) || w.equals(ARMOR_IDS[i])) a = i;
            for (int i = 0; i < PATTERNS.length; i++) if (w.equals(PATTERNS[i].toLowerCase(Locale.ROOT))) p = i;
            for (int i = 0; i < MATS.length; i++) if (w.equals(MATS[i].toLowerCase(Locale.ROOT))) m = i;
        }
        if (a < 0 && m < 0 && p < 0) return "Usage: `/set armor:diamond pattern:wild material:gold`";
        setAll(a >= 0 ? a : armorType, m >= 0 ? m : material, p >= 0 ? p : pattern);
        return loadoutText();
    }

    // ---- Discord /players ----
    /** Online players from the tab list. Call on the game thread. */
    static String playersText() {
        class_310 mc = class_310.method_1551();
        if (mc.method_1562() == null) return "Not in a world or server right now";
        List<String> names = new ArrayList<>();
        for (class_640 i : mc.method_1562().method_2880()) names.add(i.method_2966().name());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        if (names.isEmpty()) return "No players online";
        return "**Players online (" + names.size() + "):** " + String.join(", ", names);
    }

    // ---------------- helpers ----------------
    private float ease(String key, float target, float speed) {
        float v = eased.getOrDefault(key, target);
        v += (target - v) * Math.min(1f, dt * speed);
        eased.put(key, v);
        return v;
    }

    private static float eo(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        return 1f - u * u * u;
    }

    private float stag(int i) { return eo((tabT - Math.min(i, 12) * 0.04f) / 0.55f); }

    private void restartEntrance(int dir) { tabT = 0; tabDir = dir; }

    private static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    private static int alpha(int rgb, float a) {
        return ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static int lum(int c) { return ((c >> 16 & 255) * 299 + (c >> 8 & 255) * 587 + (c & 255) * 114) / 1000; }

    /** Standard "source over destination" blend for ARGB ints. */
    private static int over(int d, int s) {
        int sa = s >>> 24;
        if (sa == 0) return d;
        if (sa == 255) return s;
        int da = d >>> 24;
        if (da == 0) return s;
        float a = sa / 255f, ba = da / 255f, oa = a + ba * (1 - a);
        int r = Math.round(((s >> 16 & 255) * a + (d >> 16 & 255) * ba * (1 - a)) / oa);
        int g = Math.round(((s >> 8 & 255) * a + (d >> 8 & 255) * ba * (1 - a)) / oa);
        int b = Math.round(((s & 255) * a + (d & 255) * ba * (1 - a)) / oa);
        return (Math.round(oa * 255) << 24) | (r << 16) | (g << 8) | b;
    }

    private static void round(class_332 g, int x, int y, int w, int h, int c) {
        g.method_25294(x + 2, y, x + w - 2, y + h, c);
        g.method_25294(x + 1, y + 1, x + w - 1, y + h - 1, c);
        g.method_25294(x, y + 2, x + w, y + h - 2, c);
    }

    private static void disc(class_332 g, int x, int y, int r, int c) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            g.method_25294(x - dx, y + dy, x + dx + 1, y + dy + 1, c);
        }
    }

    private void text(class_332 g, String s, int x, int y, int c) { g.method_51433(field_22793, s, x, y, c, false); }

    private void bold(class_332 g, String s, int x, int y, int c) {
        g.method_51439(field_22793, class_2561.method_43470(s).method_27692(class_124.field_1067), x, y, c, false);
    }

    private String fit(String s, int maxPx) {
        if (field_22793.method_1727(s) <= maxPx) return s;
        while (s.length() > 1 && field_22793.method_1727(s + "..") > maxPx) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    private int muted() { return mix(TEXT, cBg, 0.5f); }

    private void card(class_332 g, int x, int y, int w, int h) {
        round(g, x, y, w, h, cLine);
        round(g, x + 1, y + 1, w - 2, h - 2, cCard);
    }

    private void toggleSwitch(class_332 g, int x, int y, float sw) {
        round(g, x, y, 26, 12, mix(mix(cCard, TEXT, 0.15f), cAccent, sw));
        round(g, x + 1 + (int) (14 * sw), y + 1, 10, 10, 0xFFFFFFFF);
    }

    private boolean hov(String key) { class_4185 b = hits.get(key); return b != null && b.method_25367(); }

    private class_4185 hit(String key, int x, int y, int w, int h, Runnable r) {
        class_4185 b = class_4185.method_46430(class_2561.method_43473(), btn -> r.run()).method_46434(x, y, w, h).method_46431();
        b.method_25350(0f);
        method_37063(b);
        hits.put(key, b);
        return b;
    }

    private void chip(class_332 g, String key, int[] r, String label, float sel, int selCol) {
        float hv = ease("h" + key, hov(key) ? 1 : 0, 14);
        float sv = ease("s" + key, sel, 14);
        round(g, r[0], r[1], r[2], r[3], mix(mix(cCard, TEXT, 0.06f + 0.06f * hv), selCol, 0.9f * sv));
        int fg = sv > 0.5f ? (lum(selCol) > 140 ? 0xFF111111 : 0xFFFFFFFF) : TEXT;
        text(g, label, r[0] + (r[2] - field_22793.method_1727(label)) / 2, r[1] + (r[3] - 8) / 2, fg);
    }

    private void setTab(int t) {
        radialOpen = false;
        if (t == tab) { method_25426(); return; }
        restartEntrance(t > tab ? 1 : -1);
        tab = t;
        method_25426();
    }

    private void setLayout(int l) {
        layout = ((l % LAYOUTS.length) + LAYOUTS.length) % LAYOUTS.length;
        radialOpen = false;
        selX = Float.NaN;
        restartEntrance(1);
        method_25426();
    }

    private String pillLabel() { return DiscordBot.isRunning() ? "Bot online" : "Ready"; }

    private int pillColor() { return GREEN; }

    private boolean anyTyping() {
        if (search != null && search.method_25370()) return true;
        for (class_342 b : fields) if (b.method_25370()) return true;
        return false;
    }

    // ---------------- navigation geometry ----------------
    /** Ids of the tabs that are switched on, in order. Settings is always on. */
    private static int[] vis() {
        int[] tmp = new int[TABS.length];
        int n = 0;
        for (int i = 0; i < TABS.length; i++) if (i == T_SETTINGS || !TabPrefs.isHidden(TABS[i])) tmp[n++] = i;
        return Arrays.copyOf(tmp, n);
    }

    /** Position of a tab among the visible ones, or -1 if it is hidden. */
    private static int posOf(int id) {
        int[] v = vis();
        for (int k = 0; k < v.length; k++) if (v[k] == id) return k;
        return -1;
    }

    private int[] navRect(int i) {
        int p = Math.max(0, posOf(i));
        int[] v = vis();
        switch (layout) {
            case L_CLASSIC:
                return new int[]{px + 8, py + 44 + p * tabStep, 104, tabH};
            case L_TABS: {
                int step = Math.min(30, (pw - 20) / v.length);
                return new int[]{px + 10 + p * step, py + 34, step - 2, 20};
            }
            default:
                return new int[]{px + 8, py + 44 + p * tabStep, 34, tabH};
        }
    }

    private int dockStep() { return Math.min(36, (pw - 20) / vis().length); }
    private int dockX(int i) { return px + (pw - (vis().length * dockStep() - dockStep() + 30)) / 2 + Math.max(0, posOf(i)) * dockStep(); }

    private int dockY() { return py + ph - 8 - 30; }

    private int[] wheelPos(int i) {
        int ccx = cx + cw / 2, ccy = top + (bottom - top) / 2;
        int r = Math.max(30, Math.min(100, (bottom - top) / 2 - 26));
        double a = -Math.PI / 2 + Math.max(0, posOf(i)) * 2 * Math.PI / vis().length;
        return new int[]{ccx + (int) Math.round(r * Math.cos(a)), ccy + (int) Math.round(r * Math.sin(a))};
    }

    // ---------------- layout / click areas ----------------
    @Override
    protected void method_25426() {
        method_37067();
        hits.clear();
        if (tab != T_KEYS) bindingKey = -1;
        fields.clear();
        search = null;
        aimBtn = null;
        tokenBox = chanBox = userBox = chatBox = chatChanBox = null;
        teamBox = ahBox = null;
        setBoxes.clear();
        searchActive = false;
        if (posOf(tab) < 0) tab = vis()[0]; // the tab you were on got switched off
        pw = Math.min(field_22789 - 24, 560);
        ph = Math.min(field_22790 - 16, 340);
        px = (field_22789 - pw) / 2;
        py = (field_22790 - ph) / 2;
        switch (layout) {
            case L_CLASSIC -> { cx = px + 120; cw = pw - 128; top = py + 34; }
            case L_TABS -> { cx = px + 10; cw = pw - 20; top = py + 60; }
            case L_RAIL -> { cx = px + 52; cw = pw - 60; top = py + 34; }
            default -> { cx = px + 10; cw = pw - 20; top = py + 34; }
        }
        baseCx = cx;
        applyY = py + ph - 8 - applyH - (layout == L_DOCK ? 38 : 0);
        applyX = cx + cw - applyW;
        bottom = applyY - 8;

        tabStep = Math.max(16, Math.min(34, (ph - 44 - 12 - (layout == L_CLASSIC ? 44 : 0)) / vis().length));
        tabH = Math.max(16, Math.min(28, tabStep - 2));

        if (layout == L_DOCK) {
            for (int i : vis()) {
                final int idx = i;
                hit("tab" + i, dockX(i), dockY(), 30, 30, () -> setTab(idx));
            }
        } else if (layout == L_RADIAL) {
            hit("menu", px + 8, py + 8, 20, 20, () -> { radialOpen = !radialOpen; method_25426(); });
            if (radialOpen) {
                for (int i : vis()) {
                    final int idx = i;
                    int[] p = wheelPos(i);
                    hit("tab" + i, p[0] - 17, p[1] - 17, 34, 34, () -> setTab(idx));
                }
            }
        } else {
            for (int i : vis()) {
                final int idx = i;
                int[] r = navRect(i);
                hit("tab" + i, r[0], r[1], r[2], r[3], () -> setTab(idx));
            }
        }

        closeX = px + pw - 26;
        String name = class_310.method_1551().method_1548().method_1676();
        nameW = field_22793.method_1727(name) + 16 + 22;
        nameX = closeX - 8 - nameW;
        stW = Math.max(field_22793.method_1727("Bot online"), field_22793.method_1727("Ready")) + 26;
        stX = nameX - 8 - stW;
        searchW = Math.min(130, stX - 8 - (cx + (layout == L_RADIAL ? 26 : 0) + 96));
        searchX = stX - 8 - searchW;
        searchActive = searchW >= 70;
        if (searchActive) {
            search = new class_342(field_22793, searchX + 20, py + 13, searchW - 26, 12, class_2561.method_43470("Search"));
            search.method_1858(false);
            search.method_1880(32);
            search.method_47404(class_2561.method_43470("Search  Ctrl K").method_27692(class_124.field_1063));
            building = true;
            search.method_1852(searchText);
            building = false;
            search.method_1863(s -> {
                if (building) return;
                searchText = s;
                if (tab != T_TRIMS) { tab = T_TRIMS; restartEntrance(1); }
                dirty = true;
                refocus = true;
            });
            method_25429(search);
        }

        hit("close", closeX, py + 10, 16, 16, this::method_25419);
        hit("apply", applyX, applyY, applyW, applyH, this::doApply);

        if (layout == L_RADIAL && radialOpen) return;
        switch (tab) {
            case T_OVERVIEW -> initOverview();
            case T_COMBO -> initCombo();
            case T_TEAM -> initTeam();
            case T_AUCTIONS -> initAuctions();
            case T_TRIMS -> initTrims();
            case T_DISCORD -> initDiscordTab();
            case T_PLAYERS -> initPlayers();
            case T_VOICE -> initVoice();
            case T_TRAIN -> initTrain();
            case T_GOAL -> initGoal();
            case T_SEASON -> initSeason();
            case T_SERVER -> initServer();
            case T_KEYS -> initKeys();
            case T_BADGES -> initBadges();
            case T_THEMES -> initCustom(top);
            case T_SYMBOLS -> initSymbols();
            case T_SETTINGS -> initSettings();
            default -> { }
        }
    }


    // ---- trims tab layout ----
    private int trimLeftW() { return Math.max(130, Math.min(210, cw * 2 / 5)); }

    private int[] widths(String[] labels, int pad) {
        int[] w = new int[labels.length];
        for (int i = 0; i < labels.length; i++) w[i] = field_22793.method_1727(labels[i]) + pad;
        return w;
    }

    private int flow(List<int[]> out, int[] ws, int x0, int y, int w, int h, int gap) {
        out.clear();
        int x = x0, yy = y;
        for (int wd : ws) {
            if (x + wd > x0 + w && x > x0) { x = x0; yy += h + gap; }
            out.add(new int[]{x, yy, wd, h});
            x += wd + gap;
        }
        return yy + h;
    }

    private void initTrims() {
        int lw = trimLeftW(), x0 = cx + lw + 8, w = cw - lw - 8;
        prevBox = new int[]{cx + 6, top + 6, cx + lw - 6, bottom - 34};
        int y = top;
        yLE = y; y += 11;
        y = flow(rEdit, widths(EDIT_NAMES, 10), x0, y, w, 16, 3) + 8;
        yLA = y; y += 11;
        y = flow(rArmor, widths(ARMOR_NAMES, 10), x0, y, w, 16, 3) + 8;
        yLB = y; y += 11;
        y = flow(rPiece, widths(PIECE_NAMES, 10), x0, y, w, 16, 3) + 8;
        yLC = y; y += 11;
        int[] sq = new int[MATS.length];
        Arrays.fill(sq, 16);
        y = flow(rMat, sq, x0, y, w, 16, 3) + 8;
        yLD = y; y += 11;
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        patIdx.clear();
        for (int i = 0; i < PATTERNS.length; i++) if (q.isEmpty() || PATTERNS[i].toLowerCase(Locale.ROOT).contains(q)) patIdx.add(i);
        int[] pws = new int[patIdx.size()];
        for (int k = 0; k < pws.length; k++) pws[k] = field_22793.method_1727(PATTERNS[patIdx.get(k)]) + 10;
        flow(rPat, pws, x0, y, w, 16, 3);

        for (int i = 0; i < rEdit.size(); i++) {
            final int idx = i; int[] r = rEdit.get(i);
            hit("ed" + i, r[0], r[1], r[2], r[3], () -> selectEdit(idx));
        }
        for (int i = 0; i < rArmor.size(); i++) {
            final int idx = i; int[] r = rArmor.get(i);
            hit("arm" + i, r[0], r[1], r[2], r[3], () -> { armorType = idx; commit(); });
        }
        for (int i = 0; i < rPiece.size(); i++) {
            final int idx = i; int[] r = rPiece.get(i);
            hit("pc" + i, r[0], r[1], r[2], r[3], () -> {
                if (idx < 4) { pieceOn[idx] = !pieceOn[idx]; equipDirty = true; }
                else if (idx == 4) showcase = !showcase;
                else { randomTrim(); status = class_2561.method_43470("Random: " + ARMOR_NAMES[armorType] + ", " + PATTERNS[pattern] + ", " + MATS[material]); }
            });
        }
        for (int i = 0; i < rMat.size(); i++) {
            final int idx = i; int[] r = rMat.get(i);
            hit("mat" + i, r[0], r[1], r[2], r[3], () -> { material = idx; commit(); });
        }
        for (int k = 0; k < rPat.size(); k++) {
            final int pi = patIdx.get(k); int[] r = rPat.get(k);
            if (r[1] + r[3] > bottom) continue;
            hit("pat" + k, r[0], r[1], r[2], r[3], () -> { pattern = pi; commit(); });
        }
    }

    // ---- discord tab layout ----
    private int discLeftW() { return Math.max(190, Math.min(260, cw * 11 / 20)); }

    private class_342 makeBox(int x, int y, int w, String value, Consumer<String> onChange, boolean mask) {
        class_342 b = new class_342(field_22793, x + 5, y + 4, w - 10, 12, class_2561.method_43470("field"));
        b.method_1858(false);
        b.method_1880(120);
        if (mask) b.method_73210((s, i) -> class_5481.method_30747("*".repeat(s.length()), class_2583.field_24360));
        building = true;
        b.method_1852(value);
        building = false;
        b.method_1863(s -> { if (!building) onChange.accept(s); });
        method_25429(b);
        fields.add(b);
        return b;
    }

    private void initDiscord() {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24, by = top + 50;
        int rx = cx + lw + 8, rw = cw - lw - 8;
        // status header buttons
        hit("dcon", cx + cw - 12 - 84, top + 12, 84, 20, () -> {
            if (DiscordBot.isRunning()) DiscordBot.stop(); else { savePrefs(); DiscordBot.start(); }
        });
        hit("dinvite", cx + cw - 12 - 84 - 6 - 92, top + 12, 92, 20, this::copyInvite);
        // setup card
        tokenBox = makeBox(fx0, by + 24, fw, DiscordBot.token, s -> { if (!DiscordBot.lockToken) DiscordBot.token = s.trim(); }, true);
        tokenBox.method_1888(!DiscordBot.lockToken);
        chanBox = makeBox(fx0, by + 54, fw, DiscordBot.channelId, s -> { DiscordBot.channelId = channelFrom(s); if (!DiscordBot.channelId.equals(s.trim())) dirty = true; }, false);
        userBox = makeBox(fx0, by + 84, fw, DiscordBot.userId, s -> DiscordBot.userId = s.trim(), false);
        hit("opt5", cx + 6, by + 110, lw - 12, 16, () -> DiscordBot.listen = !DiscordBot.listen);
        hit("opt11", cx + 6, by + 128, lw - 12, 16, () -> DiscordBot.relay = !DiscordBot.relay);
        int qw = (lw - 24) / 4;
        hit("qmake", cx + 6, by + 150, qw, 16, () -> openLink("https://discord.com/developers/applications", "Make an app, open Bot, press Reset Token and copy it"));
        hit("qpaste", cx + 6 + (qw + 4), by + 150, qw, 16, this::pasteToken);
        hit("qinv", cx + 6 + 2 * (qw + 4), by + 150, qw, 16, () -> {
            String u = DiscordBot.inviteUrl();
            if (u.isEmpty()) status = class_2561.method_43470("Paste your bot token first");
            else openLink(u, "Pick your server in the browser");
        });
        hit("qhelp", cx + 6 + 3 * (qw + 4), by + 150, qw, 16, () -> openLink("https://www.youtube.com/results?search_query=how+to+make+a+discord+bot+token", "Opening YouTube guides"));
        // activity card
        hit("dtrim", rx + rw - 10 - 66, by + 4, 66, 16, () -> DiscordBot.sendText(loadoutText()));
        chatBox = makeBox(rx + 10, bottom - 28, rw - 20 - 52, chatText, s -> chatText = s, false);
        hit("dchat", rx + rw - 10 - 48, bottom - 28, 48, 18, this::sendChat);
    }


    // ---- discord tab: Bot / Chat / Options / Fun pages ----
    private static final String[] DISC_PAGES = {"Bot", "Chat", "Options", "Fun"};

    private void initDiscordTab() {
        int chipX = cx + 8;
        for (int i = 0; i < DISC_PAGES.length; i++) {
            final int idx = i;
            int w = field_22793.method_1727(DISC_PAGES[i]) + 14;
            hit("dchip" + i, chipX, top, w, 16, () -> { discPage = idx; restartEntrance(1); method_25426(); });
            chipX += w + 4;
        }
        top += 22;
        try { if (discPage == 0) initDiscord(); else if (discPage == 1) initChat(); else if (discPage == 2) initOptions(); else initFun(); } finally { top -= 22; }
    }

    private void drawDiscordTab(class_332 g, int mx, int my) {
        int chipX = cx + 8;
        for (int i = 0; i < DISC_PAGES.length; i++) {
            int w = field_22793.method_1727(DISC_PAGES[i]) + 14;
            float sel = ease("dchip" + i, discPage == i ? 1 : 0, 14);
            round(g, chipX, top, w, 16, mix(cCard, cAccent, 0.15f + 0.8f * sel));
            text(g, DISC_PAGES[i], chipX + 7, top + 4, mix(TEXT, cBg, sel));
            chipX += w + 4;
        }
        top += 22;
        try { if (discPage == 0) drawDiscord(g, mx, my); else if (discPage == 1) drawChat(g, mx, my); else if (discPage == 2) drawOptions(g); else drawFun(g); } finally { top -= 22; }
    }

    // ---- voice chat tab (needs the Simple Voice Chat mod to tell who has it) ----
    private static int voicePage = 0;
    private static boolean vcTried = false;
    private static java.lang.reflect.Method vcMgr, vcGet, vcDis, vcDisc;
    private static final boolean VOICE_MOD = FabricLoader.getInstance().isModLoaded("voicechat");

    /** 0 = can't tell, 1 = no voice chat, 2 = voice chat on, 3 = voice chat off (muted, disabled or disconnected). */
    private static int voiceState(UUID id) {
        if (!VOICE_MOD) return 0;
        try {
            if (!vcTried) {
                vcTried = true;
                Class<?> cm = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager");
                java.lang.reflect.Method m1 = cm.getMethod("getPlayerStateManager");
                m1.setAccessible(true);
                java.lang.reflect.Method m2 = m1.getReturnType().getMethod("getState", UUID.class);
                m2.setAccessible(true);
                Class<?> ps = m2.getReturnType();
                java.lang.reflect.Method m3 = ps.getMethod("isDisabled");
                m3.setAccessible(true);
                java.lang.reflect.Method m4 = ps.getMethod("isDisconnected");
                m4.setAccessible(true);
                vcMgr = m1; vcGet = m2; vcDis = m3; vcDisc = m4;
            }
            if (vcMgr == null) return 0;
            Object mgr = vcMgr.invoke(null);
            if (mgr == null) return 0;
            Object st = vcGet.invoke(mgr, id);
            if (st == null) return 1;
            boolean off = (Boolean) vcDis.invoke(st) || (Boolean) vcDisc.invoke(st);
            return off ? 3 : 2;
        } catch (Throwable t) {
            return 0;
        }
    }

    private List<net.minecraft.class_1657> nearbyPlayers() {
        class_310 mc = class_310.method_1551();
        List<net.minecraft.class_1657> l = new ArrayList<>();
        if (mc.field_1687 == null || mc.field_1724 == null) return l;
        for (net.minecraft.class_1657 p : mc.field_1687.method_18456()) if (p != mc.field_1724 && !p.method_5767()) l.add(p); // method_5767 = isInvisible
        l.sort(Comparator.comparingDouble(p -> mc.field_1724.method_5858(p)));
        return l;
    }

    private int voiceRows() { return Math.max(1, (bottom - top - 44) / 18); }

    private void initVoice() {
        int pages = Math.max(1, (nearbyPlayers().size() + voiceRows() - 1) / voiceRows());
        voicePage = clampi(voicePage, 0, pages - 1);
        hit("vprev", cx + cw - 46, top + 4, 18, 16, () -> voicePage = (voicePage + pages - 1) % pages);
        hit("vnext", cx + cw - 24, top + 4, 18, 16, () -> voicePage = (voicePage + 1) % pages);
    }

    private void drawVoice(class_332 g) {
        class_310 mc = class_310.method_1551();
        card(g, cx, top, cw, bottom - top);
        List<net.minecraft.class_1657> all = nearbyPlayers();
        int rows = voiceRows(), pages = Math.max(1, (all.size() + rows - 1) / rows);
        voicePage = clampi(voicePage, 0, pages - 1);
        bold(g, "Players near you (" + all.size() + ")", cx + 10, top + 8, TEXT);
        String pg = (voicePage + 1) + "/" + pages;
        text(g, pg, cx + cw - 50 - field_22793.method_1727(pg), top + 8, muted());
        chip(g, "vprev", new int[]{cx + cw - 46, top + 4, 18, 16}, "<", 0, cAccent);
        chip(g, "vnext", new int[]{cx + cw - 24, top + 4, 18, 16}, ">", 0, cAccent);
        text(g, fit(VOICE_MOD ? "Simple Voice Chat is installed" : "Simple Voice Chat is not installed, so I can't tell who has it", cw - 24),
                cx + 12, top + 24, VOICE_MOD ? GREEN : AMBER);
        if (all.isEmpty()) { text(g, "No other players nearby", cx + 12, top + 42, muted()); return; }
        for (int i = 0; i < rows; i++) {
            int idx = voicePage * rows + i;
            if (idx >= all.size()) break;
            net.minecraft.class_1657 p = all.get(idx);
            int ry = top + 38 + i * 18;
            round(g, cx + 8, ry, cw - 16, 16, alpha(cAccent, 0.06f));
            try { class_7532.method_52722(g, skinFor(p.method_5667()), cx + 12, ry + 2, 12); } catch (Exception ignored) { }
            text(g, fit(p.method_5477().getString(), Math.max(60, cw / 3)), cx + 28, ry + 4, TEXT);
            int s = voiceState(p.method_5667());
            String label = s == 2 ? "Voice chat: ON" : s == 3 ? "Voice chat: OFF" : s == 1 ? "No voice chat" : "Unknown";
            int col = s == 2 ? GREEN : s == 3 ? AMBER : s == 1 ? RED : muted();
            text(g, label, cx + cw - 14 - field_22793.method_1727(label), ry + 4, col);
        }
    }

    // ---- season tab: end the season, start the next one, browse old ones ----
    private static String seasonNextName = "";
    private static int seasonPage = 0, seasonSel = -1;
    private class_342 seasonNameBox;
    private final List<dev.esscodes.Seasons.Past> seasonRows = new ArrayList<>();
    private int seasonArm; // 0 = nothing pending, 1 = end season, 2 = reset only
    private static int seasonMask = dev.esscodes.Seasons.DEFAULT_MASK;
    private static final String[] SEASON_WHAT = {"Balance", "Auctions", "Team", "Combo", "Goals", "Roster"};
    private long seasonArmAt;
    private double seasonStartBal = Double.NaN;
    // rewind page: go back to a point in time, keep what happened since
    private static int seasonView = 0; // 0 = seasons, 1 = rewind
    private static int rewindPreset = 2;
    private static String rewindText = "";
    private static final String[] REWIND_LABEL = {"24h", "3d", "7d", "14d", "30d"};
    private static final long[] REWIND_MS = {86_400_000L, 3 * 86_400_000L, 7 * 86_400_000L, 14 * 86_400_000L, 30 * 86_400_000L};
    private class_342 rewindBox;
    private dev.esscodes.Seasons.Rewind rewindPrev;
    private boolean rewindUndo;
    private static final java.time.format.DateTimeFormatter SEASON_TIME_FMT = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a").withZone(java.time.ZoneId.systemDefault());
    private static final java.time.format.DateTimeFormatter SEASON_FMT = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(java.time.ZoneId.systemDefault());

    private static String sday(long t) { return t <= 0 ? "?" : SEASON_FMT.format(java.time.Instant.ofEpochMilli(t)); }

    private static String sgain(double d) { return (d >= 0 ? "+" : "-") + dev.esscodes.BalanceTracker.compact(Math.abs(d)); }

    /** How far back the rewind goes in ms: the custom box if it has text (-1 if unreadable), else the chosen preset. */
    private long rewindSpan() {
        if (!rewindText.isBlank()) return dev.esscodes.Seasons.parseSpan(rewindText);
        return REWIND_MS[rewindPreset];
    }

    private void rewindRefresh() {
        long span = rewindSpan();
        rewindPrev = span > 0 ? dev.esscodes.Seasons.previewRewind(System.currentTimeMillis() - span) : null;
        rewindUndo = dev.esscodes.Seasons.hasUndo();
    }

    private int rewindBtnY(int y2) { return Math.max(y2 + 100, Math.min(y2 + 128, bottom - 24)); }

    private int seasonRowsPerPage() { return Math.max(1, (bottom - (top + 68 + 80) - 64) / 18); }

    private void seasonEnd() { seasonAct(1); }

    private void seasonAct(int kind) {
        long now = System.currentTimeMillis();
        if (dev.esscodes.Seasons.current() == null) { status = class_2561.method_43470("Join a server first"); return; }
        if (kind == 2 && seasonMask == 0) { status = class_2561.method_43470("Pick something to reset first"); return; }
        long span = kind == 3 ? rewindSpan() : 0;
        if (kind == 3 && span <= 0) { status = class_2561.method_43470("Can't read that time. Try 10d, 36h or 2w"); return; }
        if (kind == 3 && seasonMask == 0) { status = class_2561.method_43470("Pick something to rewind first"); return; }
        if (kind == 4 && !dev.esscodes.Seasons.hasUndo()) { status = class_2561.method_43470("Nothing to undo yet"); return; }
        if (seasonArm != kind || now - seasonArmAt > 6000) {
            seasonArm = kind;
            seasonArmAt = now;
            status = class_2561.method_43470(switch (kind) {
                case 1 -> "Click again to end this season. Everything is archived, the ticked items start fresh.";
                case 3 -> "Click again to rewind to " + SEASON_TIME_FMT.format(java.time.Instant.ofEpochMilli(now - span)) + ". Older data is cut (a backup is kept).";
                case 4 -> "Click again to undo the last rewind. Anything recorded since is lost.";
                default -> "Click again to reset the ticked items. This is NOT archived.";
            });
            return;
        }
        seasonArm = 0;
        if (kind == 3 || kind == 4) {
            String e2 = kind == 3 ? dev.esscodes.Seasons.rewindTo(now - span, seasonMask) : dev.esscodes.Seasons.undoRewind();
            status = class_2561.method_43470(e2 != null ? e2 : kind == 3
                    ? "Rewound to " + SEASON_TIME_FMT.format(java.time.Instant.ofEpochMilli(now - span)) + ". Use Undo rewind to go back."
                    : "Rewind undone");
            if (e2 == null) seasonSel = -1;
            method_25426();
            return;
        }
        String err = kind == 1 ? dev.esscodes.Seasons.endSeason(seasonNextName, seasonMask) : dev.esscodes.Seasons.reset(seasonMask);
        if (err != null) { status = class_2561.method_43470(err); return; }
        if (kind == 1) {
            seasonNextName = "";
            seasonSel = -1;
            seasonPage = 0;
            status = class_2561.method_43470("Season ended and archived. A new season has started.");
        } else {
            status = class_2561.method_43470("Reset done");
        }
        method_25426();
    }

    private void initSeason() {
        seasonRows.clear();
        seasonRows.addAll(dev.esscodes.Seasons.past());
        seasonStartBal = Double.NaN;
        java.util.List<dev.esscodes.BalanceTracker.Point> h = dev.esscodes.BalanceTracker.snapshot();
        if (!h.isEmpty()) seasonStartBal = h.get(0).v;
        int rows = seasonRowsPerPage(), pages = Math.max(1, (seasonRows.size() + rows - 1) / rows);
        seasonPage = clampi(seasonPage, 0, pages - 1);
        seasonNameBox = null;
        rewindBox = null;
        int vw = 56;
        hit("sv0", cx + cw - 12 - 2 * vw - 4, top + 4, vw, 14, () -> { seasonView = 0; seasonArm = 0; method_25426(); });
        hit("sv1", cx + cw - 12 - vw, top + 4, vw, 14, () -> { seasonView = 1; seasonArm = 0; method_25426(); });
        int y2 = top + 68, bw = 84;
        if (seasonView == 1) { initRewind(y2); return; }
        seasonNameBox = makeBox(cx + 12, y2 + 16, cw - 24 - 2 * bw - 8, seasonNextName, s -> seasonNextName = s, false);
        seasonNameBox.method_47404(class_2561.method_43470("Name for the next season (optional)"));
        hit("send", cx + cw - 12 - bw, y2 + 16, bw, 18, () -> seasonAct(1));
        hit("srst", cx + cw - 12 - 2 * bw - 4, y2 + 16, bw, 18, () -> seasonAct(2));
        int cwid = (cw - 24 - 5 * 4) / 6;
        for (int k = 0; k < 6; k++) {
            final int bit = 1 << k;
            hit("sw" + k, cx + 12 + k * (cwid + 4), y2 + 38, cwid, 16, () -> { seasonMask ^= bit; seasonArm = 0; });
        }
        hit("sprev", cx + cw - 46, y2 + 64, 18, 16, () -> { seasonPage = (seasonPage + pages - 1) % pages; method_25426(); });
        hit("snext", cx + cw - 24, y2 + 64, 18, 16, () -> { seasonPage = (seasonPage + 1) % pages; method_25426(); });
        for (int i = 0; i < rows; i++) {
            int idx = seasonPage * rows + i;
            if (idx >= seasonRows.size()) break;
            final int num = seasonRows.get(idx).number();
            hit("sr" + i, cx + 8, y2 + 80 + i * 18, cw - 16, 16, () -> seasonSel = num);
        }
    }

    private void initRewind(int y2) {
        rewindRefresh();
        int bxw = 66, gap = 4, pcw = (cw - 24 - bxw - 5 * gap) / 5;
        for (int k = 0; k < 5; k++) {
            final int i = k;
            hit("rw" + k, cx + 12 + k * (pcw + gap), y2 + 30, pcw, 18, () -> { rewindPreset = i; rewindText = ""; seasonArm = 0; method_25426(); });
        }
        rewindBox = makeBox(cx + 12 + 5 * (pcw + gap), y2 + 30, bxw, rewindText, s -> { rewindText = s; seasonArm = 0; rewindRefresh(); }, false);
        rewindBox.method_47404(class_2561.method_43470("10d / 36h"));
        int cwid = (cw - 24 - 5 * 4) / 6;
        for (int k = 0; k < 6; k++) {
            final int bit = 1 << k;
            hit("sw" + k, cx + 12 + k * (cwid + 4), y2 + 64, cwid, 16, () -> { seasonMask ^= bit; seasonArm = 0; });
        }
        int bw = 86, by = rewindBtnY(y2);
        hit("rgo", cx + cw - 12 - bw, by, bw, 18, () -> seasonAct(3));
        hit("rundo", cx + cw - 12 - 2 * bw - 4, by, bw, 18, () -> seasonAct(4));
    }

    private void rewindLine(class_332 g, int y, boolean ticked, String label, String value) {
        String s = label + ":  " + value + (ticked ? "" : "   (not ticked, stays as is)");
        text(g, fit(s, cw - 24), cx + 12, y, ticked ? TEXT : muted());
    }

    private void drawRewind(class_332 g, int mx, int my, int y2) {
        card(g, cx, y2, cw, bottom - y2);
        bold(g, "Rewind to a point in time", cx + 10, y2 + 4, TEXT);
        text(g, fit("Keeps everything since then, cuts older data. A backup is saved first.", cw - 24), cx + 12, y2 + 16, muted());
        long span = rewindSpan();
        boolean custom = !rewindText.isBlank();
        int bxw = 66, gap = 4, pcw = (cw - 24 - bxw - 5 * gap) / 5;
        for (int k = 0; k < 5; k++)
            chip(g, "rw" + k, new int[]{cx + 12 + k * (pcw + gap), y2 + 30, pcw, 18}, REWIND_LABEL[k], !custom && rewindPreset == k ? 1f : 0f, cAccent);
        if (rewindBox != null) field(g, rewindBox, cx + 12 + 5 * (pcw + gap), y2 + 30, bxw, "", mx, my);
        if (span > 0) {
            long at = System.currentTimeMillis() - span;
            text(g, fit("Season start becomes " + SEASON_TIME_FMT.format(java.time.Instant.ofEpochMilli(at)), cw - 24), cx + 12, y2 + 53, TEXT);
        } else {
            text(g, fit("Can't read that time. Try 10d, 36h or 2w", cw - 24), cx + 12, y2 + 53, RED);
        }
        int cwid = (cw - 24 - 5 * 4) / 6;
        for (int k = 0; k < 6; k++) {
            boolean on = (seasonMask & (1 << k)) != 0;
            chip(g, "sw" + k, new int[]{cx + 12 + k * (cwid + 4), y2 + 64, cwid, 16}, SEASON_WHAT[k], on ? 1f : 0f, cAccent2);
        }
        if (span > 0 && rewindPrev != null) {
            dev.esscodes.Seasons.Rewind p = rewindPrev;
            rewindLine(g, y2 + 86, (seasonMask & dev.esscodes.Seasons.BALANCE) != 0, "Balance", p.balKept() + " readings kept, " + p.balCut() + " cut");
            rewindLine(g, y2 + 97, (seasonMask & dev.esscodes.Seasons.AUCTIONS) != 0, "Auctions", p.aucKept() + " items kept, " + p.aucCut() + " removed");
            rewindLine(g, y2 + 108, (seasonMask & dev.esscodes.Seasons.TEAM) != 0, "Team", p.teamKept() + " readings kept, " + p.teamCut() + " cut");
            StringBuilder undated = new StringBuilder();
            if ((seasonMask & dev.esscodes.Seasons.COMBO) != 0) undated.append("Combo");
            if ((seasonMask & dev.esscodes.Seasons.GOALS) != 0) undated.append(undated.length() > 0 ? ", " : "").append("Goals");
            if ((seasonMask & dev.esscodes.Seasons.ROSTER) != 0) undated.append(undated.length() > 0 ? ", " : "").append("Roster");
            if (undated.length() > 0) text(g, fit("Can't be dated, so reset to zero: " + undated, cw - 24), cx + 12, y2 + 119, AMBER);
        }
        if (seasonArm != 0 && System.currentTimeMillis() - seasonArmAt > 6000) seasonArm = 0;
        int bw = 86, by = rewindBtnY(y2);
        chip(g, "rundo", new int[]{cx + cw - 12 - 2 * bw - 4, by, bw, 18}, seasonArm == 4 ? "Sure? Click" : "Undo rewind", seasonArm == 4 ? 1f : 0f, RED);
        chip(g, "rgo", new int[]{cx + cw - 12 - bw, by, bw, 18}, seasonArm == 3 ? "Sure? Click" : "Rewind", seasonArm == 3 ? 1f : 0f, RED);
    }

    private void drawSeason(class_332 g, int mx, int my) {
        dev.esscodes.Seasons.Current cur = dev.esscodes.Seasons.current();
        card(g, cx, top, cw, 62);
        text(g, "CURRENT SEASON", cx + 12, top + 7, muted());
        if (cur == null) {
            bold(g, "Not on a server yet", cx + 12, top + 19, TEXT);
            text(g, fit("Join a server and its seasons will show up here", cw - 24), cx + 12, top + 38, muted());
        } else {
            bold(g, fit(cur.name() + "  (#" + cur.number() + ")", cw - 24), cx + 12, top + 19, TEXT);
            long days = Math.max(0, (System.currentTimeMillis() - cur.start()) / 86_400_000L);
            text(g, fit("Started " + sday(cur.start()) + "  |  day " + (days + 1), cw - 24), cx + 12, top + 33, muted());
            boolean has = dev.esscodes.BalanceTracker.hasData();
            String b = has ? dev.esscodes.BalanceTracker.compact(dev.esscodes.BalanceTracker.current()) : "no balance yet";
            if (Double.isNaN(seasonStartBal) && dev.esscodes.BalanceTracker.points() > 0) initSeasonStart();
            String gain = has && !Double.isNaN(seasonStartBal) ? "   |   This season: " + sgain(dev.esscodes.BalanceTracker.current() - seasonStartBal) : "";
            text(g, fit("Balance: " + b + gain + "   |   " + dev.esscodes.BalanceTracker.points() + " readings   |   " + dev.esscodes.AuctionTracker.count() + " auction items", cw - 24), cx + 12, top + 46, GREEN);
        }
        int vw = 56;
        chip(g, "sv0", new int[]{cx + cw - 12 - 2 * vw - 4, top + 4, vw, 14}, "Seasons", seasonView == 0 ? 1f : 0f, cAccent);
        chip(g, "sv1", new int[]{cx + cw - 12 - vw, top + 4, vw, 14}, "Rewind", seasonView == 1 ? 1f : 0f, cAccent);
        int y2 = top + 68;
        if (seasonView == 1) { drawRewind(g, mx, my, y2); return; }
        card(g, cx, y2, cw, bottom - y2);
        bold(g, "Reset / end season  (tick what to reset)", cx + 10, y2 + 4, TEXT);
        int bw = 84;
        if (seasonNameBox != null) field(g, seasonNameBox, cx + 12, y2 + 16, cw - 24 - 2 * bw - 8, "Next season", mx, my);
        if (seasonArm != 0 && System.currentTimeMillis() - seasonArmAt > 6000) seasonArm = 0;
        chip(g, "srst", new int[]{cx + cw - 12 - 2 * bw - 4, y2 + 16, bw, 18}, seasonArm == 2 ? "Sure? Click" : "Reset only", seasonArm == 2 ? 1f : 0f, RED);
        chip(g, "send", new int[]{cx + cw - 12 - bw, y2 + 16, bw, 18}, seasonArm == 1 ? "Sure? Click" : "End season", seasonArm == 1 ? 1f : 0f, RED);
        int cwid = (cw - 24 - 5 * 4) / 6;
        for (int k = 0; k < 6; k++) {
            boolean on = (seasonMask & (1 << k)) != 0;
            chip(g, "sw" + k, new int[]{cx + 12 + k * (cwid + 4), y2 + 38, cwid, 16}, SEASON_WHAT[k], on ? 1f : 0f, cAccent2);
        }
        int rows = seasonRowsPerPage(), pages = Math.max(1, (seasonRows.size() + rows - 1) / rows);
        seasonPage = clampi(seasonPage, 0, pages - 1);
        bold(g, "Past seasons (" + seasonRows.size() + ")", cx + 10, y2 + 67, TEXT);
        String pg = (seasonPage + 1) + "/" + pages;
        text(g, pg, cx + cw - 50 - field_22793.method_1727(pg), y2 + 67, muted());
        chip(g, "sprev", new int[]{cx + cw - 46, y2 + 64, 18, 16}, "<", 0, cAccent);
        chip(g, "snext", new int[]{cx + cw - 24, y2 + 64, 18, 16}, ">", 0, cAccent);
        if (seasonRows.isEmpty()) {
            text(g, "No finished seasons yet", cx + 12, y2 + 84, muted());
            return;
        }
        dev.esscodes.Seasons.Past sel = null;
        for (int i = 0; i < rows; i++) {
            int idx = seasonPage * rows + i;
            if (idx >= seasonRows.size()) break;
            dev.esscodes.Seasons.Past p = seasonRows.get(idx);
            boolean on = p.number() == seasonSel;
            int ry = y2 + 80 + i * 18;
            round(g, cx + 8, ry, cw - 16, 16, alpha(on ? cAccent : cAccent2, on ? 0.18f : 0.06f));
            text(g, fit("#" + p.number() + "  " + p.name(), cw / 3), cx + 14, ry + 4, TEXT);
            String when = sday(p.start()) + " - " + sday(p.end());
            text(g, fit(when, cw / 3), cx + 14 + cw / 3 + 6, ry + 4, muted());
            String v = p.hasBalance() ? dev.esscodes.BalanceTracker.compact(p.endBalance()) : "no balance";
            text(g, v, cx + cw - 14 - field_22793.method_1727(v), ry + 4, p.hasBalance() ? GREEN : muted());
        }
        for (dev.esscodes.Seasons.Past p : seasonRows) if (p.number() == seasonSel) sel = p;
        int dy = bottom - 56;
        round(g, cx + 8, dy, cw - 16, 48, alpha(cAccent2, 0.08f));
        if (sel == null) {
            text(g, "Click a season to see its details", cx + 16, dy + 20, muted());
        } else {
            bold(g, fit("#" + sel.number() + "  " + sel.name(), cw - 32), cx + 16, dy + 5, TEXT);
            text(g, fit(sday(sel.start()) + " - " + sday(sel.end()) + "   |   " + sel.points() + " readings   |   " + sel.auctions() + " auction items", cw - 32), cx + 16, dy + 18, muted());
            if (sel.hasBalance()) {
                text(g, fit("Started " + dev.esscodes.BalanceTracker.compact(sel.startBalance()) + "   Ended " + dev.esscodes.BalanceTracker.compact(sel.endBalance())
                        + "   Peak " + dev.esscodes.BalanceTracker.compact(sel.peak()) + "   Gained " + sgain(sel.endBalance() - sel.startBalance()), cw - 32), cx + 16, dy + 31, GREEN);
            } else {
                text(g, "No balance was recorded", cx + 16, dy + 31, muted());
            }
        }
    }

    private void initSeasonStart() {
        java.util.List<dev.esscodes.BalanceTracker.Point> h = dev.esscodes.BalanceTracker.snapshot();
        if (!h.isEmpty()) seasonStartBal = h.get(0).v;
    }

    // ---- server tab: balance / auction data is kept separately for every server ----
    private final List<dev.esscodes.ServerData.Info> srvList = new ArrayList<>();

    private int srvRows() { return Math.max(1, (bottom - (top + 62) - 30) / 18); }

    private void initServer() {
        srvList.clear();
        srvList.addAll(dev.esscodes.ServerData.list());
        int y = top + 62 + 28;
        int shown = 0, rows = srvRows();
        for (int i = 0; i < srvList.size() && shown < rows; i++) {
            String key = srvList.get(i).key();
            if (key.equals(dev.esscodes.ServerData.currentKey())) { shown++; continue; } // its row is drawn but has no delete button
            final int idx = i;
            hit("sx" + idx, cx + cw - 12 - 16, y + shown * 18 + 1, 16, 14, () -> {
                dev.esscodes.ServerData.delete(key);
                status = class_2561.method_43470("Deleted data for " + key);
                method_25426();
            });
            shown++;
        }
    }

    private void drawServer(class_332 g) {
        String cur = dev.esscodes.ServerData.currentKey();
        card(g, cx, top, cw, 56);
        text(g, "CURRENT SERVER", cx + 12, top + 7, muted());
        bold(g, fit(cur == null ? "Not on a server yet" : cur, cw - 24), cx + 12, top + 19, TEXT);
        String bal = dev.esscodes.BalanceTracker.hasData() ? dev.esscodes.BalanceTracker.compact(dev.esscodes.BalanceTracker.current()) : "no balance yet";
        text(g, fit("Balance: " + bal + "   |   " + dev.esscodes.BalanceTracker.points() + " balance points   |   " + dev.esscodes.AuctionTracker.count() + " auction items", cw - 24), cx + 12, top + 36, GREEN);
        int y2 = top + 62;
        card(g, cx, y2, cw, bottom - y2);
        bold(g, "Saved servers (" + srvList.size() + ")", cx + 10, y2 + 8, TEXT);
        text(g, "Each server keeps its own balance, auctions, team and combo", cx + 10, y2 + 19, muted());
        if (srvList.isEmpty()) { text(g, "Join a server and it will show up here", cx + 12, y2 + 36, muted()); return; }
        int y = y2 + 28, shown = 0, rows = srvRows(), hidden = 0;
        for (int i = 0; i < srvList.size(); i++) {
            dev.esscodes.ServerData.Info in = srvList.get(i);
            boolean here = in.key().equals(cur);
            if (!here && shown >= rows) { hidden++; continue; }
            if (here && shown >= rows) continue;
            int ry = y + shown * 18;
            round(g, cx + 8, ry, cw - 16, 16, alpha(here ? cAccent : cAccent2, here ? 0.14f : 0.06f));
            text(g, fit(in.key(), cw / 2 - 20), cx + 14, ry + 4, TEXT);
            String v = in.hasBalance() ? dev.esscodes.BalanceTracker.compact(in.balance()) : "no balance";
            text(g, v, cx + cw - 36 - field_22793.method_1727(v) - (here ? 28 : 0), ry + 4, in.hasBalance() ? GREEN : muted());
            if (here) text(g, "here", cx + cw - 14 - field_22793.method_1727("here"), ry + 4, cAccent);
            else chip(g, "sx" + i, new int[]{cx + cw - 12 - 16, ry + 1, 16, 14}, "x", 0, RED);
            shown++;
        }
        if (hidden > 0) text(g, "+" + hidden + " more not shown", cx + 14, bottom - 12, muted());
    }

    // ---- goal tab ----
    private static int goalPage = 0;
    private static String goalName = "", goalTarget = "";
    /** New goals follow your money (true) or are a counter you change by hand (false). */
    private static boolean goalMoney = true;
    private class_342 goalNameBox, goalTargetBox;
    private final List<Goals.Goal> goalRows = new ArrayList<>();

    private int goalRowsPerPage() { return Math.max(1, (bottom - top - 66) / 20); }

    private void addGoal() {
        if (Goals.add(goalName, goalTarget, goalMoney)) {
            goalName = ""; goalTarget = "";
            status = class_2561.method_43470(goalMoney ? "Goal added: it follows your balance" : "Goal added");
            method_25426();
        } else {
            status = class_2561.method_43470("Type a name for the goal first");
        }
    }

    private void initGoal() {
        goalRows.clear();
        goalRows.addAll(Goals.all());
        int rows = goalRowsPerPage(), pages = Math.max(1, (goalRows.size() + rows - 1) / rows);
        goalPage = clampi(goalPage, 0, pages - 1);
        int tw = 70, aw = 40, mw = 46, nw = Math.max(70, cw - 24 - tw - aw - mw - 12);
        goalNameBox = makeBox(cx + 12, top + 24, nw, goalName, s -> goalName = s, false);
        goalNameBox.method_47404(class_2561.method_43470("Goal name"));
        goalTargetBox = makeBox(cx + 12 + nw + 4, top + 24, tw, goalTarget, s -> goalTarget = s, false);
        goalTargetBox.method_47404(class_2561.method_43470("5m, 250k"));
        hit("gmoney", cx + 12 + nw + 4 + tw + 4, top + 24, mw, 18, () -> goalMoney = !goalMoney);
        hit("gadd", cx + cw - 12 - aw, top + 24, aw, 18, this::addGoal);
        hit("gprev", cx + cw - 46, top + 4, 18, 16, () -> { goalPage = (goalPage + pages - 1) % pages; method_25426(); });
        hit("gnext", cx + cw - 24, top + 4, 18, 16, () -> { goalPage = (goalPage + 1) % pages; method_25426(); });
        for (int i = 0; i < rows; i++) {
            int idx = goalPage * rows + i;
            if (idx >= goalRows.size()) break;
            Goals.Goal gl = goalRows.get(idx);
            int ry = top + 50 + i * 20, rx = cx + cw - 12;
            hit("gx" + i, rx - 16, ry + 1, 16, 16, () -> { Goals.remove(gl); method_25426(); });
            hit("gk" + i, rx - 36, ry + 1, 16, 16, () -> { Goals.toggleMoney(gl); method_25426(); });
            if (!gl.money) {
                hit("gt" + i, rx - 66, ry + 1, 26, 16, () -> Goals.bump(gl, 10));
                hit("gp" + i, rx - 88, ry + 1, 18, 16, () -> Goals.bump(gl, 1));
                hit("gm" + i, rx - 110, ry + 1, 18, 16, () -> Goals.bump(gl, -1));
            }
        }
    }

    private void drawGoal(class_332 g, int mx, int my) {
        card(g, cx, top, cw, bottom - top);
        int rows = goalRowsPerPage(), pages = Math.max(1, (goalRows.size() + rows - 1) / rows);
        goalPage = clampi(goalPage, 0, pages - 1);
        bold(g, "Goals (" + goalRows.size() + ")", cx + 10, top + 8, TEXT);
        String pg = (goalPage + 1) + "/" + pages;
        text(g, pg, cx + cw - 50 - field_22793.method_1727(pg), top + 8, muted());
        chip(g, "gprev", new int[]{cx + cw - 46, top + 4, 18, 16}, "<", 0, cAccent);
        chip(g, "gnext", new int[]{cx + cw - 24, top + 4, 18, 16}, ">", 0, cAccent);
        int tw = 70, aw = 40, mw = 46, nw = Math.max(70, cw - 24 - tw - aw - mw - 12);
        if (goalNameBox != null) field(g, goalNameBox, cx + 12, top + 24, nw, "Goal", mx, my);
        if (goalTargetBox != null) field(g, goalTargetBox, cx + 12 + nw + 4, top + 24, tw, "Target", mx, my);
        chip(g, "gmoney", new int[]{cx + 12 + nw + 4 + tw + 4, top + 24, mw, 18}, goalMoney ? "$ live" : "manual", goalMoney ? 1f : 0f, cAccent2);
        chip(g, "gadd", new int[]{cx + cw - 12 - aw, top + 24, aw, 18}, "Add", 0, cAccent);
        text(g, fit("$ live goals follow your balance on this server. Click $ on a goal to switch it.", cw - 24), cx + 12, bottom - 12, muted());
        if (goalRows.isEmpty()) { text(g, "No goals yet. Type a name and a target (5m = 5 million), then press Add.", cx + 12, top + 54, muted()); return; }
        for (int i = 0; i < rows; i++) {
            int idx = goalPage * rows + i;
            if (idx >= goalRows.size()) break;
            Goals.Goal gl = goalRows.get(idx);
            int ry = top + 50 + i * 20, rx = cx + cw - 12;
            int btnW = gl.money ? 40 : 112;
            int nameW = Math.max(50, cw / 4);
            text(g, fit(gl.name, nameW), cx + 12, ry + 5, gl.done() ? GREEN : TEXT);
            int bx = cx + 12 + nameW + 6, bw = Math.max(30, rx - btnW - 6 - bx);
            g.method_25294(bx, ry + 4, bx + bw, ry + 14, mix(cCard, cBg, 0.6f));
            g.method_25294(bx, ry + 4, bx + Math.round(bw * gl.frac()), ry + 14, gl.done() ? GREEN : gl.money ? cAccent2 : cAccent);
            String t = gl.money ? dev.esscodes.BalanceTracker.compact(gl.current) + " / " + dev.esscodes.BalanceTracker.compact(gl.target) : gl.current + "/" + gl.target;
            if (gl.done()) t = "Done  " + t;
            text(g, fit(t, bw), bx + (bw - Math.min(bw, field_22793.method_1727(t))) / 2, ry + 5, 0xFFFFFFFF);
            if (!gl.money) {
                chip(g, "gm" + i, new int[]{rx - 110, ry + 1, 18, 16}, "-", 0, cAccent);
                chip(g, "gp" + i, new int[]{rx - 88, ry + 1, 18, 16}, "+", 0, cAccent);
                chip(g, "gt" + i, new int[]{rx - 66, ry + 1, 26, 16}, "+10", 0, cAccent);
            }
            chip(g, "gk" + i, new int[]{rx - 36, ry + 1, 16, 16}, "$", gl.money ? 1f : 0f, cAccent2);
            chip(g, "gx" + i, new int[]{rx - 16, ry + 1, 16, 16}, "x", 0, RED);
        }
    }

    // ---- training tab: CPS test, aim, flick, reaction and hotbar trainers (everything is a real button) ----
    private static final String[] TRAIN_PAGES = {"CPS", "Aim", "Flick", "Reaction", "Hotbar", "Track", "Memory", "Burst"};
    private static final int P_CPS = 0, P_AIM = 1, P_FLICK = 2, P_REACT = 3, P_HOT = 4, P_TRACK = 5, P_MEM = 6, P_BURST = 7;
    private static int trainPage = 0;
    private static final ArrayDeque<Long> cpsClicks = new ArrayDeque<>();
    private static double cpsBest = 0;
    private static final Random AIM_RND = new Random();
    // aim + flick (same trainer, different target size, lifetime and round length)
    private static boolean aimRunning = false;
    private static long aimEnd = 0, aimSpawn = 0, aimReact = 0;
    private static int aimX = 0, aimY = 0, aimHits = 0, aimMisses = 0, aimBest = 0, flickBest = 0;
    private class_4185 aimBtn;
    // reaction test: 0 ready, 1 waiting for green, 2 click now, 3 clicked too early, 4 result shown
    private static int reactState = 0;
    private static long reactGoAt = 0, reactShownAt = 0;
    private static final ArrayList<Integer> reactTimes = new ArrayList<>();
    private static int reactBest = 0;
    // hotbar trainer: press the number shown
    private static boolean hotRunning = false;
    private static long hotEnd = 0, hotSpawn = 0, hotTimeSum = 0;
    private static int hotTarget = 1, hotHits = 0, hotMiss = 0, hotBest = 0;

    // tracking trainer: keep the cursor on a moving dot
    private static boolean trackRunning = false;
    private static long trackEnd = 0, trackTurnAt = 0;
    private static float trackX = 0, trackY = 0, trackVX = 0, trackVY = 0;
    private static double trackOn = 0, trackTotal = 0;
    private static int trackBest = 0;
    // memory trainer: watch the numbers light up, then press them in the same order (0 = showing, 1 = your turn)
    private static boolean memRunning = false, memFailed = false;
    private static int memPhase = 0, memPos = 0, memBest = 0;
    private static long memShowAt = 0;
    private static final ArrayList<Integer> mem = new ArrayList<>();
    // 10 second click burst: 0 ready, 1 running, 2 finished
    private static int burstState = 0, burstCount = 0, burstBest = 0;
    private static long burstStart = 0;

    private static boolean targetMode() { return trainPage == P_AIM || trainPage == P_FLICK; }
    private static int aimR() { return trainPage == P_FLICK ? 6 : 10; }
    private static long aimLife() { return trainPage == P_FLICK ? 900L : 1500L; }
    private static long aimRound() { return trainPage == P_FLICK ? 20000L : 30000L; }

    private void stopTrainers() {
        aimRunning = false;
        hotRunning = false;
        trackRunning = false;
        memRunning = false;
        if (burstState == 1) burstState = 0;
        if (reactState == 1 || reactState == 2) reactState = 0;
    }

    /** Click box in base (unshifted) coordinates. */
    private int[] trainArea() {
        int aw = Math.max(120, cw - 150), ah = Math.max(80, bottom - top - 36);
        return new int[]{baseCx + 8, top + 26, aw, ah};
    }

    private void placeAim() {
        if (aimBtn == null) return;
        aimBtn.method_46421(aimX - aimR());
        aimBtn.method_46419(aimY - aimR());
        aimBtn.field_22764 = aimRunning && targetMode();
    }

    private void aimNew() {
        int[] a = trainArea();
        int r = aimR();
        aimX = a[0] + r + 2 + AIM_RND.nextInt(Math.max(1, a[2] - 2 * r - 4));
        aimY = a[1] + r + 2 + AIM_RND.nextInt(Math.max(1, a[3] - 2 * r - 4));
        aimSpawn = System.currentTimeMillis();
        placeAim();
    }

    private void hotNew() {
        int n = 1 + AIM_RND.nextInt(9);
        if (n == hotTarget) n = n % 9 + 1;
        hotTarget = n;
        hotSpawn = System.currentTimeMillis();
    }

    /** Number key pressed while the hotbar trainer runs. Returns true when the key was used. */
    private boolean hotKey(int k) {
        if (tab != T_TRAIN || trainPage != P_HOT || !hotRunning) return false;
        if (k < GLFW.GLFW_KEY_1 || k > GLFW.GLFW_KEY_9) return false;
        if (k - GLFW.GLFW_KEY_1 + 1 == hotTarget) {
            hotHits++;
            hotTimeSum += System.currentTimeMillis() - hotSpawn;
            hotNew();
        } else {
            hotMiss++;
        }
        return true;
    }

    private static void trackTurn() {
        double ang = AIM_RND.nextDouble() * Math.PI * 2, sp = 70 + AIM_RND.nextInt(70);
        trackVX = (float) (Math.cos(ang) * sp);
        trackVY = (float) (Math.sin(ang) * sp);
        trackTurnAt = System.currentTimeMillis() + 500 + AIM_RND.nextInt(900);
    }

    /** Number key pressed in the memory trainer. While it runs it owns the number keys. */
    private boolean memKey(int k) {
        if (tab != T_TRAIN || trainPage != P_MEM || !memRunning) return false;
        if (k < GLFW.GLFW_KEY_1 || k > GLFW.GLFW_KEY_9) return false;
        if (memPhase != 1) return true; // still showing the numbers: ignore the key
        int n = k - GLFW.GLFW_KEY_1 + 1;
        if (n == mem.get(memPos)) {
            memPos++;
            if (memPos >= mem.size()) {
                memBest = Math.max(memBest, mem.size());
                mem.add(1 + AIM_RND.nextInt(9));
                memPhase = 0;
                memShowAt = System.currentTimeMillis() + 600;
            }
        } else {
            memRunning = false;
            memFailed = true;
        }
        return true;
    }

    private void burstClick() {
        long now = System.currentTimeMillis();
        if (burstState == 1) { burstCount++; return; }
        burstState = 1; // ready or finished: a click starts a new burst
        burstStart = now;
        burstCount = 1;
    }

    private void trainAction() {
        switch (trainPage) {
            case P_TRACK -> {
                if (trackRunning) { trackRunning = false; return; }
                int[] b = trainArea();
                trackRunning = true; trackOn = 0; trackTotal = 0;
                trackEnd = System.currentTimeMillis() + 20000L;
                trackX = b[0] + b[2] / 2f; trackY = b[1] + b[3] / 2f;
                trackTurn();
            }
            case P_MEM -> {
                if (memRunning) { memRunning = false; return; }
                memRunning = true; memFailed = false; memPhase = 0; memPos = 0;
                mem.clear();
                for (int i = 0; i < 3; i++) mem.add(1 + AIM_RND.nextInt(9));
                memShowAt = System.currentTimeMillis() + 600;
            }
            case P_BURST -> { burstState = 0; burstCount = 0; }
            case P_CPS -> { cpsClicks.clear(); cpsBest = 0; }
            case P_REACT -> { reactTimes.clear(); reactBest = 0; reactState = 0; }
            case P_HOT -> {
                if (hotRunning) { hotRunning = false; return; }
                hotRunning = true; hotHits = 0; hotMiss = 0; hotTimeSum = 0;
                hotEnd = System.currentTimeMillis() + 20000L;
                hotNew();
            }
            default -> {
                if (aimRunning) { aimRunning = false; placeAim(); return; }
                aimRunning = true; aimHits = 0; aimMisses = 0; aimReact = 0;
                aimEnd = System.currentTimeMillis() + aimRound();
                aimNew();
            }
        }
    }

    private void reactClick() {
        long now = System.currentTimeMillis();
        switch (reactState) {
            case 1 -> reactState = 3;
            case 2 -> {
                int ms = (int) (now - reactShownAt);
                reactTimes.add(ms);
                if (reactTimes.size() > 5) reactTimes.remove(0);
                reactBest = reactBest == 0 ? ms : Math.min(reactBest, ms);
                reactState = 4;
            }
            default -> { reactState = 1; reactGoAt = now + 1500 + AIM_RND.nextInt(2500); }
        }
    }

    private void initTrain() {
        int chipX = cx + 8;
        for (int i = 0; i < TRAIN_PAGES.length; i++) {
            final int idx = i;
            int w = field_22793.method_1727(TRAIN_PAGES[i]) + 14;
            hit("trchip" + i, chipX, top, w, 16, () -> { trainPage = idx; stopTrainers(); method_25426(); });
            chipX += w + 4;
        }
        int[] a = trainArea();
        int r = aimR();
        // the target is added before the big box so it wins the click
        aimBtn = hit("traim", aimX - r, aimY - r, 2 * r, 2 * r, () -> {
            if (!aimRunning) return;
            aimHits++;
            aimReact += System.currentTimeMillis() - aimSpawn;
            aimNew();
        });
        aimBtn.field_22764 = aimRunning && targetMode();
        hit("trarea", a[0], a[1], a[2], a[3], () -> {
            if (trainPage == P_CPS) cpsClicks.addLast(System.currentTimeMillis());
            else if (trainPage == P_REACT) reactClick();
            else if (trainPage == P_BURST) burstClick();
            else if (targetMode() && aimRunning) aimMisses++;
        });
        hit("tract", a[0] + a[2] + 12, top + 26 + 90, 126, 18, this::trainAction);
    }

    private void drawTrain(class_332 g) {
        int dx = cx - baseCx;
        int chipX = cx + 8;
        for (int i = 0; i < TRAIN_PAGES.length; i++) {
            int w = field_22793.method_1727(TRAIN_PAGES[i]) + 14;
            float sel = ease("trchip" + i, trainPage == i ? 1 : 0, 14);
            round(g, chipX, top, w, 16, mix(cCard, cAccent, 0.15f + 0.8f * sel));
            text(g, TRAIN_PAGES[i], chipX + 7, top + 4, mix(TEXT, cBg, sel));
            chipX += w + 4;
        }
        int[] a = trainArea();
        a[0] += dx;
        int px2 = a[0] + a[2] + 12, pw2 = 126;
        float hv = ease("trareahov", hov("trarea") ? 1 : 0, 14);
        long now = System.currentTimeMillis();
        int fill = mix(mix(cCard, cBg, 0.35f), cAccent, 0.10f * hv);
        if (trainPage == P_REACT) {
            if (reactState == 1 && now >= reactGoAt) { reactState = 2; reactShownAt = now; }
            fill = switch (reactState) {
                case 1 -> mix(cBg, RED, 0.55f);
                case 2 -> mix(cBg, GREEN, 0.65f);
                case 3 -> mix(cBg, AMBER, 0.45f);
                default -> fill;
            };
        }
        g.method_25294(a[0] - 1, a[1] - 1, a[0] + a[2] + 1, a[1] + a[3] + 1, cLine);
        g.method_25294(a[0], a[1], a[0] + a[2], a[1] + a[3], fill);
        card(g, px2 - 4, a[1], pw2 + 8, a[3]);
        int mid = a[1] + a[3] / 2;
        if (trainPage == P_CPS) {
            while (!cpsClicks.isEmpty() && now - cpsClicks.peekFirst() > 5000) cpsClicks.removeFirst();
            int n1 = 0;
            for (long t : cpsClicks) if (now - t <= 1000) n1++;
            cpsBest = Math.max(cpsBest, n1);
            String big = "" + n1;
            text(g, "Click in this box as fast as you can", a[0] + (a[2] - field_22793.method_1727("Click in this box as fast as you can")) / 2, mid - 20, muted());
            bold(g, big, a[0] + (a[2] - field_22793.method_1727(big)) / 2, mid - 4, TEXT);
            text(g, "CPS", a[0] + (a[2] - field_22793.method_1727("CPS")) / 2, mid + 8, muted());
            bold(g, "Stats", px2, a[1] + 8, TEXT);
            text(g, "Now: " + n1, px2, a[1] + 24, TEXT);
            text(g, String.format(Locale.ROOT, "Average (5s): %.1f", cpsClicks.size() / 5.0), px2, a[1] + 38, TEXT);
            text(g, "Best: " + (int) cpsBest, px2, a[1] + 52, TEXT);
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, "Reset", 0, cAccent);
        } else if (targetMode()) {
            boolean flick = trainPage == P_FLICK;
            if (aimRunning) {
                if (now >= aimEnd) { aimRunning = false; if (flick) flickBest = Math.max(flickBest, aimHits); else aimBest = Math.max(aimBest, aimHits); placeAim(); }
                else if (now - aimSpawn > aimLife()) { aimMisses++; aimNew(); }
            }
            if (aimRunning) {
                float ah = ease("traimhov", hov("traim") ? 1 : 0, 18);
                disc(g, aimX + dx, aimY, aimR(), mix(cAccent, 0xFFFFFFFF, 0.3f * ah));
                disc(g, aimX + dx, aimY, Math.max(2, aimR() / 2), 0xFFFFFFFF);
            } else {
                String t = aimHits + aimMisses > 0 ? "Round over: " + aimHits + " hits" : "Press Start, then click the targets";
                text(g, t, a[0] + (a[2] - field_22793.method_1727(t)) / 2, mid - 4, muted());
            }
            int total = aimHits + aimMisses;
            bold(g, aimRunning ? "Time " + Math.max(0, (aimEnd - now) / 1000) + "s" : (flick ? "20 second flick round" : "30 second round"), px2, a[1] + 8, TEXT);
            text(g, "Hits: " + aimHits, px2, a[1] + 24, TEXT);
            text(g, "Misses: " + aimMisses, px2, a[1] + 36, TEXT);
            text(g, "Accuracy: " + (total == 0 ? "-" : (100 * aimHits / total) + "%"), px2, a[1] + 48, TEXT);
            text(g, "Avg reaction: " + (aimHits == 0 ? "-" : (aimReact / aimHits) + " ms"), px2, a[1] + 60, TEXT);
            text(g, "Best round: " + (flick ? flickBest : aimBest), px2, a[1] + 72, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, aimRunning ? "Stop" : "Start", 0, cAccent);
        } else if (trainPage == P_REACT) {
            String msg = switch (reactState) {
                case 1 -> "Wait for green...";
                case 2 -> "CLICK!";
                case 3 -> "Too early! Click to try again";
                case 4 -> reactTimes.get(reactTimes.size() - 1) + " ms  (click to go again)";
                default -> "Click to start. Click as soon as it turns green.";
            };
            bold(g, msg, a[0] + (a[2] - field_22793.method_1727(msg)) / 2, mid - 4, reactState == 0 ? muted() : TEXT);
            bold(g, "Reaction", px2, a[1] + 8, TEXT);
            int sum = 0;
            for (int t : reactTimes) sum += t;
            text(g, "Last: " + (reactTimes.isEmpty() ? "-" : reactTimes.get(reactTimes.size() - 1) + " ms"), px2, a[1] + 24, TEXT);
            text(g, "Average (5): " + (reactTimes.isEmpty() ? "-" : sum / reactTimes.size() + " ms"), px2, a[1] + 38, TEXT);
            text(g, "Best: " + (reactBest == 0 ? "-" : reactBest + " ms"), px2, a[1] + 52, TEXT);
            text(g, "Tries: " + reactTimes.size(), px2, a[1] + 66, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, "Reset", 0, cAccent);
        } else if (trainPage == P_HOT) {
            if (hotRunning && now >= hotEnd) { hotRunning = false; hotBest = Math.max(hotBest, hotHits); }
            int cell = Math.max(14, Math.min(26, (a[2] - 20) / 9)), gx = a[0] + (a[2] - cell * 9) / 2, gy = mid + 6;
            for (int i = 0; i < 9; i++) {
                boolean on = hotRunning && hotTarget == i + 1;
                int x = gx + i * cell;
                round(g, x + 1, gy, cell - 2, cell - 2, on ? cAccent : mix(cCard, cBg, 0.5f));
                String n = "" + (i + 1);
                text(g, n, x + (cell - field_22793.method_1727(n)) / 2, gy + (cell - 10) / 2, on ? cBg : muted());
            }
            if (hotRunning) {
                String big = "Press " + hotTarget;
                bold(g, big, a[0] + (a[2] - field_22793.method_1727(big)) / 2, mid - 20, TEXT);
            } else {
                String t = hotHits + hotMiss > 0 ? "Round over: " + hotHits + " swaps" : "Press Start, then hit the number key shown";
                text(g, t, a[0] + (a[2] - field_22793.method_1727(t)) / 2, mid - 20, muted());
            }
            int total = hotHits + hotMiss;
            bold(g, hotRunning ? "Time " + Math.max(0, (hotEnd - now) / 1000) + "s" : "20 second round", px2, a[1] + 8, TEXT);
            text(g, "Swaps: " + hotHits, px2, a[1] + 24, TEXT);
            text(g, "Wrong keys: " + hotMiss, px2, a[1] + 36, TEXT);
            text(g, "Accuracy: " + (total == 0 ? "-" : (100 * hotHits / total) + "%"), px2, a[1] + 48, TEXT);
            text(g, "Avg swap: " + (hotHits == 0 ? "-" : (hotTimeSum / hotHits) + " ms"), px2, a[1] + 60, TEXT);
            text(g, "Best round: " + hotBest, px2, a[1] + 72, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, hotRunning ? "Stop" : "Start", 0, cAccent);
        } else if (trainPage == P_TRACK) {
            int R = 14;
            if (trackRunning) {
                if (now >= trackEnd) {
                    trackRunning = false;
                    if (trackTotal > 0) trackBest = Math.max(trackBest, (int) (100 * trackOn / trackTotal));
                } else {
                    int[] b = trainArea();
                    if (now >= trackTurnAt) trackTurn();
                    trackX += trackVX * dt;
                    trackY += trackVY * dt;
                    if (trackX < b[0] + R) { trackX = b[0] + R; trackVX = Math.abs(trackVX); }
                    else if (trackX > b[0] + b[2] - R) { trackX = b[0] + b[2] - R; trackVX = -Math.abs(trackVX); }
                    if (trackY < b[1] + R) { trackY = b[1] + R; trackVY = Math.abs(trackVY); }
                    else if (trackY > b[1] + b[3] - R) { trackY = b[1] + b[3] - R; trackVY = -Math.abs(trackVY); }
                    boolean on = Math.hypot(curMx - (trackX + dx), curMy - trackY) <= R + 2;
                    trackTotal += dt * 1000.0;
                    if (on) trackOn += dt * 1000.0;
                    disc(g, Math.round(trackX) + dx, Math.round(trackY), R, on ? GREEN : cAccent);
                    disc(g, Math.round(trackX) + dx, Math.round(trackY), 3, 0xFFFFFFFF);
                }
            }
            int pct = trackTotal > 0 ? (int) (100 * trackOn / trackTotal) : 0;
            if (!trackRunning) {
                String t = trackTotal > 0 ? "Round over: " + pct + "% on target" : "Press Start, then keep your cursor on the dot";
                text(g, t, a[0] + (a[2] - field_22793.method_1727(t)) / 2, mid - 4, muted());
            }
            bold(g, trackRunning ? "Time " + Math.max(0, (trackEnd - now) / 1000) + "s" : "20 second round", px2, a[1] + 8, TEXT);
            text(g, "On target: " + (trackTotal > 0 ? pct + "%" : "-"), px2, a[1] + 24, TEXT);
            text(g, "Best round: " + trackBest + "%", px2, a[1] + 38, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, trackRunning ? "Stop" : "Start", 0, cAccent);
        } else if (trainPage == P_MEM) {
            if (memRunning && memPhase == 0 && now >= memShowAt && (now - memShowAt) / 800 >= mem.size()) {
                memPhase = 1;
                memPos = 0;
            }
            int shown = -1;
            if (memRunning && memPhase == 0 && now >= memShowAt) {
                long e = now - memShowAt;
                int idx = (int) (e / 800);
                if (idx < mem.size() && e % 800 < 550) shown = mem.get(idx);
            }
            int cell = Math.max(14, Math.min(26, (a[2] - 20) / 9)), gx = a[0] + (a[2] - cell * 9) / 2, gy = mid + 6;
            for (int i = 0; i < 9; i++) {
                boolean on = shown == i + 1;
                int x = gx + i * cell;
                round(g, x + 1, gy, cell - 2, cell - 2, on ? cAccent : mix(cCard, cBg, 0.5f));
                String n = "" + (i + 1);
                text(g, n, x + (cell - field_22793.method_1727(n)) / 2, gy + (cell - 10) / 2, on ? cBg : muted());
            }
            String msg;
            if (memRunning) msg = memPhase == 0 ? "Watch the numbers..." : "Your turn: " + memPos + " / " + mem.size();
            else if (memFailed) msg = "Wrong! You got " + (mem.size() - 1) + " in a row";
            else msg = "Press Start, then repeat the numbers with the keys";
            bold(g, msg, a[0] + (a[2] - field_22793.method_1727(msg)) / 2, mid - 20, memRunning ? TEXT : muted());
            bold(g, "Memory", px2, a[1] + 8, TEXT);
            text(g, "Length: " + (memRunning || memFailed ? mem.size() : 0), px2, a[1] + 24, TEXT);
            text(g, "Best: " + memBest, px2, a[1] + 38, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, memRunning ? "Stop" : "Start", 0, cAccent);
        } else if (trainPage == P_BURST) {
            if (burstState == 1 && now - burstStart >= 10000) {
                burstState = 2;
                burstBest = Math.max(burstBest, burstCount);
            }
            String big = "" + burstCount;
            String msg = burstState == 0 ? "Click the box to start a 10 second burst" : burstState == 1 ? "Keep clicking!" : "Time! Click to go again";
            text(g, msg, a[0] + (a[2] - field_22793.method_1727(msg)) / 2, mid - 20, muted());
            bold(g, big, a[0] + (a[2] - field_22793.method_1727(big)) / 2, mid - 4, TEXT);
            text(g, "clicks", a[0] + (a[2] - field_22793.method_1727("clicks")) / 2, mid + 8, muted());
            double el = burstState == 1 ? Math.max(0.1, (now - burstStart) / 1000.0) : burstState == 2 ? 10 : 0;
            bold(g, burstState == 1 ? "Time " + Math.max(0, (10000 - (now - burstStart)) / 1000) + "s" : "10 second burst", px2, a[1] + 8, TEXT);
            text(g, "Clicks: " + burstCount, px2, a[1] + 24, TEXT);
            text(g, String.format(Locale.ROOT, "CPS: %.1f", el > 0 ? burstCount / el : 0.0), px2, a[1] + 38, TEXT);
            text(g, "Best: " + burstBest, px2, a[1] + 52, muted());
            chip(g, "tract", new int[]{px2, a[1] + 90, pw2, 18}, "Reset", 0, cAccent);
        }
    }

    // ---- players tab ----
    private static int playerPage = 0;

    private List<class_640> onlinePlayers() {
        class_310 mc = class_310.method_1551();
        if (mc.method_1562() == null) return new ArrayList<>();
        List<class_640> l = new ArrayList<>(mc.method_1562().method_2880());
        l.sort(Comparator.comparing(p -> p.method_2966().name().toLowerCase(Locale.ROOT)));
        return l;
    }

    private int playerRows() { return Math.max(1, (bottom - top - 30) / 18); }

    private void initPlayers() {
        int pages = Math.max(1, (onlinePlayers().size() + playerRows() - 1) / playerRows());
        playerPage = clampi(playerPage, 0, pages - 1);
        hit("pprev", cx + cw - 46, top + 4, 18, 16, () -> { playerPage = (playerPage + pages - 1) % pages; });
        hit("pnext", cx + cw - 24, top + 4, 18, 16, () -> { playerPage = (playerPage + 1) % pages; });
    }

    private void drawPlayers(class_332 g, int mx, int my) {
        class_310 mc = class_310.method_1551();
        card(g, cx, top, cw, bottom - top);
        List<class_640> all = onlinePlayers();
        int rows = playerRows(), pages = Math.max(1, (all.size() + rows - 1) / rows);
        playerPage = clampi(playerPage, 0, pages - 1);
        bold(g, "Players online (" + all.size() + ")", cx + 10, top + 8, TEXT);
        String pg = (playerPage + 1) + "/" + pages;
        text(g, pg, cx + cw - 50 - field_22793.method_1727(pg), top + 8, muted());
        chip(g, "pprev", new int[]{cx + cw - 46, top + 4, 18, 16}, "<", 0, cAccent);
        chip(g, "pnext", new int[]{cx + cw - 24, top + 4, 18, 16}, ">", 0, cAccent);
        if (all.isEmpty()) { text(g, "Join a world or server to see players", cx + 12, top + 28, muted()); return; }
        int nameW = Math.max(60, cw / 3);
        for (int i = 0; i < rows; i++) {
            int idx = playerPage * rows + i;
            if (idx >= all.size()) break;
            class_640 info = all.get(idx);
            int ry = top + 26 + i * 18;
            try { class_7532.method_52722(g, info.method_52810(), cx + 10, ry + 1, 12); } catch (Exception ignored) { }
            class_2561 shown = Badges.decorate(info.method_2966().id(), class_2561.method_43470(fit(info.method_2966().name(), nameW - 28)));
            g.method_27535(field_22793, shown, cx + 26, ry + 5, TEXT);
            int lat = info.method_2959();
            String ping = lat > 0 ? lat + " ms" : "-";
            text(g, ping, cx + cw - 12 - field_22793.method_1727(ping), ry + 5, lat > 0 && lat < 100 ? GREEN : lat < 250 ? AMBER : RED);
            net.minecraft.class_1657 pl = mc.field_1687 != null ? mc.field_1687.method_18470(info.method_2966().id()) : null;
            int bx = cx + 26 + nameW, bw = Math.max(40, cw - nameW - 26 - 12 - 70);
            if (pl != null) {
                float hp = pl.method_6032(), max = Math.max(1f, pl.method_6063());
                g.method_25294(bx, ry + 4, bx + bw, ry + 12, mix(cCard, cBg, 0.6f));
                g.method_25294(bx, ry + 4, bx + Math.round(bw * Math.min(1f, hp / max)), ry + 12, hp / max > 0.5f ? GREEN : hp / max > 0.25f ? AMBER : RED);
                String t = Math.round(hp) + "/" + Math.round(max);
                text(g, t, bx + (bw - field_22793.method_1727(t)) / 2, ry + 4, 0xFFFFFFFF);
            } else {
                text(g, "out of range", bx, ry + 5, muted());
            }
        }
    }

    // ---- chat tab layout ----
    private void initChat() {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24;
        chatChanBox = makeBox(fx0, top + 34, fw, DiscordBot.chatChannelId, s -> { DiscordBot.chatChannelId = channelFrom(s); if (!DiscordBot.chatChannelId.equals(s.trim())) dirty = true; }, false);
        hit("opt12", cx + 6, top + 60, lw - 12, 16, () -> DiscordBot.logChat = !DiscordBot.logChat);
        hit("opt13", cx + 6, top + 78, lw - 12, 16, () -> DiscordBot.sayOn = !DiscordBot.sayOn);
        hit("opt14", cx + 6, top + 96, lw - 12, 16, () -> DiscordBot.hourly = !DiscordBot.hourly);
        hit("opt15", cx + 6, top + 114, lw - 12, 16, () -> DiscordBot.chatEmbeds = !DiscordBot.chatEmbeds);
        int bw = (fw - 4) / 2;
        hit("clog", fx0, top + 142, bw, 18, () -> { ChatBridge.sendLogNow(); status = class_2561.method_43470("Sending the chat log..."); });
        hit("ctest", fx0 + bw + 4, top + 142, bw, 18, () -> DiscordBot.sendChatText("Test message from Sixbell Studios"));
    }

    private void copyInvite() {
        String url = DiscordBot.inviteUrl();
        if (url.isEmpty()) { status = class_2561.method_43470("Enter a valid bot token first"); return; }
        class_310.method_1551().field_1774.method_1455(url);
        status = class_2561.method_43470("Invite link copied. Open it once so the bot can use / commands");
    }

    private void sendChat() {
        String t = chatText.trim();
        if (t.isEmpty()) return;
        DiscordBot.sendText(t);
        status = class_2561.method_43470("Sending to Discord...");
        chatText = "";
        if (chatBox != null) { building = true; chatBox.method_1852(""); building = false; }
    }

    // ---- discord options page ----
    private void initOptions() {
        int lw = discLeftW();
        hit("opt17", cx + 6, top + 24, lw - 12, 16, () -> { DiscordBot.lockToken = !DiscordBot.lockToken; savePrefs(); });
        hit("opt18", cx + 6, top + 42, lw - 12, 16, () -> { DiscordBot.autoConnect = !DiscordBot.autoConnect; savePrefs(); });
    }

    private void drawOptions(class_332 g) {
        int lw = discLeftW();
        card(g, cx, top, lw, bottom - top);
        bold(g, "Bot options", cx + 10, top + 8, TEXT);
        optionRow(g, 17, cx + 6, top + 24, lw - 12, "Lock bot token", null, DiscordBot.lockToken);
        optionRow(g, 18, cx + 6, top + 42, lw - 12, "Auto connect on join", null, DiscordBot.autoConnect);
        text(g, fit("Lock keeps the token from being edited here.", lw - 20), cx + 10, top + 66, muted());
        text(g, fit("Auto connect starts the bot when you join a world.", lw - 20), cx + 10, top + 78, muted());
    }

    // ---- discord fun page ----
    private void initFun() {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24;
        hit("opt20", cx + 6, top + 24, lw - 12, 16, () -> { Fun.on = !Fun.on; savePrefs(); });
        int bw = (fw - 4) / 2, b3 = (fw - 8) / 3;
        hit("fitb", fx0, top + 50, bw, 18, this::funFit);
        hit("flipb", fx0 + bw + 4, top + 50, bw, 18, () -> funSay(Fun.flip()));
        hit("rollb", fx0, top + 72, bw, 18, () -> funSay(Fun.roll(20, 1)));
        hit("ballb", fx0 + bw + 4, top + 72, bw, 18, () -> funSay(Fun.eightBall(Fun.EIGHT_BALL_PROMPT)));
        for (int i = 0; i < 3; i++) {
            final String move = FUN_MOVES[i].toLowerCase(Locale.ROOT);
            hit("rps" + i, fx0 + i * (b3 + 4), top + 98, b3, 18, () -> funSay(Fun.rps(move)));
        }
        hit("fpost", fx0, top + 124, bw, 18, () -> {
            DiscordBot.sendText(Fun.last());
            status = class_2561.method_43470(DiscordBot.isRunning() ? "Posting the last result to Discord..." : "Connect the bot first (Bot page)");
        });
        hit("fwear", fx0 + bw + 4, top + 124, bw, 18, () -> {
            int[] f = Fun.lastFit();
            if (f == null) { status = class_2561.method_43470("Rate a fit first"); return; }
            useLoadout(f[0], f[1], f[2]);
            status = class_2561.method_43470("Loaded that fit into Trims");
        });
    }

    private static final String[] FUN_MOVES = {"Rock", "Paper", "Scissors"};

    private void funFit() { funSay(Fun.fit()); }

    private void funSay(String result) { status = class_2561.method_43470(fit(Fun.plain(result).replace('\n', ' '), 300)); }

    private void drawFun(class_332 g) {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24;
        card(g, cx, top, lw, bottom - top);
        bold(g, "Party games", cx + 10, top + 8, TEXT);
        optionRow(g, 20, cx + 6, top + 24, lw - 12, "Fun commands in Discord", null, Fun.on);
        int bw = (fw - 4) / 2, b3 = (fw - 8) / 3;
        chip(g, "fitb", new int[]{fx0, top + 50, bw, 18}, "Rate a fit", 0, cAccent);
        chip(g, "flipb", new int[]{fx0 + bw + 4, top + 50, bw, 18}, "Flip a coin", 0, cAccent);
        chip(g, "rollb", new int[]{fx0, top + 72, bw, 18}, "Roll a d20", 0, cAccent);
        chip(g, "ballb", new int[]{fx0 + bw + 4, top + 72, bw, 18}, "8-ball", 0, cAccent);
        for (int i = 0; i < 3; i++) chip(g, "rps" + i, new int[]{fx0 + i * (b3 + 4), top + 98, b3, 18}, FUN_MOVES[i], 0, cAccent2);
        chip(g, "fpost", new int[]{fx0, top + 124, bw, 18}, "Post last", 0, cAccent2);
        chip(g, "fwear", new int[]{fx0 + bw + 4, top + 124, bw, 18}, "Wear it", 0, cAccent2);
        boolean on = DiscordBot.isRunning();
        text(g, fit(on ? "Bot is online: try /fit in Discord" : "Connect the bot on the Bot page first", lw - 20), cx + 10, top + 150, on ? GREEN : muted());

        int rx = cx + lw + 8, rw = cw - lw - 8, rh = bottom - top;
        card(g, rx, top, rw, rh);
        bold(g, "Last result", rx + 10, top + 8, TEXT);
        List<class_5481> lines = field_22793.method_1728(class_2561.method_43470(Fun.plain(Fun.last())), rw - 20);
        for (int i = 0; i < Math.min(5, lines.size()); i++) g.method_51430(field_22793, lines.get(i), rx + 10, top + 22 + i * 10, TEXT, false);
        bold(g, "This session", rx + 10, top + 80, TEXT);
        String[] st = Fun.stats();
        for (int i = 0; i < st.length; i++) text(g, fit(st[i], rw - 20), rx + 10, top + 94 + i * 11, i == 1 ? muted() : TEXT);
        int hy = top + rh - 34;
        if (hy > top + 140) {
            text(g, fit("In Discord:  /fit  /roll  /flip", rw - 20), rx + 10, hy, muted());
            text(g, fit("/8ball question  /rps choice", rw - 20), rx + 10, hy + 11, muted());
            text(g, fit("Wear it puts the last fit in Trims", rw - 20), rx + 10, hy + 22, muted());
        }
    }

    // ---- settings pages ----
    private int layCardW() { return (cw - 12 - 4 * 6) / 5; }

    private int layCardH() { return Math.max(56, Math.min(96, bottom - top - 22 - 6)); }

    private int dispCardW() { return (cw - 8) / 2; }

    private void initSettings() {
        int chipX = cx + 8;
        for (int i = 0; i < SET_CHIPS.length; i++) {
            final int idx = i;
            int w = field_22793.method_1727(SET_CHIPS[i]) + 10;
            hit("schip" + i, chipX, top, w, 16, () -> { setChip = SET_CHIP_ID[idx]; restartEntrance(1); method_25426(); });
            chipX += w + 4;
        }
        int y0 = top + 22;
        if (setChip == 9) {
            quickSettings(null, y0);
        } else if (setChip == 0) {
            int gw = layCardW(), gh = layCardH();
            for (int i = 0; i < LAYOUTS.length; i++) {
                final int idx = i;
                hit("lay" + i, cx + 6 + i * (gw + 6), y0, gw, gh, () -> setLayout(idx));
            }
        } else if (setChip == 1) {
            // the theme tiles are clicked and scrolled by hand (see method_25402 / method_25401)
        } else if (setChip == 2) {
            int dw = dispCardW();
            hit("opt0", cx + 6, y0 + 22, dw - 12, 16, () -> Config.anim = !Config.anim);
            hit("opt1", cx + 6, y0 + 40, dw - 12, 16, () -> Config.intensity = (Config.intensity + 1) % 3);
            hit("opt2", cx + 6, y0 + 58, dw - 12, 16, () -> Config.glow = !Config.glow);
            hit("opt7", cx + 6, y0 + 76, dw - 12, 16, () -> glowStrong = !glowStrong);
            hit("opt8", cx + 6, y0 + 94, dw - 12, 16, () -> speedIdx = (speedIdx + 1) % 3);
            hit("opt9", cx + 6, y0 + 112, dw - 12, 16, () -> styleIdx = (styleIdx + 1) % 3);
            int rx = cx + dw + 8;
            hit("opt3", rx + 6, y0 + 22, dw - 12, 16, () -> sway = !sway);
            hit("opt4", rx + 6, y0 + 40, dw - 12, 16, () -> followCursor = !followCursor);
            hit("dreset", rx + 8, y0 + 112, dw - 16, 16, this::resetDisplay);
        } else if (setChip == 8) {
            initCustom(y0);
        } else if (setChip == 7) {
            int dw = dispCardW(), rx = cx + dw + 8;
            for (int k = 0; k < T_SETTINGS; k++) {
                final String name = TABS[k];
                int bx = k < 8 ? cx + 6 : rx + 6, by = y0 + 22 + (k % 8) * 18;
                hit("opt" + (60 + k), bx, by, dw - 12, 16, () -> {
                    TabPrefs.toggle(name);
                    method_25426();
                });
            }
        } else {
            trackerSettings(null, setChip);
        }
    }

    // ---------------- actions ----------------
    private String applyLabel() {
        return switch (tab) {
            case T_OVERVIEW -> "Refresh balance";
            case T_COMBO -> "Reset stats";
            case T_TEAM -> "Refresh team";
            case T_AUCTIONS -> "Clear listings";
            case T_TRIMS -> "Copy /give command";
            case T_DISCORD -> discPage == 3 ? "Rate a fit" : discPage == 2 ? "Reset bot options" : discPage == 1 ? "Send chat log now" : (DiscordBot.isRunning() ? "Disconnect bot" : "Connect bot");
            case T_PLAYERS -> "Refresh list";
            case T_VOICE -> "Refresh list";
            case T_GOAL -> "Add goal";
            case T_SEASON -> seasonView == 1 ? (seasonArm == 3 ? "Confirm rewind" : "Rewind") : seasonArm == 1 ? "Confirm end season" : "End season";
            case T_SERVER -> "Refresh list";
            case T_KEYS -> "Clear all keys";
            case T_BADGES -> "Refresh list";
            case T_THEMES -> "Save and use theme";
            case T_SYMBOLS -> "Save symbol";
            case T_SETTINGS -> setChip == 8 ? "Save and use theme" : setChip == 2 ? "Reset display" : "Save settings";
            case T_TRAIN -> trainPage == P_CPS ? "Reset CPS" : trainPage == P_REACT ? "Reset reaction" : trainPage == P_BURST ? "Reset burst" : ((trainPage == P_HOT ? hotRunning : trainPage == P_TRACK ? trackRunning : trainPage == P_MEM ? memRunning : aimRunning) ? "Stop" : "Start round");
            default -> "Reset preview";
        };
    }

    private void doApply() {
        switch (tab) {
            case T_OVERVIEW -> { dev.esscodes.BalanceTracker.refreshNow(); status = class_2561.method_43470("Asked for your balance"); }
            case T_COMBO -> { dev.esscodes.ComboTracker.resetBest(); status = class_2561.method_43470("Combo stats reset"); }
            case T_TEAM -> { dev.esscodes.TeamTracker.refreshNow(); status = class_2561.method_43470("Checking your teammates"); }
            case T_AUCTIONS -> { dev.esscodes.AuctionTracker.clear(); ahSelected = null; method_25426(); status = class_2561.method_43470("Listings cleared"); }
            case T_TRIMS -> copyGive();
            case T_DISCORD -> {
                if (discPage == 3) funFit();
                else if (discPage == 2) { DiscordBot.lockToken = false; DiscordBot.autoConnect = true; savePrefs(); status = class_2561.method_43470("Bot options reset"); }
                else if (discPage == 1) { ChatBridge.sendLogNow(); status = class_2561.method_43470("Sending the chat log..."); }
                else if (DiscordBot.isRunning()) DiscordBot.stop(); else { savePrefs(); DiscordBot.start(); }
            }
            case T_PLAYERS -> method_25426();
            case T_VOICE -> method_25426();
            case T_TRAIN -> trainAction();
            case T_GOAL -> addGoal();
            case T_SEASON -> { if (seasonView == 1) seasonAct(3); else seasonEnd(); }
            case T_SERVER -> method_25426();
            case T_THEMES -> ctSave();
            case T_SYMBOLS -> { Badges.save(); status = class_2561.method_43470(Badges.on ? "Symbol saved" : "Symbol saved. Turn badges on to show it"); method_25426(); }
            case T_BADGES -> { Badges.save(); status = class_2561.method_43470("Checking who has the mod"); method_25426(); }
            case T_KEYS -> { for (int i = 0; i < Keybinds.LABELS.length; i++) Keybinds.set(i, 0); bindingKey = -1; status = class_2561.method_43470("All extra keys cleared"); }
            case T_SETTINGS -> {
                if (setChip == 8) ctSave();
                else if (setChip == 2) resetDisplay();
                else { savePrefs(); dev.esscodes.Config.save(); Config.save(); status = class_2561.method_43470("Settings saved"); }
            }
            default -> { viewYaw = 0.35f; status = class_2561.method_43470("Preview reset"); }
        }
    }

    private void copyGive() {
        class_310.method_1551().field_1774.method_1455(giveCommand());
        status = class_2561.method_43470("Copied: " + ARMOR_NAMES[armorType] + (editSlot < 4 ? " " + EDIT_NAMES[editSlot].toLowerCase(Locale.ROOT) : " chestplate") + ", " + PATTERNS[pattern] + " + " + MATS[material]);
    }

    // ---------------- input ----------------
    @Override
    public boolean method_25404(class_11908 e) {
        int k = e.comp_4795();
        boolean ctrl = (e.comp_4797() & GLFW.GLFW_MOD_CONTROL) != 0;
        if (tab == T_KEYS && bindingKey >= 0) {
            Keybinds.set(bindingKey, k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE || k < 0 ? 0 : k);
            bindingKey = -1;
            return true;
        }
        if (hotKey(k) || memKey(k)) return true;   // the hotbar trainer owns the number keys while it runs
        if (ctrl && k == GLFW.GLFW_KEY_K && search != null) {
            method_25395(search);
            search.method_25365(true);
            return true;
        }
        if (chatBox != null && chatBox.method_25370() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { sendChat(); return true; }
        if (anyTyping()) {
            if (k == GLFW.GLFW_KEY_ESCAPE) {
                if (search != null) search.method_25365(false);
                for (class_342 b : fields) b.method_25365(false);
                method_25395(null);
                return true;
            }
            return super.method_25404(e);
        }
        if (k >= GLFW.GLFW_KEY_1 && k <= GLFW.GLFW_KEY_9 && k - GLFW.GLFW_KEY_1 < vis().length) { setTab(vis()[k - GLFW.GLFW_KEY_1]); return true; }
        if (k == GLFW.GLFW_KEY_0 && vis().length >= 10) { setTab(vis()[9]); return true; }
        if (k == GLFW.GLFW_KEY_PAGE_DOWN) { // test branch only: step to the next tab for the recording
            int at = 0;
            for (int i = 0; i < vis().length; i++) if (vis()[i] == tab) at = i;
            setTab(vis()[(at + 1) % vis().length]);
            return true;
        }
        if (k == GLFW.GLFW_KEY_L) { setLayout(layout + 1); return true; }
        if (k == GLFW.GLFW_KEY_TAB && layout == L_RADIAL) { radialOpen = !radialOpen; method_25426(); return true; }
        return super.method_25404(e);
    }

    /** Polled each frame: sliders, colour picking and preview rotation (no mouse event overrides needed). */
    private void pollMouse(int mx, int my) {
        class_310 mc = class_310.method_1551();
        int prevMx = lastMx;
        lastMx = mx;
        boolean left = mc.field_1729.method_1608(), right = mc.field_1729.method_1609();
        boolean pressed = left || right, edge = pressed && !wasPressed;
        wasPressed = pressed;
        if (!pressed) { sliderDrag = -1; prevDrag = false; return; }
        if (radialOpen) return;

        if (tab == T_TRIMS) {
            if (edge && mx >= prevBox[0] && mx < prevBox[2] && my >= prevBox[1] && my < prevBox[3]) prevDrag = true;
            if (prevDrag) viewYaw = Math.max(-1.2f, Math.min(1.2f, viewYaw + (mx - prevMx) / 45f));
        }
    }

    // ---------------- 3D preview ----------------
    private void equip() {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) { worldMissing = true; return; }
        worldMissing = false;
        try {
            if (dummy == null) {
                GameProfile profile = mc.field_1724.method_7334();
                dummy = new class_745(level, profile);
            }
            class_7225.class_7874 ra = level.method_30349();
            for (int i = 0; i < 4; i++) {
                if (!pieceOn[i]) { dummy.method_5673(SLOTS[i], class_1799.field_8037); continue; }
                class_6880<class_8056> pat = ra.method_46762(class_7924.field_42082)
                        .method_46747(class_5321.method_29179(class_7924.field_42082, class_2960.method_60655("minecraft", PATTERNS[pPat[i]].toLowerCase(Locale.ROOT))));
                class_6880<class_8054> mat = ra.method_46762(class_7924.field_42083)
                        .method_46747(class_5321.method_29179(class_7924.field_42083, class_2960.method_60655("minecraft", MATS[pMat[i]].toLowerCase(Locale.ROOT))));
                class_1799 st = new class_1799(armorItem(pArmor[i], i));
                st.method_57379(class_9334.field_49607, new class_8053(mat, pat));
                dummy.method_5673(SLOTS[i], st);
            }
        } catch (Exception ex) {
            PackTogglesClient.LOG.warn("Trim preview failed", ex);
            status = class_2561.method_43470("Preview failed: " + ex.getMessage());
        }
    }

    private static class_1792 armorItem(int type, int slot) {
        return switch (type) {
            case 0 -> new class_1792[]{class_1802.field_8267, class_1802.field_8577, class_1802.field_8570, class_1802.field_8370}[slot];
            case 1 -> new class_1792[]{class_1802.field_8283, class_1802.field_8873, class_1802.field_8218, class_1802.field_8313}[slot];
            case 2 -> new class_1792[]{class_1802.field_8743, class_1802.field_8523, class_1802.field_8396, class_1802.field_8660}[slot];
            case 3 -> new class_1792[]{class_1802.field_8862, class_1802.field_8678, class_1802.field_8416, class_1802.field_8753}[slot];
            case 4 -> new class_1792[]{class_1802.field_8805, class_1802.field_8058, class_1802.field_8348, class_1802.field_8285}[slot];
            default -> new class_1792[]{class_1802.field_22027, class_1802.field_22028, class_1802.field_22029, class_1802.field_22030}[slot];
        };
    }

    // ---------------- drawing ----------------
    private class_8685 skin() {
        class_310 mc = class_310.method_1551();
        return mc.field_1724 != null ? mc.field_1724.method_52814() : class_1068.method_4648(mc.method_1548().method_44717());
    }

    /** Skin of a chat sender: the real one while they are in the tab list, otherwise the default skin for their UUID. */
    private static class_8685 skinFor(UUID id) {
        class_310 mc = class_310.method_1551();
        if (mc.method_1562() != null) {
            class_640 info = mc.method_1562().method_2871(id);
            if (info != null) return info.method_52810();
        }
        return class_1068.method_4648(id);
    }

    // 16x16 pixel icons (drawn by tab, see TAB_ICON for which bitmap each tab uses). # = main colour, + = softer shade, = = faint fill, . = empty
    private static final String[][] ICONS = {
            // 0 trims (helmet)
            {"................",
             ".....######.....",
             "...##======##...",
             "..#==========#..",
             "..#==========#..",
             "..############..",
             "..#....##....#..",
             "..#....##....#..",
             "..#....##....#..",
             "..#===.##.===#..",
             "..#===.##.===#..",
             "..#====##====#..",
             "...#==.##.==#...",
             "....##.##.##....",
             "................",
             "................"},
            // 1 discord (chat bubble)
            {"................",
             "................",
             "..############..",
             "..#==========#..",
             "..#==========#..",
             "..#==========#..",
             "..#==#==#==#=#..",
             "..#==========#..",
             "..#==========#..",
             "..#==========#..",
             "..############..",
             ".....#.#........",
             ".....##.........",
             ".....#..........",
             "................",
             "................"},
            // 2 players (head and shoulders)
            {"................",
             ".....######.....",
             "....########....",
             "....########....",
             "....########....",
             "....########....",
             ".....######.....",
             "................",
             "...##########...",
             "..############..",
             ".##############.",
             ".##############.",
             ".##############.",
             ".##############.",
             "................",
             "................"},
            // 3 combo (crossed swords)
            {"#..............#",
             ".#+..........+#.",
             "..#+........+#..",
             "...#+......+#...",
             "....#+....+#....",
             ".....#+..+#.....",
             "......#++#......",
             ".......+#.......",
             "...#..+##+..#...",
             "....#+#..#+#....",
             ".....#....#.....",
             "....#.#..#.#....",
             "...#...##...#...",
             ".##..........##.",
             ".##..........##.",
             "................"},
            // 4 voice chat (microphone)
            {"................",
             "......####......",
             ".....#====#.....",
             ".....#====#.....",
             ".....#====#.....",
             ".....#====#.....",
             ".....#====#.....",
             "..#...####...#..",
             "..#..........#..",
             "..#..........#..",
             "...#........#...",
             "....########....",
             ".......##.......",
             ".......##.......",
             "......####......",
             "................"},
            // 5 training (target)
            {"................",
             ".....######.....",
             "...###====###...",
             "..##========##..",
             "..#==++++++==#..",
             ".##=++====++=##.",
             ".#==+======+==#.",
             ".#==+==##==++=#.",
             ".#==+==##==++=#.",
             ".#==+======+==#.",
             ".##=++====++=##.",
             "..#==++++++==#..",
             "..##====+===##..",
             "...###====###...",
             ".....######.....",
             "................"},
            // 6 settings (sliders)
            {"................",
             ".........###....",
             ".........#.#....",
             ".++++++++#.#+++.",
             ".........#.#....",
             ".........###....",
             "....###.........",
             "....#.#.........",
             ".+++#.#++++++++.",
             "....#.#.........",
             "....###.........",
             "..........###...",
             "..........#.#...",
             ".+++++++++#.#++.",
             "..........#.#...",
             "..........###..."},
            // 7 overview (chart)
            {"................",
             "................",
             "..#.............",
             "..#........####.",
             "..#.........=##.",
             "..#.........#=#.",
             "..#...==...##=#.",
             "..#...#=...#==..",
             "..#..#=##=#.==..",
             "..#=#.==.#=.==..",
             "..##=.==.==.==..",
             "..#==.==.==.==..",
             "..#==.==.==.==..",
             "..#############.",
             "................",
             "................"},
            // 8 team (two people)
            {"................",
             "................",
             "..###......+++..",
             ".#####....+++++.",
             ".#####....+++++.",
             ".#####....+++++.",
             "..###......+++..",
             "................",
             ".#####....+++++.",
             "#######..+++++++",
             "#######..+++++++",
             "#######..+++++++",
             "#######..+++++++",
             "................",
             "................",
             "................"},
            // 9 auctions (price tag)
            {"................",
             "................",
             "................",
             "................",
             "....###########.",
             "...#==========#.",
             "..##====+++++=#.",
             "..#==#========#.",
             ".#.=#.#=++++==#.",
             "..#==#========#.",
             "..##====+++++=#.",
             "...#==========#.",
             "....###########.",
             "................",
             "................",
             "................"},
            // 10 goal (flag)
            {"................",
             "...#............",
             "...##########...",
             "...#=#=#==.#....",
             "...#==#=#=#.....",
             "...#======.#....",
             "...##########...",
             "...#............",
             "...#............",
             "...#............",
             "...#............",
             "...#............",
             "...#............",
             "...#............",
             "..####..........",
             "................"},
            // 11 server (rack)
            {"................",
             "................",
             "..############..",
             "..#=#====+++=#..",
             "..#=+========#..",
             "..############..",
             "..############..",
             "..#=#====+++=#..",
             "..#=+========#..",
             "..############..",
             "..############..",
             "..#=#====+++=#..",
             "..#=+========#..",
             "..############..",
             ".....######.....",
             "................"},
            // 12 season (calendar)
            {"................",
             "...#........#...",
             "..############..",
             "..############..",
             "..#==========#..",
             "..#=#==#==#==#..",
             "..#==========#..",
             "..#=#==#==#==#..",
             "..#==========#..",
             "..#=#==#==+==#..",
             "..#==========#..",
             "..############..",
             "................",
             "................",
             "................",
             "................"},
            // 13 keybinds (keyboard)
            {"................",
             "................",
             "................",
             "................",
             "################",
             "#..............#",
             "#.##.##.##.##..#",
             "#..............#",
             "#..##.##.##.##.#",
             "#..............#",
             "#....######....#",
             "################",
             "................",
             "................",
             "................",
             "................"},
            // 14 badges (star)
            {"................",
             ".......##.......",
             ".......##.......",
             "......####......",
             "......####......",
             "##############..",
             ".############...",
             "..##########....",
             "...########.....",
             "...########.....",
             "..####..####....",
             "..###....###....",
             ".##........##...",
             "................",
             "................",
             "................"},
            // 15 themes (palette)
            {"................",
             "................",
             ".....######.....",
             "...##########...",
             "..##..####..##..",
             "..##..####..##..",
             ".##############.",
             ".##..#########..",
             ".##..########...",
             ".#########......",
             "..#######..##...",
             "..########.##...",
             "...#########....",
             ".....#####......",
             "................",
             "................"},
            // 16 symbols (smiley)
            {"................",
             ".....######.....",
             "...##......##...",
             "..#..........#..",
             "..#..##..##..#..",
             ".#...##..##...#.",
             ".#............#.",
             ".#............#.",
             ".#..#......#..#.",
             "..#..######..#..",
             "..#..........#..",
             "...##......##...",
             ".....######.....",
             "................",
             "................",
             "................"}
    };

    private static final int ICON_PX = 16;

    private void icon(class_332 g, int i, int x, int y, int c, int bgc) {
        bitmap(g, ICONS[TAB_ICON[Math.max(0, Math.min(TAB_ICON.length - 1, i))]], x, y, c, bgc);
    }

    private void bitmap(class_332 g, String[] bm, int x, int y, int c, int bgc) {
        int soft = mix(c, bgc, 0.45f), faint = mix(c, bgc, 0.75f);
        for (int r = 0; r < bm.length; r++) {
            String row = bm[r];
            int start = 0;
            for (int k = 1; k <= row.length(); k++) {
                if (k < row.length() && row.charAt(k) == row.charAt(start)) continue;
                char ch = row.charAt(start);
                if (ch != '.') g.method_25294(x + start, y + r, x + k, y + r + 1, ch == '+' ? soft : ch == '=' ? faint : c);
                start = k;
            }
        }
    }

    @Override
    public void method_25394(class_332 g, int mx, int my, float partial) {
        partialTick = partial;
        curMx = mx;
        curMy = my;
        if (dirty) {
            dirty = false;
            method_25426();
            if (refocus && search != null) { method_25395(search); search.method_25365(true); }
            refocus = false;
        }
        long now = System.nanoTime();
        dt = Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float adt = dt * SPEED_MUL[speedIdx];
        time += adt;
        openT = Math.min(1f, openT + adt * 3f);
        tabT = Math.min(1f, tabT + adt * 2.2f);

        theme = tab == T_THEMES ? draftTheme() : Theme.byId(Config.theme); // the Custom page previews live on the whole panel
        int tA = customOn ? customAccent : theme.accent(), tA2 = customOn ? customAccent2 : theme.accent2();
        if (!colorsInit) { cAccent = tA; cAccent2 = tA2; cBg = theme.bg(); cCard = theme.card(); cLine = theme.line(); colorsInit = true; }
        float k = Math.min(1f, dt * 6f);
        cAccent = mix(cAccent, tA, k); cAccent2 = mix(cAccent2, tA2, k);
        cBg = mix(cBg, theme.bg(), k); cCard = mix(cCard, theme.card(), k); cLine = mix(cLine, theme.line(), k);

        dev.esscodes.Theme.applyColors(cAccent, cAccent2, cCard, cBg, 0);
        pollMouse(mx, my);
        if (showcase && tab == T_TRIMS) {
            showTimer += adt;
            if (showTimer > 1.4f) { showTimer = 0; setAll(armorType, material, (pattern + 1) % PATTERNS.length); }
        }
        if (tab == T_TRIMS && equipDirty) { equipDirty = false; equip(); }

        super.method_25394(g, mx, my, partial);

        float pulse = Config.glow ? 0.5f + 0.5f * (float) Math.sin(time * 1.6f) : 0.5f;
        float gm = glowStrong ? 1.8f : 1f;
        for (int i = 5; i >= 1; i--) round(g, px - i, py - i, pw + 2 * i, ph + 2 * i, alpha(cAccent, (0.10f + 0.10f * pulse) * gm / i));
        round(g, px, py, pw, ph, mix(cAccent, cBg, 0.45f));
        round(g, px + 1, py + 1, pw - 2, ph - 2, alpha(cBg, STYLE_A[styleIdx]));

        g.method_44379(px + 1, py + 1, px + pw - 1, py + ph - 1);
        if (Config.anim) {
            fx.update(adt, theme, pw, ph, Config.intensity);
            fx.draw(g, field_22793, theme, px, py, pw, ph);
        }
        int seg = 90, sx = px + (int) ((time * 70) % (pw + seg)) - seg;
        for (int i = 0; i < seg; i += 2) {
            int xx = sx + i;
            if (xx > px && xx < px + pw) g.method_25294(xx, py + 1, xx + 2, py + 2, alpha(cAccent2, (i / (float) seg) * 0.9f));
        }
        g.method_44380();

        drawNav(g);
        drawHeader(g, mx, my, partial);

        float e = eo(tabT);
        int saveCx = cx;
        cx = saveCx + (int) ((1f - e) * 28f * tabDir);
        g.method_44379(saveCx - 2, top - 2, saveCx + cw + 2, bottom + 2);
        try {
            switch (tab) {
                case T_OVERVIEW -> drawOverview(g);
                case T_COMBO -> drawCombo(g);
                case T_TEAM -> drawTeam(g);
                case T_AUCTIONS -> drawAuctions(g);
                case T_DISCORD -> drawDiscordTab(g, mx, my);
                case T_PLAYERS -> drawPlayers(g, mx, my);
                case T_VOICE -> drawVoice(g);
                case T_TRAIN -> drawTrain(g);
            case T_GOAL -> drawGoal(g, mx, my);
            case T_SEASON -> drawSeason(g, mx, my);
            case T_SERVER -> drawServer(g);
            case T_KEYS -> drawKeys(g);
            case T_BADGES -> drawBadges(g);
            case T_THEMES -> drawCustomPage(g, top);
            case T_SYMBOLS -> drawSymbols(g, mx, my);
                case T_SETTINGS -> drawSettings(g);
                default -> drawTrims(g, mx, my);
            }
        } finally {
            cx = saveCx;
        }
        float fade = 1f - e;
        if (fade > 0.01f) g.method_25294(saveCx - 2, top - 2, saveCx + cw + 2, bottom + 2, alpha(cBg, fade * 0.9f));
        g.method_44380();

        drawBottom(g);
        if (layout == L_RADIAL && radialOpen) drawWheel(g);
        drawTooltips(g);

        float o = 1f - openT;
        if (o > 0.01f) round(g, px, py, pw, ph, alpha(0x000000, o * o));
    }

    // ---- navigation drawing ----
    private void drawNav(class_332 g) {
        switch (layout) {
            case L_DOCK -> drawDock(g);
            case L_RADIAL -> drawRadialButton(g);
            case L_TABS -> drawTabsRow(g);
            default -> drawSidebar(g, layout == L_CLASSIC);
        }
    }

    private void springTo(int[] r) {
        if (Float.isNaN(selX)) { selX = r[0]; selY = r[1]; selVX = 0; selVY = 0; }
        for (int s = 0; s < 4; s++) {
            float h = dt / 4f;
            selVX += (320f * (r[0] - selX) - 26f * selVX) * h;
            selX += selVX * h;
            selVY += (320f * (r[1] - selY) - 26f * selVY) * h;
            selY += selVY * h;
        }
    }

    private void drawSidebar(class_332 g, boolean classic) {
        int sbw = classic ? 106 : 38;
        round(g, px + 6, py + 6, sbw, ph - 12, mix(cCard, cBg, 0.3f));
        disc(g, px + 25, py + 23, 11, alpha(cAccent, 0.25f));
        disc(g, px + 25, py + 23, 8, cAccent);
        disc(g, px + 25, py + 23, 4, cAccent2);
        if (classic) bold(g, "Sixbell", px + 42, py + 19, TEXT);

        int[] tr = navRect(tab);
        springTo(tr);
        int hx = Math.round(selX), hy = Math.round(selY);
        int hw = Math.round(ease("selw", tr[2], 14)), hh = Math.round(ease("selh", tr[3], 14));
        round(g, hx, hy, hw, hh, alpha(cAccent, 0.95f));
        g.method_25294(px + 6, hy + 6, px + 8, hy + hh - 6, cAccent2);

        for (int i : vis()) {
            int[] r = navRect(i);
            float hv = ease("tabhov" + i, hov("tab" + i) ? 1 : 0, 16);
            float sel = ease("tabsel" + i, tab == i ? 1 : 0, 14);
            if (hv > 0.02f && sel < 0.9f) round(g, r[0], r[1], r[2], r[3], alpha(cAccent, 0.12f * hv));
            icon(g, i, r[0] + 9, r[1] + (r[3] - ICON_PX) / 2, mix(TEXT, cBg, sel), mix(cBg, cAccent, sel));
            if (classic) text(g, TABS[i], r[0] + 30, r[1] + (r[3] - 8) / 2, mix(TEXT, cBg, sel));
        }

        if (classic) {
            int wy = py + ph - 50;
            if (wy > py + 44 + vis().length * tabStep + 2) {
                drawWallet(g, px + 10, wy, 98);
            }
        }
    }

    private void drawTabsRow(class_332 g) {
        int[] tr = navRect(tab);
        springTo(tr);
        int hw = Math.round(ease("selw", tr[2], 14));
        round(g, Math.round(selX), Math.round(selY), hw, tr[3], alpha(cAccent, 0.95f));
        for (int i : vis()) {
            int[] r = navRect(i);
            float hv = ease("tabhov" + i, hov("tab" + i) ? 1 : 0, 16);
            float sel = ease("tabsel" + i, tab == i ? 1 : 0, 14);
            if (sel < 0.9f) round(g, r[0], r[1], r[2], r[3], alpha(cAccent, 0.06f + 0.14f * hv));
            if (sel > 0.5f) round(g, r[0], r[1], r[2], r[3], alpha(cAccent, 0.95f));
            icon(g, i, r[0] + (r[2] - ICON_PX) / 2, r[1] + 2, mix(TEXT, cBg, sel), mix(cBg, cAccent, sel));
        }
    }

    private void drawDock(class_332 g) {
        int dockW = vis().length * dockStep() - dockStep() + 30;
        round(g, dockX(0) - 10, dockY() - 8, dockW + 20, 46, mix(cCard, cBg, 0.3f));
        for (int i : vis()) {
            float hv = ease("dock" + i, hov("tab" + i) ? 1 : 0, 16);
            float sel = ease("tabsel" + i, tab == i ? 1 : 0, 14);
            int grow = Math.round(8 * hv);
            int x = dockX(i) - grow / 2, y = dockY() - grow, w = 30 + grow;
            round(g, x, y, w, w, mix(mix(cCard, TEXT, 0.06f), cAccent, 0.15f + 0.8f * sel));
            icon(g, i, x + (w - ICON_PX) / 2, y + (w - ICON_PX) / 2, mix(TEXT, cBg, sel), mix(mix(cCard, TEXT, 0.06f), cAccent, 0.15f + 0.8f * sel));
        }
    }

    private void drawRadialButton(class_332 g) {
        float hv = ease("menuhov", hov("menu") ? 1 : 0, 14);
        round(g, px + 8, py + 8, 20, 20, mix(cCard, cAccent, 0.25f + 0.5f * hv + (radialOpen ? 0.3f : 0f)));
        disc(g, px + 18, py + 18, 5, cBg);
        disc(g, px + 18, py + 18, 3, cAccent2);
    }

    private void drawWheel(class_332 g) {
        g.method_25294(cx - 2, top - 2, cx + cw + 2, bottom + 2, alpha(0x000000, 0.65f));
        int ccx = cx + cw / 2, ccy = top + (bottom - top) / 2;
        disc(g, ccx, ccy, 22, alpha(cAccent, 0.18f));
        disc(g, ccx, ccy, 6, cAccent);
        for (int i : vis()) {
            int[] p = wheelPos(i);
            float hv = ease("wheel" + i, hov("tab" + i) ? 1 : 0, 16);
            float sel = tab == i ? 1f : 0f;
            int r = 16 + Math.round(3 * hv);
            disc(g, p[0], p[1], r + 3, alpha(cAccent, 0.2f + 0.3f * hv));
            disc(g, p[0], p[1], r, mix(mix(cCard, TEXT, 0.08f), cAccent, 0.2f + 0.7f * Math.max(sel, hv)));
            icon(g, i, p[0] - ICON_PX / 2, p[1] - ICON_PX / 2, mix(TEXT, cBg, Math.max(sel, hv)), mix(cCard, cAccent, Math.max(sel, hv)));
            text(g, TABS[i], p[0] - field_22793.method_1727(TABS[i]) / 2, p[1] + r + 6, TEXT);
        }
        String hint = "Tab to close";
        text(g, hint, ccx - field_22793.method_1727(hint) / 2, bottom - 12, muted());
    }

    private void tooltip(class_332 g, String s, int x, int y, boolean centered) {
        int w = field_22793.method_1727(s) + 10;
        if (centered) x -= w / 2;
        round(g, x, y, w, 16, cLine);
        round(g, x + 1, y + 1, w - 2, 14, cCard);
        text(g, s, x + 5, y + 4, TEXT);
    }

    private void drawTooltips(class_332 g) {
        for (int i : vis()) {
            if (!hov("tab" + i)) continue;
            String s = TABS[i] + " [" + (posOf(i) + 1) + "]";
            if (layout == L_RAIL) {
                int[] r = navRect(i);
                tooltip(g, s, r[0] + r[2] + 6, r[1] + (r[3] - 16) / 2, false);
            } else if (layout == L_DOCK) {
                tooltip(g, s, dockX(i) + 15, dockY() - 26, true);
            } else if (layout == L_TABS) {
                int[] r = navRect(i);
                tooltip(g, s, Math.max(px + 50, Math.min(px + pw - 50, r[0] + r[2] / 2)), r[1] + 24, true);
            }
        }
    }

    private class_745 headDummy;
    private class_638 headLevel;

    /**
     * A small live 3D copy of your whole player model (skin, hat and jacket layers) that turns towards the cursor.
     * Drawn taller than the name pill so it stands out of it. Falls back to the flat face outside a world.
     */
    private void drawBody3d(class_332 g, int x, int y, int w, int h, int mx, int my) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 != null && mc.field_1724 != null) {
            try {
                if (headDummy == null || headLevel != mc.field_1687) { headLevel = mc.field_1687; headDummy = new class_745(mc.field_1687, mc.field_1724.method_7334()); }
                int scale = Math.max(8, Math.round(h / 1.95f));
                float cxm = x + w / 2f, cym = y + h / 2f;
                float lookX = cxm + Math.max(-60f, Math.min(60f, mx - cxm));
                float lookY = cym - h * 0.35f + Math.max(-40f, Math.min(40f, my - cym));
                g.method_44379(x, y, x + w, y + h);
                try {
                    class_490.method_2486(g, Math.round(cxm - w / 2f), y, Math.round(cxm + w / 2f), y + h, scale, 0.0625F, lookX, lookY, headDummy);
                } finally {
                    g.method_44380();
                }
                return;
            } catch (Throwable t) {
                headDummy = null;
            }
        }
        try { class_7532.method_52722(g, skin(), x + 2, y + (h - 16) / 2, 16); } catch (Exception ignored) { }
    }

    private void drawHeader(class_332 g, int mx, int my, float partial) {
        float e = eo(tabT);
        int tx = cx + (layout == L_RADIAL ? 26 : 0) + (int) ((1f - e) * 14f * tabDir);
        g.method_51439(field_22793, class_2561.method_43470(TABS[tab]).method_27692(class_124.field_1067), tx, py + 12, alpha(TEXT, Math.max(0.08f, e)), false);

        if (searchActive && search != null) {
            boolean focus = search.method_25370();
            round(g, searchX - 1, py + 7, searchW + 2, 22, focus ? mix(cCard, cAccent, 0.6f) : cLine);
            round(g, searchX, py + 8, searchW, 20, mix(cCard, cBg, 0.2f));
            disc(g, searchX + 10, py + 17, 4, muted());
            disc(g, searchX + 10, py + 17, 2, mix(cCard, cBg, 0.2f));
            g.method_25294(searchX + 13, py + 20, searchX + 15, py + 22, muted());
            search.method_25394(g, mx, my, partial);
        }

        round(g, stX, py + 8, stW, 20, mix(cCard, cBg, 0.2f));
        disc(g, stX + 10, py + 18, 3, pillColor());
        text(g, pillLabel(), stX + 18, py + 14, mix(TEXT, cBg, 0.15f));

        String name = class_310.method_1551().method_1548().method_1676();
        round(g, nameX, py + 8, nameW, 20, mix(cCard, cBg, 0.2f));
        drawBody3d(g, nameX + 2, py + 3, 20, 30, mx, my);
        text(g, name, nameX + 24, py + 14, TEXT);

        boolean hc = hov("close");
        round(g, closeX, py + 10, 16, 16, hc ? RED : cCard);
        text(g, "x", closeX + 5, py + 14, TEXT);
    }

    private void drawBottom(class_332 g) {
        String msg = status.getString();
        if (msg.isEmpty()) msg = "1-" + vis().length + " tabs  |  L layout  |  Ctrl+K search";
        text(g, fit(msg, cw - applyW - 16), cx + 2, applyY + 8, muted());
        float h = ease("applyhov", hov("apply") ? 1 : 0, 14);
        round(g, applyX - 1, applyY - 1, applyW + 2, applyH + 2, alpha(cAccent2, 0.25f * h));
        round(g, applyX, applyY, applyW, applyH, mix(cAccent, cAccent2, h * 0.5f));
        String a = applyLabel();
        bold(g, a, applyX + (applyW - field_22793.method_1727(a) - 1) / 2, applyY + 8, cBg);
    }

    // ---- trims tab ----
    private void drawTrims(class_332 g, int mx, int my) {
        int lw = trimLeftW(), h = bottom - top, dx = cx - baseCx;
        int trimC = MAT_COL[material];

        card(g, cx, top, lw, h);
        int x1 = prevBox[0] + dx, y1 = prevBox[1], x2 = prevBox[2] + dx, y2 = prevBox[3];
        if (dummy != null && !worldMissing && class_310.method_1551().field_1687 != null) {
            float yaw = Math.max(-1.2f, Math.min(1.2f, viewYaw + (sway && !prevDrag ? 0.45f * (float) Math.sin(time * 0.9f) : 0f)));
            float cxm = (x1 + x2) / 2f, cym = (y1 + y2) / 2f;
            float vx = followCursor ? mx : cxm - 40f * (float) Math.tan(yaw);
            float vy = followCursor ? my : cym - 12f;
            int scale = Math.max(20, (int) ((y2 - y1) * 0.42f));
            try {
                class_490.method_2486(g, x1, y1, x2, y2, scale, 0.0625F, vx, vy, dummy);
            } catch (Exception ex) {
                text(g, "Preview unavailable", x1 + 8, y1 + 8, RED);
            }
        } else {
            String m1 = "Join a world to";
            String m2 = "see the 3D preview";
            text(g, m1, x1 + (x2 - x1 - field_22793.method_1727(m1)) / 2, y1 + (y2 - y1) / 2 - 8, muted());
            text(g, m2, x1 + (x2 - x1 - field_22793.method_1727(m2)) / 2, y1 + (y2 - y1) / 2 + 4, muted());
        }
        text(g, fit(mixedSet() ? "Mixed set (" + PATTERNS[pPat[0]] + ", " + PATTERNS[pPat[1]] + ", " + PATTERNS[pPat[2]] + ", " + PATTERNS[pPat[3]] + ")"
                : ARMOR_NAMES[armorType] + " | " + PATTERNS[pattern] + " | " + MATS[material], lw - 12), cx + 6, top + h - 26, TEXT);
        text(g, followCursor ? "Follows your cursor" : "Drag to rotate", cx + 6, top + h - 14, muted());

        int x0 = baseCx + trimLeftW() + 8 + dx;
        text(g, editSlot == 4 ? "Editing  all pieces" : "Editing  " + EDIT_NAMES[editSlot] + " only", x0, yLE, muted());
        for (int i = 0; i < rEdit.size(); i++) chip(g, "ed" + i, shifted(rEdit.get(i), dx), EDIT_NAMES[i], editSlot == i ? 1 : 0, cAccent2);
        text(g, "Armor", x0, yLA, muted());
        for (int i = 0; i < rArmor.size(); i++) chip(g, "arm" + i, shifted(rArmor.get(i), dx), ARMOR_NAMES[i], armorType == i ? 1 : 0, cAccent);
        text(g, "Pieces", x0, yLB, muted());
        for (int i = 0; i < rPiece.size(); i++) {
            float on = i < 4 ? (pieceOn[i] ? 1 : 0) : (i == 4 && showcase ? 1 : 0);
            chip(g, "pc" + i, shifted(rPiece.get(i), dx), PIECE_NAMES[i], on, i < 4 ? cAccent : cAccent2);
        }
        text(g, "Material  " + MATS[material], x0, yLC, muted());
        for (int i = 0; i < rMat.size(); i++) {
            int[] r = shifted(rMat.get(i), dx);
            float hv = ease("hmat" + i, hov("mat" + i) ? 1 : 0, 14), sv = ease("smat" + i, material == i ? 1 : 0, 14);
            round(g, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, alpha(cAccent2, 0.9f * sv + 0.25f * hv));
            round(g, r[0], r[1], r[2], r[3], MAT_COL[i]);
        }
        text(g, searchText.isEmpty() ? "Pattern" : "Pattern  (filter: " + fit(searchText, 80) + ")", x0, yLD, muted());
        if (rPat.isEmpty()) text(g, "No pattern matches", x0, yLD + 14, muted());
        for (int k = 0; k < rPat.size(); k++) {
            int[] r = shifted(rPat.get(k), dx);
            if (r[1] + r[3] > bottom) continue;
            int pi = patIdx.get(k);
            chip(g, "pat" + k, r, PATTERNS[pi], pattern == pi ? 1 : 0, trimC);
        }
    }

    private static int[] shifted(int[] r, int dx) { return new int[]{r[0] + dx, r[1], r[2], r[3]}; }

    // ---- discord tab ----
    private void field(class_332 g, class_342 b, int x, int y, int w, String label, int mx, int my) {
        text(g, label, x, y - 10, muted());
        round(g, x, y, w, 18, b.method_25370() ? mix(cCard, cAccent, 0.6f) : cLine);
        round(g, x + 1, y + 1, w - 2, 16, mix(cCard, cBg, 0.25f));
        b.method_46421(x + 5);
        b.method_46419(y + 4);
        b.method_25394(g, mx, my, partialTick);
    }

    private void drawDiscord(class_332 g, int mx, int my) {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24, by = top + 50;
        int rx = cx + lw + 8, rw = cw - lw - 8, bh = bottom - by;
        boolean on = DiscordBot.isRunning();
        // status header
        card(g, cx, top, cw, 44);
        float pulse = on ? 0.55f + 0.45f * (float) Math.sin(time * 3f) : 1f;
        disc(g, cx + 20, top + 22, 7, alpha(on ? GREEN : muted(), 0.18f * pulse));
        disc(g, cx + 20, top + 22, 4, on ? GREEN : muted());
        bold(g, on ? "Bot online" : "Bot offline", cx + 34, top + 10, TEXT);
        int stW2 = Math.max(40, cw - 34 - 12 - 84 - 6 - 92 - 10);
        text(g, fit(DiscordBot.status(), stW2), cx + 34, top + 24, on ? GREEN : muted());
        chip(g, "dinvite", new int[]{cx + cw - 12 - 84 - 6 - 92, top + 12, 92, 20}, "Copy invite", 0, cAccent2);
        chip(g, "dcon", new int[]{cx + cw - 12 - 84, top + 12, 84, 20}, on ? "Disconnect" : "Connect", on ? 1 : 0, RED);

        // setup card
        card(g, cx, by, lw, bh);
        bold(g, "Setup", cx + 10, by + 7, TEXT);
        if (tokenBox != null) field(g, tokenBox, fx0, by + 24, fw, DiscordBot.lockToken ? "Bot token (locked)" : "Bot token (kept on this PC)", mx, my);
        if (chanBox != null) field(g, chanBox, fx0, by + 54, fw, "Channel link or ID", mx, my);
        int qw = (lw - 24) / 4;
        String[] qk = {"qmake", "qpaste", "qinv", "qhelp"}, ql = {"Make bot", "Paste", "Invite", "Video"};
        for (int i = 0; i < 4; i++) chip(g, qk[i], new int[]{cx + 6 + i * (qw + 4), by + 150, qw, 16}, ql[i], 0, cAccent);
        if (userBox != null) field(g, userBox, fx0, by + 84, fw, "Only obey this user ID (optional)", mx, my);
        optionRow(g, 5, cx + 6, by + 110, lw - 12, "Accept / commands", null, DiscordBot.listen);
        optionRow(g, 11, cx + 6, by + 128, lw - 12, "Show Discord chat in game", null, DiscordBot.relay);

        // activity card
        card(g, rx, by, rw, bh);
        bold(g, "Activity", rx + 10, by + 7, TEXT);
        chip(g, "dtrim", new int[]{rx + rw - 10 - 66, by + 4, 66, 16}, "Send trim", 0, cAccent);
        List<String> log = DiscordBot.log();
        int logTop = by + 24, logBottom = bottom - 62;
        int lines = Math.max(1, (logBottom - logTop) / 10);
        int startIdx = Math.max(0, log.size() - lines);
        if (log.isEmpty()) text(g, "Nothing yet. Connect the bot to see activity.", rx + 10, logTop, muted());
        for (int i = startIdx; i < log.size(); i++) {
            String ln = log.get(i);
            String low = ln.toLowerCase(Locale.ROOT);
            int col = low.contains("error") || low.contains("fail") ? RED : i == log.size() - 1 ? TEXT : mix(TEXT, cBg, 0.2f);
            text(g, fit(ln, rw - 20), rx + 10, logTop + (i - startIdx) * 10, col);
        }
        int hy = bottom - 62;
        g.method_25294(rx + 10, hy - 3, rx + rw - 10, hy - 2, cLine);
        text(g, fit("/trim /random /set /players /combo", rw - 20), rx + 10, hy + 2, cAccent2);
        text(g, fit("/run /say /fit /roll /rps /help", rw - 20), rx + 10, hy + 12, cAccent2);
        if (chatBox != null) field(g, chatBox, rx + 10, bottom - 28, rw - 20 - 52, "Message to Discord (Enter sends)", mx, my);
        chip(g, "dchat", new int[]{rx + rw - 10 - 48, bottom - 28, 48, 18}, "Send", 0, cAccent);
    }

    // ---- chat tab ----
    private void drawChat(class_332 g, int mx, int my) {
        int lw = discLeftW(), fx0 = cx + 12, fw = lw - 24;
        card(g, cx, top, lw, bottom - top);
        bold(g, "Minecraft chat bridge", cx + 10, top + 7, TEXT);
        if (chatChanBox != null) field(g, chatChanBox, fx0, top + 34, fw, "Chat channel ID", mx, my);
        optionRow(g, 12, cx + 6, top + 60, lw - 12, "Log all chat to Discord", null, DiscordBot.logChat);
        optionRow(g, 13, cx + 6, top + 78, lw - 12, "Allow /say from Discord", null, DiscordBot.sayOn);
        optionRow(g, 14, cx + 6, top + 96, lw - 12, "Hourly chat file (in game only)", null, DiscordBot.hourly);
        optionRow(g, 15, cx + 6, top + 114, lw - 12, "Show player heads in Discord", null, DiscordBot.chatEmbeds);
        int bw = (fw - 4) / 2;
        chip(g, "clog", new int[]{fx0, top + 142, bw, 18}, "Send log now", 0, cAccent);
        chip(g, "ctest", new int[]{fx0 + bw + 4, top + 142, bw, 18}, "Test message", 0, cAccent);
        boolean on = DiscordBot.isRunning();
        text(g, fit(on ? "Bot is online" : "Connect the bot on the Discord tab first", lw - 20), cx + 10, top + 168, on ? GREEN : muted());

        int rx = cx + lw + 8, rw = cw - lw - 8, rh = bottom - top;
        card(g, rx, top, rw, rh);
        bold(g, "Recent chat", rx + 10, top + 7, TEXT);
        List<ChatBridge.Line> lines = ChatBridge.recent();
        int n = Math.max(1, (rh - 64) / 10);
        int start = Math.max(0, lines.size() - n);
        if (lines.isEmpty()) text(g, "Nothing yet", rx + 10, top + 22, muted());
        for (int i = start; i < lines.size(); i++) {
            ChatBridge.Line l = lines.get(i);
            int ly = top + 22 + (i - start) * 10;
            if (l.id() != null) {
                try { class_7532.method_52722(g, skinFor(l.id()), rx + 10, ly, 8); } catch (Exception ignored) { }
            }
            text(g, fit(l.plain(), rw - 31), rx + 21, ly, l.id() != null ? TEXT : muted());
        }
        int hy = top + rh - 34;
        text(g, fit("In Discord: /say message", rw - 20), rx + 10, hy, muted());
        text(g, fit("says it in game as you (no / commands).", rw - 20), rx + 10, hy + 11, muted());
        text(g, fit("Needs your user ID on the Bot page.", rw - 20), rx + 10, hy + 22, muted());
    }

    // ---- settings ----
    private void drawSettings(class_332 g) {
        int chipX = cx + 8;
        for (int i = 0; i < SET_CHIPS.length; i++) {
            int w = field_22793.method_1727(SET_CHIPS[i]) + 10;
            float sel = ease("schip" + i, setChip == SET_CHIP_ID[i] ? 1 : 0, 14);
            round(g, chipX, top, w, 16, mix(cCard, cAccent, 0.15f + 0.8f * sel));
            text(g, SET_CHIPS[i], chipX + 5, top + 4, mix(TEXT, cBg, sel));
            chipX += w + 4;
        }
        int y0 = top + 22;
        if (setChip == 9) quickSettings(g, y0);
        else if (setChip == 0) drawLayoutPage(g, y0);
        else if (setChip == 1) drawThemePage(g);
        else if (setChip == 2) drawDisplayPage(g, y0);
        else if (setChip == 7) drawTabsPage(g, y0);
        else if (setChip == 8) drawCustomPage(g, y0);
        else trackerSettings(g, setChip);
    }

    private void layoutPreview(class_332 g, int i, int x, int y, int w, int h, int accent) {
        int body = mix(cCard, cBg, 0.55f), bar = mix(cCard, TEXT, 0.22f);
        round(g, x, y, w, h, body);
        switch (i) {
            case L_CLASSIC -> {
                g.method_25294(x + 2, y + 2, x + 2 + w / 3, y + h - 2, bar);
                for (int k = 0; k < 3; k++) g.method_25294(x + 4, y + 5 + k * 5, x + w / 3, y + 7 + k * 5, k == 0 ? accent : mix(bar, TEXT, 0.25f));
            }
            case L_RAIL -> {
                g.method_25294(x + 2, y + 2, x + 8, y + h - 2, bar);
                for (int k = 0; k < 3; k++) g.method_25294(x + 3, y + 5 + k * 5, x + 7, y + 7 + k * 5, k == 0 ? accent : mix(bar, TEXT, 0.25f));
            }
            case L_TABS -> {
                for (int k = 0; k < 3; k++) round(g, x + 3 + k * 12, y + 3, 10, 4, k == 0 ? accent : bar);
            }
            case L_DOCK -> {
                for (int k = 0; k < 4; k++) round(g, x + w / 2 - 14 + k * 8, y + h - 7, 6, 4, k == 1 ? accent : bar);
            }
            default -> {
                int ccx = x + w / 2, ccy = y + h / 2, r = Math.max(4, Math.min(w, h) / 3);
                for (int k = 0; k < 5; k++) {
                    double a = -Math.PI / 2 + k * 2 * Math.PI / 5;
                    disc(g, ccx + (int) Math.round(r * Math.cos(a)), ccy + (int) Math.round(r * Math.sin(a)), 2, k == 0 ? accent : bar);
                }
            }
        }
    }

    private void drawLayoutPage(class_332 g, int y0) {
        text(g, "Where the navigation lives. Press L anywhere to cycle.", cx + 4, y0 - 2, muted());
        int gw = layCardW(), gh = layCardH(), yy = y0 + 10;
        for (int i = 0; i < LAYOUTS.length; i++) {
            int x = cx + 6 + i * (gw + 6), y = yy + (int) ((1f - stag(i)) * 12f);
            boolean sel = layout == i;
            float hv = ease("layhov" + i, hov("lay" + i) ? 1 : 0, 14), sv = ease("laysel" + i, sel ? 1 : 0, 12);
            round(g, x - 1, y - 1, gw + 2, gh - 8, mix(cLine, cAccent, 0.25f * hv + 0.85f * sv));
            round(g, x, y, gw, gh - 10, cCard);
            layoutPreview(g, i, x + 5, y + 5, gw - 10, Math.max(14, gh - 10 - 40), cAccent);
            bold(g, fit(LAYOUTS[i], gw - 24), x + 6, y + gh - 10 - 32, mix(TEXT, cAccent, sv * 0.5f));
            text(g, fit(LAYOUT_SUB[i], gw - 10), x + 6, y + gh - 10 - 20, muted());
            if (sv > 0.5f) { disc(g, x + gw - 10, y + gh - 10 - 28, 5, cAccent); g.method_25294(x + gw - 13, y + gh - 10 - 28, x + gw - 11, y + gh - 10 - 26, cBg); g.method_25294(x + gw - 11, y + gh - 10 - 26, x + gw - 7, y + gh - 10 - 25, cBg); }
        }
    }

    private void drawDisplayPage(class_332 g, int y0) {
        int dw = dispCardW(), ch = 136;
        int rx = cx + dw + 8;
        int la = (int) ((1f - stag(0)) * 14f), lb = (int) ((1f - stag(1)) * 14f);

        card(g, cx, y0 + la, dw, ch);
        bold(g, "Display and effects", cx + 8, y0 + 7 + la, TEXT);
        optionRow(g, 0, cx + 6, y0 + 22 + la, dw - 12, "Animations", null, Config.anim);
        optionRow(g, 1, cx + 6, y0 + 40 + la, dw - 12, "Particle amount", INTENSITY[Config.intensity], true);
        optionRow(g, 2, cx + 6, y0 + 58 + la, dw - 12, "Glow pulse", null, Config.glow);
        optionRow(g, 7, cx + 6, y0 + 76 + la, dw - 12, "Glow strength", GLOWS[glowStrong ? 1 : 0], true);
        optionRow(g, 8, cx + 6, y0 + 94 + la, dw - 12, "Animation speed", SPEED[speedIdx], true);
        optionRow(g, 9, cx + 6, y0 + 112 + la, dw - 12, "Panel style", STYLE[styleIdx], true);

        card(g, rx, y0 + lb, dw, ch);
        bold(g, "3D preview", rx + 8, y0 + 7 + lb, TEXT);
        optionRow(g, 3, rx + 6, y0 + 22 + lb, dw - 12, "Idle sway", null, sway);
        optionRow(g, 4, rx + 6, y0 + 40 + lb, dw - 12, "Follow cursor", null, followCursor);
        bold(g, "Integrations", rx + 8, y0 + 64 + lb, TEXT);
        text(g, fit(ESSENTIAL ? "Essential: installed" : "Essential: not installed", dw - 16), rx + 8, y0 + 78 + lb, ESSENTIAL ? GREEN : muted());
        text(g, fit("Discord: " + DiscordBot.status(), dw - 16), rx + 8, y0 + 90 + lb, DiscordBot.isRunning() ? GREEN : muted());
        chip(g, "dreset", new int[]{rx + 8, y0 + 112 + lb, dw - 16, 16}, "Reset display settings", 0f, cAccent);
    }

    private void resetDisplay() {
        Config.anim = true; Config.intensity = 1; Config.glow = true;
        glowStrong = false; speedIdx = 1; styleIdx = 0; sway = true; followCursor = false;
        Config.save();
        savePrefs();
        status = class_2561.method_43470("Display settings reset");
    }

    private void drawTabsPage(class_332 g, int y0) {
        int dw = dispCardW(), rx = cx + dw + 8, ch = 8 * 18 + 40;
        card(g, cx, y0, dw, ch);
        card(g, rx, y0, dw, ch);
        bold(g, "Show these tabs", cx + 8, y0 + 7, TEXT);
        bold(g, "More", rx + 8, y0 + 7, TEXT);
        for (int k = 0; k < T_SETTINGS; k++) {
            int bx = k < 8 ? cx + 6 : rx + 6, by = y0 + 22 + (k % 8) * 18;
            optionRow(g, 60 + k, bx, by, dw - 12, TABS[k], null, !TabPrefs.isHidden(TABS[k]));
        }
        text(g, fit("Settings always stays on.", dw - 16), rx + 8, y0 + 22 + 8 * 18 + 2, muted());
    }

    private void optionRow(class_332 g, int i, int x, int y, int w, String label, String value, boolean on) {
        float hv = ease("opthov" + i, hov("opt" + i) ? 1 : 0, 14);
        round(g, x, y, w, 16, alpha(cAccent, 0.06f + 0.12f * hv));
        text(g, label, x + 8, y + 4, TEXT);
        if (value != null) {
            text(g, value, x + w - 8 - field_22793.method_1727(value), y + 4, cAccent2);
        } else {
            float sw = ease("optsw" + i, on ? 1 : 0, 16);
            toggleSwitch(g, x + w - 8 - 26, y + 2, sw);
        }
    }

    // =====================================================================================================
    // Money / combo / team / auction tabs (these used to be the separate Ess Codes screen)
    // =====================================================================================================
    private static final String[] RANGE_LABELS = {"1H", "6H", "24H", "7D", "30D", "ALL"};
    private static final long[] RANGE_MS = {3_600_000L, 6 * 3_600_000L, 86_400_000L, 7 * 86_400_000L, 30 * 86_400_000L, Long.MAX_VALUE};
    private static final String[] SORTS = {"Popular", "Cheapest", "Priciest", "Rising", "Newest"};
    private static final int AH_ROW = 22;

    private static int rangeIdx = 2, teamRange = 2, sortIdx, ahScroll, themeScroll;
    private static boolean watchOnly;
    private static String ahSearch = "";
    private static String ahSelected;

    // Graphs and lists are rebuilt about once a second instead of every frame.
    private static double[] ovVals, tmVals, spVals;
    private static long ovAt, ovT0, ovT1, tmAt, tmT0, tmT1, spAt;
    private static int ovKey = -1, tmKey = -1;
    private static double tmTotal, tmDiff, shownBal = -1, shownTeam = -1;
    private static List<dev.esscodes.AuctionTracker.Stats> ahRows = List.of();
    private static String ahKey = "";
    private static long ahAt, dtAt;
    private static dev.esscodes.AuctionTracker.Stats dtStats;
    private static List<dev.esscodes.AuctionTracker.Sale> dtSales = List.of(), dtLive = List.of();

    private class_342 teamBox, ahBox;
    private int curMx, curMy;
    /** Text fields on the tracker settings pages: {box, label, x offset from cx, y, width}. */
    private final List<Object[]> setBoxes = new ArrayList<>();

    /** Pushes the colours of the current theme to the bank helper / /ah overlay, which are drawn outside this screen. */
    public static void syncEssTheme() {
        loadPrefs();
        Theme t = Theme.byId(Config.theme);
        int a = customOn ? customAccent : t.accent(), a2 = customOn ? customAccent2 : t.accent2();
        dev.esscodes.Theme.applyColors(a, a2, t.card(), t.bg(), 0);
    }

    private static double easeNum(double shown, double target) {
        if (shown < 0 || Math.abs(target - shown) < 0.5) return target;
        return shown + (target - shown) * 0.12;
    }

    private void big(class_332 g, String s, int x, int y, float scale, int color) {
        g.method_51448().pushMatrix();
        g.method_51448().translate(x, y);
        g.method_51448().scale(scale, scale);
        g.method_51433(field_22793, s, 0, 0, color, false);
        g.method_51448().popMatrix();
    }

    private void ring(class_332 g, int rcx, int rcy, int r, double frac) {
        for (int d = 0; d < 360; d += 6) {
            double a = Math.toRadians(d - 90);
            int rx = rcx + (int) Math.round(Math.cos(a) * r);
            int ry = rcy + (int) Math.round(Math.sin(a) * r);
            g.method_25294(rx - 1, ry - 1, rx + 2, ry + 2, d <= frac * 360 ? mix(cAccent, cAccent2, d / 360f) : mix(cCard, TEXT, 0.14f));
        }
    }

    private static String price(double p) {
        return p == Math.floor(p) ? String.format("$%,d", (long) p) : String.format("$%,.2f", p);
    }

    private static String ago(long t) {
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return "just now";
        if (s < 3600) return s / 60 + "m ago";
        if (s < 86400) return s / 3600 + "h ago";
        return s / 86400 + "d ago";
    }

    /** Smooth curve through the readings (monotone cubic: no kinks and no overshoot between two readings). */
    private static double lerpPts(List<dev.esscodes.BalanceTracker.Point> pts, long t) {
        int n = pts.size();
        if (n == 0) return 0;
        int lo = 0, hi = n - 1, ans = -1;
        while (lo <= hi) {
            int m = (lo + hi) >>> 1;
            if (pts.get(m).t <= t) { ans = m; lo = m + 1; } else hi = m - 1;
        }
        if (ans < 0) return pts.get(0).v;
        if (ans >= n - 1) return pts.get(n - 1).v;
        dev.esscodes.BalanceTracker.Point a = pts.get(ans), b = pts.get(ans + 1);
        double h = b.t - a.t;
        if (h <= 0) return a.v;
        double u = (t - a.t) / h;
        double m0 = tangent(pts, ans), m1 = tangent(pts, ans + 1);
        double u2 = u * u, u3 = u2 * u;
        return (2 * u3 - 3 * u2 + 1) * a.v + (u3 - 2 * u2 + u) * h * m0 + (-2 * u3 + 3 * u2) * b.v + (u3 - u2) * h * m1;
    }

    private static double slope(List<dev.esscodes.BalanceTracker.Point> p, int i) {
        double h = p.get(i + 1).t - p.get(i).t;
        return h <= 0 ? 0 : (p.get(i + 1).v - p.get(i).v) / h;
    }

    /** Slope at reading i; zero at a peak or a flat spot so the curve never swings past the data. */
    private static double tangent(List<dev.esscodes.BalanceTracker.Point> p, int i) {
        int n = p.size();
        if (n < 2) return 0;
        if (i == 0) return slope(p, 0);
        if (i == n - 1) return slope(p, n - 2);
        double d0 = slope(p, i - 1), d1 = slope(p, i);
        if (d0 * d1 <= 0) return 0;
        double h0 = p.get(i).t - p.get(i - 1).t, h1 = p.get(i + 1).t - p.get(i).t;
        double w1 = 2 * h1 + h0, w2 = h1 + 2 * h0;
        return (w1 + w2) / (w1 / d0 + w2 / d1);
    }

    /** Very light 3-point average on top of the curve. The newest value is left exactly as it is. */
    private static void smoothArr(double[] v) {
        if (v.length < 8) return;
        double[] o = v.clone();
        for (int i = 1; i < v.length - 1; i++) v[i] = (o[i - 1] + 2 * o[i] + o[i + 1]) / 4.0;
        v[v.length - 1] = o[o.length - 1];
    }

    private int[][] rangeRects(int right, int y) {
        int[][] r = new int[RANGE_LABELS.length][];
        int bx = right;
        for (int i = RANGE_LABELS.length - 1; i >= 0; i--) {
            int bw = field_22793.method_1727(RANGE_LABELS[i]) + 12;
            bx -= bw;
            r[i] = new int[]{bx, y, bw, 15};
            bx -= 3;
        }
        return r;
    }

    private void initRange(String key, int right, int y, java.util.function.IntConsumer pick) {
        int[][] r = rangeRects(right, y);
        for (int i = 0; i < r.length; i++) {
            final int idx = i;
            hit(key + i, r[i][0], r[i][1], r[i][2], r[i][3], () -> pick.accept(idx));
        }
    }

    private void drawRange(class_332 g, String key, int right, int y, int sel) {
        int[][] r = rangeRects(right, y);
        for (int i = 0; i < r.length; i++) chip(g, key + i, r[i], RANGE_LABELS[i], i == sel ? 1f : 0f, cAccent);
    }

    /** Area chart with a hover readout. vals has one value per pixel column; the right 56px are for the axis labels. */
    private void graph(class_332 g, int gx, int gy, int gh, long t0, long t1, double[] vals) {
        int plotW = vals.length, plotH = Math.max(20, gh - 14);
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (double v : vals) { min = Math.min(min, v); max = Math.max(max, v); }
        if (max - min < 1) { max += 1; min -= 1; }
        double pad = (max - min) * 0.08;
        min -= pad;
        max += pad;

        for (int i = 0; i < 4; i++) {
            int yy = gy + (plotH - 1) * i / 3;
            g.method_25294(gx, yy, gx + plotW, yy + 1, 0x18FFFFFF);
            text(g, dev.esscodes.BalanceTracker.compact(max - (max - min) * i / 3.0), gx + plotW + 6, yy - 4, muted());
        }

        int line = mix(cAccent, cAccent2, 0.4f);
        // One y per pixel column, drawn as a 2px line joined vertically to its neighbour (no gaps on steep parts),
        // over a gradient area drawn in chunks (gradients are the costly part).
        int[] ys = new int[plotW];
        for (int c = 0; c < plotW; c++) {
            double fy = (max - vals[c]) / (max - min) * (plotH - 1);
            ys[c] = gy + (int) Math.round(Math.max(0, Math.min(plotH - 1, fy)));
        }
        int areaStep = Math.max(2, (plotW + 149) / 150);
        for (int c = 0; c < plotW; c += areaStep) {
            int e = Math.min(plotW, c + areaStep), top = ys[c];
            for (int k = c; k < e; k++) top = Math.min(top, ys[k]);
            g.method_25296(gx + c, top, gx + e, gy + plotH, alpha(cAccent, 0.45f), alpha(cAccent, 0.02f));
        }
        int lineStep = Math.max(1, (plotW + 399) / 400);
        int prevEnd = ys[0];
        for (int c = 0; c < plotW; c += lineStep) {
            int e = Math.min(plotW, c + lineStep), lo = prevEnd, hi = prevEnd;
            for (int k = c; k < e; k++) { lo = Math.min(lo, ys[k]); hi = Math.max(hi, ys[k]); }
            g.method_25294(gx + c, lo, gx + e, hi + 2, line);
            prevEnd = ys[e - 1];
        }
        int prev = ys[plotW - 1];

        String cur = dev.esscodes.BalanceTracker.compact(vals[plotW - 1]);
        int pw2 = field_22793.method_1727(cur) + 8;
        int py2 = Math.max(gy, Math.min(gy + plotH - 12, prev - 6));
        g.method_25294(gx + plotW + 2, py2, gx + plotW + 2 + pw2, py2 + 12, cAccent2);
        text(g, cur, gx + plotW + 6, py2 + 2, cBg);
        g.method_25294(gx + plotW - 2, prev - 2, gx + plotW + 2, prev + 2, cAccent2);

        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(t1 - t0 > 86_400_000L ? "MMM dd HH:mm" : "HH:mm");
        for (int i = 0; i < 4; i++) {
            String s = fmt.format(new java.util.Date(t0 + (t1 - t0) * i / 3));
            text(g, s, gx + (plotW - field_22793.method_1727(s)) * i / 3, gy + plotH + 4, muted());
        }

        if (curMx >= gx && curMx < gx + plotW && curMy >= gy && curMy < gy + plotH) {
            int c = curMx - gx;
            int yy = gy + (int) ((max - vals[c]) / (max - min) * (plotH - 1));
            g.method_25294(curMx, gy, curMx + 1, gy + plotH, 0x44FFFFFF);
            g.method_25294(curMx - 2, yy - 2, curMx + 3, yy + 3, 0xFFFFFFFF);
            String tip = dev.esscodes.BalanceTracker.money(vals[c]);
            String ts = fmt.format(new java.util.Date(t0 + (t1 - t0) * c / Math.max(1, plotW - 1)));
            int tw = Math.max(field_22793.method_1727(tip), field_22793.method_1727(ts)) + 10;
            int tx = Math.min(curMx + 6, gx + plotW - tw);
            int ty = Math.max(gy, yy - 30);
            round(g, tx, ty, tw, 24, cAccent);
            round(g, tx + 1, ty + 1, tw - 2, 22, mix(cBg, 0xFF000000, 0.3f));
            text(g, tip, tx + 5, ty + 3, 0xFFFFFFFF);
            text(g, ts, tx + 5, ty + 13, muted());
        }
    }

    // ---- overview: the money page ----
    private int ovGraphY() { return top + 104; }

    private void initOverview() {
        hit("ovref", cx + cw - 24, top + 4, 18, 14, dev.esscodes.BalanceTracker::refreshNow);
        initRange("ovr", cx + cw - 12, ovGraphY() + 5, i -> { rangeIdx = i; ovKey = -1; });
    }

    private void drawOverview(class_332 g) {
        dev.esscodes.Config ec = dev.esscodes.Config.get();
        int hy = top;
        boolean has = dev.esscodes.BalanceTracker.hasData();

        // balance + goal
        card(g, cx, hy, cw, 56);
        text(g, "YOUR BALANCE", cx + 12, hy + 7, muted());
        if (has) shownBal = easeNum(shownBal, dev.esscodes.BalanceTracker.current());
        String bal = has ? dev.esscodes.BalanceTracker.money(shownBal) : "--";
        big(g, bal, cx + 12, hy + 21, 2f, TEXT);
        int bw = (int) (field_22793.method_1727(bal) * 2f);
        double pct = dev.esscodes.BalanceTracker.pct24h();
        String pt = (pct >= 0 ? "+" : "") + String.format("%.1f%%", pct) + " 24h";
        int pc = pct >= 0 ? GREEN : RED;
        int pw2 = field_22793.method_1727(pt) + 18;
        int ppx = cx + 12 + bw + 12;
        if (has && ppx + pw2 < cx + cw - 150) {
            round(g, ppx, hy + 25, pw2, 14, alpha(pc, 0.2f));
            disc(g, ppx + 7, hy + 32, 2, pc);
            text(g, pt, ppx + 13, hy + 28, pc);
        }

        Goals.Goal moneyGoal = Goals.activeMoneyGoal();
        double goal = moneyGoal != null ? moneyGoal.target : ec.goal;
        double cur = has ? dev.esscodes.BalanceTracker.current() : 0;
        double frac = goal > 0 && has ? Math.max(0, Math.min(1, cur / goal)) : 0;
        String fp = (int) Math.round(frac * 100) + "%";
        int rx = cx + cw - 38, ry = hy + 34;
        ring(g, rx, ry, 15, frac);
        text(g, fp, rx - field_22793.method_1727(fp) / 2, ry - 4, TEXT);
        double perHour = dev.esscodes.BalanceTracker.lastHour();
        String pace;
        if (perHour > 0 && has && goal > cur) {
            double hours = (goal - cur) / perHour;
            pace = hours < 48 ? String.format("~%.1fh to go", hours) : String.format("~%.1fd to go", hours / 24.0);
        } else {
            pace = goal > 0 && has && cur >= goal ? "Goal reached" : "no pace yet";
        }
        String gl = fit((moneyGoal != null ? moneyGoal.name : "Goal") + " " + dev.esscodes.BalanceTracker.compact(goal), Math.max(60, cw / 3));
        text(g, gl, rx - 24 - field_22793.method_1727(gl), hy + 20, TEXT);
        text(g, pace, rx - 24 - field_22793.method_1727(pace), hy + 32, muted());
        chip(g, "ovref", new int[]{cx + cw - 24, hy + 4, 18, 14}, "R", 0f, cAccent);
        if (dev.esscodes.BalanceTracker.unavailable()) {
            String why = dev.esscodes.BalanceTracker.unavailableWhy() + " - paused. R tries again.";
            text(g, fit(why, cw - 90), cx + 12, hy + 44, AMBER);
        }

        // stat cards
        int gap = 6, sw = (cw - gap * 3) / 4, sy = hy + 62;
        statCard(g, cx, sy, sw, "Today", dev.esscodes.BalanceTracker.signed(dev.esscodes.BalanceTracker.today()), dev.esscodes.BalanceTracker.today() >= 0 ? GREEN : RED);
        statCard(g, cx + (sw + gap), sy, sw, "This session", dev.esscodes.BalanceTracker.signed(dev.esscodes.BalanceTracker.session()), dev.esscodes.BalanceTracker.session() >= 0 ? GREEN : RED);
        statCard(g, cx + (sw + gap) * 2, sy, sw, "Last hour", dev.esscodes.BalanceTracker.signed(dev.esscodes.BalanceTracker.lastHour()) + "/h", dev.esscodes.BalanceTracker.lastHour() >= 0 ? GREEN : RED);
        statCard(g, cx + (sw + gap) * 3, sy, sw, "Left to goal", has ? dev.esscodes.BalanceTracker.compact(Math.max(0, goal - cur)) : "--", cAccent2);

        // history graph
        int gy0 = ovGraphY(), gh0 = Math.max(60, bottom - gy0);
        card(g, cx, gy0, cw, gh0);
        bold(g, "Balance history", cx + 10, gy0 + 8, TEXT);
        drawRange(g, "ovr", cx + cw - 12, gy0 + 5, rangeIdx);
        int gx2 = cx + 10, gy2 = gy0 + 26, gw2 = cw - 20, gh2 = gh0 - 32;
        long now = System.currentTimeMillis();
        int key = rangeIdx * 100000 + gw2;
        if (key != ovKey || now - ovAt > 1000) {
            ovKey = key;
            ovAt = now;
            ovVals = null;
            long span = RANGE_MS[rangeIdx];
            List<dev.esscodes.BalanceTracker.Point> pts = dev.esscodes.BalanceTracker.range(span == Long.MAX_VALUE ? 0 : now - span);
            if (pts.size() >= 2) {
                ovT0 = pts.get(0).t;
                ovT1 = now;
                ovVals = new double[Math.max(10, gw2 - 56)];
                for (int c = 0; c < ovVals.length; c++) ovVals[c] = lerpPts(pts, ovT0 + (now - ovT0) * c / Math.max(1, ovVals.length - 1));
                smoothArr(ovVals);
            }
        }
        if (ovVals == null) {
            String msg = ec.balMode != 2 ? "Waiting for balance data (needs a /bal reply)..." : "The /bal check is off (Settings > Money). Press R to read it once.";
            text(g, msg, gx2 + (gw2 - field_22793.method_1727(msg)) / 2, gy2 + gh2 / 2 - 4, muted());
            return;
        }
        if (gh2 > 30) graph(g, gx2, gy2, gh2, ovT0, ovT1, ovVals);
    }

    private void statCard(class_332 g, int x, int y, int w, String title, String value, int color) {
        card(g, x, y, w, 36);
        text(g, title, x + 8, y + 7, muted());
        bold(g, fit(value, w - 14), x + 8, y + 21, color);
    }

    /** Wallet readout for the Classic sidebar. */
    private void drawWallet(class_332 g, int x, int y, int w) {
        card(g, x, y, w, 38);
        text(g, "Wallet", x + 7, y + 7, muted());
        boolean has = dev.esscodes.BalanceTracker.hasData();
        disc(g, x + w - 9, y + 10, 2, has ? GREEN : muted());
        bold(g, has ? dev.esscodes.BalanceTracker.compact(dev.esscodes.BalanceTracker.current()) : "--", x + 7, y + 21, TEXT);
    }

    // ---- combo tab ----
    private void initCombo() { }

    private void drawCombo(class_332 g) {
        int hy = top;
        int leftW = Math.min(250, cw / 2);
        int hh = Math.min(150, bottom - hy);
        card(g, cx, hy, leftW, hh);
        text(g, "CURRENT COMBO", cx + 12, hy + 9, muted());
        icon(g, T_COMBO, cx + leftW - 26, hy + 8, cAccent, cCard);
        int curC = dev.esscodes.ComboTracker.current();
        big(g, "x" + curC, cx + 12, hy + 26, 4f, curC > 0 ? cAccent2 : muted());
        int by = hy + Math.min(92, hh - 50);
        g.method_25294(cx + 12, by, cx + leftW - 12, by + 6, mix(cCard, TEXT, 0.14f));
        g.method_25294(cx + 12, by, cx + 12 + (int) ((leftW - 24) * dev.esscodes.ComboTracker.timeLeft()), by + 6, cAccent);
        text(g, String.format("%.1f hits/sec", dev.esscodes.ComboTracker.cps()), cx + 12, by + 14, TEXT);
        text(g, fit("Resets after " + (dev.esscodes.Config.get().comboTimeoutMs / 1000.0) + "s with no hit, or when you take damage.", leftW - 24), cx + 12, by + 26, muted());

        int rx = cx + leftW + 8, rw = cw - leftW - 8, sw = (rw - 8) / 2;
        card(g, rx, hy, sw, 38);
        text(g, "Best combo", rx + 8, hy + 7, muted());
        bold(g, "x" + dev.esscodes.ComboTracker.best(), rx + 8, hy + 21, cAccent2);
        card(g, rx + sw + 8, hy, sw, 38);
        text(g, "Total hits", rx + sw + 16, hy + 7, muted());
        bold(g, String.valueOf(dev.esscodes.ComboTracker.totalHits()), rx + sw + 16, hy + 21, TEXT);

        card(g, rx, hy + 46, rw, hh - 46);
        bold(g, "Recent combos", rx + 8, hy + 54, TEXT);
        List<Integer> rec = dev.esscodes.ComboTracker.recent();
        if (rec.isEmpty()) text(g, "Hit something to start one.", rx + 8, hy + 70, muted());
        int y = hy + 68;
        for (int i = 0; i < rec.size() && i < 8 && y < hy + hh - 12; i++) {
            text(g, "x" + rec.get(i), rx + 8, y, i == 0 ? TEXT : muted());
            int w2 = Math.min(rw - 60, rec.get(i) * 6);
            round(g, rx + 36, y + 1, Math.max(4, w2), 6, alpha(cAccent, i == 0 ? 0.8f : 0.4f));
            y += 11;
        }
    }

    // ---- team tab ----
    private int teamScroll = 0;
    private int tmChartW() { return (int) (cw * 0.62); }

    private void initTeam() {
        dev.esscodes.Config c = dev.esscodes.Config.get();
        int y2 = top + 56, tw = tmChartW(), rx = cx + tw + 8, rw = cw - tw - 8;
        initRange("tmr", cx + tw - 8, y2 + 5, i -> { teamRange = i; tmKey = -1; });
        teamBox = makeBox(rx + 8, y2 + 8, rw - 62, "", s -> { }, false);
        teamBox.method_47404(class_2561.method_43470("Teammate name"));
        hit("tmadd", rx + rw - 50, y2 + 8, 42, 18, () -> { dev.esscodes.TeamTracker.add(teamBox.method_1882()); method_25426(); });
        hit("opt36", rx + 4, y2 + 32, rw - 8, 16, () -> dev.esscodes.TeamTracker.setEnabled(!c.teamEnabled));
        hit("opt40", rx + 4, y2 + 50, rw - 8, 16, () -> { c.teamIncludeMe = !c.teamIncludeMe; tmKey = -1; method_25426(); });
        int y = y2 + 74 + (c.teamIncludeMe ? 30 : 0);
        teamScroll = clampi(teamScroll, 0, teamScrollMax());
        int i = 0;
        List<String> tml = new ArrayList<>(dev.esscodes.TeamTracker.members());
        for (String n : tml.subList(Math.min(teamScroll, tml.size()), tml.size())) {
            if (y > bottom - 16) break;
            hit("tmx" + i, rx + rw - 22, y - 2, 14, 12, () -> { dev.esscodes.TeamTracker.remove(n); tmKey = -1; method_25426(); });
            y += 30;
            i++;
        }
    }

    /** How many teammates fit under the "Include me" row (a row is 30px). */
    private int teamVisible() {
        dev.esscodes.Config c = dev.esscodes.Config.get();
        int y = top + 56 + 74 + (c.teamIncludeMe ? 30 : 0);
        return Math.max(1, (bottom - 16 - y) / 30 + 1);
    }

    private int teamScrollMax() {
        return Math.max(0, dev.esscodes.Config.get().teammates.size() - teamVisible());
    }

    private double teamAt(List<dev.esscodes.BalanceTracker.Point> me, long t) {
        dev.esscodes.Config c = dev.esscodes.Config.get();
        double sum = c.teamIncludeMe ? lerpPts(me, t) : 0;
        for (String n : dev.esscodes.TeamTracker.members()) sum += dev.esscodes.TeamTracker.lerp(n, t);
        return sum;
    }

    private void drawTeam(class_332 g) {
        dev.esscodes.Config c = dev.esscodes.Config.get();
        int hy = top, y2 = top + 56, tw = tmChartW(), rx = cx + tw + 8, rw = cw - tw - 8, th = Math.max(60, bottom - y2);
        long now = System.currentTimeMillis();
        int gx = cx + 10, gy = y2 + 26, gw = tw - 20, gh = th - 32;
        int key = teamRange * 100000 + gw + (c.teamIncludeMe ? 50000 : 0) + dev.esscodes.TeamTracker.members().size() * 1000003;
        if (key != tmKey || now - tmAt > 1000) {
            tmKey = key;
            tmAt = now;
            List<dev.esscodes.BalanceTracker.Point> me = dev.esscodes.BalanceTracker.range(0);
            tmTotal = teamAt(me, now);
            tmDiff = tmTotal - teamAt(me, now - 86_400_000L);
            long first = c.teamIncludeMe && !me.isEmpty() ? me.get(0).t : Long.MAX_VALUE;
            for (String n : dev.esscodes.TeamTracker.members()) first = Math.min(first, dev.esscodes.TeamTracker.firstTime(n));
            tmVals = null;
            if (first != Long.MAX_VALUE && now - first >= 1000) {
                long span = RANGE_MS[teamRange];
                tmT0 = span == Long.MAX_VALUE ? first : now - span;
                tmT1 = now;
                tmVals = new double[Math.max(10, gw - 56)];
                for (int i = 0; i < tmVals.length; i++) tmVals[i] = teamAt(me, tmT0 + (now - tmT0) * i / Math.max(1, tmVals.length - 1));
                smoothArr(tmVals);
            }
        }
        shownTeam = easeNum(shownTeam, tmTotal);

        // header
        card(g, cx, hy, cw, 50);
        String srvName = dev.esscodes.ServerData.currentKey();
        text(g, fit("TEAM HOLDINGS  -  " + (srvName == null ? "no server" : srvName), cw / 2), cx + 12, hy + 7, muted());
        String ts = dev.esscodes.BalanceTracker.money(shownTeam);
        big(g, ts, cx + 12, hy + 20, 2f, TEXT);
        int tbw = (int) (field_22793.method_1727(ts) * 2f);
        String dt = dev.esscodes.BalanceTracker.signed(tmDiff) + " 24h";
        int dc = tmDiff >= 0 ? GREEN : RED;
        int dw = field_22793.method_1727(dt) + 18;
        if (cx + 12 + tbw + 12 + dw < cx + cw - 130) {
            round(g, cx + 12 + tbw + 12, hy + 24, dw, 14, alpha(dc, 0.2f));
            disc(g, cx + 12 + tbw + 19, hy + 31, 2, dc);
            text(g, dt, cx + 12 + tbw + 25, hy + 27, dc);
        }
        String mem = (dev.esscodes.TeamTracker.members().size() + (c.teamIncludeMe ? 1 : 0)) + " members";
        text(g, mem, cx + cw - 12 - field_22793.method_1727(mem), hy + 8, TEXT);
        String st = fit(dev.esscodes.TeamTracker.status, cw / 3);
        text(g, st, cx + cw - 12 - field_22793.method_1727(st), hy + 22, muted());

        // chart
        card(g, cx, y2, tw, th);
        bold(g, "Team value", cx + 10, y2 + 8, TEXT);
        drawRange(g, "tmr", cx + tw - 8, y2 + 5, teamRange);
        if (tmVals == null) {
            String msg = dev.esscodes.TeamTracker.members().isEmpty() ? "Add a teammate on the right (teams are saved per server)" : "Waiting for balance replies...";
            text(g, fit(msg, gw), gx + (gw - field_22793.method_1727(fit(msg, gw))) / 2, gy + gh / 2 - 4, muted());
        } else if (gh > 30) {
            graph(g, gx, gy, gh, tmT0, tmT1, tmVals);
        }

        // members
        card(g, rx, y2, rw, th);
        field(g, teamBox, rx + 8, y2 + 8, rw - 62, "", curMx, curMy);
        chip(g, "tmadd", new int[]{rx + rw - 50, y2 + 8, 42, 18}, "Add", 1f, cAccent);
        optionRow(g, 36, rx + 4, y2 + 32, rw - 8, "Balance updater", null, c.teamEnabled);
        optionRow(g, 40, rx + 4, y2 + 50, rw - 8, "Include me", null, c.teamIncludeMe);
        int y = y2 + 74;
        String myName = class_310.method_1551().method_1548().method_1676();
        if (c.teamIncludeMe) y = memberRow(g, myName + " (you)", dev.esscodes.BalanceTracker.current(), dev.esscodes.BalanceTracker.hasData(), tmTotal, y, rx, rw, cAccent);
        teamScroll = clampi(teamScroll, 0, teamScrollMax());
        int i = 0;
        List<String> tml = new ArrayList<>(dev.esscodes.TeamTracker.members());
        if (teamScroll > 0) text(g, "^ " + teamScroll + " above", rx + 8, y2 + th - 11, muted());
        for (String n : tml.subList(Math.min(teamScroll, tml.size()), tml.size())) {
            if (y > bottom - 16) break;
            y = memberRow(g, n, dev.esscodes.TeamTracker.current(n), dev.esscodes.TeamTracker.has(n), tmTotal, y, rx, rw, cAccent2);
            chip(g, "tmx" + i, new int[]{rx + rw - 22, y - 32, 14, 12}, "x", 0f, cAccent);
            i++;
        }
    }

    private int memberRow(class_332 g, String name, double v, boolean known, double total, int y, int rx, int rw, int color) {
        text(g, fit(name, rw - 90), rx + 8, y, TEXT);
        String vs = known ? dev.esscodes.BalanceTracker.compact(v) : "waiting...";
        text(g, vs, rx + rw - 28 - field_22793.method_1727(vs), y, known ? color : muted());
        double frac = known && total > 0 ? Math.max(0, Math.min(1, v / total)) : 0;
        int bw = rw - 16;
        g.method_25294(rx + 8, y + 11, rx + 8 + bw, y + 15, mix(cCard, TEXT, 0.14f));
        g.method_25294(rx + 8, y + 11, rx + 8 + (int) (bw * frac), y + 15, color);
        String p = Math.round(frac * 100) + "%";
        text(g, p, rx + rw - 8 - field_22793.method_1727(p), y + 18, muted());
        return y + 30;
    }

    // ---- auctions tab ----
    private int ahListW() { return (int) (cw * 0.56); }

    private int ahListY() { return top + 60; }

    private void initAuctions() {
        int lw = ahListW(), x = cx;
        for (int i = 0; i < 2; i++) {
            final boolean wo = i == 1;
            String label = ahSubLabel(i);
            int w = field_22793.method_1727(label) + 14;
            hit("ahsub" + i, x, top, w, 16, () -> { watchOnly = wo; ahScroll = 0; method_25426(); });
            x += w + 4;
        }
        hit("ahclear", cx + cw - 56, top, 56, 16, () -> { dev.esscodes.AuctionTracker.clear(); ahSelected = null; method_25426(); });
        ahBox = makeBox(cx, top + 18, lw, ahSearch, s -> { ahSearch = s; ahScroll = 0; }, false);
        ahBox.method_47404(class_2561.method_43470("Search items or sellers"));
        int sx = cx;
        for (int i = 0; i < SORTS.length; i++) {
            final int idx = i;
            int w = field_22793.method_1727(SORTS[i]) + 12;
            hit("ahsort" + i, sx, top + 40, w, 15, () -> { sortIdx = idx; ahScroll = 0; method_25426(); });
            sx += w + 3;
        }
        if (ahSelected != null) {
            int rx = cx + lw + 8, rw = cw - lw - 8;
            hit("ahwatch", rx + rw - 80, bottom - 22, 72, 16, () -> { dev.esscodes.AuctionTracker.toggleWatch(ahSelected); method_25426(); });
        }
    }

    private String ahSubLabel(int i) {
        return i == 0 ? "Market" : "Watchlist · " + dev.esscodes.Config.get().watchlist.size();
    }

    private static List<dev.esscodes.AuctionTracker.Stats> ahRows() {
        String k = ahSearch + "|" + sortIdx + "|" + watchOnly;
        long now = System.currentTimeMillis();
        if (!k.equals(ahKey) || now - ahAt > 750) {
            ahKey = k;
            ahAt = now;
            ahRows = dev.esscodes.AuctionTracker.list(ahSearch, sortIdx, watchOnly);
        }
        return ahRows;
    }

    private void drawAuctions(class_332 g) {
        int lw = ahListW(), ly = ahListY(), lh = Math.max(40, bottom - ly), x = cx;
        for (int i = 0; i < 2; i++) {
            String label = ahSubLabel(i);
            int w = field_22793.method_1727(label) + 14;
            chip(g, "ahsub" + i, new int[]{x, top, w, 16}, label, (i == 1) == watchOnly ? 1f : 0f, cAccent);
            x += w + 4;
        }
        chip(g, "ahclear", new int[]{cx + cw - 56, top, 56, 16}, "Clear", 0f, cAccent);
        String st = fit(dev.esscodes.AuctionTracker.status, cw - x + cx - 70);
        text(g, st, cx + cw - 62 - field_22793.method_1727(st), top + 4, muted());
        field(g, ahBox, cx, top + 18, lw, "", curMx, curMy);
        int sx = cx;
        for (int i = 0; i < SORTS.length; i++) {
            int w = field_22793.method_1727(SORTS[i]) + 12;
            chip(g, "ahsort" + i, new int[]{sx, top + 40, w, 15}, SORTS[i], i == sortIdx ? 1f : 0f, cAccent);
            sx += w + 3;
        }

        List<dev.esscodes.AuctionTracker.Stats> rows = ahRows();
        card(g, cx, ly, lw, lh);
        if (rows.isEmpty()) {
            text(g, watchOnly ? "Nothing on your watchlist yet." : "No listings yet.", cx + 12, ly + 12, TEXT);
            text(g, "Run /ah and flip through the pages.", cx + 12, ly + 26, muted());
            text(g, "Every listing you can see gets recorded.", cx + 12, ly + 38, muted());
        } else {
            int vis = Math.max(1, (lh - 8) / AH_ROW);
            ahScroll = Math.max(0, Math.min(ahScroll, rows.size() - vis));
            int y = ly + 4;
            for (int i = ahScroll; i < rows.size() && i < ahScroll + vis; i++) {
                dev.esscodes.AuctionTracker.Stats s = rows.get(i);
                boolean sel = s.name().equals(ahSelected);
                boolean hv = curMx >= cx + 4 && curMx < cx + lw - 8 && curMy >= y && curMy < y + AH_ROW;
                if (sel) {
                    round(g, cx + 4, y, lw - 12, AH_ROW - 1, mix(cCard, cAccent, 0.35f));
                    g.method_25294(cx + 5, y + 4, cx + 7, y + AH_ROW - 5, cAccent2);
                } else if (hv) {
                    round(g, cx + 4, y, lw - 12, AH_ROW - 1, alpha(cAccent, 0.12f));
                }
                class_1799 icon = dev.esscodes.AuctionTracker.icon(s.name());
                if (icon != null) g.method_51427(icon, cx + 10, y + 2);
                text(g, fit(s.name(), lw - 120), cx + 32, y + 2, TEXT);
                text(g, price(s.typical()) + " typical · " + s.seen() + " seen", cx + 32, y + 12, muted());
                String cn = s.cheapestNow() > 0 ? price(s.cheapestNow()) : "—";
                text(g, cn, cx + lw - 14 - field_22793.method_1727(cn), y + 2, s.cheapestNow() > 0 ? cAccent2 : muted());
                if (!Double.isNaN(s.trendPct()) && Math.abs(s.trendPct()) >= 1) {
                    String tp = (s.trendPct() >= 0 ? "+" : "") + Math.round(s.trendPct()) + "%";
                    text(g, tp, cx + lw - 14 - field_22793.method_1727(tp), y + 12, s.trendPct() >= 0 ? GREEN : RED);
                }
                y += AH_ROW;
            }
            if (rows.size() > vis) {
                int trackH = lh - 8;
                int thumbH = Math.max(12, trackH * vis / rows.size());
                int thumbY = ly + 4 + (trackH - thumbH) * ahScroll / Math.max(1, rows.size() - vis);
                g.method_25294(cx + lw - 6, ly + 4, cx + lw - 4, ly + 4 + trackH, mix(cCard, TEXT, 0.14f));
                g.method_25294(cx + lw - 6, thumbY, cx + lw - 4, thumbY + thumbH, cAccent);
            }
        }
        drawAuctionDetail(g, top + 18, lw);
    }

    private void statCell(class_332 g, int x, int y, String title, String value, int color) {
        text(g, title, x, y, alpha(muted(), 0.75f));
        text(g, value, x, y + 10, color);
    }

    private void drawAuctionDetail(class_332 g, int ry, int lw) {
        int rx = cx + lw + 8, rw = cw - lw - 8, rh = bottom - ry;
        card(g, rx, ry, rw, rh);
        long now0 = System.currentTimeMillis();
        if (now0 - dtAt > 750 || dtStats == null || !dtStats.name().equals(ahSelected)) {
            dtAt = now0;
            dtStats = ahSelected == null ? null : dev.esscodes.AuctionTracker.stats(ahSelected);
            dtSales = dtStats == null ? List.of() : dev.esscodes.AuctionTracker.sales(ahSelected);
            dtLive = dtStats == null ? List.of() : dev.esscodes.AuctionTracker.liveList(ahSelected);
        }
        dev.esscodes.AuctionTracker.Stats s = dtStats;
        if (s == null) {
            String m = "Pick an item on the left";
            text(g, m, rx + (rw - field_22793.method_1727(m)) / 2, ry + rh / 2 - 4, muted());
            return;
        }
        boolean on = dev.esscodes.AuctionTracker.watching(ahSelected);
        chip(g, "ahwatch", new int[]{rx + rw - 80, bottom - 22, 72, 16}, on ? "Watching" : "Watch", on ? 1f : 0f, cAccent);
        class_1799 icon = dev.esscodes.AuctionTracker.icon(s.name());
        if (icon != null) g.method_51427(icon, rx + 8, ry + 8);
        bold(g, fit(s.name(), rw - 44), rx + 30, ry + 7, TEXT);
        text(g, fit(s.seen() + " seen · " + s.upNow() + " up now · " + ago(s.lastSeen()), rw - 40), rx + 30, ry + 18, muted());

        int bx = rx + 8, by = ry + 32, bw = rw - 16;
        round(g, bx, by, bw, 50, alpha(0x000000, 0.25f));
        double sellFast = s.cheapestNow() > 0 ? Math.min(s.typical(), s.cheapestNow() - 1) : s.typical();
        String trend = Double.isNaN(s.trendPct()) ? "—" : (s.trendPct() >= 0 ? "+" : "") + Math.round(s.trendPct()) + "%";
        int col = bw / 3;
        statCell(g, bx + 6, by + 5, "TYPICAL", price(s.typical()), TEXT);
        statCell(g, bx + 6 + col, by + 5, "CHEAPEST", s.cheapestNow() > 0 ? price(s.cheapestNow()) : "—", cAccent2);
        statCell(g, bx + 6 + col * 2, by + 5, "SELL FAST", price(Math.max(1, sellFast)), GREEN);
        statCell(g, bx + 6, by + 28, "LOWEST", price(s.low()), TEXT);
        statCell(g, bx + 6 + col, by + 28, "HIGHEST", price(s.high()), TEXT);
        statCell(g, bx + 6 + col * 2, by + 28, "TREND", trend, Double.isNaN(s.trendPct()) ? muted() : s.trendPct() >= 0 ? GREEN : RED);

        // scatter of every price seen
        int sx = rx + 10, sy = by + 60, sw = rw - 70, sh = Math.max(0, ry + rh - 96 - sy);
        List<dev.esscodes.AuctionTracker.Sale> sales = dtSales;
        if (sales.size() > 120) sales = sales.subList(sales.size() - 120, sales.size());
        if (!sales.isEmpty() && sh > 30) {
            long t0 = sales.get(0).t, t1 = Math.max(t0 + 1, System.currentTimeMillis());
            double lo = s.low() * 0.9, hi = s.high() * 1.1;
            if (hi - lo < 1) hi = lo + 1;
            for (int i = 0; i < 4; i++) {
                int yy = sy + (sh - 1) * i / 3;
                g.method_25294(sx, yy, sx + sw, yy + 1, 0x18FFFFFF);
                text(g, price(hi - (hi - lo) * i / 3.0), sx + sw + 4, yy - 4, muted());
            }
            for (dev.esscodes.AuctionTracker.Sale sale : sales) {
                int px2 = sx + (int) ((sale.t - t0) * (sw - 3) / (t1 - t0));
                int py2 = sy + (int) ((hi - sale.price) / (hi - lo) * (sh - 3));
                g.method_25294(px2, py2, px2 + 3, py2 + 3, cAccent2);
            }
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("MMM dd HH:mm");
            String a = fmt.format(new java.util.Date(t0)), b = fmt.format(new java.util.Date(t1));
            text(g, a, sx, sy + sh + 3, muted());
            text(g, b, sx + sw - field_22793.method_1727(b), sy + sh + 3, muted());
        }

        // cheapest live listings
        int cy2 = ry + rh - 62;
        text(g, "CHEAPEST LISTINGS", rx + 10, cy2, muted());
        if (dtLive.isEmpty()) text(g, "None seen in the last 10 minutes", rx + 10, cy2 + 12, alpha(muted(), 0.7f));
        for (int i = 0; i < dtLive.size() && i < 3; i++) {
            dev.esscodes.AuctionTracker.Sale l = dtLive.get(i);
            int yy = cy2 + 12 + i * 11;
            g.method_25294(rx + 10, yy + 3, rx + 13, yy + 6, muted());
            text(g, fit(l.seller, rw / 2 - 20), rx + 18, yy, TEXT);
            text(g, fit(l.expires, 50), rx + rw / 2 + 4, yy, muted());
            String p = price(l.price);
            text(g, p, rx + rw - 10 - field_22793.method_1727(p), yy, TEXT);
        }
    }

    // ---- settings: tracker pages (Trackers / Market / Team). One method both builds the widgets (g == null) and draws them. ----
    private void setBox(String label, int x, int y, int w, String value, Consumer<String> onChange) {
        class_342 b = makeBox(x, y, w, value == null ? "" : value, onChange, false);
        setBoxes.add(new Object[]{b, label, x - cx, y, w});
    }

    private void setNum(String label, int x, int y, int w, int value, int min, java.util.function.IntConsumer set) {
        setBox(label, x, y, w, String.valueOf(value), v -> {
            try { set.accept(Math.max(min, Integer.parseInt(v.trim()))); } catch (Exception ignored) { }
        });
    }

    private void setOpt(class_332 g, int id, int x, int y, int w, String label, boolean on, Runnable toggle) {
        if (g == null) hit("opt" + id, x, y, w, 16, toggle);
        else optionRow(g, id, x, y, w, label, null, on);
    }

    private void setHead(class_332 g, String s, int x, int y) {
        if (g != null) bold(g, s, x, y, cAccent2);
    }

    private void setNote(class_332 g, String s, int x, int y, int w) {
        if (g != null) text(g, fit(s, w), x, y, muted());
    }

    /** A row of buttons where exactly one is picked (Auto / Once / Off). Builds the click areas (g == null) or draws them. */
    private void setSeg(class_332 g, String key, int x, int y, int w, String[] labels, int sel, java.util.function.IntConsumer pick) {
        int n = labels.length, gap = 4, bw = (w - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            final int idx = i;
            int bx = x + i * (bw + gap);
            if (g == null) hit(key + i, bx, y, bw, 18, () -> { pick.accept(idx); method_25426(); });
            else chip(g, key + i, new int[]{bx, y, bw, 18}, labels[i], sel == i ? 1f : 0f, cAccent);
        }
    }

    private void trackerSettings(class_332 g, int page) {
        boolean init = g == null;
        dev.esscodes.Config c = dev.esscodes.Config.get();
        int y0 = top + 22, h = Math.max(60, bottom - y0);
        int lw = (cw - 8) / 2, lx = cx, rx = cx + lw + 8, f = lw - 16, half = (f - 6) / 2;
        if (!init) { card(g, lx, y0, lw, h); card(g, rx, y0, lw, h); }
        switch (page) {
            case 4 -> {
                setHead(g, "Balance check (/bal)", lx + 8, y0 + 7);
                setSeg(g, "bm", lx + 8, y0 + 22, f, new String[]{"Auto", "Once", "Off"}, Math.max(0, Math.min(2, c.balMode)), i -> { c.balMode = i; dev.esscodes.Config.save(); });
                setNote(g, c.balMode == 0 ? "Sends /bal again and again, so the graph stays live."
                        : c.balMode == 1 ? "Sends /bal one time each time you join a server."
                        : "Never sends /bal. R on Overview reads it once.", lx + 8, y0 + 44, f);
                if (init) setNum("Seconds between checks (Auto)", lx + 8, y0 + 68, f, c.balIntervalSeconds, 5, v -> c.balIntervalSeconds = v);
                setOpt(g, 30, lx + 4, y0 + 92, lw - 8, "Hide the /bal reply in chat", c.hideBalReply, () -> { c.hideBalReply = !c.hideBalReply; dev.esscodes.Config.save(); });
                setOpt(g, 31, lx + 4, y0 + 110, lw - 8, "Save money files", c.moneyFiles, () -> { c.moneyFiles = !c.moneyFiles; dev.esscodes.Config.save(); if (c.moneyFiles) dev.esscodes.MoneyFiles.touch(); });
                setNote(g, "Stats and history per server are written to the", lx + 8, y0 + 132, f);
                setNote(g, "\"money\" folder in your game folder.", lx + 8, y0 + 144, f);
                setHead(g, "Money HUD", rx + 8, y0 + 7);
                setOpt(g, 50, rx + 4, y0 + 22, lw - 8, "Show the money HUD", c.hudEnabled, () -> { c.hudEnabled = !c.hudEnabled; dev.esscodes.Config.save(); });
                setOpt(g, 51, rx + 4, y0 + 40, lw - 8, "Gained / spent pop-ups", c.notifEnabled, () -> { c.notifEnabled = !c.notifEnabled; dev.esscodes.Config.save(); });
                if (init) {
                    hit("opt52", rx + 4, y0 + 58, lw - 8, 16, () -> { c.hudCorner = (c.hudCorner + 1) % 4; dev.esscodes.Config.save(); });
                } else {
                    optionRow(g, 52, rx + 4, y0 + 58, lw - 8, "HUD corner", new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}[Math.floorMod(c.hudCorner, 4)], true);
                }
                setHead(g, "Overview goal", rx + 8, y0 + 84);
                if (init) {
                    setBox("Used when you have no $ goal ($)", rx + 8, y0 + 112, f, String.valueOf((long) c.goal), v -> {
                        try { c.goal = Double.parseDouble(v.trim()); } catch (Exception ignored) { }
                    });
                }
                setNote(g, "Make $ goals on the Goal tab: the ring follows them.", rx + 8, y0 + 136, f);
                if (init) {
                    setBox("Balance command (no /)", rx + 8, y0 + 162, f, c.balCommand, v -> { c.balCommand = v.trim(); dev.esscodes.BalanceTracker.settingsChanged(); });
                    setBox("Reply word, e.g. Gems (optional)", rx + 8, y0 + 192, f, c.balWord, v -> { c.balWord = v; dev.esscodes.BalanceTracker.settingsChanged(); });
                }
            }
            case 5 -> {
                setHead(g, "Auction house", lx + 8, y0 + 7);
                if (init) setBox("/ah menu title contains (comma list)", lx + 8, y0 + 32, f, c.ahTitle, v -> c.ahTitle = v);
                setOpt(g, 32, lx + 4, y0 + 56, lw - 8, "Deal overlay in /ah", c.ahOverlay, () -> c.ahOverlay = !c.ahOverlay);
                setOpt(g, 33, lx + 4, y0 + 74, lw - 8, "Green: cheap listings", c.ahShowCheap, () -> c.ahShowCheap = !c.ahShowCheap);
                setOpt(g, 34, lx + 4, y0 + 92, lw - 8, "Red: overpriced listings", c.ahShowOver, () -> c.ahShowOver = !c.ahShowOver);
                setOpt(g, 35, lx + 4, y0 + 110, lw - 8, "Show item worth in tooltips", c.showWorth, () -> c.showWorth = !c.showWorth);
                setOpt(g, 39, lx + 4, y0 + 128, lw - 8, "Auto-detect the /ah menu", c.ahAutoDetect, () -> c.ahAutoDetect = !c.ahAutoDetect);
                if (init) {
                    setNum("Green if under usual by (%)", rx + 8, y0 + 100, half, c.ahOverlayMinPct, 1, v -> c.ahOverlayMinPct = v);
                    setNum("Red if over usual by (%)", rx + 8 + half + 6, y0 + 100, half, c.ahOverMinPct, 1, v -> c.ahOverMinPct = v);
                    setNum("Combo resets after no hit for (ms)", rx + 8, y0 + 32, f, c.comboTimeoutMs, 500, v -> c.comboTimeoutMs = v);
                }
                setHead(g, "Combo", rx + 8, y0 + 7);
                setNote(g, "A combo is hits in a row without a long gap.", rx + 8, y0 + 56, f);
                setHead(g, "Deal colours", rx + 8, y0 + 76);
                setNote(g, "Prices come from every listing you see in /ah.", rx + 8, y0 + 124, f);
                setNote(g, "An item needs 3 sightings before it is coloured.", rx + 8, y0 + 136, f);
            }
            default -> {
                String srv = dev.esscodes.ServerData.currentKey();
                setHead(g, "Teammates", lx + 8, y0 + 7);
                if (init) {
                    setBox("Teammate balance command ({name} = their name)", lx + 8, y0 + 32, f, c.teamBalCommand, v -> c.teamBalCommand = v);
                    setNum("Check each teammate every (sec)", lx + 8, y0 + 68, f, c.teamIntervalSeconds, 5, v -> c.teamIntervalSeconds = v);
                }
                setOpt(g, 37, lx + 4, y0 + 92, lw - 8, "Reply must contain their name", c.teamRequireName, () -> c.teamRequireName = !c.teamRequireName);
                setHead(g, "Checking", rx + 8, y0 + 7);
                setOpt(g, 36, rx + 4, y0 + 22, lw - 8, "Team balance updater (on/off)", c.teamEnabled, () -> dev.esscodes.TeamTracker.setEnabled(!c.teamEnabled));
                setOpt(g, 41, rx + 4, y0 + 40, lw - 8, "Only check once per join", c.teamOnce, () -> { c.teamOnce = !c.teamOnce; dev.esscodes.TeamTracker.refreshNow(); dev.esscodes.Config.save(); });
                setOpt(g, 38, rx + 4, y0 + 58, lw - 8, "Include me in the team total", c.teamIncludeMe, () -> c.teamIncludeMe = !c.teamIncludeMe);
                setHead(g, "This server", rx + 8, y0 + 84);
                setNote(g, srv == null ? "Not on a server yet" : srv, rx + 8, y0 + 100, f);
                setNote(g, "Every server keeps its own teammates.", rx + 8, y0 + 114, f);
                setNote(g, "Add them on the Team tab.", rx + 8, y0 + 126, f);
            }
        }
        if (!init) {
            for (Object[] sb : setBoxes) field(g, (class_342) sb[0], cx + (Integer) sb[2], (Integer) sb[3], (Integer) sb[4], fit((String) sb[1], (Integer) sb[4]), curMx, curMy);
        }
    }

    // ---- settings > Custom: make your own theme ----
    private static String ctName = "My theme";
    private static final String[] CT_LABELS = {"Background", "Card", "Lines", "Accent", "Accent 2"};
    private static final String[] ctHex = {"1A1210", "2A1E1A", "3D2C26", "F2762B", "FFD23F"};
    private static final int[] ctVal = {0xFF1A1210, 0xFF2A1E1A, 0xFF3D2C26, 0xFFF2762B, 0xFFFFD23F};
    private static int ctKind = 0, ctLoadIdx = 0;
    /** False until the editor has copied the theme you are using (done again after you pick another theme). */
    private static boolean ctInit = false;

    private static String hex6(int c) { return String.format(Locale.ROOT, "%06X", c & 0xFFFFFF); }

    private static void ctLoad(Theme t) {
        int[] v = {t.bg(), t.card(), t.line(), t.accent(), t.accent2()};
        for (int i = 0; i < 5; i++) { ctVal[i] = 0xFF000000 | v[i]; ctHex[i] = hex6(v[i]); }
        ctKind = t.kind().ordinal();
        ctName = t.custom() ? t.name() : "My " + t.name().toLowerCase(Locale.ROOT);
    }

    private static Theme draftTheme() {
        return new Theme("custom_draft", ctName, "Custom theme", ctVal[0], ctVal[1], ctVal[2], ctVal[3], ctVal[4], Theme.Kind.values()[ctKind]);
    }

    private void ctSave() {
        for (int i = 0; i < 5; i++) {
            if (Theme.parseHex(ctHex[i]) < 0) { status = class_2561.method_43470("Fix the " + CT_LABELS[i].toLowerCase(Locale.ROOT) + " colour first (6 hex digits, like F2762B)"); return; }
        }
        Theme t = Theme.saveCustom(ctName, ctVal[0], ctVal[1], ctVal[2], ctVal[3], ctVal[4], Theme.Kind.values()[ctKind]);
        Config.theme = t.id();
        theme = t;
        Config.save();
        syncEssTheme();
        status = class_2561.method_43470("Saved \"" + t.name() + "\". It is first in Settings > Theme.");
        method_25426();
    }

    private void ctCopy() {
        class_310.method_1551().field_1774.method_1455(Theme.code(draftTheme()));
        status = class_2561.method_43470("Theme code copied: paste it to a friend");
    }

    private void ctPaste() {
        String clip = null;
        try { clip = GLFW.glfwGetClipboardString(0L); } catch (Throwable ignored) { }
        Theme t = Theme.fromCode(clip);
        if (t == null) { status = class_2561.method_43470("The clipboard has no Sixbell theme code (it starts with SBT1;)"); return; }
        ctLoad(t);
        ctName = t.name();
        status = class_2561.method_43470("Loaded \"" + t.name() + "\". Press Save and use theme to keep it.");
        method_25426();
    }

    private void ctLoadSaved() {
        List<Theme> cs = Theme.customs();
        if (cs.isEmpty()) { status = class_2561.method_43470("No saved custom themes yet"); return; }
        Theme t = cs.get(ctLoadIdx++ % cs.size());
        ctLoad(t);
        status = class_2561.method_43470("Loaded \"" + t.name() + "\" (" + ((ctLoadIdx - 1) % cs.size() + 1) + "/" + cs.size() + ")");
        method_25426();
    }

    private void ctDelete() {
        String id = Theme.CUSTOM_PREFIX + ctName.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        boolean had = false;
        for (Theme t : Theme.customs()) if (t.id().equals(id)) had = true;
        if (!had) { status = class_2561.method_43470("There is no saved theme called \"" + ctName.trim() + "\""); return; }
        Theme.deleteCustom(id);
        if (id.equals(Config.theme)) { Config.theme = Theme.byId(null).id(); Config.save(); }
        status = class_2561.method_43470("Deleted \"" + ctName.trim() + "\"");
        method_25426();
    }

    private void initCustom(int y0) {
        if (!ctInit) { ctLoad(Theme.byId(Config.theme)); ctInit = true; }
        int lw = (cw - 8) / 2, lx = cx, rx = cx + lw + 8, f = lw - 16, half = (f - 6) / 2;
        setBox("Name", lx + 8, y0 + 30, f, ctName, v -> ctName = v);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            int bx = lx + 8 + (i % 2) * (half + 6), by = y0 + 58 + (i / 2) * 28;
            setBox(CT_LABELS[i], bx, by, half, ctHex[i], v -> {
                ctHex[idx] = v;
                int col = Theme.parseHex(v);
                if (col >= 0) ctVal[idx] = col;
            });
        }
        hit("ctfx", lx + 8 + half + 6, y0 + 114, half, 18, () -> ctKind = (ctKind + 1) % Theme.Kind.values().length);
        hit("ctsave", rx + 8, y0 + 80, f, 18, this::ctSave);
        hit("ctcopy", rx + 8, y0 + 102, half, 18, this::ctCopy);
        hit("ctpaste", rx + 8 + half + 6, y0 + 102, half, 18, this::ctPaste);
        hit("ctload", rx + 8, y0 + 124, half, 18, this::ctLoadSaved);
        hit("ctdel", rx + 8 + half + 6, y0 + 124, half, 18, this::ctDelete);
        hit("ctrand", rx + 8, y0 + 146, half, 18, () -> ctGenerate(java.util.concurrent.ThreadLocalRandom.current().nextFloat()));
        hit("ctmatch", rx + 8 + half + 6, y0 + 146, half, 18, this::ctMatch);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            int bx = lx + 8 + (i % 2) * (half + 6), by = y0 + 58 + (i / 2) * 28;
            hit("ctsel" + i, bx, by - 11, half, 10, () -> ctSel = idx);
        }
        for (int i = 0; i < CT_PALETTE.length; i++) {
            final int c = CT_PALETTE[i];
            hit("ctp" + i, rx + 8 + (i % 12) * (f / 12), y0 + 180 + (i / 12) * 14, f / 12 - 2, 12, () -> {
                ctSet(ctSel, c);
                method_25426();
            });
        }
    }

    private void drawCustomPage(class_332 g, int y0) {
        int lw = (cw - 8) / 2, lx = cx, rx = cx + lw + 8, h = Math.max(60, bottom - y0), f = lw - 16, half = (f - 6) / 2;
        card(g, lx, y0, lw, h);
        card(g, rx, y0, lw, h);
        setHead(g, "Make a theme", lx + 8, y0 + 7);
        for (Object[] sb : setBoxes) field(g, (class_342) sb[0], cx + (Integer) sb[2], (Integer) sb[3], (Integer) sb[4], fit((String) sb[1], (Integer) sb[4]), curMx, curMy);
        for (int i = 0; i < 5; i++) { // colour swatch next to each label (red frame = not a colour yet)
            int bx = lx + 8 + (i % 2) * (half + 6) + half - 14, by = y0 + 58 + (i / 2) * 28 - 11;
            boolean ok = Theme.parseHex(ctHex[i]) >= 0;
            round(g, bx - 1, by - 1, 14, 10, ok ? cLine : RED);
            round(g, bx, by, 12, 8, ctVal[i]);
        }
        int sx0 = lx + 8 + (ctSel % 2) * (half + 6), sy0 = y0 + 58 + (ctSel / 2) * 28;
        g.method_25294(sx0, sy0 + 19, sx0 + half, sy0 + 20, cAccent);
        chip(g, "ctrand", new int[]{rx + 8, y0 + 146, half, 18}, "Surprise me", 0f, cAccent);
        chip(g, "ctmatch", new int[]{rx + 8 + half + 6, y0 + 146, half, 18}, "Match accent", 0f, cAccent);
        text(g, fit("Click a colour name, then a swatch", f), rx + 8, y0 + 168, muted());
        for (int i = 0; i < CT_PALETTE.length; i++) {
            int qx = rx + 8 + (i % 12) * (f / 12), qy = y0 + 180 + (i / 12) * 14;
            g.method_25294(qx, qy, qx + f / 12 - 2, qy + 12, CT_PALETTE[i]);
        }
        text(g, "Effect", lx + 8 + half + 6, y0 + 114 - 10, muted());
        String k = Theme.Kind.values()[ctKind].name();
        chip(g, "ctfx", new int[]{lx + 8 + half + 6, y0 + 114, half, 18}, k.charAt(0) + k.substring(1).toLowerCase(Locale.ROOT), 0f, cAccent);

        setHead(g, "Preview", rx + 8, y0 + 7);
        Theme d = draftTheme();
        int px0 = rx + 8, py0 = y0 + 22, pw0 = f, ph0 = 50;
        round(g, px0 - 1, py0 - 1, pw0 + 2, ph0 + 2, d.line());
        round(g, px0, py0, pw0, ph0, d.bg());
        round(g, px0 + 6, py0 + 6, pw0 - 12, ph0 - 12, d.card());
        g.method_25294(px0 + 6, py0 + 9, px0 + 9, py0 + ph0 - 9, d.accent());
        text(g, fit(ctName.isEmpty() ? "My theme" : ctName, pw0 - 64), px0 + 15, py0 + 11, TEXT);
        text(g, "$ 1,234,567", px0 + 15, py0 + 24, d.accent2());
        disc(g, px0 + pw0 - 20, py0 + 17, 4, d.accent());
        disc(g, px0 + pw0 - 20, py0 + 30, 4, d.accent2());
        chip(g, "ctsave", new int[]{rx + 8, y0 + 80, f, 18}, "Save and use theme", 1f, cAccent);
        chip(g, "ctcopy", new int[]{rx + 8, y0 + 102, half, 18}, "Copy code", 0f, cAccent);
        chip(g, "ctpaste", new int[]{rx + 8 + half + 6, y0 + 102, half, 18}, "Paste code", 0f, cAccent);
        chip(g, "ctload", new int[]{rx + 8, y0 + 124, half, 18}, "Load saved (" + Theme.customCount() + ")", 0f, cAccent);
        chip(g, "ctdel", new int[]{rx + 8 + half + 6, y0 + 124, half, 18}, "Delete", 0f, RED);
    }

    private static final int[] CT_PALETTE = {
            0xFFFF3B4A, 0xFFF2762B, 0xFFFFD23F, 0xFF58D26F, 0xFF2BFF7A, 0xFF1BC9B0, 0xFF3DF2FF, 0xFF4F8CFF, 0xFF6C8CFF, 0xFF9B5CFF, 0xFFFF3DDC, 0xFFFF8FB8,
            0xFFFFFFFF, 0xFF9AA0A6, 0xFF222428, 0xFF000000, 0xFF1A1210, 0xFF0C1020, 0xFF07131A, 0xFF0F1810, 0xFF17141F, 0xFF150809, 0xFF241012, 0xFF161C33};

    private static void ctSet(int i, int c) {
        ctVal[i] = 0xFF000000 | c;
        ctHex[i] = hex6(c);
    }

    /** Builds background, card and line colours that go with the accent. */
    private void ctMatch() {
        float[] hsb = java.awt.Color.RGBtoHSB(ctVal[3] >> 16 & 255, ctVal[3] >> 8 & 255, ctVal[3] & 255, null);
        float s = Math.min(0.55f, hsb[1]);
        ctSet(0, java.awt.Color.HSBtoRGB(hsb[0], s, 0.09f));
        ctSet(1, java.awt.Color.HSBtoRGB(hsb[0], s, 0.15f));
        ctSet(2, java.awt.Color.HSBtoRGB(hsb[0], s, 0.26f));
        ctSet(4, java.awt.Color.HSBtoRGB((hsb[0] + 0.09f) % 1f, hsb[1] * 0.7f, 1f));
        method_25426();
    }

    private void ctGenerate(float hue) {
        ctSet(3, java.awt.Color.HSBtoRGB(hue, 0.7f, 1f));
        ctKind = java.util.concurrent.ThreadLocalRandom.current().nextInt(Theme.Kind.values().length);
        ctMatch();
    }

    // ---- settings > Quick: the things people change most, on one page ----
    private void quickSettings(class_332 g, int y0) {
        boolean init = g == null;
        Badges.load();
        dev.esscodes.Config c = dev.esscodes.Config.get();
        int lw = (cw - 8) / 2, lx = cx, rx = cx + lw + 8, f = lw - 16, half = (f - 6) / 2, h = Math.max(60, bottom - y0);
        if (!init) { card(g, lx, y0, lw, h); card(g, rx, y0, lw, h); }
        setHead(g, "Main switches", lx + 8, y0 + 7);
        setOpt(g, 80, lx + 4, y0 + 22, lw - 8, "Money HUD", c.hudEnabled, () -> { c.hudEnabled = !c.hudEnabled; dev.esscodes.Config.save(); });
        setOpt(g, 81, lx + 4, y0 + 40, lw - 8, "Money pop-ups", c.notifEnabled, () -> { c.notifEnabled = !c.notifEnabled; dev.esscodes.Config.save(); });
        setOpt(g, 82, lx + 4, y0 + 58, lw - 8, "Animations", Config.anim, () -> { Config.anim = !Config.anim; Config.save(); });
        setOpt(g, 83, lx + 4, y0 + 76, lw - 8, "Bot connects on join", DiscordBot.autoConnect, () -> { DiscordBot.autoConnect = !DiscordBot.autoConnect; savePrefs(); });
        setHead(g, "Balance check", lx + 8, y0 + 100);
        setSeg(g, "qbm", lx + 8, y0 + 114, f, new String[]{"Auto", "Once", "Off"}, Math.max(0, Math.min(2, c.balMode)), i -> { c.balMode = i; dev.esscodes.Config.save(); });
        setSeg(g, "qgo", lx + 8, y0 + 140, f, new String[]{"Theme", "Keybinds"}, -1, i -> {
            if (i == 0) setChip = 1; else setTab(T_KEYS);
        });

        setHead(g, "Player badge", rx + 8, y0 + 7);
        setOpt(g, 84, rx + 4, y0 + 22, lw - 8, "Show Sixbell badges", Badges.on, () -> { Badges.on = !Badges.on; Badges.save(); });
        if (init) {
            setBox("Badge server address", rx + 8, y0 + 52, f, Badges.url, v -> { Badges.url = v.trim(); Badges.save(); });
            hit("qsym", rx + 8, y0 + 78, half, 18, Badges::nextSymbol);
            hit("qcol", rx + 8 + half + 6, y0 + 78, half, 18, Badges::nextColor);
        } else {
            for (Object[] sb : setBoxes) field(g, (class_342) sb[0], cx + (Integer) sb[2], (Integer) sb[3], (Integer) sb[4], (String) sb[1], curMx, curMy);
            chip(g, "qsym", new int[]{rx + 8, y0 + 78, half, 18}, Badges.symbol, 0f, cAccent);
            chip(g, "qcol", new int[]{rx + 8 + half + 6, y0 + 78, half, 18}, Badges.colorName(), 0f, cAccent);
            text(g, fit(Badges.status, f), rx + 8, y0 + 102, muted());
            setNote(g, "Sends your UUID and a hashed server", rx + 8, y0 + 118, f);
            setNote(g, "address to that server while on.", rx + 8, y0 + 130, f);
        }
    }

    // ---- badges tab: who else has Sixbell Studios ----
    private int badgePage = 0;

    private int badgeRows() { return Math.max(1, (bottom - top - 66) / 18); }

    /** Online players, the ones with the mod first. */
    private List<class_640> badgeList() {
        List<class_640> l = onlinePlayers();
        l.sort(Comparator.comparing((class_640 p) -> Badges.of(p.method_2966().id()) == null));
        return l;
    }

    private void initBadges() {
        Badges.load();
        int q = (cw - 16 - 12) / 4;
        hit("bon", cx + 8, top + 22, q, 18, () -> { Badges.on = !Badges.on; Badges.save(); });
        hit("bsym", cx + 8 + (q + 4), top + 22, q, 18, Badges::nextSymbol);
        hit("bcol", cx + 8 + 2 * (q + 4), top + 22, q, 18, Badges::nextColor);
        hit("bsrv", cx + 8 + 3 * (q + 4), top + 22, q, 18, () -> { setChip = 9; setTab(T_SETTINGS); });
        hit("bprev", cx + cw - 46, top + 4, 18, 14, () -> badgePage--);
        hit("bnext", cx + cw - 24, top + 4, 18, 14, () -> badgePage++);
    }

    private void drawBadges(class_332 g) {
        card(g, cx, top, cw, bottom - top);
        List<class_640> all = badgeList();
        int rows = badgeRows(), pages = Math.max(1, (all.size() + rows - 1) / rows);
        badgePage = clampi(badgePage, 0, pages - 1);
        bold(g, "Sixbell badges", cx + 8, top + 8, TEXT);
        chip(g, "bprev", new int[]{cx + cw - 46, top + 4, 18, 14}, "<", 0, cAccent);
        chip(g, "bnext", new int[]{cx + cw - 24, top + 4, 18, 14}, ">", 0, cAccent);
        int q = (cw - 16 - 12) / 4;
        String[] keys = {"bon", "bsym", "bcol", "bsrv"};
        String[] labels = {Badges.on ? "On" : "Off", Badges.symbol, Badges.colorName(), "Server"};
        for (int i = 0; i < 4; i++) chip(g, keys[i], new int[]{cx + 8 + i * (q + 4), top + 22, q, 18}, labels[i], i == 0 && Badges.on ? 1f : 0f, cAccent);
        text(g, fit(Badges.status, cw - 16), cx + 8, top + 46, muted());
        if (all.isEmpty()) { text(g, "Join a world or server to see players", cx + 8, top + 62, muted()); return; }
        for (int i = 0; i < rows; i++) {
            int idx = badgePage * rows + i;
            if (idx >= all.size()) break;
            class_640 info = all.get(idx);
            int ry = top + 60 + i * 18;
            try { class_7532.method_52722(g, info.method_52810(), cx + 8, ry, 12); } catch (Exception ignored) { }
            class_2561 name = Badges.decorate(info.method_2966().id(), class_2561.method_43470(info.method_2966().name()));
            g.method_27535(field_22793, name, cx + 26, ry + 3, TEXT);
            boolean has = Badges.of(info.method_2966().id()) != null;
            String tag = has ? "Has Sixbell" : "No mod";
            text(g, tag, cx + cw - 8 - field_22793.method_1727(tag), ry + 3, has ? GREEN : muted());
        }
    }

    // ---- symbols tab: make your own badge ----
    private class_342 symBox, rgbBox;

    private void initSymbols() {
        Badges.load();
        int lw = (cw - 8) / 2, rx = cx + lw + 8, f = lw - 16;
        symBox = makeBox(cx + 8, top + 34, f, Badges.symbol, v -> { Badges.symbol = Badges.clean(v); Badges.save(); }, false);
        rgbBox = makeBox(rx + 8, top + 34, f, String.format(Locale.ROOT, "%06X", Badges.color), v -> {
            int c = Theme.parseHex(v);
            if (c >= 0 || v.trim().equalsIgnoreCase("FFFFFF")) { Badges.color = c & 0xFFFFFF; Badges.save(); }
        }, false);
        for (int i = 0; i < Badges.SYMBOLS.length; i++) {
            final String s = Badges.SYMBOLS[i];
            hit("sym" + i, cx + 8 + (i % 8) * (f / 8), top + 60 + (i / 8) * 20, f / 8 - 2, 18, () -> { Badges.symbol = s; Badges.save(); method_25426(); });
        }
        for (int i = 0; i < 12; i++) {
            final int c = CT_PALETTE[i] & 0xFFFFFF;
            hit("scol" + i, rx + 8 + (i % 6) * (f / 6), top + 60 + (i / 6) * 20, f / 6 - 2, 18, () -> { Badges.color = c; Badges.save(); method_25426(); });
        }
        hit("son", cx + 8, top + 156, f, 18, () -> { Badges.on = !Badges.on; Badges.save(); });
    }

    private void drawSymbols(class_332 g, int mx, int my) {
        int lw = (cw - 8) / 2, rx = cx + lw + 8, f = lw - 16, h = bottom - top;
        card(g, cx, top, lw, h);
        card(g, rx, top, lw, h);
        bold(g, "Symbol", cx + 8, top + 8, TEXT);
        bold(g, "Colour", rx + 8, top + 8, TEXT);
        if (symBox != null) field(g, symBox, cx + 8, top + 34, f, "Type your own (1-2 characters)", mx, my);
        if (rgbBox != null) field(g, rgbBox, rx + 8, top + 34, f, "Hex colour", mx, my);
        for (int i = 0; i < Badges.SYMBOLS.length; i++) {
            int[] r = {cx + 8 + (i % 8) * (f / 8), top + 60 + (i / 8) * 20, f / 8 - 2, 18};
            chip(g, "sym" + i, r, Badges.SYMBOLS[i], Badges.SYMBOLS[i].equals(Badges.symbol) ? 1f : 0f, cAccent);
        }
        for (int i = 0; i < 12; i++) {
            int x = rx + 8 + (i % 6) * (f / 6), y = top + 60 + (i / 6) * 20;
            if ((CT_PALETTE[i] & 0xFFFFFF) == Badges.color) g.method_25294(x - 1, y - 1, x + f / 6 - 1, y + 19, TEXT);
            g.method_25294(x, y, x + f / 6 - 2, y + 18, CT_PALETTE[i]);
        }
        chip(g, "son", new int[]{cx + 8, top + 156, f, 18}, Badges.on ? "Badges: on" : "Badges: off", Badges.on ? 1f : 0f, cAccent);
        text(g, "Preview", rx + 8, top + 108, muted());
        class_2561 preview = class_2561.method_43473()
                .method_10852(class_2561.method_43470(Badges.symbol + " ").method_54663(Badges.color))
                .method_10852(class_2561.method_43470(class_310.method_1551().method_1548().method_1676()));
        round(g, rx + 8, top + 120, f, 24, mix(cCard, cBg, 0.6f));
        g.method_27535(field_22793, preview, rx + 16, top + 128, 0xFFFFFFFF);
    }

    // ---- keybinds tab ----
    private void initKeys() {
        int half = (cw - 8) / 2;
        for (int i = 0; i < Keybinds.LABELS.length; i++) {
            final int idx = i;
            hit("key" + i, cx + (i % 2) * (half + 8) + 4, top + 24 + (i / 2) * 20, half - 8, 18, () -> bindingKey = idx);
        }
    }

    private void drawKeys(class_332 g) {
        card(g, cx, top, cw, bottom - top);
        bold(g, "Keybinds", cx + 8, top + 8, TEXT);
        String hint = bindingKey >= 0 ? "Press a key (Esc clears)" : "Click a row, then press a key";
        text(g, hint, cx + cw - 8 - field_22793.method_1727(hint), top + 8, muted());
        int half = (cw - 8) / 2;
        for (int i = 0; i < Keybinds.LABELS.length; i++) {
            int x = cx + (i % 2) * (half + 8) + 4, y = top + 24 + (i / 2) * 20, w = half - 8;
            float hv = ease("keyhov" + i, hov("key" + i) ? 1 : 0, 14);
            round(g, x, y, w, 18, alpha(cAccent, bindingKey == i ? 0.45f : 0.08f + 0.14f * hv));
            String v = bindingKey == i ? "..." : Keybinds.name(Keybinds.get(i));
            text(g, fit(Keybinds.LABELS[i], w - 20 - field_22793.method_1727(v)), x + 6, y + 5, TEXT);
            text(g, v, x + w - 6 - field_22793.method_1727(v), y + 5, cAccent2);
        }
        text(g, fit("The open-panel key is in Minecraft's Controls menu.", cw - 16), cx + 8, bottom - 14, muted());
    }

    static void runKey(class_310 mc, int action) {
        int[] open = {T_OVERVIEW, T_TRIMS, T_DISCORD, T_GOAL, T_SETTINGS};
        if (action < open.length) {
            ToggleScreen s = new ToggleScreen(null);
            s.tab = open[action];
            mc.method_1507(s);
            return;
        }
        String msg = null;
        switch (action) {
            case 5 -> { dev.esscodes.BalanceTracker.refreshNow(); msg = "Asked for your balance"; }
            case 6 -> { dev.esscodes.TeamTracker.refreshNow(); msg = "Checking your teammates"; }
            case 7 -> { mc.field_1774.method_1455(giveCommand()); msg = "Trim /give copied"; }
            case 8 -> { DiscordBot.sendText(loadoutText()); msg = "Sending your trim to Discord"; }
            case 9 -> {
                if (DiscordBot.isRunning()) { DiscordBot.stop(); msg = "Bot disconnected"; }
                else { DiscordBot.start(); msg = DiscordBot.isRunning() ? "Connecting the bot" : "Set up the bot on the Discord tab first"; }
            }
            case 10 -> {
                dev.esscodes.Config c = dev.esscodes.Config.get();
                c.hudEnabled = !c.hudEnabled;
                dev.esscodes.Config.save();
                msg = "Money HUD " + (c.hudEnabled ? "on" : "off");
            }
            default -> { }
        }
        if (msg != null && mc.field_1724 != null) mc.field_1724.method_7353(class_2561.method_43470("[Sixbell] " + msg), true);
    }

    // ---- easy bot setup ----
    private void openLink(String url, String note) {
        class_156.method_668().method_670(url);
        status = class_2561.method_43470(note);
    }

    private void pasteToken() {
        if (DiscordBot.lockToken) { status = class_2561.method_43470("The token is locked (Options page)"); return; }
        String clip = class_310.method_1551().field_1774.method_1460();
        if (clip == null || clip.trim().split("\\.").length != 3 || clip.trim().contains(" ") || clip.contains("://")) {
            status = class_2561.method_43470("Copy your bot token first, then press Paste");
            return;
        }
        DiscordBot.token = clip.trim();
        savePrefs();
        status = class_2561.method_43470("Token saved. Now press Invite");
        method_25426();
    }

    /** Accepts a channel ID or a copied channel / message link. */
    private static String channelFrom(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/channels/\\d+/(\\d+)").matcher(s);
        return m.find() ? m.group(1) : s.trim();
    }

    // ---- theme picker (scrolls: there are a lot of themes) ----
    private static final int TH_H = 34, TH_GAP = 4;

    private int thTop() { return top + 22; }

    private int thW() { return (cw - 5 * 6) / 4; }

    private int thMax() {
        int rows = (Theme.ALL.size() + 3) / 4;
        return Math.max(0, rows * (TH_H + TH_GAP) - TH_GAP - (bottom - thTop()));
    }

    private void drawThemePage(class_332 g) {
        int gw = thW(), y1 = thTop(), y2 = bottom;
        themeScroll = Math.max(0, Math.min(themeScroll, thMax()));
        g.method_44379(cx, y1, cx + cw, y2);
        for (int i = 0; i < Theme.ALL.size(); i++) {
            Theme t = Theme.ALL.get(i);
            int x = cx + 6 + (i % 4) * (gw + 6), y = y1 + (i / 4) * (TH_H + TH_GAP) - themeScroll;
            if (y + TH_H < y1 || y > y2) continue;
            boolean sel = t.id().equals(Config.theme);
            boolean over = curMx >= x && curMx < x + gw && curMy >= Math.max(y, y1) && curMy < Math.min(y + TH_H, y2);
            float hv = ease("thhov" + i, over ? 1 : 0, 14), sv = ease("thsel" + i, sel ? 1 : 0, 12);
            round(g, x - 1, y - 1, gw + 2, TH_H + 2, mix(t.line(), t.accent(), 0.25f * hv + 0.85f * sv));
            round(g, x, y, gw, TH_H, t.card());
            bold(g, fit(t.name(), gw - 30), x + 6, y + 5, TEXT);
            text(g, fit(t.sub(), gw - 12), x + 6, y + 16, mix(TEXT, t.card(), 0.5f));
            g.method_25294(x + 6, y + TH_H - 5, x + gw - 6, y + TH_H - 3, t.accent());
            g.method_25294(x + gw / 2, y + TH_H - 5, x + gw - 6, y + TH_H - 3, t.accent2());
            disc(g, x + gw - 10, y + 8, 2, t.accent());
            disc(g, x + gw - 18, y + 8, 2, t.accent2());
            if (sv > 0.5f) {
                disc(g, x + gw - 10, y + TH_H - 11, 5, t.accent());
                g.method_25294(x + gw - 13, y + TH_H - 11, x + gw - 11, y + TH_H - 9, t.bg());
                g.method_25294(x + gw - 11, y + TH_H - 9, x + gw - 7, y + TH_H - 8, t.bg());
            }
        }
        g.method_44380();
        int max = thMax();
        if (max > 0) {
            int trackH = y2 - y1;
            int thumbH = Math.max(14, trackH * trackH / (trackH + max));
            int thumbY = y1 + (trackH - thumbH) * themeScroll / max;
            g.method_25294(cx + cw - 3, y1, cx + cw - 1, y2, mix(cCard, TEXT, 0.14f));
            g.method_25294(cx + cw - 3, thumbY, cx + cw - 1, thumbY + thumbH, cAccent);
        }
    }

    // ---- input: theme tiles and the auction list are hit-tested by hand ----
    @Override
    public boolean method_25402(class_11909 e, boolean doubleClick) {
        if (super.method_25402(e, doubleClick)) return true;
        if (e.method_74245() != 0 || (layout == L_RADIAL && radialOpen)) return false;
        double mx = e.comp_4798(), my = e.comp_4799();
        if (tab == T_SETTINGS && setChip == 1) {
            int gw = thW();
            if (mx >= cx + 6 && mx < cx + cw - 4 && my >= thTop() && my < bottom) {
                int col = (int) ((mx - cx - 6) / (gw + 6));
                int row = (int) ((my - thTop() + themeScroll) / (TH_H + TH_GAP));
                int i = row * 4 + col;
                boolean inside = (mx - cx - 6) - col * (gw + 6) < gw && (my - thTop() + themeScroll) - row * (TH_H + TH_GAP) < TH_H;
                if (col < 4 && i >= 0 && i < Theme.ALL.size() && inside) {
                    Theme t = Theme.ALL.get(i);
                    Config.theme = t.id();
                    theme = t;
                    ctInit = false;
                    Config.save();
                    return true;
                }
            }
        }
        if (tab == T_AUCTIONS) {
            int lw = ahListW(), ly = ahListY();
            if (mx >= cx && mx < cx + lw - 8 && my >= ly + 4 && my < bottom - 4) {
                int i = ahScroll + (int) ((my - ly - 4) / AH_ROW);
                List<dev.esscodes.AuctionTracker.Stats> rows = ahRows();
                if (i >= 0 && i < rows.size()) {
                    ahSelected = rows.get(i).name();
                    method_25426();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean method_25401(double mx, double my, double sx, double sy) {
        if (tab == T_TEAM) {
            int ns = clampi(teamScroll - (int) Math.signum(sy), 0, teamScrollMax());
            if (ns != teamScroll) { teamScroll = ns; method_25426(); }
            return true;
        }
        if (tab == T_SETTINGS && setChip == 1) {
            themeScroll = Math.max(0, Math.min(thMax(), themeScroll - (int) Math.signum(sy) * 20));
            return true;
        }
        if (tab == T_AUCTIONS && mx >= cx && mx < cx + ahListW() && my >= ahListY() && my < bottom) {
            ahScroll = Math.max(0, ahScroll - (int) Math.signum(sy) * 2);
            return true;
        }
        return super.method_25401(mx, my, sx, sy);
    }

    @Override
    public void method_25419() {
        Goals.flush();
        dev.esscodes.Config.save();
        Config.save();
        savePrefs();
        class_310.method_1551().method_1507(parent);
    }
}
