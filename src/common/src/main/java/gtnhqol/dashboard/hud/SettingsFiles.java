package gtnhqol.dashboard.hud;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.LoggerFactory;

/** Writes the settings files so that neither a crash while saving nor a typo made by hand loses them. */
public final class SettingsFiles {

    public interface Content {

        void write(Writer writer) throws IOException;
    }

    private SettingsFiles() {}

    /** Fills a file next to it first, and only then puts that in its place. */
    public static void write(File file, Content content) throws IOException {
        Path target = file.toPath();
        Files.createDirectories(target.getParent());
        if (Files.exists(target)) {
            // Writes through a link, so a shared settings file stays shared
            target = target.toRealPath();
            if (!Files.isWritable(target)) {
                throw new AccessDeniedException(target.toString(), null, "read-only");
            }
        }
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            // Unlike Files.newBufferedWriter, this writes half a character as ? instead of failing the whole save
            try (Writer writer = new BufferedWriter(
                    new OutputStreamWriter(Files.newOutputStream(temporary), StandardCharsets.UTF_8))) {
                content.write(writer);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** A copy of a file that could not be read, since the next save replaces it. */
    public static void keepCopy(File file) {
        try {
            Files.copy(file.toPath(), file.toPath().resolveSibling(file.getName() + ".bak"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LoggerFactory.getLogger("dashboard").error("Failed to keep a copy of {}", file, e);
        }
    }
}
