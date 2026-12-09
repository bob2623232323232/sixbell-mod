package dev.esscodes;

import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_4185;

/** Flat button whose colours follow the current Theme. */
public class FlatButton extends class_4185 {
    private boolean selected;
    private final boolean accent;
    private boolean ghost;

    public FlatButton(int x, int y, int w, int h, String label, class_4241 press, boolean selected, boolean accent) {
        super(x, y, w, h, class_2561.method_43470(label), press, field_40754);
        this.selected = selected;
        this.accent = accent;
    }

    public FlatButton(int x, int y, int w, int h, String label, class_4241 press) {
        this(x, y, w, h, label, press, false, false);
    }

    /** A transparent clickable area: draws only a tint on hover / selection. Text is drawn by the screen. */
    public static FlatButton ghost(int x, int y, int w, int h, class_4241 press, boolean selected) {
        FlatButton b = new FlatButton(x, y, w, h, "", press, selected, false);
        b.ghost = true;
        return b;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public void method_75752(class_332 g, int mouseX, int mouseY, float delta) {
        int x = method_46426(), y = method_46427(), w = method_25368(), h = method_25364();
        boolean hover = method_25367();
        if (ghost) {
            if (selected) {
                Theme.box(g, x, y, w, h, Theme.mix(Theme.BG_TOP, Theme.ACCENT, 0.75), Theme.mix(Theme.BG_TOP, Theme.ACCENT, 0.3));
                g.method_25294(x + 1, y + 3, x + 3, y + h - 3, Theme.ACCENT2);
            } else if (hover) {
                g.method_25294(x + 1, y + 1, x + w - 1, y + h - 1, Theme.a(Theme.ACCENT, 0x22));
            }
            return;
        }
        int border;
        int fill;
        int text;
        if (accent) {
            border = Theme.mix(Theme.ACCENT, 0xFFFFFFFF, hover ? 0.25 : 0.0);
            fill = Theme.mix(Theme.BG_TOP, Theme.ACCENT, hover ? 0.75 : 0.6);
            text = 0xFFFFFFFF;
        } else if (selected) {
            border = Theme.ACCENT;
            fill = Theme.mix(Theme.BG_TOP, Theme.ACCENT, 0.45);
            text = 0xFFFFFFFF;
        } else {
            border = hover ? Theme.mix(Theme.CARD_BORDER, Theme.ACCENT, 0.7) : Theme.CARD_BORDER;
            fill = hover ? Theme.mix(Theme.BG_TOP, Theme.ACCENT, 0.16) : Theme.mix(Theme.BG_TOP, Theme.BG_BOT, 0.5);
            text = Theme.TEXT;
        }
        Theme.box(g, x, y, w, h, border, fill);
        String s = method_25369().getString();
        int tw = uiFont().method_1727(s);
        g.method_25303(uiFont(), s, x + (w - tw) / 2, y + (h - 8) / 2, text);
    }

    private static net.minecraft.class_327 uiFont() {
        return net.minecraft.class_310.method_1551().field_1772;
    }
}
