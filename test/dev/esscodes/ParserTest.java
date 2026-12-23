package dev.esscodes;

import java.nio.file.*;

public class ParserTest {
    static void bal(String line, double want) {
        double got = BalParser.parse(line, "", "Steve");
        if (Double.compare(got, want) != 0) throw new AssertionError(line + " -> " + got + ", wanted " + want);
    }

    public static void main(String[] args) throws Exception {
        bal("Balance: $1,250", 1250);
        bal("$ 105K", 105000);
        bal("Your balance is $313,162,724", 313162724);
        bal("Steve's balance: 3.2m", 3200000);
        bal("<Alex> I have $500", Double.NaN);
        bal("Alex: my balance is $500", Double.NaN);
        bal("$1,000 giveaway!", Double.NaN);
        bal("SALE! Ranks only $5", Double.NaN);
        bal("You paid Alex $50", Double.NaN);

        for (String s : new String[]{"You can't use commands in combat!", "You cannot use this command while combat tagged",
                "Commands are disabled during combat", "You can't do that while in combat"})
            if (!BalParser.isCombatBlock(s)) throw new AssertionError("combat block: " + s);
        for (String s : new String[]{"<Alex> you can't use commands in combat", "You are now in combat", "Balance: $5"})
            if (BalParser.isCombatBlock(s)) throw new AssertionError("not a block: " + s);

        Path d = Files.createTempDirectory("safe");
        Path f = d.resolve("a.json");
        SafeFiles.write(f, "one");
        SafeFiles.write(f, "two");
        if (!Files.readString(f).equals("two")) throw new AssertionError("write");
        SafeFiles.keepBroken(f);
        try (var s = Files.list(d)) {
            if (s.count() != 2) throw new AssertionError("backup");
        }
        System.out.println("parser and file tests passed");
    }
}
