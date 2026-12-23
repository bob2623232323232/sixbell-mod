package dev.esscodes;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_465;
import net.minecraft.class_7923;
import net.minecraft.class_9290;
import net.minecraft.class_9334;

/**
 * Reads every listing visible in the /ah menu (any container whose title contains Config.ahTitle)
 * and keeps a price history per item. Flip through pages and everything you see gets recorded.
 */
public final class AuctionTracker {
    public static final class Sale {
        public double price;
        public String seller = "?";
        public String expires = "";
        public long t;
    }

    public static final class Item {
        public String name;
        /** Registry id of the item (e.g. minecraft:diamond_sword), saved so the icon survives a restart. */
        public String id;
        public List<Sale> seen = new ArrayList<>();
    }

    public record Stats(String name, int seen, double typical, double low, double high, double trendPct,
                        double cheapestNow, int upNow, long lastSeen) {}

    /** The same seller + price within this window counts as the same listing. */
    private static final long DEDUPE_MS = 6 * 3_600_000L;
    /** A listing counts as "up now" if it was on screen this recently. */
    private static final long LIVE_MS = 10 * 60_000L;
    private static final int MAX_PER_ITEM = 400;

    private static Map<String, Item> items = new LinkedHashMap<>();
    private static final Map<String, List<Sale>> live = new HashMap<>();
    private static final Map<String, class_1799> icons = new HashMap<>();
    private static int ticks;
    private static boolean dirty;
    private static long lastSave;
    public static volatile String status = "Open /ah to start scanning";

    private AuctionTracker() {}

    public static void load() {
        Type type = new TypeToken<LinkedHashMap<String, Item>>() {}.getType();
        items = Store.load(Store.srv("auctions.json"), type, new LinkedHashMap<>());
    }

    public static void save() {
        Store.save(Store.srv("auctions.json"), items);
        dirty = false;
        lastSave = System.currentTimeMillis();
    }

    public static int count() {
        return items.size();
    }

    /** How many items have no listing from {@code cutoff} onwards (a rewind to then would remove them). */
    public static int cutBefore(long cutoff) {
        int n = 0;
        for (Item it : items.values()) {
            boolean any = false;
            for (Sale s : it.seen) if (s.t >= cutoff) { any = true; break; }
            if (!any) n++;
        }
        return n;
    }

    /** Drops every recorded listing from before {@code cutoff}, and the items left with none. Returns how many items went. */
    public static int trimBefore(long cutoff) {
        int gone = 0;
        for (java.util.Iterator<Item> i = items.values().iterator(); i.hasNext(); ) {
            Item it = i.next();
            it.seen.removeIf(s -> s.t < cutoff);
            if (it.seen.isEmpty()) {
                i.remove();
                live.remove(it.name);
                gone++;
            }
        }
        dirty = true;
        return gone;
    }

    public static void clear() {
        items.clear();
        live.clear();
        save();
        status = "History cleared";
    }

    public static void tick(class_310 mc) {
        long now = System.currentTimeMillis();
        if (dirty && now - lastSave > 30_000) save();
        if (mc.field_1724 == null || !(mc.field_1755 instanceof class_465<?> s)) return;
        if (!isAuction(s)) return;
        if (++ticks % 5 != 0) return;
        scan(s.method_17577(), now);
    }

    private static void scan(class_1703 menu, long now) {
        Config c = Config.get();
        Pattern pp, sp, tp;
        try {
            pp = Pattern.compile(c.ahPriceRegex);
            sp = Pattern.compile(c.ahSellerRegex);
            tp = Pattern.compile(c.ahTimeRegex);
        } catch (Exception e) {
            status = "Bad auction regex in Settings";
            return;
        }
        int found = 0;
        for (class_1735 slot : menu.field_7761) {
            if (slot.field_7871 instanceof class_1661) continue; // skip the player's own inventory
            class_1799 st = slot.method_7677();
            if (st.method_7960()) continue;
            double price = -1;
            String seller = "?", exp = "";
            for (String line : lore(st)) {
                if (price < 0) {
                    Matcher m = pp.matcher(line);
                    if (m.find()) price = parse(m.group(1));
                }
                if (seller.equals("?")) {
                    Matcher m = sp.matcher(line);
                    if (m.find()) seller = m.group(1);
                }
                if (exp.isEmpty()) {
                    Matcher m = tp.matcher(line);
                    if (m.find()) exp = m.group(1).trim();
                }
            }
            if (price <= 0) continue;
            String name = clean(st.method_7964().getString());
            if (name.isEmpty()) continue;
            icons.put(name, st.method_46651(1));
            record(name, class_7923.field_41178.method_10221(st.method_7909()).toString(), price, seller, exp, now);
            found++;
        }
        status = found > 0 ? "Scanned " + found + " listings on this page" : "In /ah but no prices found - check the price regex";
    }

