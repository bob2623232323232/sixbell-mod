package dev.esscodes;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.*;
import net.minecraft.class_310;

/** Sends "/bal <name>" for each teammate in turn, reads the reply and keeps their balance history. */
public final class TeamTracker {
    public static final class P {
        public long t;
        public double v;

        public P() {}

        P(long t, double v) {
            this.t = t;
            this.v = v;
        }
    }

    private static Map<String, List<P>> hist = new HashMap<>();
    /** The teammates of the server you are on. Every server has its own list (servers/<address>/teammates.json). */
    private static List<String> members = new ArrayList<>();
    /** Teammates already answered since joining this server (Once mode). */
    private static final Set<String> checked = new HashSet<>();
    private static String pending;
    private static long pendingAt, nextAt, lastSave;
    private static boolean dirty;
    private static int cursor;
    private static Object lastConn;
    private static int misses;
    /** True once this server proved it has no team balance command. Cleared when you join another server or press refresh. */
    private static boolean off;
    public static volatile String status = "Add a teammate to start";

    private TeamTracker() {}

    public static void load() {
        Type type = new TypeToken<HashMap<String, List<P>>>() {}.getType();
        hist = Store.load(Store.srv("team.json"), type, new HashMap<>());
        Type lt = new TypeToken<ArrayList<String>>() {}.getType();
        boolean had = Store.exists(Store.srv("teammates.json"));
        members = new ArrayList<>(Store.<List<String>>load(Store.srv("teammates.json"), lt, new ArrayList<String>()));
        Config c = Config.get();
        // Old versions had one team for every server. The first server you join afterwards inherits it, once.
        if (!had && Store.serverKey != null && !c.teammates.isEmpty()) {
            for (String n : c.teammates) members.add(n);
            c.teammates.clear();
            Config.save();
            Store.save(Store.srv("teammates.json"), members);
        }
        checked.clear();
        pending = null;
        cursor = 0;
    }

    public static void save() {
        Store.save(Store.srv("team.json"), hist);
        Store.save(Store.srv("teammates.json"), members);
    }

    /** Teammate readings a rewind to {@code cutoff} would remove (each teammate keeps their last reading from before it as a baseline). */
    public static int cutBefore(long cutoff) {
        int n = 0;
        for (List<P> l : hist.values()) n += l.size() - keptSince(l, cutoff).size();
        return n;
    }

    /** All saved teammate readings. */
    public static int points() {
        int n = 0;
        for (List<P> l : hist.values()) n += l.size();
        return n;
    }

