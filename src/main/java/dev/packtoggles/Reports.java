package dev.packtoggles;

import dev.esscodes.AuctionTracker;
import dev.esscodes.BalanceTracker;
import dev.esscodes.ServerData;
import dev.esscodes.TeamTracker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_310;

/** The text the bot sends about money and auctions, and the automatic updates. Everything here runs on the game thread. */
public final class Reports {
    private static Alerts alerts = new Alerts();
    private static int ticks;

    private Reports() {}

    private static String money(double v) { return BalanceTracker.money(v); }

    private static String ago(long t) {
        long s = Math.max(0, (System.currentTimeMillis() - t) / 1000);
        return s < 60 ? s + "s ago" : s < 3600 ? s / 60 + "m ago" : s / 3600 + "h ago";
    }

    static String bal() {
        if (!BalanceTracker.hasData()) return "No balance read yet. Join a server that has `/bal`.";
        long read = BalanceTracker.readAt();
        return "💰 **Balance: " + money(BalanceTracker.current()) + "**\n"
                + "Today " + BalanceTracker.signed(BalanceTracker.today())
                + " • Last hour " + BalanceTracker.signed(BalanceTracker.lastHour())
                + " • This session " + BalanceTracker.signed(BalanceTracker.session())
                + "\n-# " + (read > 0 ? "Read " + ago(read) : "Last saved reading, not checked since joining");
    }

    static String team() {
        List<String> members = TeamTracker.members();
        if (members.isEmpty()) return "No teammates added. Add them on the Team tab.";
        StringBuilder sb = new StringBuilder("👥 **Team**");
        double total = 0;
        if (BalanceTracker.hasData()) {
            total = BalanceTracker.current();
            sb.append("\nYou: ").append(money(total));
        }
        for (String n : members) {
            sb.append('\n').append(Alerts.safe(n)).append(": ");
            if (TeamTracker.has(n)) {
                sb.append(money(TeamTracker.current(n)));
                total += TeamTracker.current(n);
            } else sb.append("no reading yet");
        }
        return sb.append("\n**Total: ").append(money(total)).append("**").toString();
    }

    static String price(String query) {
        String name = AuctionTracker.find(query);
        AuctionTracker.Stats s = name == null ? null : AuctionTracker.stats(name);
        if (s == null) return "I haven't seen that in `/ah` yet. Browse `/ah` in game and try again.";
        StringBuilder sb = new StringBuilder("🔨 **" + Alerts.safe(s.name()) + "**\n");
        sb.append("Usual price: **").append(money(s.typical())).append("**\n");
        sb.append("Low ").append(money(s.low())).append(" • High ").append(money(s.high()));
        if (!Double.isNaN(s.trendPct())) sb.append(" • Trend ").append(String.format("%+.0f%%", s.trendPct()));
        sb.append('\n').append(s.upNow() > 0 ? "Cheapest right now: " + money(s.cheapestNow()) + " (" + s.upNow() + " listed)" : "No listings seen in the last 10 minutes");
        return sb.append("\n-# ").append(s.seen()).append(" listings recorded, last ").append(ago(s.lastSeen())).toString();
    }

    private static String line(AuctionTracker.Deal d) {
        return "**" + Alerts.safe(d.name()) + "** " + money(d.price()) + " (" + d.pct() + "% under " + money(d.typical()) + ") from " + Alerts.safe(d.seller());
    }

    static String deals() {
        List<AuctionTracker.Deal> d = AuctionTracker.deals(DiscordBot.upPct);
        if (d.isEmpty()) return "No listings " + DiscordBot.upPct + "% or more under the usual price right now. Deals are found while you browse `/ah`.";
        StringBuilder sb = new StringBuilder("🟢 **Cheap right now**");
        for (int i = 0; i < Math.min(8, d.size()); i++) sb.append('\n').append(line(d.get(i)));
        return sb.toString();
    }

    static String goals() {
        List<Goals.Goal> all = Goals.all();
        if (all.isEmpty()) return "No goals yet. Add one on the Goal tab.";
        StringBuilder sb = new StringBuilder("🎯 **Goals**");
        for (int i = 0; i < Math.min(10, all.size()); i++) {
            Goals.Goal g = all.get(i);
            int filled = Math.round(g.frac() * 10);
            sb.append('\n').append("▰".repeat(filled)).append("▱".repeat(10 - filled)).append(' ')
                    .append((int) (g.frac() * 100)).append("% ").append(Alerts.safe(g.name))
                    .append(String.format(" (%,d / %,d)", g.current, g.target));
        }
        return sb.toString();
    }

    /** The regular update, also used by the "Send update now" button. */
    static String summary() {
        StringBuilder sb = new StringBuilder("📊 **Update**\n").append(bal());
        if (!TeamTracker.members().isEmpty()) sb.append("\n\n").append(team());
        if (!Goals.all().isEmpty()) sb.append("\n\n").append(goals());
        List<AuctionTracker.Deal> d = AuctionTracker.deals(DiscordBot.upPct);
        if (!d.isEmpty()) sb.append("\n\n🟢 Best deal: ").append(line(d.get(0)));
        return sb.toString();
    }

    /** Called every client tick; looks once a second while the bot is connected and you are in a world. */
    public static void tick(class_310 mc) {
        if (++ticks % 20 != 0) return;
        if (!DiscordBot.isRunning()) {
            alerts = new Alerts();
            return;
        }
        if (mc.field_1724 == null) return;
        long now = System.currentTimeMillis();
        List<String> out = new ArrayList<>();

        // only balances actually read since joining, so switching servers is not reported as a gain
        if (BalanceTracker.readAt() > 0) {
            double diff = alerts.money(ServerData.currentKey(), BalanceTracker.current(), DiscordBot.upMin, now);
            if (!Double.isNaN(diff) && DiscordBot.upMoney) {
                out.add((diff > 0 ? "📈 " : "📉 ") + "**" + BalanceTracker.signed(diff) + "** → balance " + money(BalanceTracker.current()));
            }
        }
        for (Goals.Goal g : Goals.all()) {
            if (alerts.reached(g.name + "|" + g.target + "|" + g.server, g.done()) && DiscordBot.upGoals) {
                out.add("🎉 Goal reached: **" + Alerts.safe(g.name) + "**");
            }
        }
        if (DiscordBot.upDeals) {
            int added = 0;
            StringBuilder sb = new StringBuilder("🟢 **Cheap listing**");
            for (AuctionTracker.Deal d : AuctionTracker.deals(DiscordBot.upPct)) {
                if (added == 5) break;
                if (!alerts.fresh(ServerData.currentKey() + "|" + d.name() + "|" + d.seller() + "|" + d.price())) continue;
                sb.append('\n').append(line(d));
                added++;
            }
            if (added > 0) out.add(sb.toString());
        }
        if (alerts.summaryDue(DiscordBot.upEvery, now)) out.add(summary());
        if (!out.isEmpty()) DiscordBot.sendText(String.join("\n", out));
    }
}
