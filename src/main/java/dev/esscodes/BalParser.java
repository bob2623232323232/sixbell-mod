package dev.esscodes;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads a balance out of a server's reply, whatever wording it uses. Plain Java, no Minecraft classes. */
public final class BalParser {
    private static final String NUM = "([0-9][0-9,]*(?:\\.[0-9]+)?(?:\\s?(?:thousand|million|billion|trillion)\\b|[kmbt](?![a-z]))?)";
    private static final String CUR = "[$\u20ac\u00a3\u00a5\u20a1\u26c3]";
    private static final String LABEL = "(?:balance|bal|money|purse|wallet|coins?|cash|credits?|gems?|tokens?|points|shards|funds|bank)";
    private static final Pattern SYMBOL_BEFORE = Pattern.compile("(?i)" + CUR + "\\s*" + NUM);
    private static final Pattern SYMBOL_AFTER = Pattern.compile("(?i)(?<![A-Za-z0-9_.])" + NUM + "\\s*" + CUR);
    private static final Pattern LABEL_BEFORE = Pattern.compile("(?i)\\b" + LABEL + "\\b[^0-9]{0,30}?(?<![A-Za-z0-9_])" + NUM + "(?![A-Za-z0-9_])");
    private static final Pattern LABEL_AFTER = Pattern.compile("(?i)(?<![A-Za-z0-9_.])" + NUM + "\\s*(?:coins?|cash|credits?|gems?|tokens?|points|shards|dollars?)\\b");
    private static final Pattern ANY = Pattern.compile("(?i)(?<![A-Za-z0-9_.])" + NUM + "(?![A-Za-z0-9_])");
    private static final Pattern HAS_LABEL = Pattern.compile("(?i)\\b" + LABEL + "\\b");
    /** "Steve: ...", "[VIP] Steve \u00bb ...". The first group is the word right before the separator. */
    private static final Pattern SPEAKER = Pattern.compile("([A-Za-z0-9_]{3,16})\\s*(?::|\u00bb|>)\\s");
    private static final Pattern NOT_A_BALANCE = Pattern.compile(
            "(?i)\\b(paid|pay|sent|send|received|sold|bought|buy|cost|costs|price|won|earned|spent|selling|buying)\\b");

    private BalParser() {}

    /**
     * The balance in {@code message}, or NaN if it holds none.
     *
     * @param word    optional text the server's reply contains (set by the player); only such lines count then
     * @param ownName the name the reply is about, or null
     */
    public static double parse(String message, String word, String ownName) {
        if (message == null) return Double.NaN;
        String all = message.replaceAll("\u00a7.", "");
        String want = word == null ? "" : word.trim().toLowerCase(Locale.ROOT);
        for (String line : all.split("\n")) {
            if (line.startsWith("<")) continue; // player chat
            if (ownName != null && !ownName.isEmpty()) // so digits in a name are never read as money
                line = line.replaceAll("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(ownName) + "(?![A-Za-z0-9_])", "you");
            if (!want.isEmpty()) {
                int at = line.toLowerCase(Locale.ROOT).indexOf(want);
                if (at < 0) continue;
                Matcher m = ANY.matcher(line);
                if (m.find(at + want.length()) || m.find(0)) return number(m.group(1));
                continue;
            }
            boolean labelled = HAS_LABEL.matcher(line).find();
            if (!labelled && NOT_A_BALANCE.matcher(line).find()) continue;
            for (Pattern p : new Pattern[]{SYMBOL_BEFORE, SYMBOL_AFTER, LABEL_BEFORE, LABEL_AFTER}) {
                Matcher m = p.matcher(line);
                if (!m.find()) continue;
                if (isChat(line.substring(0, m.start(1)))) break;
                return number(m.group(1));
            }
        }
        return Double.NaN;
    }

    private static boolean isChat(String before) {
        Matcher m = SPEAKER.matcher(before);
        if (!m.find()) return false; // only the first "name:" matters
        String who = m.group(1).toLowerCase(Locale.ROOT);
        return !who.equals("you") && !who.matches(LABEL) && !who.matches("eco|economy|server|info|shop|total|account|current|your");
    }

    private static double number(String s) {
        s = s.toLowerCase(Locale.ROOT).replace("thousand", "k").replace("million", "m")
                .replace("billion", "b").replace("trillion", "t").replace(" ", "");
        double v = AuctionTracker.parse(s);
        return v < 0 ? Double.NaN : v;
    }
}
