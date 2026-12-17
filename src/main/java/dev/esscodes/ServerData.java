package dev.esscodes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/** Small always-on money readout in a screen corner, with pop-ups for what you just gained or spent. */
public final class MoneyHud {
    private static final class Toast {
        double delta;
        long born;
    }

    private static final List<Toast> toasts = new ArrayList<>();
    private static double shown = Double.NaN;
    private static long lastFrame;

    private MoneyHud() {}

    /** Called when /bal shows a different balance than before. */
    public static synchronized void onChange(double delta) {
        Config c = Config.get();
        if (!c.notifEnabled || Math.abs(delta) < Math.max(1, c.notifMin)) return;
        long now = System.currentTimeMillis();
        Toast last = toasts.isEmpty() ? null : toasts.get(toasts.size() - 1);
        if (last != null && now - last.born < 2000 && (last.delta > 0) == (delta > 0)) { // same direction right after: add up
            last.delta += delta;
            last.born = now;
            return;
        }
        Toast t = new Toast();
        t.delta = delta;
        t.born = now;
        toasts.add(t);
        while (toasts.size() > 4) toasts.remove(0);
    }

    public static synchronized void render(class_332 g) {
        Config c = Config.get();
        class_310 mc = class_310.method_1551();
        if (!c.hudEnabled || mc.field_1724 == null || mc.field_1755 != null) return;
        if (BalanceTracker.unavailable() && !BalanceTracker.hasData()) return; // server has no /bal: nothing to show
        if (!c.balOn() && !BalanceTracker.hasData()) return; // /bal check is off and nothing was ever read here
        long now = System.currentTimeMillis();
        double dt = lastFrame == 0 ? 0.016 : Math.min(0.25, (now - lastFrame) / 1000.0);
        lastFrame = now;
        class_327 f = mc.field_1772;
        int sw = mc.method_22683().method_4486(), sh = mc.method_22683().method_4502();

        boolean has = BalanceTracker.hasData();
        if (has) shown = Double.isNaN(shown) ? BalanceTracker.current() : shown + (BalanceTracker.current() - shown) * Math.min(1, dt * 8);
        String money = has ? BalanceTracker.money(Math.round(shown)) : "--";
        double sess = BalanceTracker.session();
        String sub = "Session " + BalanceTracker.signed(sess);

        int w = Math.max(84, Math.max(f.method_1727(money), f.method_1727(sub)) + 18), h = 27;
        boolean right = c.hudCorner == 1 || c.hudCorner == 3, bottom = c.hudCorner >= 2;
        int x = right ? sw - w - c.hudOffsetX : c.hudOffsetX;
        int y = bottom ? sh - h - c.hudOffsetY : c.hudOffsetY;

        Theme.box(g, x, y, w, h, Theme.PANEL_BORDER, Theme.BG_BOT);
        g.method_25294(x + 3, y + 3, x + 5, y + h - 3, Theme.ACCENT);
        g.method_25303(f, money, x + 9, y + 5, Theme.TEXT);
        g.method_25303(f, sub, x + 9, y + 16, sess >= 0 ? Theme.GREEN : Theme.RED);

        long life = Math.max(2, c.notifSeconds) * 1000L;
        toasts.removeIf(t -> now - t.born > life);
        int ty = bottom ? y - 16 : y + h + 4;
        for (int i = toasts.size() - 1; i >= 0; i--) {
            Toast t = toasts.get(i);
            long age = now - t.born;
            double in = Math.min(1, age / 220.0), out = Math.min(1, (life - age) / 500.0);
            int alpha = (int) (255 * Math.min(in, out));
            if (alpha < 12) continue;
            boolean gain = t.delta > 0;
            String msg = gain ? BalanceTracker.signed(t.delta) + " gained" : BalanceTracker.signed(t.delta) + " spent";
            int tw = f.method_1727(msg) + 14;
            int slide = (int) ((1 - in) * 14) * (right ? 1 : -1);
            int tx = (right ? sw - tw - c.hudOffsetX : c.hudOffsetX) + slide;
            int col = gain ? Theme.GREEN : Theme.RED;
            g.method_25294(tx, ty, tx + tw, ty + 14, Theme.a(Theme.BG_BOT, Math.min(0xE6, alpha)));
            g.method_25294(tx, ty, tx + 2, ty + 14, Theme.a(col, alpha));
            g.method_25303(f, msg, tx + 7, ty + 3, Theme.a(col, alpha));
            ty += bottom ? -16 : 16;
        }
    }
}
