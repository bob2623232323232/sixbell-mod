package dev.esscodes;

import com.google.gson.reflect.TypeToken;
import java.time.ZoneId;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.class_310;

/** Runs /bal on a timer, reads the reply, and keeps a history for the graph and stat cards. */
public final class BalanceTracker {
    public static final class Point {
        public long t;
        public double v;

        public Point() {}

        public Point(long t, double v) {
            this.t = t;
            this.v = v;
        }
    }

    private static List<Point> history = new ArrayList<>();
    private static double current = Double.NaN;
    private static double sessionBase = Double.NaN;
    private static boolean expecting;
    private static long expectUntil;
    private static long nextAt;
    private static long lastSave;
    /** When a balance was last read on this server (0 = not yet). */
    private static long readAt;
    private static boolean dirty;
    private static String cachedRegex;
    private static Pattern cachedPattern;
    /** The server connection we last looked at. A new one (joined another server) resets the "no /bal here" state. */
    private static Object lastConn;
    private static int misses;
    private static boolean unavailable;
    private static String unavailableWhy = "";
    private static long hideHereUntil;
    /** The command this mod is sending right now, and when the player last sent one of their own. */
    private static String ownCommand;
    private static volatile long playerCommandAt;

    /** Call once at start-up. */
    static void register() {
        ClientSendMessageEvents.COMMAND.register(command -> {
            if (!command.equals(ownCommand)) playerCommandAt = System.currentTimeMillis();
        });
    }

    static void sendOwn(class_310 mc, String command) {
        ownCommand = command;
        try {
            mc.method_1562().method_45730(command);
        } finally {
            ownCommand = null;
        }
    }

    /** True if an "unknown command" reply may well be about something the player typed. */
    static boolean playerJustSentCommand() {
        return System.currentTimeMillis() - playerCommandAt < 5000;
    }
    /** This server has answered /bal at least once, so silence later (lag) must not switch the check off. */
    private static boolean everAnswered;
    private static Object lastWorld;
    /** Once mode: this server connection already answered, so no more /bal is sent until you rejoin or press R. */
    private static boolean answered;
    /** The R button was pressed: send one /bal now even if the mode is Once (and already answered) or Off. */
    private static boolean manual;
    private static final Pattern UNKNOWN_CMD = Pattern.compile(
            "(?i)unknown (or incomplete )?command|no such command|command not found|unknown command|that command (does not|doesn't) exist|invalid command|not a valid command");

    private BalanceTracker() {}

    /** True if a chat line is the server saying it doesn't know the command we just ran. */
    public static boolean isUnknownCommand(String s) {
        return UNKNOWN_CMD.matcher(s).find();
    }

    /** True while this server has no /bal (it said "unknown command" or never answered). We stop sending it until you leave or press refresh. */
    public static synchronized boolean unavailable() {
        return unavailable;
    }

    public static synchronized String unavailableWhy() {
        return unavailableWhy;
    }

    /** The current server connection object (changes when you join a different server). */
    public static Object connection(class_310 mc) {
        return mc.method_1562();
    }

    public static synchronized void load() {
        history = new ArrayList<>(Store.load(Store.srv("balance.json"), new TypeToken<List<Point>>() {}.getType(), new ArrayList<Point>()));
        if (!history.isEmpty()) current = history.get(history.size() - 1).v;
        else current = Double.NaN; // a server with no saved data yet must not show the last server's balance
        sessionBase = Double.NaN;
        readAt = 0;
        dirty = false;
    }

    public static synchronized void save() {
        Store.save(Store.srv("balance.json"), history);
        dirty = false;
    }

    public static synchronized void refreshNow() {
        // manual refresh = try again, even if this server said it has no /bal
        unavailable = false;
        misses = 0;
        expecting = false;
        answered = false;
        manual = true;
        nextAt = 0;
    }

    /**
     * Readings a rewind to {@code cutoff} keeps: everything since then, plus the last reading from before it
     * (the balance you had when the season started, so "gained this season" stays right).
     */
    private static List<Point> keptSince(long cutoff) {
        int base = -1;
        for (int i = 0; i < history.size(); i++) if (history.get(i).t < cutoff) base = i;
        List<Point> out = new ArrayList<>();
        for (int i = 0; i < history.size(); i++) if (history.get(i).t >= cutoff || i == base) out.add(history.get(i));
        return out;
    }

    /** How many readings a rewind to {@code cutoff} would remove. */
    public static synchronized int cutBefore(long cutoff) {
        return history.size() - keptSince(cutoff).size();
    }

