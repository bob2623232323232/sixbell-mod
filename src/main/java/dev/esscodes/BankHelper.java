package dev.esscodes;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.class_1661;
import net.minecraft.class_1707;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_465;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Panel above the bank menu: coins -> bags and back.
 *
 * Works like the Pyra Insights bank helper: clicks are pipelined (several bags in flight at once, set by the speed), every
 * bag is confirmed by watching the bags in your inventory, a stall slows the clicking down and retries, the bank is
 * reopened with /bank if it closes, and the panel shows rate and ETA.
 *
 * Make a bag:  left click the red wool (withdraw), right click the anvil (make).   Slots default to 21 / 40.
 * Deconvert:   left click the anvil (opens a bag), then left click the green wool (deposit the coins).   Slot 23.
 * All slots are found automatically; the "Set ... slot" buttons override that.
 * If your bank menu isn't detected, a small "Bank helper" button appears above any chest menu: click it once in the bank.
 */
public final class BankHelper {
    private static final String[] SPEEDS = {"Safe", "Fast", "Turbo", "Max"};
    /** Delay between clicks (ms) and how many bags may be in flight at once, per speed. Same presets as Pyra Insights. */
    private static final double[] SPEED_GAP_MS = {150, 50, 20, 0};
    private static final int[] SPEED_WINDOW = {1, 3, 6, 12};
    private static final int MAX_RUNS = 5000, MAX_MISSES = 6, MAX_REOPENS = 3;
    private static final int DEF_WOOL = 21, DEF_DEPOSIT = 23, DEF_ANVIL = 40;

    private static int amount = 10;
    private static boolean running, deconverting, needDeposit;
    private static int total, confirmed, pairsSent, step, misses, reopens, waitTicks, wrongTicks, openTicks, lastSyncId = -1;
    private static int window, per;
    private static long startBags, seenBags, nextSendAt, lastChangeAt, sentAt, startedAt, settleUntil;
    private static double gapMs, minGapMs, rttMs;
    /** -1 off, 0 waiting for the wool slot click, 1 the anvil slot click, 2 the deconvert slot click. */
    private static int learning = -1;
    private static String status = "Ready";
    private static boolean statusGood;

    private BankHelper() {}

    // ------------------------------------------------------------------ menu geometry (vanilla chest layout)

    static int left(int sw) {
        return (sw - 176) / 2;
    }

    static int top(class_465<?> cs, int sh) {
        int imgH = cs.method_17577() instanceof class_1707 cm ? 114 + cm.method_17388() * 18 : 166;
        return (sh - imgH) / 2;
    }

