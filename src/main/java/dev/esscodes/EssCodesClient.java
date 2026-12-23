package dev.esscodes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.class_1269;
import net.minecraft.class_1309;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3675;
import org.lwjgl.glfw.GLFW;

/** Money / combo / team / auction trackers. The only screen is the Sixbell Studios panel (dev.packtoggles.ToggleScreen). */
public class EssCodesClient implements ClientModInitializer {
    public static class_304 OPEN;

    @Override
    public void onInitializeClient() {
        // The bank helper and /ah overlay follow the theme picked in Sixbell Studios > Settings > Theme.
        dev.packtoggles.Config.load();
        dev.packtoggles.ToggleScreen.syncEssTheme();
        BalanceTracker.load();
        BalanceTracker.register();
        ComboTracker.load();
        AuctionTracker.load();
        TeamTracker.load();
        // Bank helper is switched off for now (BankHelper.java is kept; re-add register() and tick() to bring it back).
        AhOverlay.register();
        HudRenderCallback.EVENT.register((g, tick) -> MoneyHud.render(g));

        class_304.class_11900 category = class_304.class_11900.method_74698(class_2960.method_60655("esscodes", "main"));
        OPEN = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.esscodes.open", class_3675.class_307.field_1668, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        dev.packtoggles.Keybinds.register(category);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (OPEN.method_1436()) {
                mc.method_1507(new dev.packtoggles.ToggleScreen(mc.field_1755));
            }
            ServerData.tick(mc);
            BalanceTracker.tick(mc);
            ComboTracker.tick(mc);
            AuctionTracker.tick(mc);
            TeamTracker.tick(mc);
            dev.packtoggles.Goals.tick();
            MoneyFiles.tick();
            dev.packtoggles.Keybinds.tick(mc);
            dev.packtoggles.Badges.tick(mc);
        });

        // Runs for every system/game chat line. Returning false hides the line (used for our own /bal replies).
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            String s = message.getString();
            if (overlay) { // some servers answer /bal above the hotbar: read it, never hide it
                BalanceTracker.onChat(s);
                return true;
            }
            if (TeamTracker.onChat(s)) return false;
            return !BalanceTracker.onChat(s);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.method_8608() && player == class_310.method_1551().field_1724 && entity instanceof class_1309) {
                ComboTracker.hit();
            }
            return class_1269.field_5811;
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            MoneyFiles.writeNow();
            dev.packtoggles.Goals.flush();
            Config.save();
            BalanceTracker.save();
            ComboTracker.save();
            AuctionTracker.save();
            TeamTracker.save();
        });
    }
}