    private static List<P> keptSince(List<P> l, long cutoff) {
        int base = -1;
        for (int i = 0; i < l.size(); i++) if (l.get(i).t < cutoff) base = i;
        List<P> out = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) if (l.get(i).t >= cutoff || i == base) out.add(l.get(i));
        return out;
    }

    /** Removes teammate readings from before {@code cutoff}. Returns how many went. */
    public static int trimBefore(long cutoff) {
        int cut = 0;
        for (Map.Entry<String, List<P>> e : hist.entrySet()) {
            List<P> keep = keptSince(e.getValue(), cutoff);
            cut += e.getValue().size() - keep.size();
            e.setValue(new ArrayList<>(keep));
        }
        dirty = true;
        return cut;
    }

    private static String key(String n) {
        return n.toLowerCase(Locale.ROOT);
    }

    /** The teammates for the server you are on (a live list: add and remove through add() / remove()). */
    public static List<String> members() {
        return members;
    }

    public static void add(String name) {
        name = name == null ? "" : name.trim();
        if (!name.matches("[A-Za-z0-9_]{2,16}")) {
            status = "That isn't a valid player name";
            return;
        }
        for (String n : members()) if (n.equalsIgnoreCase(name)) return;
        members().add(name);
        Store.save(Store.srv("teammates.json"), members);
        nextAt = 0;
        status = "Added " + name;
    }

    public static void remove(String name) {
        members().removeIf(n -> n.equalsIgnoreCase(name));
        hist.remove(key(name));
        checked.remove(key(name));
        save();
    }

    public static void setEnabled(boolean on) {
        Config.get().teamEnabled = on;
        Config.save();
        if (on) {
            refreshNow();
            status = "Team updater is on";
        } else {
            pending = null;
            status = "Team updater is off";
        }
    }

    public static void refreshNow() {
        checked.clear();
        off = false;
        misses = 0;
        nextAt = 0;
    }

    public static void tick(class_310 mc) {
        long now = System.currentTimeMillis();
        if (dirty && now - lastSave > 20_000) {
            Store.saveAsync(Store.srv("team.json"), hist);
            dirty = false;
            lastSave = now;
        }
        if (mc.field_1724 == null) {
            lastConn = null;
            return;
        }
        if (!Config.get().teamEnabled) { // switched off: send nothing and stop waiting on any reply
            pending = null;
            status = "Team updater is off";
            return;
        }
        Object conn = BalanceTracker.connection(mc);
        if (conn != lastConn) { // new server: try again from scratch
            lastConn = conn;
            off = false;
            misses = 0;
            pending = null;
            checked.clear();
            nextAt = now + 6000;
        }
        // The server has no /bal at all (or we never got a reply): leave it alone.
        if (off || BalanceTracker.unavailable()) return;
        List<String> m = members();
        if (m.isEmpty()) return;
        if (pending != null && now - pendingAt > 6000) {
            status = "No reply for " + pending + " - check the command / regex";
            pending = null;
            if (++misses >= 3) {
                off = true;
                status = "Paused: this server doesn't answer /" + Config.get().teamBalCommand.replace("{name}", "<name>");
                return;
            }
        }
        if (pending != null || now < nextAt) return;
        // stay out of the way of our own /bal so the replies don't get mixed up
        if (Config.get().balMode == 0 && BalanceTracker.secondsUntilNext() <= 2) return;
        String name = null;
        for (int tries = 0; tries < m.size(); tries++) {
            String cand = m.get(Math.floorMod(cursor++, m.size()));
            if (Config.get().teamOnce && checked.contains(key(cand))) continue; // Once: everybody who already answered is skipped
            name = cand;
            break;
        }
        if (name == null) {
            status = "All teammates checked (once per join)";
            return;
        }
        String cmd = Config.get().teamBalCommand.replace("{name}", name).trim();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        BalanceTracker.sendOwn(mc, cmd);
        pending = name;
        pendingAt = now;
        nextAt = now + Math.max(5, Config.get().teamIntervalSeconds) * 1000L / m.size();
    }

    /** Returns true if the line was a teammate's balance and should be hidden. */
    public static boolean onChat(String s) {
        if (pending == null) return false;
        if (BalParser.isCombatBlock(s)) { // in combat: not a missing command, just ask again later
            pending = null;
            return Config.get().hideBalReply && !s.toLowerCase(Locale.ROOT).contains("log");
        }
        if (BalanceTracker.isUnknownCommand(s)) {
            if (BalanceTracker.playerJustSentCommand()) return false;
            pending = null;
            off = true;
            status = "Paused: this server has no team balance command";
            return true;
        }
        Config c = Config.get();
        if (c.teamRequireName && !s.toLowerCase(Locale.ROOT).contains(key(pending))) return false;
        double v = BalanceTracker.read(s, pending);
        if (Double.isNaN(v)) return false;
        List<P> h = hist.computeIfAbsent(key(pending), k -> new ArrayList<>());
        if (h.isEmpty() || h.get(h.size() - 1).v != v) h.add(new P(System.currentTimeMillis(), v));
        if (h.size() > 5000) h.remove(0);
        misses = 0;
        checked.add(key(pending));
        status = "Updated " + pending;
        pending = null;
        dirty = true;
        return c.hideBalReply;
    }

    public static boolean has(String n) {
        List<P> h = hist.get(key(n));
        return h != null && !h.isEmpty();
    }

    public static double current(String n) {
        List<P> h = hist.get(key(n));
        return h == null || h.isEmpty() ? 0 : h.get(h.size() - 1).v;
    }

    public static long firstTime(String n) {
        List<P> h = hist.get(key(n));
        return h == null || h.isEmpty() ? Long.MAX_VALUE : h.get(0).t;
    }

    /** Balance at time t, drawn as a straight line between the two readings around it. */
    public static double lerp(String n, long t) {
        List<P> h = hist.get(key(n));
        if (h == null || h.isEmpty()) return 0;
        int lo = 0, hi = h.size() - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (h.get(mid).t <= t) {
                ans = mid;
                lo = mid + 1;
            } else hi = mid - 1;
        }
        if (ans < 0) return h.get(0).v;
        if (ans >= h.size() - 1) return h.get(ans).v;
        P a = h.get(ans), b = h.get(ans + 1);
        if (b.t <= a.t) return a.v;
        return a.v + (b.v - a.v) * (double) (t - a.t) / (b.t - a.t);
    }

    /** Balance at time t (the first known value is used for times before tracking started). */
    public static double at(String n, long t) {
        List<P> h = hist.get(key(n));
        if (h == null || h.isEmpty()) return 0;
        int lo = 0, hi = h.size() - 1, ans = 0;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (h.get(mid).t <= t) {
                ans = mid;
                lo = mid + 1;
            } else hi = mid - 1;
        }
        return h.get(ans).v;
    }
}