    private static int slotAt(class_465<?> cs, int left, int top, double mx, double my) {
        List<class_1735> slots = cs.method_17577().field_7761;
        for (int i = 0; i < slots.size(); i++) {
            int x = left + slots.get(i).field_7873, y = top + slots.get(i).field_7872;
            if (mx >= x && mx < x + 16 && my >= y && my < y + 16) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ setup

    /** Panel rectangle {x, y, w, h}: beside the chest menu (left, else right) so it never covers the bank slots at big GUI scales. */
    private static int[] panelRect(int sw, int sh, int left, int top) {
        int ph = 206, gap = 6;
        int leftRoom = left - gap - 2, rightRoom = sw - (left + 176) - gap - 2;
        int pw, px;
        if (leftRoom >= 136 || leftRoom >= rightRoom) {
            pw = Math.max(110, Math.min(160, leftRoom));
            px = Math.max(2, left - gap - pw);
        } else {
            pw = Math.max(110, Math.min(160, rightRoom));
            px = Math.min(sw - pw - 2, left + 176 + gap);
        }
        int py = Math.max(2, Math.min(top, sh - ph - 2));
        return new int[]{px, py, pw, ph};
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, sw, sh) -> {
            if (!(screen instanceof class_465<?> cs)) return;
            int left = left(sw), top = top(cs, sh);
            int[] pr = panelRect(sw, sh, left, top);
            int px = pr[0], py = pr[1], pw = pr[2], ph = pr[3];
            int ix = px + 8, iw = pw - 16, hw = (iw - 4) / 2, q4 = (iw - 9) / 4, q3 = (iw - 8) / 3;

            List<FlatButton> mine = new ArrayList<>();
            FlatButton all = new FlatButton(ix, py + 41, iw, 16, "All coins -> bags",
                    b -> start(bankCoins(cs) / Math.max(1, Config.get().coinsPerBag), false), false, true);
            mine.add(all);
            mine.add(new FlatButton(ix, py + 59, iw, 16, "Deconvert all", b -> start(bagsOnYou(cs), true)));
            mine.add(new FlatButton(ix, py + 90, q4, 16, "-10", b -> amount = Math.max(1, amount - 10)));
            mine.add(new FlatButton(ix + (q4 + 3), py + 90, q4, 16, "-1", b -> amount = Math.max(1, amount - 1)));
            mine.add(new FlatButton(ix + (q4 + 3) * 2, py + 90, q4, 16, "+1", b -> amount++));
            mine.add(new FlatButton(ix + (q4 + 3) * 3, py + 90, q4, 16, "+10", b -> amount += 10));
            mine.add(new FlatButton(ix, py + 108, hw, 16, "Make bags", b -> start(amount, false)));
            mine.add(new FlatButton(ix + hw + 4, py + 108, hw, 16, "Deconvert", b -> start(amount, true)));

            List<FlatButton> speedBtns = new ArrayList<>();
            for (int i = 0; i < SPEEDS.length; i++) {
                final int idx = i;
                FlatButton sb = new FlatButton(ix + i * (q4 + 3), py + 127, q4, 15, SPEEDS[i], b -> {
                    Config.get().bankSpeed = idx;
                    Config.save();
                    for (int j = 0; j < speedBtns.size(); j++) speedBtns.get(j).setSelected(j == idx);
                }, i == speed(), false);
                speedBtns.add(sb);
                mine.add(sb);
            }
            mine.add(new FlatButton(ix, py + 156, q3, 14, "Wool", b -> {
                learning = 0;
                setStatus("Click the red wool slot (left or right click)", false);
            }));
            mine.add(new FlatButton(ix + q3 + 4, py + 156, q3, 14, "Anvil", b -> {
                learning = 1;
                setStatus("Click the anvil slot (left or right click)", false);
            }));
            mine.add(new FlatButton(ix + (q3 + 4) * 2, py + 156, q3, 14, "Bag", b -> {
                learning = 2;
                setStatus("Click a bag in your inventory", false);
            }));
            mine.add(new FlatButton(ix, py + 172, iw, 14, "Stop", b -> {
                learning = -1;
                if (running) stop("Stopped at " + confirmed + "/" + total);
                else setStatus("Stopped", false);
            }));

            // shown on any chest menu that isn't recognised as the bank: click it once while in the bank
            FlatButton useAsBank = new FlatButton(left + 176 - 74, Math.max(2, top - 17), 74, 14, "Bank helper", b -> {
                Config.get().bankScreenTitle = cs.method_25440().getString();
                Config.save();
                setStatus("Ready", false);
            });

            Screens.getButtons(screen).addAll(mine);
            Screens.getButtons(screen).add(useAsBank);

            ScreenEvents.beforeRender(screen).register((s, g, mx, my, d) -> {
                boolean bank = isBank(cs);
                for (FlatButton b : mine) b.field_22764 = bank;
                useAsBank.field_22764 = !bank && cs.method_17577() instanceof class_1707 && !AuctionTracker.isAuction(cs);
            });

            ScreenEvents.afterRender(screen).register((s, g, mx, my, d) -> {
                if (!isBank(cs)) return;
                draw(cs, g, px, py, pw, ph);
                for (FlatButton b : mine) b.method_25394(g, mx, my, d);
                highlightSlots(cs, g, left, top, mx, my);
            });

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (learning < 0 || !isBank(cs)) return true;
                class_310 m = class_310.method_1551();
                double mx = m.field_1729.method_1603() * sw / m.method_22683().method_4480();
                double my = m.field_1729.method_1604() * sh / m.method_22683().method_4507();
                int idx = slotAt(cs, left, top, mx, my);
                if (idx < 0) return true; // not on a slot: let our buttons work
                Config c = Config.get();
                int btn = click.method_74245() == 1 ? 1 : 0; // remembers whether you left- or right-clicked it
                if (learning == 2) { // learn the bag item from a stack in your inventory
                    class_1799 st = cs.method_17577().field_7761.get(idx).method_7677();
                    if (st.method_7960()) {
                        setStatus("That slot is empty: click a bag", false);
                    } else {
                        c.bagName = st.method_7964().getString();
                        Config.save();
                        setStatus("Bag set to \"" + c.bagName + "\"", true);
                        learning = -1;
                    }
                    return false;
                }
                if (learning == 0) {
                    c.bankWoolSlot = idx;
                    c.bankWoolButton = btn;
                } else {
                    c.bankAnvilSlot = idx;
                    c.bankAnvilButton = btn;
                }
                Config.save();
                setStatus((learning == 0 ? "Wool" : "Anvil") + " slot set to #" + idx + (btn == 1 ? " (right click)" : " (left click)"), false);
                learning = -1;
                return false; // swallow the click so nothing happens on the server
            });
        });
    }

    private static int speed() {
        return Math.max(0, Math.min(SPEEDS.length - 1, Config.get().bankSpeed));
    }

    // ------------------------------------------------------------------ drawing

    private static void draw(class_465<?> cs, class_332 g, int px, int py, int pw, int ph) {
        class_327 f = class_310.method_1551().field_1772;
        Config c = Config.get();
        int iw = pw - 16;
        Theme.box(g, px, py, pw, ph, Theme.PANEL_BORDER, Theme.BG_BOT);
        g.method_25296(px + 2, py + 2, px + pw - 2, py + ph - 2, Theme.BG_TOP, Theme.BG_BOT);
        g.method_25294(px + 8, py + 9, px + 14, py + 15, Theme.ACCENT2);
        g.method_25303(f, "Bank helper", px + 19, py + 8, Theme.TEXT);
        String per = c.coinsPerBag + "/bag";
        g.method_25303(f, per, px + pw - 8 - f.method_1727(per), py + 8, Theme.MUTED);
        g.method_25303(f, f.method_27523("In bank " + String.format("%,d", bankCoins(cs)) + " coins", iw), px + 8, py + 20, Theme.MUTED);
        g.method_25303(f, f.method_27523("On you " + bagsOnYou(cs) + " bags", iw), px + 8, py + 30, Theme.MUTED);
        String amt = amount + " bags = " + String.format("%,d", (long) amount * c.coinsPerBag);
        g.method_25303(f, f.method_27523(amt, iw), px + 8, py + 79, Theme.ACCENT2);
        g.method_25303(f, f.method_27523("Slots: wool " + slotLabel(c.bankWoolSlot, c.bankWoolButton) + ", anvil " + slotLabel(c.bankAnvilSlot, c.bankAnvilButton), iw), px + 8, py + 145, Theme.MUTED);
        if (running && total > 0) {
            String line = confirmed + "/" + total + " · " + String.format(Locale.ROOT, "%.1f", rate()) + "/s" + (eta() >= 0 ? " · " + eta() + "s" : "");
            g.method_25303(f, f.method_27523(line, iw), px + 8, py + 189, Theme.TEXT);
            g.method_25294(px + 8, py + 198, px + 8 + iw, py + 200, Theme.TRACK);
            g.method_25294(px + 8, py + 198, px + 8 + iw * confirmed / total, py + 200, Theme.ACCENT);
        } else {
            int col = learning >= 0 ? Theme.ACCENT2 : statusGood ? Theme.GREEN : Theme.MUTED;
            g.method_25303(f, f.method_27523(status, iw), px + 8, py + 192, col);
        }
    }

    /** Outlines the configured slots, and the hovered slot while picking one. */
    private static void highlightSlots(class_465<?> cs, class_332 g, int left, int top, int mx, int my) {
        Config c = Config.get();
        List<class_1735> slots = cs.method_17577().field_7761;
        if (learning >= 0) {
            int i = slotAt(cs, left, top, mx, my);
            if (i >= 0) outline(g, left + slots.get(i).field_7873, top + slots.get(i).field_7872, Theme.ACCENT2);
            return;
        }
        int wool = woolSlot(cs), anvil = anvilSlot(cs);
        if (wool >= 0) outline(g, left + slots.get(wool).field_7873, top + slots.get(wool).field_7872, Theme.a(Theme.GREEN, 0xAA));
        if (anvil >= 0) outline(g, left + slots.get(anvil).field_7873, top + slots.get(anvil).field_7872, Theme.a(Theme.GREEN, 0xAA));
        int dep = depositSlot(cs);
        if (dep >= 0) outline(g, left + slots.get(dep).field_7873, top + slots.get(dep).field_7872, Theme.a(Theme.GREEN, 0xAA));
    }

    private static void outline(class_332 g, int x, int y, int col) {
        g.method_25294(x - 1, y - 1, x + 17, y, col);
        g.method_25294(x - 1, y + 16, x + 17, y + 17, col);
        g.method_25294(x - 1, y, x, y + 16, col);
        g.method_25294(x + 16, y, x + 17, y + 16, col);
    }

    // ------------------------------------------------------------------ status helpers

    private static void setStatus(String msg, boolean good) {
        status = msg;
        statusGood = good;
    }

    public static boolean busy() {
        return running;
    }

    /** Bags per second since the run started. */
    public static double rate() {
        double secs = (System.currentTimeMillis() - startedAt) / 1000.0;
        return secs <= 0 || confirmed <= 0 ? 0 : confirmed / secs;
    }

    /** Seconds left at the current rate, -1 if not known yet. */
    public static int eta() {
        double r = rate();
        return r <= 0 ? -1 : (int) Math.ceil((total - confirmed) / r);
    }

    public static void stop(String why) {
        running = false;
        setStatus(why, false);
    }

    private static void finish(String why, boolean good) {
        running = false;
        setStatus(why, good);
    }

    // ------------------------------------------------------------------ actions

    private static void start(long n, boolean dec) {
        learning = -1;
        class_310 mc = class_310.method_1551();
        if (running || !(mc.field_1755 instanceof class_465<?> cs) || mc.field_1724 == null) return;
        Config c = Config.get();
        per = Math.max(1, c.coinsPerBag);
        long have = bagsOnYou(cs);
        if (dec) n = Math.min(n, have);
        if (n <= 0) {
            setStatus(dec ? "No bags on you" : "Nothing to convert", false);
            return;
        }
        String cmd = dec ? c.bankDeconvertCommand : c.bankMakeCommand;
        if (cmd != null && !cmd.isBlank()) { // command mode: one command for the whole amount
            cmd = cmd.replace("{bags}", String.valueOf(n)).replace("{coins}", String.valueOf(n * per)).trim();
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            mc.field_1724.field_3944.method_45730(cmd);
            setStatus("Sent /" + cmd, true);
            return;
        }
        if (woolSlot(cs) < 0 || anvilSlot(cs) < 0 || (dec && depositSlot(cs) < 0)) {
            setStatus("Can't find the " + (woolSlot(cs) < 0 ? "red wool" : anvilSlot(cs) < 0 ? "anvil" : "green wool") + " (use Set slot)", false);
            return;
        }
        deconverting = dec;
        total = (int) Math.min(n, MAX_RUNS);
        confirmed = 0;
        pairsSent = 0;
        step = 0;
        misses = 0;
        reopens = 0;
        waitTicks = 0;
        wrongTicks = 0;
        openTicks = 0;
        lastSyncId = cs.method_17577().field_7763;
        needDeposit = false;
        startBags = seenBags = have;
        window = SPEED_WINDOW[speed()];
        gapMs = minGapMs = SPEED_GAP_MS[speed()];
        rttMs = 0;
        long now = System.currentTimeMillis();
        startedAt = lastChangeAt = nextSendAt = now;
        sentAt = 0;
        settleUntil = 0;
        running = true;
        setStatus((dec ? "Deconverting " : "Making ") + total + (total == 1 ? " bag" : " bags"), false);
    }

    public static void tick(class_310 mc) {
        if (!running) return;
        if (mc.field_1724 == null || mc.field_1761 == null) {
            finish("Stopped (left the world) at " + confirmed + "/" + total, false);
            return;
        }
        long now = System.currentTimeMillis();
        Config c = Config.get();

        // the bank closed (or hasn't opened yet): wait for it, reopen it with /bank, or give up
        if (!(mc.field_1755 instanceof class_465<?> cs) || !isBank(cs)) {
            if (waitTicks > 0) {
                if (--waitTicks == 0) finish("Bank didn't open (" + confirmed + "/" + total + ")", false);
                return;
            }
            if (mc.field_1755 == null && c.bankAutoReopen && reopens < MAX_REOPENS) {
                reopens++;
                pairsSent = confirmed;
                step = 0;
                sentAt = 0;
                waitTicks = 40;
                mc.field_1724.field_3944.method_45730("bank");
                setStatus("Reopening bank (" + reopens + "/" + MAX_REOPENS + ")", false);
                return;
            }
            finish("Stopped (bank closed) at " + confirmed + "/" + total, false);
            return;
        }
        waitTicks = 0;

        // a fresh menu (reopened): give it a few ticks to fill, then carry on from what is confirmed
        if (cs.method_17577().field_7763 != lastSyncId) {
            lastSyncId = cs.method_17577().field_7763;
            openTicks = 0;
            pairsSent = confirmed;
            step = 0;
            sentAt = 0;
        }
        if (openTicks < 4) {
            openTicks++;
            return;
        }
        int wool = woolSlot(cs), anvil = anvilSlot(cs), dep = depositSlot(cs);
        if (wool < 0 || anvil < 0 || (deconverting && dep < 0)) {
            if (++wrongTicks >= 20) finish("Can't find the bank buttons (use Set slot)", false);
            return;
        }
        wrongTicks = 0;

        observe(bagsOnYou(cs), now);

        // all bags confirmed: put back any coins left loose, let the last click land, then finish
        if (confirmed >= total && step == 0) {
            if (needDeposit) {
                needDeposit = false;
                if (dep >= 0) click(mc, cs, dep, 0);
                settleUntil = now + 250;
                return;
            }
            if (now >= settleUntil) complete(now);
            return;
        }

        // nothing confirmed for a while: slow down, resync from what is confirmed, retry
        int inFlight = pairsSent - confirmed;
        long timeout = (long) Math.max(450, 220 + rttMs * 3);
        if (inFlight > 0 && now - lastChangeAt > timeout) {
            misses++;
            needDeposit = true;
            pairsSent = confirmed;
            step = 0;
            sentAt = 0;
            lastChangeAt = now;
            minGapMs = Math.min(400, Math.max(Math.max(minGapMs, 40), gapMs) * 1.5);
            gapMs = Math.max(gapMs, minGapMs);
            window = Math.max(1, window / 2);
            nextSendAt = now + 60;
            if (misses >= MAX_MISSES) {
                finish(deconverting
                        ? "No bags opened at " + confirmed + "/" + total + ": press Bag and click one of your bags"
                        : "No bags came out at " + confirmed + "/" + total + ": bank empty, inventory full, or press Bag and click one of your bags", false);
                return;
            }
        }

        // send as many clicks as the gap and the window allow
        int guard = 0;
        while (guard++ < 32 && now >= nextSendAt && (step == 1 || (pairsSent < total && pairsSent - confirmed < window))) {
            if (pairsSent - confirmed <= 0 && step == 0) {
                lastChangeAt = now;
                sentAt = now;
            }
            if (step == 0) {
                pairsSent++;
                if (deconverting) click(mc, cs, anvil, 0); // left click the anvil
                else click(mc, cs, wool, c.bankWoolButton);
                step = 1;
            } else {
                if (deconverting) click(mc, cs, dep, 0); // then the green wool
                else click(mc, cs, anvil, c.bankAnvilButton);
                step = 0;
            }
            settleUntil = now + 150;
            nextSendAt = now + (long) gapMs;
        }
        setStatus((deconverting ? "Deconverting " : "Making ") + confirmed + "/" + total + (misses > 0 ? " (slowed)" : ""), false);
    }

    /** Reads the bag count: every change confirms bags and measures how long the server takes to answer. */
    private static void observe(long bags, long now) {
        if (bags != seenBags) {
            seenBags = bags;
            lastChangeAt = now;
            misses = 0;
            if (sentAt > 0) {
                double rtt = now - sentAt;
                rttMs = rttMs <= 0 ? rtt : rttMs * 0.7 + rtt * 0.3;
                sentAt = pairsSent - confirmed > 0 ? now : 0;
            }
        }
        long moved = deconverting ? startBags - bags : bags - startBags;
        confirmed = (int) Math.max(confirmed, Math.min(total, Math.max(0, moved)));
    }

    private static void complete(long now) {
        double secs = Math.max(0.1, (now - startedAt) / 1000.0);
        finish(String.format(Locale.ROOT, "Done: %s %d %s (%,d coins) in %.1fs", deconverting ? "deconverted" : "made", confirmed,
                confirmed == 1 ? "bag" : "bags", (long) confirmed * per, secs), true);
    }

    private static void click(class_310 mc, class_465<?> cs, int slot, int button) {
        mc.field_1761.method_2906(cs.method_17577().field_7763, slot, button, class_1713.field_7790, mc.field_1724);
    }

    private static String slotLabel(int slot, int button) {
        return slot < 0 ? "auto" : "#" + slot + (button == 1 ? " R" : " L");
    }

    private static boolean isWool(class_1799 st) {
        return !st.method_7960() && net.minecraft.class_7923.field_41178.method_10221(st.method_7909()).method_12832().endsWith("_wool");
    }

    private static boolean inBank(class_465<?> cs, int slot) {
        return slot >= 0 && slot < cs.method_17577().field_7761.size() && !(cs.method_17577().field_7761.get(slot).field_7871 instanceof class_1661);
    }

    /** Withdraw (left click): the slot you set, else the red wool, else slot 21 if it holds wool. */
    private static int woolSlot(class_465<?> cs) {
        int s = Config.get().bankWoolSlot;
        if (s >= 0 && s < cs.method_17577().field_7761.size()) return s;
        int f = find(cs, class_1802.field_19058);
        return f >= 0 ? f : inBank(cs, DEF_WOOL) && isWool(cs.method_17577().field_7761.get(DEF_WOOL).method_7677()) ? DEF_WOOL : -1;
    }

    /** Make (right click) / open a bag (left click): the slot you set, else the anvil, else slot 40 if it holds something. */
    private static int anvilSlot(class_465<?> cs) {
        int s = Config.get().bankAnvilSlot;
        if (s >= 0 && s < cs.method_17577().field_7761.size()) return s;
        int f = find(cs, class_1802.field_8782);
        return f >= 0 ? f : inBank(cs, DEF_ANVIL) && !cs.method_17577().field_7761.get(DEF_ANVIL).method_7677().method_7960() ? DEF_ANVIL : -1;
    }

    /** Deposit coins back into the bank: the green wool (slot 23 by default). */
    private static int depositSlot(class_465<?> cs) {
        if (inBank(cs, DEF_DEPOSIT) && isWool(cs.method_17577().field_7761.get(DEF_DEPOSIT).method_7677())) return DEF_DEPOSIT;
        int f = find(cs, class_1802.field_19049);
        return f >= 0 ? f : find(cs, class_1802.field_19057);
    }

    private static int find(class_465<?> cs, net.minecraft.class_1792 item) {
        List<class_1735> slots = cs.method_17577().field_7761;
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).field_7871 instanceof class_1661) continue;
            if (slots.get(i).method_7677().method_31574(item)) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ reading the menu

    static boolean isBank(class_465<?> cs) {
        Config c = Config.get();
        String title = cs.method_25440().getString();
        if (!c.bankScreenTitle.isBlank() && title.equals(c.bankScreenTitle)) return true;
        String t = c.bankTitle.toLowerCase(Locale.ROOT);
        if (!t.isBlank() && title.toLowerCase(Locale.ROOT).contains(t)) return true;
        // title not recognised: a chest menu holding both an anvil and a red wool is the bank (works whatever the server calls it)
        return cs.method_17577() instanceof class_1707 && !AuctionTracker.isAuction(cs)
                && find(cs, class_1802.field_8782) >= 0 && find(cs, class_1802.field_19058) >= 0;
    }

    private static String coinsKey;
    private static Pattern coinsPattern;

    /** Coins in the bank, read from the bank menu's item names / lore. Falls back to your tracked balance. */
    private static long bankCoins(class_465<?> cs) {
        String rx = Config.get().bankCoinsRegex;
        if (!rx.equals(coinsKey)) {
            coinsKey = rx;
            try {
                coinsPattern = Pattern.compile(rx);
            } catch (Exception e) {
                coinsPattern = null;
            }
        }
        long best = -1;
        if (coinsPattern != null) {
            for (class_1735 slot : cs.method_17577().field_7761) {
                if (slot.field_7871 instanceof class_1661) continue;
                class_1799 st = slot.method_7677();
                if (st.method_7960()) continue;
                List<String> lines = new ArrayList<>();
                lines.add(st.method_7964().getString());
                class_9290 l = st.method_58694(class_9334.field_49632);
                if (l != null) for (class_2561 c : l.comp_2400()) lines.add(c.getString());
                for (String s : lines) {
                    Matcher m = coinsPattern.matcher(s);
                    while (m.find()) {
                        try {
                            best = Math.max(best, Long.parseLong(m.group(1).replace(",", "")));
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        }
        if (best < 0 && BalanceTracker.hasData()) best = (long) BalanceTracker.current();
        return Math.max(0, best);
    }

    /** Does this stack count as a bag? Matches the shown name or the item id against the "Bag item name contains" setting (commas = several words). */
    private static boolean isBag(class_1799 st, String[] words) {
        if (st.method_7960()) return false;
        String name = st.method_7964().getString().toLowerCase(Locale.ROOT);
        String id = net.minecraft.class_7923.field_41178.method_10221(st.method_7909()).toString().toLowerCase(Locale.ROOT);
        for (String w : words) if (name.contains(w) || id.contains(w)) return true;
        return false;
    }

    private static String[] bagWords() {
        List<String> out = new ArrayList<>();
        for (String w : Config.get().bagName.toLowerCase(Locale.ROOT).split(",")) if (!w.isBlank()) out.add(w.trim());
        return out.toArray(new String[0]);
    }

    private static int bagsOnYou(class_465<?> cs) {
        String[] words = bagWords();
        if (words.length == 0) return 0;
        int n = 0;
        for (class_1735 slot : cs.method_17577().field_7761) {
            if (!(slot.field_7871 instanceof class_1661)) continue;
            class_1799 st = slot.method_7677();
            if (isBag(st, words)) n += st.method_7947();
        }
        return n;
    }
}
