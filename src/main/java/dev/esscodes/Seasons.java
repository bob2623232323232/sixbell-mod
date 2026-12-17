package dev.esscodes;

import com.google.gson.reflect.TypeToken;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Seasons for the server you are on. Ending a season archives its balance, auction, team and combo data (always all four) into
 * servers/&lt;server&gt;/seasons/season-N/ and starts the next season with clean trackers. Old seasons can be browsed afterwards.
 * Your teammate list is kept (it is not season data).
 */
public final class Seasons {
    /** One finished season. */
    public record Past(int number, String name, long start, long end, boolean hasBalance,
                       double startBalance, double endBalance, double peak, int points, int auctions) {}

    /** The season that is running now. */
    public record Current(int number, String name, long start) {}

    private static final String[] FILES = {"balance.json", "auctions.json", "team.json", "combo.json"};

    private static final class Meta {
        int number = 1;
        String name = "";
        long start = 0;
    }

    private static final class Summary {
        int number;
        String name;
        long start, end;
        boolean hasBalance;
        double startBalance, endBalance, peak;
        int points, auctions;
    }

    /** What a reset wipes (bit flags). */
    public static final int BALANCE = 1, AUCTIONS = 2, TEAM = 4, COMBO = 8, GOALS = 16, ROSTER = 32;
    public static final int DEFAULT_MASK = BALANCE | AUCTIONS | TEAM | COMBO;

    private Seasons() {}

    private static void saveAll() {
        BalanceTracker.save();
        AuctionTracker.save();
        TeamTracker.save();
        ComboTracker.save();
    }

    /** Deletes the chosen data of the server you are on and reloads the trackers so they start empty. */
    private static void wipe(int mask) throws java.io.IOException {
        Path base = Store.dir();
        if ((mask & BALANCE) != 0) Files.deleteIfExists(base.resolve(Store.srv("balance.json")));
        if ((mask & AUCTIONS) != 0) Files.deleteIfExists(base.resolve(Store.srv("auctions.json")));
        if ((mask & TEAM) != 0) Files.deleteIfExists(base.resolve(Store.srv("team.json")));
        if ((mask & COMBO) != 0) Files.deleteIfExists(base.resolve(Store.srv("combo.json")));
        if ((mask & ROSTER) != 0) Files.deleteIfExists(base.resolve(Store.srv("teammates.json")));
        if ((mask & BALANCE) != 0) BalanceTracker.load();
        if ((mask & AUCTIONS) != 0) AuctionTracker.load();
        if ((mask & (TEAM | ROSTER)) != 0) TeamTracker.load();
        if ((mask & COMBO) != 0) ComboTracker.load();
        if ((mask & GOALS) != 0) for (dev.packtoggles.Goals.Goal g : dev.packtoggles.Goals.all()) dev.packtoggles.Goals.reset(g);
        MoneyFiles.touch();
    }

    /** Wipes the chosen data without archiving it or changing the season. Returns an error message or null. */
    public static synchronized String reset(int mask) {
        if (Store.serverKey == null) return "Join a server first";
        if (mask == 0) return "Pick something to reset first";
        try {
            saveAll();
            wipe(mask);
            return null;
        } catch (Exception e) {
            return "Could not reset: " + e.getMessage();
        }
    }

    private static Meta meta() {
        Meta m = Store.load(Store.srv("season.json"), new TypeToken<Meta>() {}.getType(), new Meta());
        if (m.number < 1) m.number = 1;
        if (m.name == null) m.name = "";
        if (m.start <= 0) { // first time: the season began with your first saved balance reading, or now
            List<BalanceTracker.Point> h = BalanceTracker.snapshot();
            m.start = h.isEmpty() ? System.currentTimeMillis() : h.get(0).t;
        }
        return m;
    }

    /** The running season of the server you are on, or null if you have not joined a server yet. */
    public static Current current() {
        if (Store.serverKey == null) return null;
        Meta m = meta();
        return new Current(m.number, m.name.isEmpty() ? "Season " + m.number : m.name, m.start);
    }

    /** Ends the running season: archive everything, then start the next one with the given name (may be empty). Returns an error message or null. */
    public static synchronized String endSeason(String nextName, int mask) {
        if (Store.serverKey == null) return "Join a server first";
        try {
            saveAll();

            Meta m = meta();
            long now = System.currentTimeMillis();
            List<BalanceTracker.Point> h = BalanceTracker.snapshot();

            Summary s = new Summary();
            s.number = m.number;
            s.name = m.name.isEmpty() ? "Season " + m.number : m.name;
            s.start = m.start;
            s.end = now;
            s.points = h.size();
            s.auctions = AuctionTracker.count();
            if (!h.isEmpty()) {
                s.hasBalance = true;
                s.startBalance = h.get(0).v;
                s.endBalance = h.get(h.size() - 1).v;
                s.peak = Double.NEGATIVE_INFINITY;
                for (BalanceTracker.Point p : h) s.peak = Math.max(s.peak, p.v);
            }

            Path base = Store.dir();
            Path dest = base.resolve(Store.srv("seasons/season-" + m.number));
            Files.createDirectories(dest);
            for (String f : FILES) {
                Path src = base.resolve(Store.srv(f));
                if (Files.exists(src)) Files.copy(src, dest.resolve(f), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.writeString(dest.resolve("summary.json"), Store.GSON.toJson(s));

            // the archive is safe: wipe what was chosen and start fresh
            Meta next = new Meta();
            next.number = m.number + 1;
            next.name = nextName == null ? "" : nextName.trim();
            next.start = now;
            Store.save(Store.srv("season.json"), next);

            wipe(mask);
            return null;
        } catch (Exception e) {
            return "Could not end the season: " + e.getMessage();
        }
    }

    /** Finished seasons of the server you are on, newest first. */
    public static List<Past> past() {
        List<Past> out = new ArrayList<>();
        if (Store.serverKey == null) return out;
        try {
            Path dir = Store.dir().resolve(Store.srv("seasons"));
            if (!Files.isDirectory(dir)) return out;
            try (Stream<Path> st = Files.list(dir)) {
                for (Path d : (Iterable<Path>) st.filter(Files::isDirectory)::iterator) {
                    try {
                        Summary s = Store.GSON.fromJson(Files.readString(d.resolve("summary.json")), Summary.class);
                        if (s != null) out.add(new Past(s.number, s.name == null ? "Season " + s.number : s.name, s.start, s.end,
                                s.hasBalance, s.startBalance, s.endBalance, s.peak, s.points, s.auctions));
                    } catch (Exception ignored) { }
                }
            }
        } catch (Exception ignored) { }
        out.sort(Comparator.comparingInt(Past::number).reversed());
        return out;
    }
}