    private static void record(String name, String id, double price, String seller, String exp, long now) {
        Item it = items.computeIfAbsent(name, k -> {
            Item n = new Item();
            n.name = k;
            return n;
        });
        if (id != null && !id.equals(it.id)) {
            it.id = id;
            dirty = true;
        }
        boolean dup = false;
        for (int i = it.seen.size() - 1; i >= 0; i--) {
            Sale s = it.seen.get(i);
            if (now - s.t > DEDUPE_MS) break;
            if (s.price == price && s.seller.equalsIgnoreCase(seller)) {
                dup = true;
                break;
            }
        }
        if (!dup) {
            Sale s = new Sale();
            s.price = price;
            s.seller = seller;
            s.expires = exp;
            s.t = now;
            it.seen.add(s);
            if (it.seen.size() > MAX_PER_ITEM) it.seen.remove(0);
            dirty = true;
        }
        List<Sale> l = live.computeIfAbsent(name, k -> new ArrayList<>());
        Sale hit = null;
        for (Sale s : l) if (s.price == price && s.seller.equalsIgnoreCase(seller)) hit = s;
        if (hit == null) {
            hit = new Sale();
            hit.price = price;
            hit.seller = seller;
            l.add(hit);
        }
        hit.expires = exp;
        hit.t = now;
    }

    private static List<String> lore(class_1799 st) {
        List<String> out = new ArrayList<>();
        class_9290 l = st.method_58694(class_9334.field_49632);
        if (l != null) for (class_2561 c : l.comp_2400()) out.add(c.getString());
        return out;
    }

    private static String clean(String s) {
        return s.replaceAll("\u00a7.", "").trim();
    }

    static double parse(String s) {
        return BalParser.amount(s);
    }

    private static int autoSync = -1;
    private static boolean autoResult;
    private static long autoAt;

    /** True for the /ah menu: the title contains any of the comma-separated words in ahTitle, or (auto-detect) the items look like listings. */
    public static boolean isAuction(class_465<?> s) {
        Config c = Config.get();
        String title = s.method_25440().getString().toLowerCase(Locale.ROOT);
        for (String w : c.ahTitle.toLowerCase(Locale.ROOT).split(",")) {
            w = w.trim();
            if (!w.isEmpty() && title.contains(w)) return true;
        }
        if (!c.ahAutoDetect) return false;
        long now = System.currentTimeMillis();
        int sync = s.method_17577().field_7763;
        if (sync == autoSync && now - autoAt < 500) return autoResult;
        autoSync = sync;
        autoAt = now;
        autoResult = looksLikeListings(s.method_17577(), c);
        return autoResult;
    }

    /** At least two non-inventory items with a price line AND a seller line in their lore. Needs both so ordinary shops don't match. */
    private static boolean looksLikeListings(class_1703 menu, Config c) {
        Pattern pp, sp;
        try {
            pp = Pattern.compile(c.ahPriceRegex);
            sp = Pattern.compile(c.ahSellerRegex);
        } catch (Exception e) {
            return false;
        }
        int hits = 0;
        for (class_1735 slot : menu.field_7761) {
            if (slot.field_7871 instanceof class_1661) continue;
            class_1799 st = slot.method_7677();
            if (st.method_7960()) continue;
            boolean price = false, seller = false;
            for (String line : lore(st)) {
                if (!price && pp.matcher(line).find()) price = true;
                if (!seller && sp.matcher(line).find()) seller = true;
            }
            if (price && seller && ++hits >= 2) return true;
        }
        return false;
    }