    /** Removes the readings from before {@code cutoff} (see keptSince). Returns how many went. */
    public static synchronized int trimBefore(long cutoff) {
        List<Point> keep = keptSince(cutoff);
        int cut = history.size() - keep.size();
        if (cut > 0) {
            history = new ArrayList<>(keep);
            dirty = true;
        }
        return cut;
    }

    /** A copy of the whole saved history (oldest first). Used by the money files. */
    public static synchronized List<Point> snapshot() {
        List<Point> out = new ArrayList<>(history.size());
        for (Point p : history) out.add(new Point(p.t, p.v));
        return out;
    }

    public static synchronized void tick(class_310 mc) {
        Config c = Config.get();
        long now = System.currentTimeMillis();
        if (dirty && now - lastSave > 60_000) {
            Store.saveAsync(Store.srv("balance.json"), history);
            dirty = false;
            lastSave = now;
        }
        if (!c.balOn() && !manual && expecting && now > expectUntil) expecting = false; // an R press that got no answer must not keep listening
        if ((!c.balOn() && !manual) || mc.field_1724 == null || mc.method_1562() == null) {
            if (mc.field_1724 == null) lastConn = null;
            return;
        }
        Object conn = mc.method_1562();
        if (conn != lastConn) { // joined a server (or switched): forget what we learned about the last one
            lastConn = conn;
            unavailable = false;
            unavailableWhy = "";
            misses = 0;
            expecting = false;
            answered = false;
            everAnswered = false;
            lastWorld = mc.field_1687;
            nextAt = now + 4000; // let the server finish sending the join messages first
        }
        if (mc.field_1687 != lastWorld) { // proxy servers move you lobby -> game on one connection
            lastWorld = mc.field_1687;
            unavailable = false;
            unavailableWhy = "";
            misses = 0;
            expecting = false;
            nextAt = now + 4000;
        }
        if (unavailable) return;
        if (c.balMode == 1 && answered && !manual) return; // Once: already got this server's balance
        if (expecting && now > expectUntil) {
            expecting = false;
            if (++misses >= 3 && !everAnswered) { // silent so far (combat, lag, no /bal): slow down, don't stop
                nextAt = Math.max(nextAt, now + 60_000);
            }
        }
        if (!expecting && now >= nextAt) {
            String cmd = c.balCommand.trim().replaceFirst("^/+", "");
            if (cmd.isEmpty()) cmd = "bal";
            expecting = true;
            expectUntil = now + 5000;
            nextAt = now + (c.balMode == 1 ? 8000L : Math.max(5, c.balIntervalSeconds) * 1000L); // Once: retry soon if there was no reply
            manual = false;
            sendOwn(mc, cmd);
        }
    }

    /** Returns true if this message was our /bal reply and should be hidden from chat. */
    public static synchronized boolean onChat(String msg) {
        long nowMs = System.currentTimeMillis();
        // vanilla follows "Unknown or incomplete command" with a second line ending in "<--[HERE]"
        if (nowMs < hideHereUntil && msg.contains("<--[HERE]")) {
            hideHereUntil = 0;
            return true;
        }
        if (!expecting) return false;
        if (BalParser.isCombatBlock(msg)) { // blocked for now, not missing: try again soon and never give up
            expecting = false;
            nextAt = nowMs + 10_000;
            if (Config.get().balMode == 1) answered = false;
            return Config.get().hideBalReply && !playerJustSentCommand() && !msg.toLowerCase(java.util.Locale.ROOT).contains("log");
        }
        if (!msg.startsWith("<") && isUnknownCommand(msg)) {
            if (playerJustSentCommand()) return false; // their typo, not our /bal
            expecting = false;
            unavailable = true;
            unavailableWhy = "This server has no /" + Config.get().balCommand;
            hideHereUntil = nowMs + 1500;
            return true;
        }
        // lines like "<Steve> I have $500" are other players talking, not our /bal reply
        if (msg.startsWith("<")) return false;
        double v = read(msg, class_310.method_1551().method_1548().method_1676());
        if (Double.isNaN(v)) return false;
        record(v);
        expecting = false;
        answered = true;
        everAnswered = true;
        misses = 0;
        unavailable = false;
        return Config.get().hideBalReply;
    }

