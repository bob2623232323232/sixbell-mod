package dev.esscodes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Writes that can't leave a half-written file behind. Plain Java, no Minecraft classes. */
public final class SafeFiles {
    private SafeFiles() {}

    /** Writes to a temp file next to {@code file}, then moves it into place. */
    public static void write(Path file, String text) throws IOException {
        write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    public static synchronized void write(Path file, byte[] data) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tmp = parent.resolve(file.getFileName() + ".tmp");
        Files.write(tmp, data);
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Keeps a copy of a file that would not load, before anything saves over it. */
    public static void keepBroken(Path file) {
        try {
            if (Files.exists(file))
                Files.copy(file, file.resolveSibling(file.getFileName() + ".broken-" + System.currentTimeMillis()));
        } catch (IOException ignored) {
        }
    }
}