    private static String pKey;
    private static Pattern pCache;
    private static final Map<String, Double> typical = new HashMap<>();
    private static long typicalAt;

    /** How far this listing's price is from the item's typical price, in %. Negative = cheaper. NaN if unknown. */
    public static double dealPct(class_1799 st) {
        String rx = Config.get().ahPriceRegex;
        if (!rx.equals(pKey)) {
            pKey = rx;
            try {
                pCache = Pattern.compile(rx);
            } catch (Exception e) {
                pCache = null;
            }
        }
        if (pCache == null) return Double.NaN;
        double price = -1;
        for (String line : lore(st)) {
            Matcher m = pCache.matcher(line);
            if (m.find()) {
                price = parse(m.group(1));
                break;
            }
        }
        if (price <= 0) return Double.NaN;
        long now = System.currentTimeMillis();
        if (now - typicalAt > 2000) {
            typicalAt = now;
            typical.clear();
            for (Item it : items.values()) {
                if (it.seen.size() < 3) continue;
                double[] p = new double[it.seen.size()];
                for (int i = 0; i < p.length; i++) p[i] = it.seen.get(i).price;
                typical.put(it.name, median(p));
            }
        }
        Double t = typical.get(clean(st.method_7964().getString()));
        if (t == null || t <= 0) return Double.NaN;
        return (price - t) / t * 100;
    }

    private static final Map<String, Double> worthCache = new HashMap<>();
    private static long worthAt;

    /** Median of every price recorded for this item name (one sighting is enough). NaN if it was never seen in /ah. */
    public static double worth(class_1799 st) {
        long now = System.currentTimeMillis();
        if (now - worthAt > 2000) {
            worthAt = now;
            worthCache.clear();
            for (Item it : items.values()) {
                if (it.seen.isEmpty()) continue;
                double[] p = new double[it.seen.size()];
                for (int i = 0; i < p.length; i++) p[i] = it.seen.get(i).price;
                worthCache.put(it.name, median(p));
            }
        }
        Double v = worthCache.get(clean(st.method_7964().getString()));
        return v == null ? Double.NaN : v;
    }

    // ------------------------------------------------------------------ queries for the UI

    /**
     * The item's icon: the real stack if it was seen this session, otherwise rebuilt from the saved item id. Rows saved by an
     * older version have no id, so the item is guessed from its name ("Netherite Chestplate" -> netherite_chestplate,
     * "Splash Potion of Swiftness" -> splash_potion). Custom items nobody can guess get a paper icon so no row is ever blank.
     */
    public static class_1799 icon(String name) {
        class_1799 st = icons.get(name);
        if (st != null) return st;
        Item it = items.get(name);
        net.minecraft.class_1792 found = null;
        if (it != null && it.id != null) found = lookup(it.id);
        if (found == null) found = guess(name);
        if (found == null) found = net.minecraft.class_1802.field_8407;
        st = new class_1799(found);
        icons.put(name, st);
        return st;
    }

    private static net.minecraft.class_1792 lookup(String id) {
        class_2960 key = class_2960.method_12829(id);
        if (key == null) return null;
        var o = class_7923.field_41178.method_17966(key);
        return o.isPresent() && o.get() != net.minecraft.class_1802.field_8162 ? o.get() : null;
    }

    private static net.minecraft.class_1792 guess(String name) {
        String n = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", "").trim();
        if (n.isEmpty()) return null;
        String[] tries = {n.replace(' ', '_'), n.replaceAll(" of .*$", "").replace(' ', '_')};
        for (String t : tries) {
            var f = lookup("minecraft:" + t);
            if (f != null) return f;
        }
        return null;
    }

    public static List<Sale> sales(String name) {
        Item it = items.get(name);
        return it == null ? List.of() : new ArrayList<>(it.seen);
    }

    /** Listings on screen in the last 10 minutes, cheapest first. */
    public static List<Sale> liveList(String name) {
        List<Sale> l = live.get(name);
        if (l == null) return List.of();
        long now = System.currentTimeMillis();
        l.removeIf(s -> now - s.t > LIVE_MS);
        List<Sale> out = new ArrayList<>(l);
        out.sort(Comparator.comparingDouble(s -> s.price));
        return out;
    }

