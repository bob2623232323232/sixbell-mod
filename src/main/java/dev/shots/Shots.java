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
            // sample balance, read through the mod's own chat parser
            ctx.runOnClient(mc -> {
                for (String n : new String[]{"850,000", "1,020,000", "1,250,000"}) dev.esscodes.BalanceTracker.onChat("Balance: $" + n);
            });
            String[] names = {"overview", "team", "auctions", "trims", "discord", "goals", "season", "server", "settings"};
            int[] ids = {0, 2, 3, 4, 5, 9, 10, 11, 13};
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
}
