package dev.packtoggles;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;

/** Decides when the bot has something new to post. Plain Java, no Minecraft classes. */
final class Alerts {
    /** Money changes are gathered so there is at most one message a minute. */
    static final long MONEY_GAP_MS = 60_000L;

    private String server;
    private double base = Double.NaN;
    private long lastMoney = Long.MIN_VALUE / 2;
    private long nextSummary;
    private int summaryMinutes;
    private final LinkedHashSet<String> seen = new LinkedHashSet<>();
    private final Map<String, Boolean> goals = new HashMap<>();

    /** The change to report since the last report, or NaN when there is nothing to say yet. */
    double money(String server, double current, double min, long now) {
        if (Double.isNaN(base) || !Objects.equals(server, this.server)) {
            this.server = server;
            base = current;
            return Double.NaN;
        }
        double diff = current - base;
        if (Math.abs(diff) < Math.max(1, min) || now - lastMoney < MONEY_GAP_MS) return Double.NaN;
        base = current;
        lastMoney = now;
        return diff;
    }

    /** True once every {@code minutes}; the first one is a full period after switching it on. */
    boolean summaryDue(int minutes, long now) {
        if (minutes != summaryMinutes) {
            summaryMinutes = minutes;
            nextSummary = now + minutes * 60_000L;
            return false;
        }
        if (minutes <= 0 || now < nextSummary) return false;
        nextSummary = now + minutes * 60_000L;
        return true;
    }

    /** True the first time a key is seen (remembers the last 500). */
    boolean fresh(String key) {
        if (!seen.add(key)) return false;
        if (seen.size() > 500) seen.remove(seen.iterator().next());
        return true;
    }

    /** True only when a goal goes from unfinished to finished while we are watching. */
    boolean reached(String key, boolean done) {
        Boolean before = goals.put(key, done);
        return done && before != null && !before;
    }

    /** Names come from the server, so stop them turning into Discord formatting. */
    static String safe(String s) {
        return s.replaceAll("\u00a7.", "").replaceAll("([*_`~|>\\[\\]\\\\])", "\\\\$1").trim();
    }
}