    public static Stats stats(String name) {
        Item it = items.get(name);
        if (it == null || it.seen.isEmpty()) return null;
        List<Sale> s = it.seen;
        double[] p = new double[s.size()];
        double low = Double.MAX_VALUE, high = 0;
        for (int i = 0; i < p.length; i++) {
            p[i] = s.get(i).price;
            low = Math.min(low, p[i]);
            high = Math.max(high, p[i]);
        }
        double trend = Double.NaN;
        if (p.length >= 4) {
            int half = p.length / 2;
            double old = median(Arrays.copyOfRange(p, 0, half));
            double neu = median(Arrays.copyOfRange(p, half, p.length));
            if (old > 0) trend = (neu - old) / old * 100;
        }
        List<Sale> lv = liveList(name);
        return new Stats(name, p.length, median(p), low, high, trend,
                lv.isEmpty() ? -1 : lv.get(0).price, lv.size(), s.get(s.size() - 1).t);
    }

    /** sort: 0 popular, 1 cheapest, 2 priciest, 3 rising, 4 newest. */
    public static List<Stats> list(String search, int sort, boolean watchOnly) {
        String q = search == null ? "" : search.toLowerCase(Locale.ROOT).trim();
        Set<String> watch = new HashSet<>(Config.get().watchlist);
        List<Stats> out = new ArrayList<>();
        for (Item it : items.values()) {
            if (watchOnly && !watch.contains(it.name)) continue;
            if (!q.isEmpty() && !it.name.toLowerCase(Locale.ROOT).contains(q) && !sellerMatch(it, q)) continue;
            Stats st = stats(it.name);
            if (st != null) out.add(st);
        }
        Comparator<Stats> cmp = switch (sort) {
            case 1 -> Comparator.comparingDouble(Stats::typical);
            case 2 -> Comparator.comparingDouble(Stats::typical).reversed();
            case 3 -> Comparator.comparingDouble((Stats x) -> Double.isNaN(x.trendPct()) ? -1e9 : x.trendPct()).reversed();
            case 4 -> Comparator.comparingLong(Stats::lastSeen).reversed();
            default -> Comparator.comparingInt(Stats::seen).reversed();
        };
        out.sort(cmp);
        return out;
    }

    private static boolean sellerMatch(Item it, String q) {
        for (Sale s : it.seen) if (s.seller.toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    public record Deal(String name, String seller, double price, double typical, int pct) {}

    /** Listings seen in the last 10 minutes that are at least {@code minPct}% under the item's usual price, best first. */
    public static List<Deal> deals(int minPct) {
        List<Deal> out = new ArrayList<>();
        for (Item it : items.values()) {
            if (it.seen.size() < 3 || !live.containsKey(it.name)) continue;
            List<Sale> now = liveList(it.name);
            if (now.isEmpty()) continue;
            double[] p = new double[it.seen.size()];
            for (int i = 0; i < p.length; i++) p[i] = it.seen.get(i).price;
            double usual = median(p);
            for (Sale s : now) {
                int under = (int) Math.round((usual - s.price) / usual * 100);
                if (under >= Math.max(1, minPct)) out.add(new Deal(it.name, s.seller, s.price, usual, under));
            }
        }
        out.sort(Comparator.comparingInt(Deal::pct).reversed());
        return out;
    }

    /** The recorded item a search means: the exact name, else the most seen name containing it. null if none. */
    public static String find(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return null;
        Item best = null;
        for (Item it : items.values()) {
            String n = it.name.toLowerCase(Locale.ROOT);
            if (n.equals(q)) return it.name;
            if (n.contains(q) && (best == null || it.seen.size() > best.seen.size())) best = it;
        }
        return best == null ? null : best.name;
    }

    public static boolean watching(String name) {
        return Config.get().watchlist.contains(name);
    }

    public static void toggleWatch(String name) {
        List<String> w = Config.get().watchlist;
        if (!w.remove(name)) w.add(name);
        Config.save();
    }

    private static double median(double[] v) {
        if (v.length == 0) return 0;
        double[] c = v.clone();
        Arrays.sort(c);
        int m = c.length / 2;
        return c.length % 2 == 1 ? c[m] : (c[m - 1] + c[m]) / 2;
    }
}
