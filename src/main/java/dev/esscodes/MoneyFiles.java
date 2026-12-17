package dev.esscodes;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Keeps a readable "money" folder in the game folder (next to mods/ and config/):
 * <pre>
 * money/all-servers.txt          one line per server with its balance
 * money/&lt;server&gt;.txt             every money stat for that server (balance, today, peak, gained / spent, team, goals ...)
 * money/&lt;server&gt;-history.csv     every balance reading (time, balance) so you can open it in Excel
 * </pre>
 * Rewritten at most every 30 seconds while the balance changes, when you switch server and when the game closes.
 * Switch it off in Settings &gt; Money &gt; "Save money files".
 */
public final class MoneyFiles {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "esscodes-money-files");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean dirty;
    private static long lastWrite;

    private MoneyFiles() {}

    /** The folder the files are written to, e.g. .minecraft/money. */
    public static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("money");
    }

    /** Something changed (a new balance, a new server): the files are rewritten soon. */
    public static void touch() {
        dirty = true;
    }

    /** Call every client tick. */
    public static void tick() {
        if (!dirty) return;
        long now = System.currentTimeMillis();
        if (now - lastWrite < 30_000) return;
        if (!Config.get().moneyFiles) {
            dirty = false;
            return;
        }
        dirty = false;
        lastWrite = now;
        final String[] files = build();
        if (files != null) IO.execute(() -> write(files));
    }

    /** Writes right now and waits for it. For switching servers and closing the game. */
    public static void writeNow() {
        try {
            if (!Config.get().moneyFiles) return;
            String[] files = build();
            if (files == null) return;
            dirty = false;
            lastWrite = System.currentTimeMillis();
            IO.submit(() -> write(files)).get(5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
    }

    private static String safe(String s) {
        return s == null ? "unknown" : s.replaceAll("[^A-Za-z0-9._-]+", "_");
    }

    /** {name-of-stats-file, stats, name-of-csv, csv, all-servers text}. Built on the game thread so the data cannot change under it. */
    private static String[] build() {
        try {
            String key = safe(Store.serverKey);
            List<BalanceTracker.Point> pts = BalanceTracker.snapshot();
            if (pts.isEmpty() && !BalanceTracker.hasData()) return null; // nothing read on this server yet
            return new String[]{key + ".txt", stats(key, pts), key + "-history.csv", csv(pts), allServers()};
        } catch (Exception e) {
            return null;
        }
    }

    private static void write(String[] f) {
        try {
            Path dir = folder();
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(f[0]), f[1], StandardCharsets.UTF_8);
            Files.writeString(dir.resolve(f[2]), f[3], StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("all-servers.txt"), f[4], StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static String csv(List<BalanceTracker.Point> pts) {
        StringBuilder sb = new StringBuilder("time,balance\n");
        for (BalanceTracker.Point p : pts) sb.append(TIME.format(Instant.ofEpochMilli(p.t))).append(',').append((long) p.v).append('\n');
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, String value) {
        sb.append(String.format(Locale.ROOT, "%-24s %s%n", label, value));
    }

    private static String stats(String key, List<BalanceTracker.Point> pts) {
        StringBuilder sb = new StringBuilder();
        long now = System.currentTimeMillis();
        sb.append("MONEY STATS - ").append(key).append('\n');
        sb.append("Updated ").append(TIME.format(Instant.ofEpochMilli(now))).append("\n\n");

        sb.append("BALANCE\n");
        boolean has = BalanceTracker.hasData();
        double cur = has ? BalanceTracker.current() : 0;
        line(sb, "Current balance", has ? BalanceTracker.money(cur) + "  (" + BalanceTracker.compact(cur) + ")" : "unknown");
        line(sb, "This session", BalanceTracker.signed(BalanceTracker.session()));
        line(sb, "Last hour", BalanceTracker.signed(BalanceTracker.lastHour()));
        line(sb, "Today", BalanceTracker.signed(BalanceTracker.today()));
        line(sb, "Last 24 hours", String.format(Locale.ROOT, "%s  (%+.1f%%)", BalanceTracker.signed(BalanceTracker.deltaSince(now - 86_400_000L)), BalanceTracker.pct24h()));
        line(sb, "Last 7 days", BalanceTracker.signed(BalanceTracker.deltaSince(now - 7 * 86_400_000L)));
        line(sb, "Last 30 days", BalanceTracker.signed(BalanceTracker.deltaSince(now - 30 * 86_400_000L)));

        sb.append("\nALL TIME (since tracking started)\n");
        if (pts.isEmpty()) {
            line(sb, "Readings", "0");
        } else {
            BalanceTracker.Point first = pts.get(0), peak = first, low = first;
            double gained = 0, spent = 0, bigUp = 0, bigDown = 0;
            long bigUpT = 0, bigDownT = 0;
            for (int i = 0; i < pts.size(); i++) {
                BalanceTracker.Point p = pts.get(i);
                if (p.v > peak.v) peak = p;
                if (p.v < low.v) low = p;
                if (i == 0) continue;
                double d = p.v - pts.get(i - 1).v;
                if (d > 0) {
                    gained += d;
                    if (d > bigUp) { bigUp = d; bigUpT = p.t; }
                } else if (d < 0) {
                    spent += -d;
                    if (-d > bigDown) { bigDown = -d; bigDownT = p.t; }
                }
            }
            double hours = Math.max(0, (now - first.t) / 3_600_000.0);
            line(sb, "Readings", String.valueOf(pts.size()));
            line(sb, "Tracking since", TIME.format(Instant.ofEpochMilli(first.t)) + "  (" + span(now - first.t) + ")");
            line(sb, "First balance", BalanceTracker.money(first.v));
            line(sb, "Net change", BalanceTracker.signed(cur - first.v));
            line(sb, "Total gained", BalanceTracker.signed(gained));
            line(sb, "Total spent", "-" + BalanceTracker.money(spent));
            if (hours >= 1) line(sb, "Average per hour", BalanceTracker.signed((cur - first.v) / hours));
            line(sb, "Highest balance", BalanceTracker.money(peak.v) + "  on " + TIME.format(Instant.ofEpochMilli(peak.t)));
            line(sb, "Lowest balance", BalanceTracker.money(low.v) + "  on " + TIME.format(Instant.ofEpochMilli(low.t)));
            if (bigUp > 0) line(sb, "Biggest gain at once", BalanceTracker.signed(bigUp) + "  on " + TIME.format(Instant.ofEpochMilli(bigUpT)));
            if (bigDown > 0) line(sb, "Biggest spend at once", "-" + BalanceTracker.money(bigDown) + "  on " + TIME.format(Instant.ofEpochMilli(bigDownT)));
        }

        List<String> team = TeamTracker.members();
        sb.append("\nTEAM (").append(key).append(")\n");
        if (team.isEmpty()) {
            sb.append("No teammates added on this server.\n");
        } else {
            double total = Config.get().teamIncludeMe && has ? cur : 0;
            if (Config.get().teamIncludeMe) line(sb, "You", has ? BalanceTracker.money(cur) : "unknown");
            for (String n : team) {
                boolean k = TeamTracker.has(n);
                line(sb, n, k ? BalanceTracker.money(TeamTracker.current(n)) : "waiting...");
                if (k) total += TeamTracker.current(n);
            }
            line(sb, "Team total", BalanceTracker.money(total));
        }

        sb.append("\nGOALS\n");
        List<dev.packtoggles.Goals.Goal> goals = dev.packtoggles.Goals.all();
        boolean any = false;
        for (dev.packtoggles.Goals.Goal g : goals) {
            if (g.money && g.server != null && !g.server.equals(key)) continue; // a money goal of another server
            any = true;
            String a = g.money ? BalanceTracker.money(g.current) : String.valueOf(g.current);
            String b = g.money ? BalanceTracker.money(g.target) : String.valueOf(g.target);
            line(sb, g.name, a + " / " + b + "  (" + Math.round(g.frac() * 100) + "%)" + (g.done() ? "  DONE" : ""));
        }
        if (!any) sb.append("No goals.\n");

        sb.append("\nOTHER\n");
        line(sb, "Auction items tracked", String.valueOf(AuctionTracker.count()));
        sb.append("\nFull balance history: ").append(key).append("-history.csv\n");
        return sb.toString();
    }

    private static String allServers() {
        StringBuilder sb = new StringBuilder("MONEY - ALL SERVERS\nUpdated ").append(TIME.format(Instant.now())).append("\n\n");
        List<ServerData.Info> all = ServerData.list();
        for (ServerData.Info in : all) {
            boolean here = in.key().equals(Store.serverKey); // the file on disk can be a minute old: use the live numbers
            boolean has = here ? BalanceTracker.hasData() : in.hasBalance();
            double v = here ? BalanceTracker.current() : in.balance();
            int n = here ? BalanceTracker.points() : in.points();
            sb.append(String.format(Locale.ROOT, "%-34s %-18s %d readings%s%n", in.key(), has ? BalanceTracker.money(v) : "no balance yet", n, here ? "  (you are here)" : ""));
        }
        if (all.isEmpty()) sb.append("No servers saved yet.\n");
        return sb.toString();
    }

    private static String span(long ms) {
        long m = Math.max(0, ms) / 60_000;
        if (m < 60) return m + " min";
        long h = m / 60;
        if (h < 48) return h + " h";
        return (h / 24) + " days";
    }
}