    /** The balance in a reply: the player's own regex first (if they changed it in config.json), then BalParser. */
    static double read(String msg, String name) {
        Config c = Config.get();
        if (!Config.DEFAULT_BAL_REGEX.equals(c.balRegex)) {
            try {
                if (!c.balRegex.equals(cachedRegex)) {
                    cachedRegex = c.balRegex;
                    cachedPattern = Pattern.compile(c.balRegex);
                }
                Matcher m = cachedPattern == null || msg.startsWith("<") ? null : cachedPattern.matcher(msg);
                if (m != null && m.find()) {
                    double v = AuctionTracker.parse(m.group(1));
                    if (v >= 0) return v;
                }
            } catch (Exception ignored) {
                cachedPattern = null;
            }
        }
        return BalParser.parse(msg, c.balWord, name);
    }

    /** The command or reply word was edited: try again shortly (after they finish typing). */
    public static synchronized void settingsChanged() {
        expecting = false;
        unavailable = false;
        answered = false;
        misses = 0;
        nextAt = System.currentTimeMillis() + 3000;
    }

    private static void record(double v) {
        long now = System.currentTimeMillis();
        double before = current;
        boolean firstThisSession = Double.isNaN(sessionBase);
        current = v;
        readAt = now;
        if (firstThisSession) sessionBase = v;
        else if (!Double.isNaN(before) && v != before) MoneyHud.onChange(v - before);
        Point last = history.isEmpty() ? null : history.get(history.size() - 1);
        if (last == null || last.v != v || now - last.t > 300_000) {
            history.add(new Point(now, v));
            if (history.size() > 20_000) history.subList(0, history.size() - 20_000).clear();
            dirty = true;
        }
        MoneyFiles.touch();
    }

    // ---- reads for the UI ----

    public static synchronized int points() {
        return history.size();
    }

    public static synchronized boolean hasData() {
        return !Double.isNaN(current);
    }

    public static synchronized long readAt() {
        return readAt;
    }

    public static synchronized double current() {
        return current;
    }

    public static synchronized long secondsUntilNext() {
        return Math.max(0, (nextAt - System.currentTimeMillis()) / 1000);
    }

    private static double valueAt(long t) {
        if (history.isEmpty()) return Double.NaN;
        int lo = 0, hi = history.size() - 1, ans = 0;
        while (lo <= hi) {
            int m = (lo + hi) >>> 1;
            if (history.get(m).t <= t) {
                ans = m;
                lo = m + 1;
            } else hi = m - 1;
        }
        return history.get(ans).v;
    }

    public static synchronized double deltaSince(long t) {
        if (Double.isNaN(current)) return 0;
        double base = valueAt(t);
        return Double.isNaN(base) ? 0 : current - base;
    }

    public static synchronized double pct24h() {
        if (Double.isNaN(current)) return 0;
        double base = valueAt(System.currentTimeMillis() - 86_400_000L);
        if (Double.isNaN(base) || base == 0) return 0;
        return (current - base) / Math.abs(base) * 100.0;
    }

    public static synchronized double today() {
        long start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return deltaSince(start);
    }

    public static synchronized double lastHour() {
        return deltaSince(System.currentTimeMillis() - 3_600_000L);
    }

    public static synchronized double session() {
        if (Double.isNaN(current) || Double.isNaN(sessionBase)) return 0;
        return current - sessionBase;
    }

    public static synchronized List<Point> range(long fromMs) {
        List<Point> out = new ArrayList<>();
        for (Point p : history) if (p.t >= fromMs) out.add(p);
        if (!history.isEmpty() && (out.isEmpty() || out.get(0).t > fromMs)) {
            // carry the value that was active at the start of the window so the line doesn't begin late
            Point first = new Point(fromMs, valueAt(fromMs));
            if (fromMs >= history.get(0).t) out.add(0, first);
        }
        if (!out.isEmpty()) out.add(new Point(System.currentTimeMillis(), current));
        return out;
    }

    // ---- formatting ----

    public static String money(double v) {
        String s = String.format("%,.0f", Math.abs(v));
        return (v < 0 ? "-$" : "$") + s;
    }

    public static String signed(double v) {
        return (v >= 0 ? "+" : "-") + "$" + String.format("%,.0f", Math.abs(v));
    }

    public static String compact(double v) {
        double a = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (a >= 1_000_000_000) return sign + "$" + String.format("%.1fB", a / 1_000_000_000);
        if (a >= 1_000_000) return sign + "$" + String.format("%.1fM", a / 1_000_000);
        if (a >= 1_000) return sign + "$" + String.format("%.1fK", a / 1_000);
        return sign + "$" + String.format("%.0f", a);
    }
}
