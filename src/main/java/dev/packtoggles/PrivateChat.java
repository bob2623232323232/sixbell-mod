package dev.packtoggles;

import java.util.regex.Pattern;

/** Spots whispers in the common server formats. Plain Java, no Minecraft classes. */
final class PrivateChat {
    private static final Pattern WHISPER = Pattern.compile("(?i)("
            + "^(\\S+ ){0,3}whispers? to you:"
            + "|^you whisper to \\S+:"
            + "|^\\[[^\\]]*\\b(me|you)\\b\\s*(->|\u2192|\u00bb)[^\\]]*\\]"
            + "|^\\[[^\\]]*(->|\u2192|\u00bb)\\s*(me|you)\\b[^\\]]*\\]"
            + "|^\\(?(from|to) (\\[[^\\]]*\\] ?)?[A-Za-z0-9_]{2,16}\\)?:"
            + "|^\\(msg\\)"
            + ")");

    private PrivateChat() { }

    static boolean is(String line) {
        return WHISPER.matcher(line.replaceAll("\u00a7.", "").trim()).find();
    }
}
