package dev.shots;

import dev.packtoggles.ToggleScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

/** Screenshot harness. Lives only on the screenshots branch, never in a release. */
public class Shots implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1920, 1080);
        try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
            ctx.waitTicks(100);
            // sample data, so the screenshots are not empty
            ctx.runOnClient(mc -> seed());
            ctx.waitTicks(20);
            String[] names = {"overview", "team", "auctions", "trims", "discord", "goals", "season", "server", "settings", "badges"};
            int[] ids = {0, 2, 3, 4, 5, 9, 10, 11, 13, 14};
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i];
                ctx.setScreen(() -> {
                    ToggleScreen s = new ToggleScreen(null);
                    try {
                        Field f = ToggleScreen.class.getDeclaredField("tab");
                        f.setAccessible(true);
                        f.setInt(s, id);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    return s;
                });
                ctx.waitTicks(60);
                Path p = ctx.takeScreenshot(names[i]);
                try {
                    Path out = Path.of(System.getProperty("sixbell.shots"));
                    Files.createDirectories(out);
                    Files.copy(p, out.resolve(names[i] + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void seed() {
        try {
            dev.esscodes.Config.get().balMode = 2;
            long now = System.currentTimeMillis();
            var rec = dev.esscodes.BalanceTracker.class.getDeclaredMethod("record", double.class);
            rec.setAccessible(true);
            var hist = dev.esscodes.BalanceTracker.class.getDeclaredField("history");
            hist.setAccessible(true);
            var list = (java.util.List<Object>) hist.get(null);
            double[] v = {610000, 640000, 705000, 690000, 820000, 910000, 880000, 1020000, 1110000, 1250000};
            java.util.List<Object> made = new java.util.ArrayList<>();
            for (int i = 0; i < v.length; i++) {
                list.clear();
                rec.invoke(null, v[i]);
                Object point = list.get(list.size() - 1);
                Field t = point.getClass().getDeclaredField("t");
                t.setAccessible(true);
                t.setLong(point, now - (v.length - 1 - i) * 2_400_000L);
                made.add(point);
            }
            list.clear();
            list.addAll(made);

            var sale = dev.esscodes.AuctionTracker.class.getDeclaredMethod("record",
                    String.class, String.class, double.class, String.class, String.class, long.class);
            sale.setAccessible(true);
            Object[][] items = {{"Elytra", "minecraft:elytra", 2400000d}, {"Totem of Undying", "minecraft:totem_of_undying", 45000d},
                    {"Netherite Ingot", "minecraft:netherite_ingot", 120000d}, {"Enchanted Golden Apple", "minecraft:enchanted_golden_apple", 310000d},
                    {"Shulker Box", "minecraft:shulker_box", 18000d}};
            for (Object[] it : items) sale.invoke(null, it[0], it[1], it[2], "Steve", "1d", now);

            // singleplayer has no /bal, which would put a warning on the overview
            var off = dev.esscodes.BalanceTracker.class.getDeclaredField("unavailable");
            off.setAccessible(true);
            off.setBoolean(null, false);

            dev.packtoggles.Goals.add("Elytra", "2.4m", true);
            dev.packtoggles.Goals.add("Beacon", "5m", true);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
